# -*- coding: utf-8 -*-
"""m04-s01 工程全量重算识别与匹配（API-m04-07 `POST /material/run.do`，mode=ALL）——写侧场景。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s01-run.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s01`（用例参数逐行镜像其 cases[]：c1 正常／c2 缺必填／c3 不存在）
预期口径＝契约表 API-m04-07 段（`docs/itest/上游材料/字段级参数契约表.md:759-782`）：
成功＝HTTP 200＋code="0"＋data=MaterialRunResp{projectId,identifiedCount,matchedCount,unmatchedCount,
status=SUCCESS,failReason=null,engineerTotal（仅 ALL/MATCH 分支赋值，SwMaterialAppService.java:340）}；
失败＝HTTP 200＋code="1"＋msg 逐字（工程ID不能为空 `SwMaterialAppService.java:254-256`、
工程不存在：{projectId} `:257-260`，回显实际发出的 projectId）。
参数走 query 通道（`web/src/api/material.js:20` params: data）、请求体为空 → post_do 空体＋路径带 query。

写侧场景：run.do 按 project_id 先删后插 t_sw_material_item（同一事务，SwMaterialAppService.java:252、:306-309）；
前置只造工程＋定额条目（明细由被测系统自己落库，脚本禁代写），模块结束 yield 后显式 ds.cleanup() 还原。
明细行数一律以库侧独立基准 ds.count_items 现取现比，禁拿 run.do 回执自证。
"""
from urllib.parse import urlencode

import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/run.do"

EXPECT_HTTP_OK = 200        # 契约表 §〇：业务失败也回 HTTP 200＋code="1"（SwMaterialItemController.java:181-184）
EXPECT_CODE_OK = "0"        # 契约表 API-m04-07 响应包络：code="0" 成功
EXPECT_CODE_FAIL = "1"      # 契约表 API-m04-07 响应包络：code="1" 业务失败
EXPECT_IDENTIFIED = 17      # 接口测试设计 m04-s01：P01 四列任一有值可识别行=17 行（表三甲 12＋表三乙 5，BR-001/BR-002）
EXPECT_ROWS_NOT_EXIST = 0   # 接口测试设计 m04-s01-c3：project_id=P04NOTEXIST 明细行数=0
EXPECT_STATUS_SUCCESS = "SUCCESS"  # 契约表 API-m04-07：成功路径 status 恒为 SUCCESS（SwMaterialAppService.java:88）
EXPECT_MSG_EMPTY_PID = "工程ID不能为空"     # 契约表 API-m04-07 错误码枚举（SwMaterialAppService.java:254-256）
EXPECT_MSG_PID_NOT_EXIST = "工程不存在："    # 契约表 API-m04-07 错误码枚举（SwMaterialAppService.java:257-260），后接实际发出的 projectId 回显
EXPECT_MATCH_STATUS_VALUES = {"MATCHED", "UNMATCHED"}   # 设计 m04-s01 步骤2：match_status 取值仅两值（字典 SW_MATERIAL_MATCH_STATUS）

