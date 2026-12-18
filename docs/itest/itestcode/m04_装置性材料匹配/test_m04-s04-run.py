# -*- coding: utf-8 -*-
"""m04-s04 价格库无可用数据时整体回滚（API-m04-07 `POST /material/run.do`）——写侧场景（含价格库整表清空还原）。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s04-run.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s04`（用例参数逐行镜像其 cases[]：c1 价格库 0 行→失败回滚／c2 恢复 1 行→成功）
预期口径＝契约表 API-m04-07 段（`docs/itest/上游材料/字段级参数契约表.md:759-782`）：
价格库不可用＝HTTP 200＋code="1"＋msg 逐字=设备材料价格库不可用，材料匹配未执行
（SwMaterialAppService.java:319-322，常量 MSG_PRICE_UNAVAILABLE :112）；
@Transactional(rollbackFor=Exception.class)（:252）整体回滚、不落部分结果 ⇒ project_id=P04 明细行数=0；
恢复价格库 1 行（material_code=IT04-ONLY）后 code="0"、identifiedCount=6、matchedCount+unmatchedCount=6、
unmatchedCount=6（BR-008 未命中价格库标未匹配、不估价，接口测试设计 m04-s04-c2）。
参数走 query 通道（`web/src/api/material.js:20` params: data）、请求体为空 → post_do 空体＋路径带 query。

前置纪律：「价格库整表清空」只在整表仅含 IT04- 前缀行时才可行——用例先探
`SELECT COUNT(*) FROM t_sw_material_price_ref WHERE id NOT LIKE 'IT04-%'`（库侧独立基准），
存在非 IT04- 业务行＝越界禁碰 → 逐条 pytest.skip 记因（禁删业务行、禁弱化断言）；
本文件对价格库的每一处 DELETE/INSERT 都限定 IT04- 前缀，且用例内 try/finally 恢复价格库种子＝写库必还原，
模块结束 yield 后再显式 ds.cleanup() 兜底还原。明细行数以库侧独立基准 ds.count_items 现取现比。
"""
from urllib.parse import urlencode

import pytest

from common.db import execute, query
from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/run.do"

EXPECT_HTTP_OK = 200        # 契约表 §〇：业务失败也回 HTTP 200＋code="1"
EXPECT_CODE_OK = "0"        # 契约表 API-m04-07 响应包络：code="0" 成功
EXPECT_CODE_FAIL = "1"      # 契约表 API-m04-07 响应包络：code="1" 业务失败
EXPECT_MSG_PRICE_UNAVAILABLE = "设备材料价格库不可用，材料匹配未执行"   # 契约表 API-m04-07 错误码枚举逐字（MSG_PRICE_UNAVAILABLE，SwMaterialAppService.java:112、:319-322）
EXPECT_ROWS_P04_ROLLBACK = 0    # 接口测试设计 m04-s04-c1：整体回滚后 project_id=P04 明细行数=0（SwMaterialAppService.java:252）
EXPECT_IDENTIFIED_P04 = 6       # 接口测试设计 m04-s04：P04 四列任一有值可识别行=6 行
EXPECT_UNMATCHED_P04 = 6        # 接口测试设计 m04-s04-c2：恢复 1 行必不命中 ⇒ BR-008 unmatchedCount=6、不估价

IT04_LIKE = "IT04-%"   # 前缀纪律＝conftest cleanup 同款：价格库增删只准落在 IT04- 前缀行

# 价格库列清单＝表结构.md §m04 t_sw_material_price_ref:412-433（与 conftest PRICE_COLS 同列序）
PRICE_COLS = ("id, material_code, category_l1, category_l2, spec_model, material_name, unit, "
              "std_price, price_type, source_lib, creator, create_time")
# 接口测试设计 m04-s04-c2：恢复价格库 1 行（material_code=IT04-ONLY）；名称/编码均不与 P04 定额条目同名 ⇒ 三级必不命中
PRICE_ONLY_ROW = ("IT04-ONLY", "IT04-ONLY", "大类Z", "Z1", "IT04-ONLY", "大类Z Z1 IT04-ONLY",
                  "个", 1.0, "TAX_IN", "DEVICE_PRICE", "itest-m04")

