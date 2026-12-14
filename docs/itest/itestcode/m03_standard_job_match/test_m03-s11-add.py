# -*- coding: utf-8 -*-
"""m03-s11 标准作业条目写入口拒绝族（三库同步维护，业务侧无写路径）——设计页 m03-s11-add.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s11].cases[]` 逐行镜像（7 行）。
六个 stdJob 写端点方法体均为单行 `return readOnlyRejected()`（SwStdJobRefController.java:74/:86/:98/:110/:122/:134，
文案 :143）＝插入/删除 SQL 未被触达，故本文件为纯查询语义＝READ_ONLY，零写入判据＝条目表行数＋job_code 唯一键集合＋目标行逐列。
"""
import pytest

import api_m03
import db_m03
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s11"
REJECT = api_m03.REJECT_STDJOB
ADD, SAVE, DELETE, DELETE_BATCH, EDIT, UPDATE = api_m03.STDJOB_WRITE_APIS

CASES = [
    {"no": "m03-s11-c01", "kind": "正常", "violate": None,
     "params": 'POST /matchjob/stdJob/add.do　body={"jobCode":<已存在条目编码>}',
     "expect": "HTTP 200＋code=「1」＋msg 逐字＝条目族文案＋data=null；uk_job_code 集合与基线相同（唯一键校验未执行）"},
    {"no": "m03-s11-c02", "kind": "正常", "violate": None, "params": "POST /matchjob/stdJob/save.do　body={}",
     "expect": "同 c01；形参 mainModel 被整体忽略，t_sw_std_job_ref 行数不变"},
    {"no": "m03-s11-c03", "kind": "正常", "violate": None, "params": "POST /matchjob/stdJob/delete.do　body={\"id\":<条目 ID>}",
     "expect": "同 c01；该条目行仍在库、逐列不变（删除 SQL 未被触达）；禁断 403/500"},
    {"no": "m03-s11-c04", "kind": "正常", "violate": None, "params": "POST /matchjob/stdJob/deleteBatch.do　body={\"ids\":[]}",
     "expect": "同 c01——空 ids 数组同样先被拒绝，不进入批量分支（IdsReq 被整体忽略）"},
    {"no": "m03-s11-c05", "kind": "正常", "violate": None, "params": "POST /matchjob/stdJob/edit.do　body={\"id\":<条目 ID>}",
     "expect": "同 c01；data=null 且不返回 item/dicItems（与 stdJob/index.do 的空字典返回是两条路径）"},
    {"no": "m03-s11-c06", "kind": "正常", "violate": None,
     "params": 'POST /matchjob/stdJob/update.do　body={"id":<条目 ID>,"jobName":"改名试探"}',
     "expect": "同 c01；选择性更新 SQL 未被触达，该行 job_name 保持基线值"},
    {"no": "m03-s11-c07", "kind": "异常", "violate": "空值", "params": "POST /matchjob/stdJob/add.do　0 字节 body",
     "expect": "HTTP 400 绑定失败，不得返回 HTTP 200＋条目族文案（层级不同，禁混断）"},
]


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07"])
def test_m03_s11_stdjob_write_rejected(api, db, std_job_code, std_job_id, case):
    """一参数化行＝设计用例一行（c01…c07 ↔ m03-s11-c{K}）。"""
    # 零写入判据基准＝db_m03 的条目表行数／job_code 唯一键集合／目标行逐列读数（基准＝SQL 读数）；
    # 拒绝文案基准＝契约表 API-m03-13…18 err_impl 行逐字（取证 SwStdJobRefController.java:143）。
    rows_before = db_m03.std_job_count(db)
    codes_before = db_m03.std_job_codes(db)
    job_id = std_job_id
    row_before = db_m03.std_job_row(db, job_id)

    if case["no"] == "m03-s11-c07":
        status, body, raw = api.post_raw(api_m03.path(ADD), "")
        expect(status == 400,
               "0 字节 body 走框架绑定失败（契约表 §〇 请求编码行） → 实际 HTTP=%s body=%s"
               % (status, (raw or "")[:120]))
        expect((body or {}).get("msg") != REJECT,
               "绑定失败层级不产生条目族拒绝文案（禁混断） → 实际包络 %s" % (body,))
        expect(db_m03.std_job_count(db) == rows_before,
               "绑定失败同样零写入（基准＝调用前 SQL count(*) 读数） → 前 %s vs 后 %s"
               % (rows_before, db_m03.std_job_count(db)))
        return

    api_id, req_body = {
        "m03-s11-c01": (ADD, {"jobCode": std_job_code, "jobName": "重复编码试探"}),
        "m03-s11-c02": (SAVE, {}),
        "m03-s11-c03": (DELETE, {"id": job_id}),
        "m03-s11-c04": (DELETE_BATCH, {"ids": []}),
        "m03-s11-c05": (EDIT, {"id": job_id}),
        "m03-s11-c06": (UPDATE, {"id": job_id, "jobName": "改名试探"}),
    }[case["no"]]

    status, body = api.post_do(api_m03.path(api_id), req_body)
    expect(status == 200,
           "拒绝是友好失败包络而非 403/500（契约表 §〇 失败码行） → 实际 HTTP=%s" % status)
    expect(api_m03.code_of(body) == "1",
           'code="1" → 实际 code=%s' % api_m03.code_of(body))
    expect(body["msg"] == REJECT,
           "msg 逐字＝条目族固定文案（基准＝契约表 err_impl 行，文案 SwStdJobRefController.java:143）"
           " → 实际 msg=%s" % (body and body["msg"]))
    expect(api_m03.data_of(body) is None,
           "data=null（edit.do 也不返回 item/dicItems） → 实际 data=%s" % (api_m03.data_of(body),))
    expect(db_m03.std_job_count(db) == rows_before,
           "零写入：t_sw_std_job_ref 行数与调用前相同（方法体单行 return，基准＝SQL count(*)）"
           " → 前 %s vs 后 %s" % (rows_before, db_m03.std_job_count(db)))
    expect(db_m03.std_job_codes(db) == codes_before,
           "uk_job_code 集合逐项不变（唯一键校验根本未执行，基准＝SQL 有序集合读数，docs/sql/01-ddl.sql:182）"
           " → 前 %s 项 / 后 %s 项，首差异=%s"
           % (len(codes_before), len(db_m03.std_job_codes(db)),
              next((i for i, (a, b) in enumerate(zip(codes_before, db_m03.std_job_codes(db))) if a != b), "-")))
    if case["no"] in ("m03-s11-c03", "m03-s11-c05", "m03-s11-c06"):
        expect(db_m03.std_job_row(db, job_id) == row_before,
               "目标条目行仍在库且逐列未变（删除/更新 SQL 未被触达，基准＝按主键的 SQL 读数）"
               " → 前 %s vs 后 %s" % (row_before, db_m03.std_job_row(db, job_id)))
