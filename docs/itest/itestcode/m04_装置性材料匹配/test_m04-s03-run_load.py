# -*- coding: utf-8 -*-
"""m04-s03 重复重算幂等与无明细时 MATCH（API-m04-07 `POST /material/run.do`＋API-m04-08 `POST /material/item/load.do` 复核）——写侧场景。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s03-run_load.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s03`（用例参数逐行镜像其 cases[]：c1 P01 连调两次 ALL／c2 P03 MATCH）
预期口径＝契约表 API-m04-07 段（`docs/itest/上游材料/字段级参数契约表.md:759-782`）＋API-m04-08 段（`:784-811`）：
幂等＝同一工程重复调用先删后插同一事务、行数不累积（SwMaterialAppService.java:306-309、契约表 :782 备注）；
MATCH 沿用库中已落明细、不重新识别（SwMaterialAppService.java:279-283）；
load.do 空结果不是错误＝code="0"＋items=[]＋count=0（契约表 :811）。
run.do 参数走 query 通道（`web/src/api/material.js:20` params: data）、请求体为空；load.do 走 JSON 体
（`{"projectId":…,"pageSize":100}`＝设计 request 行）。

写侧场景：前置只造工程＋定额条目（明细由被测 run.do 自己落，脚本禁代写；P03 只造工程行、无定额条目 ⇒ 明细 0 行），
模块结束 yield 后显式 ds.cleanup() 还原。
明细行数一律以库侧独立基准 ds.count_items 现取现比，load.do 回执 count 只与库侧独立读数对照，禁自证。
"""
from urllib.parse import urlencode

import pytest

from common.expect import expect

pytestmark = pytest.mark.m04

PATH_RUN = "/material/run.do"
PATH_LOAD = "/material/item/load.do"

EXPECT_HTTP_OK = 200        # 契约表 §〇：成功/业务失败均 HTTP 200，成败看 code
EXPECT_CODE_OK = "0"        # 契约表 API-m04-07／API-m04-08：code="0" 成功；load.do 空结果也 code="0"（契约表 :811）
EXPECT_IDENTIFIED = 17      # 接口测试设计 m04-s03：P01 可识别行=17（沿用 m04-s01 数据面，表三甲 12＋表三乙 5）
EXPECT_ROWS_P03 = 0         # 接口测试设计 m04-s03-c2：P03 只造工程行、无定额条目 ⇒ 明细行数=0（count=0 同基准）
EXPECT_MATCHED_P03 = 0      # 接口测试设计 m04-s03-c2：MATCH 不重新识别、沿用库中已落明细（0 行）→ matchedCount=0
EXPECT_LOAD_PAGE_SIZE = 100  # 设计 m04-s03 request 行：load.do body={"projectId":…,"pageSize":100}（≤ 上限 100，不触发钳制）

