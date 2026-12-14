# -*- coding: utf-8 -*-
"""m03-s10 匹配结果写入口拒绝族（六个写端点固定文案）——设计页 m03-s10-add.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s10].cases[]` 逐行镜像（7 行）。
六个写端点的方法体均为单行 `return readOnlyRejected()`（SwJobMatchController.java:92/:104/:116/:128/:140/:152，
文案 :161）＝SQL 未被触达，故本文件为纯查询语义＝READ_ONLY，零写入判据以调用前后库内行数读数对账。
"""
import pytest

import api_m03
import db_m03
from common.db import query
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s10"
REJECT = api_m03.REJECT_MATCH
ADD, SAVE, DELETE, DELETE_BATCH, EDIT, UPDATE = api_m03.MATCH_WRITE_APIS

CASES = [
    {"no": "m03-s10-c01", "kind": "正常", "violate": None, "params": "POST /matchjob/add.do　body={}",
     "expect": "HTTP 200＋code=「1」＋msg 逐字＝固定拒绝文案＋data=null；库内行数与基线相同"},
    {"no": "m03-s10-c02", "kind": "正常", "violate": None,
     "params": 'POST /matchjob/save.do　body={"projectId":<工程>,"matchStatus":"MATCHED"}',
     "expect": "同 c01；业务字段被整体忽略、不落库，该工程行数与基线相同"},
    {"no": "m03-s10-c03", "kind": "正常", "violate": None, "params": "POST /matchjob/delete.do　body={\"id\":<matchId>}",
     "expect": "同 c01；delete SQL 未被触达，该 matchId 行仍在库；禁断 403/500"},
    {"no": "m03-s10-c04", "kind": "正常", "violate": None,
     "params": 'POST /matchjob/deleteBatch.do　body={"ids":[<matchId>, <不存在 ID>]}',
     "expect": "同 c01；无 ID 个数上限与存在性校验（IdsReq 被整体忽略），库内行数不变"},
    {"no": "m03-s10-c05", "kind": "正常", "violate": None, "params": "POST /matchjob/edit.do　body={\"id\":<matchId>}",
     "expect": "同 c01；data=null 且不返回 item/dicItems 编辑初始化结构"},
    {"no": "m03-s10-c06", "kind": "正常", "violate": None,
     "params": 'POST /matchjob/update.do　body={"id":<matchId>,"matchStatus":"UNMATCHED"}',
     "expect": "同 c01；选择性更新 SQL 未被触达，该 matchId 的 match_status 列值不变"},
    {"no": "m03-s10-c07", "kind": "异常", "violate": "空值", "params": "POST /matchjob/add.do　0 字节 body",
     "expect": "HTTP 400 绑定失败，不得出现 code=「1」的拒绝文案（两个层级，禁混断）"},
]


def _match_id(db, pid):
    """该工程一条真实已匹配行的主键（运行期取样，禁写死业务实值）。"""
    return db_m03.match_one(db, pid, "MATCHED").get("id")


def _row_status(db, pid, mid):
    """按主键取该行的 match_status（零写入复核基准；行不存在返回 None）。"""
    rows = query(db, "select match_status as s from t_sw_job_match where project_id=%s and id=%s",
                 (pid, mid), intent="m03 写端点拒绝后复核该行仍在且状态未变")
    return rows[0]["s"] if rows else None


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07"])
def test_m03_s10_match_write_rejected(api, db, pid, match_base, case):
    """一参数化行＝设计用例一行（c01…c07 ↔ m03-s10-c{K}）。"""
    # 零写入判据基准＝db_m03 的库内行数读数（调用前后各取一次，基准＝SQL count(*)）；
    # 拒绝文案基准＝契约表 API-m03-01…06 err_impl 行逐字（取证 SwJobMatchController.java:161）。
    rows_before = db_m03.match_rows(db, pid)

    if case["no"] == "m03-s10-c07":
        status, body, raw = api.post_raw(api_m03.path(ADD), "")
        expect(status == 400,
               "0 字节 body 走框架绑定失败（契约表 §〇 请求编码行：未标 required=false 的 @RequestBody "
               "空 body＝HTTP 400） → 实际 HTTP=%s body=%s" % (status, (raw or "")[:120]))
        expect(api_m03.code_of(body) != "1" if body else True,
               "绑定失败层级不产生业务拒绝文案（禁与 code=「1」混断） → 实际包络 %s" % (body,))
        expect(db_m03.match_rows(db, pid) == rows_before,
               "绑定失败同样零写入（基准＝调用前 SQL count(*) 读数） → 前 %s vs 后 %s"
               % (rows_before, db_m03.match_rows(db, pid)))
        return

    mid = _match_id(db, pid)
    if not mid:
        pytest.skip("该工程无已匹配落库行＝取样前置不足（缺陷 test-m03-02 记因）")
    status_before = _row_status(db, pid, mid)
    api_id, req_body = {
        "m03-s10-c01": (ADD, {}),
        "m03-s10-c02": (SAVE, {"projectId": pid, "matchStatus": "MATCHED"}),
        "m03-s10-c03": (DELETE, {"id": mid}),
        "m03-s10-c04": (DELETE_BATCH, {"ids": [mid, api_m03.NOT_EXIST_MATCH_ID]}),
        "m03-s10-c05": (EDIT, {"id": mid}),
        "m03-s10-c06": (UPDATE, {"id": mid, "matchStatus": "UNMATCHED"}),
    }[case["no"]]

    status, body = api.post_do(api_m03.path(api_id), req_body)
    expect(status == 200,
           "拒绝是友好失败包络而非 403/500（契约表 §〇 失败码行） → 实际 HTTP=%s" % status)
    expect(api_m03.code_of(body) == "1",
           'code="1" → 实际 code=%s' % api_m03.code_of(body))
    expect(body["msg"] == REJECT,
           "msg 逐字＝固定拒绝文案（基准＝契约表 err_impl 行，文案 SwJobMatchController.java:161）"
           " → 实际 msg=%s" % (body and body["msg"]))
    expect(api_m03.data_of(body) is None,
           "data=null（拒绝路径不组装数据，edit.do 也不返回 item/dicItems） → 实际 data=%s"
           % (api_m03.data_of(body),))
    expect(db_m03.match_rows(db, pid) == rows_before,
           "零写入：该工程行数与调用前相同（方法体单行 return 未触达 SQL，基准＝SQL count(*)）"
           " → 前 %s vs 后 %s" % (rows_before, db_m03.match_rows(db, pid)))
    if case["no"] in ("m03-s10-c03", "m03-s10-c04", "m03-s10-c05", "m03-s10-c06"):
        expect(_row_status(db, pid, mid) == status_before,
               "目标行仍在库且 match_status 未被改写（基准＝按主键的 SQL 读数）"
               " → matchId=%s 前=%s 后=%s" % (mid, status_before, _row_status(db, pid, mid)))
