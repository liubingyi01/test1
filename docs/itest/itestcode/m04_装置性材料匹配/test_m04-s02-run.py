# -*- coding: utf-8 -*-
"""m04-s02 重算模式分支与非法值归一（API-m04-07 `POST /material/run.do`）——写侧场景。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s02-run.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s02`（用例参数逐行镜像其 cases[]：c1 IDENTIFY／c2 " identify " 归一／c3 非法值 XYZ）
预期口径＝契约表 API-m04-07 段（`docs/itest/上游材料/字段级参数契约表.md:759-782`）：
mode 可选、trim+toUpperCase 大小写不敏感，null/空/其它值静默归一为 ALL 不报错
（SwMaterialAppService.java:936-945、:79-85）；IDENTIFY 不校验价格库、只识别落库（:305-316）；
engineerTotal 仅 ALL/MATCH 分支赋值（:340）→ IDENTIFY 分支为 null；成功 status 恒 SUCCESS（:88）。
参数走 query 通道（`web/src/api/material.js:20` params: data）、请求体为空 → post_do 空体＋路径带 query。

写侧场景：run.do 按 project_id 先删后插 t_sw_material_item（同一事务，SwMaterialAppService.java:252）；
前置只造工程＋定额条目（明细由被测系统自己落库，脚本禁代写），模块结束 yield 后显式 ds.cleanup() 还原。
明细行数一律以库侧独立基准 ds.count_items 现取现比，禁拿 run.do 回执自证。
"""
from urllib.parse import urlencode

import pytest

from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/run.do"

EXPECT_HTTP_OK = 200        # 契约表 §〇：业务失败也回 HTTP 200＋code="1"；本场景三口径均无失败分支
EXPECT_CODE_OK = "0"        # 契约表 API-m04-07 响应包络：code="0" 成功（非法 mode 归一为 ALL，不返回 code="1"）
EXPECT_IDENTIFIED_P02 = 8   # 接口测试设计 m04-s02：P02 四列任一有值可识别行=8 行
EXPECT_STATUS_SUCCESS = "SUCCESS"  # 契约表 API-m04-07：成功路径 status 恒为 SUCCESS（SwMaterialAppService.java:88）

# 镜像 _gen/m04.json#m04-s02 cases[]：3 行＝3 条用例，请求参数照抄设计原值（含 " identify " 前后空格原样）
CASES = [
    ("c1", {"projectId": "P02", "mode": "IDENTIFY"}),
    ("c2", {"projectId": "P02", "mode": " identify "}),
    ("c3", {"projectId": "P02", "mode": "XYZ"}),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s02 前置：P02 工程行＋定额条目 8 行（明细留给被测 run.do 落）＋价格库 IT04- 种子。"""
    ds.setup_run("P02", 8)
    ds.setup_price(130)
    yield
    # 还原：按 IT04- 前缀清理本轮造数
    ds.cleanup()


@pytest.mark.parametrize("case_no, params", CASES, ids=[c[0] for c in CASES])
def test_m04_s02_run_modes(api, ds, case_no, params):
    """c1 IDENTIFY 只识别落库；c2 " identify " trim+大写归一＝IDENTIFY 口径；c3 非法值 XYZ 静默按 ALL 全量匹配。"""
    sent = ds.resolve_body(params)
    status, body = api.post_do(PATH + "?" + urlencode(sent), {})
    resp = body or {}
    data = resp.get("data") or {}
    expect(status == EXPECT_HTTP_OK and str(resp.get("code")) == EXPECT_CODE_OK,
           f'm04-s02-{case_no}：run.do 受理成功＝HTTP 200＋code="0"（接口测试设计 m04-s02-{case_no} 预期，'
           f"契约表 API-m04-07：mode 非法值不报错）→ 实际 HTTP={status} code={resp.get('code')}")
    expect(data.get("status") == EXPECT_STATUS_SUCCESS,
           f"m04-s02-{case_no}：data.status=SUCCESS（接口测试设计 m04-s02-{case_no} 预期，"
           f"SwMaterialAppService.java:88，FAILED 无赋值路径）→ 实际 status={data.get('status')}")
    n_db = ds.count_items("P02")   # 库侧独立基准（不拿回执当基准）
    expect(data.get("identifiedCount") == EXPECT_IDENTIFIED_P02 and n_db == EXPECT_IDENTIFIED_P02,
           f"m04-s02-{case_no}：identifiedCount=8 且库侧明细行数（独立基准）=8"
           f"（接口测试设计 m04-s02-{case_no} 预期，P02 可识别行 8 行）"
           f"→ 实际 回执={data.get('identifiedCount')} 库={n_db}")
    if case_no in ("c1", "c2"):
        # c2 归一（trim+toUpperCase）后等价 IDENTIFY＝与 c1 同一口径核（接口测试设计 m04-s02-c2 预期）
        expect(data.get("engineerTotal") is None,
               f"m04-s02-{case_no}：IDENTIFY 口径 engineerTotal=null（仅 ALL/MATCH 分支赋值；"
               f"接口测试设计 m04-s02-{case_no} 预期，SwMaterialAppService.java:340、:936-945）"
               f"→ 实际 engineerTotal={data.get('engineerTotal')}")
        return
    # c3：非法 mode 静默归一为 ALL → 走全量匹配路径，matchedCount+unmatchedCount=identifiedCount=8
    expect(data.get("matchedCount") + data.get("unmatchedCount") == EXPECT_IDENTIFIED_P02,
           "m04-s02-c3：非法值 XYZ 静默按 ALL 走全量匹配，matchedCount+unmatchedCount=identifiedCount=8"
           "（接口测试设计 m04-s02-c3 预期，SwMaterialAppService.java:936-945）"
           f"→ 实际 matched={data.get('matchedCount')} unmatched={data.get('unmatchedCount')}")