# 镜像 _gen/m04.json#m04-s03 cases[]：2 行＝2 条用例，请求参数照抄设计原值
CASES = [
    ("c1", {"projectId": "P01", "mode": "ALL"}),
    ("c2", {"projectId": "P03", "mode": "MATCH"}),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s03 前置：P01 工程行＋定额条目 17 行（明细留给被测 run.do 落）；P03 只造工程行。"""
    ds.setup_run("P01", 17)
    ds.setup_project("P03")
    yield
    # 还原：按 IT04- 前缀清理本轮造数
    ds.cleanup()


def _load(api, ds, project_sym):
    """API-m04-08 load.do 复核（只读）：返回 (HTTP 状态, resp 包络, resp.data)；projectId 用环境真值。"""
    status, body = api.post_do(PATH_LOAD, {"projectId": ds.pid(project_sym),
                                           "pageSize": EXPECT_LOAD_PAGE_SIZE})
    resp = body or {}
    return status, resp, resp.get("data") or {}


@pytest.mark.parametrize("case_no, params", CASES, ids=[c[0] for c in CASES])
def test_m04_s03_run_then_load(api, ds, case_no, params):
    """c1 同参数连调两次 run.do 幂等（load.do 复核行数不累积）；c2 P03 无明细 MATCH 空结果。"""
    sent = ds.resolve_body(params)
    url = PATH_RUN + "?" + urlencode(sent)

    if case_no == "c1":
        status1, body1 = api.post_do(url, {})          # 第 1 次
        resp1 = body1 or {}
        data1 = resp1.get("data") or {}
        expect(status1 == EXPECT_HTTP_OK and str(resp1.get("code")) == EXPECT_CODE_OK,
               'm04-s03-c1：第 1 次 run.do（mode=ALL）＝HTTP 200＋code="0"（接口测试设计 m04-s03 步骤1）'
               f"→ 实际 HTTP={status1} code={resp1.get('code')}")
        expect(data1.get("identifiedCount") == EXPECT_IDENTIFIED,
               "m04-s03-c1：第 1 次 identifiedCount=17（接口测试设计 m04-s03 步骤1）"
               f"→ 实际={data1.get('identifiedCount')}")
        st_l1, resp_l1, data_l1 = _load(api, ds, "P01")
        expect(st_l1 == EXPECT_HTTP_OK and str(resp_l1.get("code")) == EXPECT_CODE_OK
               and data_l1.get("count") == EXPECT_IDENTIFIED,
               "m04-s03-c1：第 1 次后 item/load.do projectId=P01 返回 count=17（接口测试设计 m04-s03 步骤1）"
               f"→ 实际 HTTP={st_l1} code={resp_l1.get('code')} count={data_l1.get('count')}")

        status2, body2 = api.post_do(url, {})          # 第 2 次（同参数连调）
        resp2 = body2 or {}
        data2 = resp2.get("data") or {}
        expect(status2 == EXPECT_HTTP_OK and str(resp2.get("code")) == EXPECT_CODE_OK,
               'm04-s03-c1：第 2 次 run.do（同参数）＝HTTP 200＋code="0"（接口测试设计 m04-s03-c1 预期）'
               f"→ 实际 HTTP={status2} code={resp2.get('code')}")
        expect(data2.get("identifiedCount") == data1.get("identifiedCount")
               and data2.get("matchedCount") == data1.get("matchedCount"),
               "m04-s03-c1：两次回执 identifiedCount 与 matchedCount 逐项相等（幂等＝先删后插同一事务，"
               f"SwMaterialAppService.java:306-309；接口测试设计 m04-s03-c1 预期）"
               f"→ 实际 第1次={data1.get('identifiedCount')}/{data1.get('matchedCount')} "
               f"第2次={data2.get('identifiedCount')}/{data2.get('matchedCount')}")
        n_db = ds.count_items("P01")   # 库侧独立基准（第 2 次调用后读数）
        expect(n_db == EXPECT_IDENTIFIED,
               "m04-s03-c1：第 2 次后库侧明细行数（独立基准）=17、不出现 34 行累积"
               f"（接口测试设计 m04-s03-c1 预期）→ 实际={n_db}")
        st_l2, resp_l2, data_l2 = _load(api, ds, "P01")
        expect(st_l2 == EXPECT_HTTP_OK and str(resp_l2.get("code")) == EXPECT_CODE_OK
               and data_l2.get("count") == EXPECT_IDENTIFIED == n_db,
               "m04-s03-c1：第 2 次后 item/load.do count=17＝库侧行数（独立基准，行数不累积；"
               f"接口测试设计 m04-s03-c1 预期）→ 实际 load={data_l2.get('count')} 库={n_db}")
        return

    # c2：P03 存在但明细 0 行，MATCH 沿用已落明细（＝空）
    n_before = ds.count_items("P03")   # 库侧独立基准（调用前读数）
    status, body = api.post_do(url, {})
    resp = body or {}
    data = resp.get("data") or {}
    expect(status == EXPECT_HTTP_OK and str(resp.get("code")) == EXPECT_CODE_OK,
           'm04-s03-c2：P03 MATCH＝HTTP 200＋code="0"（空明细不是错误，接口测试设计 m04-s03-c2 预期）'
           f"→ 实际 HTTP={status} code={resp.get('code')} msg={resp.get('msg')}")
    expect(data.get("matchedCount") == EXPECT_MATCHED_P03,
           "m04-s03-c2：matchedCount=0（MATCH 不重新识别、沿用库中已落明细，接口测试设计 m04-s03-c2 预期，"
           f"SwMaterialAppService.java:279-283）→ 实际 matchedCount={data.get('matchedCount')}")
    n_after = ds.count_items("P03")
    expect(n_after == n_before == EXPECT_ROWS_P03,
           "m04-s03-c2：P03 明细行数=0（调用前后库侧读数不变，独立基准；接口测试设计 m04-s03-c2 前置＋预期）"
           f"→ 实际 调用前={n_before} 调用后={n_after}")
    st_l, resp_l, data_l = _load(api, ds, "P03")
    expect(st_l == EXPECT_HTTP_OK and str(resp_l.get("code")) == EXPECT_CODE_OK,
           'm04-s03-c2：load.do projectId=P03 空结果不是错误＝HTTP 200＋code="0"（契约表 API-m04-08:811；'
           f"接口测试设计 m04-s03-c2 预期）→ 实际 HTTP={st_l} code={resp_l.get('code')}")
    expect(data_l.get("items") == [],
           "m04-s03-c2：item/load.do projectId=P03 返回 items=[]（接口测试设计 m04-s03-c2 预期，"
           f"契约表 API-m04-08:811）→ 实际 items={data_l.get('items')}")
    expect(data_l.get("count") == EXPECT_ROWS_P03,
           "m04-s03-c2：item/load.do projectId=P03 返回 count=0（接口测试设计 m04-s03-c2 预期）"
           f"→ 实际 count={data_l.get('count')}")