# 镜像 _gen/m04.json#m04-s01 cases[]：3 行＝3 条用例，请求参数照抄设计原值（P04NOTEXIST/空串经 ds.resolve_body 只换记号）
CASES = [
    ("c1", {"projectId": "P01", "mode": "ALL"}),
    ("c2", {"projectId": "", "mode": "ALL"}),
    ("c3", {"projectId": "P04NOTEXIST", "mode": "ALL"}),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s01 前置：P01 工程行＋定额条目 17 行（明细留给被测 run.do 落）＋价格库 IT04- 种子。"""
    ds.setup_run("P01", 17)
    ds.setup_price(130)
    yield
    # 还原：按 IT04- 前缀清理本轮造数
    ds.cleanup()


@pytest.mark.parametrize("case_no, params", CASES, ids=[c[0] for c in CASES])
def test_m04_s01_run(api, ds, db, case_no, params):
    """c1 全量重算成功；c2 projectId="" 缺必填→工程ID不能为空；c3 工程不存在→工程不存在：{projectId}。"""
    sent = ds.resolve_body(params)
    url = PATH + "?" + urlencode(sent)
    # 设计 c2/c3＝「行数仍不变」＝调用前后各取一次库侧独立读数（独立基准）
    probe_pid = {"c2": "P01", "c3": "P04NOTEXIST"}.get(case_no)
    n_before = ds.count_items(probe_pid) if probe_pid else None
    status, body = api.post_do(url, {})
    resp = body or {}
    data = resp.get("data") or {}

    if case_no == "c1":
        expect(status == EXPECT_HTTP_OK and str(resp.get("code")) == EXPECT_CODE_OK,
               'm04-s01-c1：run.do 全量重算成功＝HTTP 200＋code="0"（接口测试设计 m04-s01-c1 预期）'
               f"→ 实际 HTTP={status} code={resp.get('code')}")
        expect(data.get("projectId") == sent["projectId"] and data.get("status") == EXPECT_STATUS_SUCCESS,
               'm04-s01-c1：回执 data.projectId=P01、data.status=SUCCESS（接口测试设计 m04-s01-c1 预期，'
               f"契约表 API-m04-07）→ 实际 projectId={data.get('projectId')} status={data.get('status')}")
        n_db = ds.count_items("P01")   # 库侧独立基准（不拿回执当基准）
        expect(data.get("identifiedCount") == EXPECT_IDENTIFIED and n_db == EXPECT_IDENTIFIED,
               "m04-s01-c1：identifiedCount=17 且库侧明细行数（独立基准）=17（接口测试设计 m04-s01-c1 预期，"
               f"BR-001/BR-002 只取表三甲/表三乙且四列任一有值）→ 实际 回执={data.get('identifiedCount')} 库={n_db}")
        expect(data.get("matchedCount") + data.get("unmatchedCount") == EXPECT_IDENTIFIED,
               "m04-s01-c1：matchedCount+unmatchedCount=identifiedCount=17（接口测试设计 m04-s01-c1 预期）"
               f"→ 实际 matched={data.get('matchedCount')} unmatched={data.get('unmatchedCount')}")
        expect(data.get("failReason") is None,
               'm04-s01-c1：成功路径 failReason=null（接口测试设计 m04-s01-c1 预期，'
               f"SwMaterialAppService.java:310-311）→ 实际 failReason={data.get('failReason')}")
        expect(data.get("engineerTotal") is not None,
               "m04-s01-c1：engineerTotal 非 null（ALL 分支赋值，接口测试设计 m04-s01-c1 预期，"
               f"SwMaterialAppService.java:340）→ 实际 engineerTotal={data.get('engineerTotal')}")
        rows = query(db, "SELECT DISTINCT match_status FROM t_sw_material_item WHERE project_id=%s",
                     (ds.pid("P01"),), intent="m04 s01-c1 库侧 match_status 取值（独立基准）")
        got = {r["match_status"] for r in rows}
        expect(bool(got) and got <= EXPECT_MATCH_STATUS_VALUES,
               "m04-s01-c1：库侧 match_status 取值仅 MATCHED/UNMATCHED 两值（接口测试设计 m04-s01 步骤2）"
               f"→ 实际={sorted(got)}")
        return

    expect(status == EXPECT_HTTP_OK and str(resp.get("code")) == EXPECT_CODE_FAIL,
           f'm04-s01-{case_no}：失败态＝HTTP 200＋code="1"（接口测试设计 m04-s01-{case_no} 预期）'
           f"→ 实际 HTTP={status} code={resp.get('code')}")
    if case_no == "c2":
        expect(resp.get("msg") == EXPECT_MSG_EMPTY_PID,
               "m04-s01-c2：msg 逐字=工程ID不能为空（接口测试设计 m04-s01-c2 预期，契约表 API-m04-07，"
               f"SwMaterialAppService.java:254-256）→ 实际 msg={resp.get('msg')}")
        n_after = ds.count_items("P01")
        expect(n_after == n_before == EXPECT_IDENTIFIED,
               "m04-s01-c2：失败后 project_id=P01 行数仍=17（调用前后库侧读数不变，独立基准；"
               f"接口测试设计 m04-s01-c2 预期）→ 实际 调用前={n_before} 调用后={n_after}")
        return

    # c3：不存在工程，msg 回显的是实际发出的工程 ID（设计记号 P04NOTEXIST → 真值 IT04-P04-NOTEXIST）
    expect(resp.get("msg") == EXPECT_MSG_PID_NOT_EXIST + sent["projectId"],
           "m04-s01-c3：msg 逐字=工程不存在：P04NOTEXIST（接口测试设计 m04-s01-c3 预期，契约表 API-m04-07，"
           f"SwMaterialAppService.java:257-260，回显发出值）→ 实际 msg={resp.get('msg')}")
    n_after = ds.count_items("P04NOTEXIST")
    expect(n_after == n_before == EXPECT_ROWS_NOT_EXIST,
           "m04-s01-c3：project_id=P04NOTEXIST 明细行数=0（调用前后库侧读数不变，独立基准；"
           f"接口测试设计 m04-s01-c3 预期）→ 实际 调用前={n_before} 调用后={n_after}")