# 镜像 _gen/m04.json#m04-s04 cases[]：2 行＝2 条用例（c1 价格库 0 行→回滚；c2 恢复 1 行→成功），参数照抄设计原值
CASES = [
    ("c1", {"projectId": "P04", "mode": "ALL"}),
    ("c2", {"projectId": "P04", "mode": "ALL"}),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s04 前置：P04 工程行＋定额条目 6 行（明细留给被测 run.do 落；价格库状态由用例内构造并还原）。"""
    ds.setup_run("P04", 6)
    yield
    # 还原：按 IT04- 前缀清理本轮造数
    ds.cleanup()


def _skip_if_business_price_rows(db):
    """「价格库整表清空」前置探针：整表存在非 IT04- 业务行＝清空必越界碰业务数据 → skip 记因（禁删、禁弱化断言）。"""
    rows = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_price_ref WHERE id NOT LIKE %s",
                 (IT04_LIKE,), intent="m04 s04 价格库非 IT04- 业务行探针（独立基准）")
    if rows[0]["n"]:
        pytest.skip(f"记因：触发「设备材料价格库不可用」须将价格库整表清空，库内存在非 IT04- 业务行＝清空越界碰非 IT04- 业务行"
                    f"（={rows[0]['n']} 行）＝见 docs/itest/bug/LARI-4-8mod/test-m04-01.md")


@pytest.mark.parametrize("case_no, params", CASES, ids=[c[0] for c in CASES])
def test_m04_s04_price_unavailable_rollback(api, ds, db, case_no, params):
    """c1 价格库 0 行→run.do 失败＋整体回滚；c2 恢复 1 行（material_code=IT04-ONLY）→run.do 成功全未匹配。"""
    sent = ds.resolve_body(params)
    url = PATH + "?" + urlencode(sent)
    _skip_if_business_price_rows(db)
    n_before = ds.count_items("P04")   # 库侧独立基准（调用前读数）

    if case_no == "c1":
        try:
            execute(db, "DELETE FROM t_sw_material_price_ref WHERE id LIKE %s", (IT04_LIKE,),
                    intent="m04 s04-c1 造数：清空价格库（探针已证整表仅 IT04- 行，业务行 0 行，禁碰非前缀行）")
            status, body = api.post_do(url, {})
            resp = body or {}
            expect(status == EXPECT_HTTP_OK and str(resp.get("code")) == EXPECT_CODE_FAIL,
                   'm04-s04-c1：价格库 0 行时 run.do 全量重算失败＝HTTP 200＋code="1"（接口测试设计 m04-s04-c1 预期）'
                   f"→ 实际 HTTP={status} code={resp.get('code')}")
            expect(resp.get("msg") == EXPECT_MSG_PRICE_UNAVAILABLE,
                   "m04-s04-c1：msg 逐字=设备材料价格库不可用，材料匹配未执行（接口测试设计 m04-s04-c1 预期，"
                   f"契约表 API-m04-07，SwMaterialAppService.java:319-322）→ 实际 msg={resp.get('msg')}")
            n_after = ds.count_items("P04")
            expect(n_after == n_before == EXPECT_ROWS_P04_ROLLBACK,
                   "m04-s04-c1：project_id=P04 明细行数=0（@Transactional 整体回滚不落部分结果，调用前后库侧读数不变，"
                   f"独立基准；接口测试设计 m04-s04-c1 预期，SwMaterialAppService.java:252）"
                   f"→ 实际 调用前={n_before} 调用后={n_after}")
        finally:
            ds.setup_price(130)   # 还原：价格库恢复 IT04- 种子（写库必还原）
        return

    # c2：恢复价格库 1 行（material_code=IT04-ONLY）→ 全量重算成功、6 行全部未匹配
    try:
        execute(db, "DELETE FROM t_sw_material_price_ref WHERE id LIKE %s", (IT04_LIKE,),
                intent="m04 s04-c2 造数：清 IT04- 价格库行（探针已证整表仅 IT04- 行，禁碰非前缀行）")
        execute(db, "INSERT INTO t_sw_material_price_ref (%s) VALUES (%s)"
                % (PRICE_COLS, ", ".join(["%s"] * len(PRICE_COLS.split(",")))),
                PRICE_ONLY_ROW,
                intent="m04 s04-c2 造数：恢复价格库 1 行（material_code=IT04-ONLY，接口测试设计 m04-s04-c2）")
        status, body = api.post_do(url, {})
        resp = body or {}
        data = resp.get("data") or {}
        expect(status == EXPECT_HTTP_OK and str(resp.get("code")) == EXPECT_CODE_OK,
               'm04-s04-c2：恢复价格库 1 行后 run.do＝HTTP 200＋code="0"（接口测试设计 m04-s04-c2 预期）'
               f"→ 实际 HTTP={status} code={resp.get('code')} msg={resp.get('msg')}")
        n_db = ds.count_items("P04")   # 库侧独立基准（不拿回执当基准）
        expect(data.get("identifiedCount") == EXPECT_IDENTIFIED_P04 and n_db == EXPECT_IDENTIFIED_P04,
               "m04-s04-c2：identifiedCount=6 且库侧明细行数（独立基准）=6（接口测试设计 m04-s04-c2 预期，"
               f"P04 可识别行 6 行）→ 实际 回执={data.get('identifiedCount')} 库={n_db}")
        expect(data.get("matchedCount") + data.get("unmatchedCount") == EXPECT_IDENTIFIED_P04,
               "m04-s04-c2：matchedCount+unmatchedCount=6（接口测试设计 m04-s04-c2 预期）"
               f"→ 实际 matched={data.get('matchedCount')} unmatched={data.get('unmatchedCount')}")
        expect(data.get("unmatchedCount") == EXPECT_UNMATCHED_P04,
               "m04-s04-c2：unmatchedCount=6（BR-008 未命中价格库标未匹配、不估价；接口测试设计 m04-s04-c2 预期，"
               f"唯一 1 行 material_code=IT04-ONLY 与 6 行定额条目均不同名）→ 实际 unmatched={data.get('unmatchedCount')}")
    finally:
        ds.setup_price(130)   # 还原：价格库恢复 IT04- 种子（写库必还原）
