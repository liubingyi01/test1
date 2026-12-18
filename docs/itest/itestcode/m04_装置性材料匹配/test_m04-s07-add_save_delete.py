# -*- coding: utf-8 -*-
"""m04-s07 价格库写入口只读拒绝（price add/save/delete）——API-m04-13/14/15。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s07-add_save_delete.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s07`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-13/14/15 行（`docs/itest/上游材料/字段级参数契约表.md:868-911`）：
三入口恒定失败态 code="1"＋msg 逐字固定文案＋data=null
（取证 `SwMaterialPriceRefController.java:75-79` 调用点、`:146-148` 文案原文；实体 15 声明字段均不被读取
`SwMaterialPriceRef.java:34-76`）；空 body＝HTTP 400 框架请求编码层拒绝（契约 API-m04-14：@RequestBody 未标 required=false）；
事务层 UnsupportedOperationException 经 HTTP 不可达，不产生 500（契约 API-m04-13 code_note）。
用例↔端点映射：c1→/material/price/add.do（合法业务体照抄设计 request 段），
c2→/material/price/save.do（设计 c2 预期引契约 API-m04-14＝save.do），
c3→/material/price/delete.do（不存在 id，设计原文"种子行 DELETE 未生效、行数仍=6"）。

前置＝接口测试设计 m04-s07 前置：t_sw_material_price_ref 有 6 行 IT04- 前缀种子（ds.setup_price(6)）；
本场景不写两库（BR-009，被测端点恒定拒绝、无写动作），
还原由本目录 conftest 的 ds 夹具 yield 之后按 IT04- 前缀清理兜底。
"""
import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

EXPECT_HTTP_OK = 200          # 契约表 §〇：业务失败也回 HTTP 200＋code="1"（不是 403、不是 500）
EXPECT_HTTP_BAD_BODY = 400    # 契约 API-m04-13/14/15：@RequestBody 未标 required=false → 空 body＝框架请求编码层拒
EXPECT_CODE_REJECT = "1"      # 契约表 §〇：失败 code="1"（恒定失败态，成功分支代码路径不可达）
EXPECT_CODE_OK = "0"          # 契约表 §〇：成功 code="0"（只读拒绝面不得出现）
# 契约表 API-m04-13 msg 逐字（取证 SwMaterialPriceRefController.java:147，API-m04-14/15 同文案）
EXPECT_MSG_PRICE_READONLY = "设备材料价格库为只读引用，本系统不向两库写入"
EXPECT_PRICE_ROWS = 6         # 接口测试设计 m04-s07 前置：价格库 6 行 IT04- 种子（ds.setup_price(6)）

# 镜像 _gen/m04.json#m04-s07 cases[]：3 行＝3 条用例；request 取值逐字照抄设计原值（""＝空体走 post_raw）
CASES = [
    ("c1", "/material/price/add.do",
     {"materialCode": "IT04-NEW", "materialName": "光缆附件_接续盒_12芯", "stdPrice": 9.9}, "reject"),
    ("c2", "/material/price/save.do", "", "http400"),
    ("c3", "/material/price/delete.do", {"id": "IT04-NOT-EXIST"}, "reject"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s07 前置（价格库 6 行 IT04- 前缀种子）。"""
    ds.setup_price(6)
    yield
    # 还原＝本场景不写两库（被测写入口恒定拒绝、无写动作）；还原由 ds 夹具 yield 之后按 IT04- 前缀清理兜底（conftest）


def _price_count(db):
    """IT04- 前缀价格库行数（独立基准；环境既有非 IT04- 行不属本轮数据面，不用全表 COUNT 对 6）。"""
    rows = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_price_ref WHERE id LIKE 'IT04-%'", (),
                 intent="m04 价格库 IT04- 行数（独立基准）")
    return rows[0]["n"]


@pytest.mark.parametrize("case_no, path, body, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s07_price_write_entries_readonly_rejected(api, db, ds, case_no, path, body, form):
    """c1 price/add.do 合法业务体／c2 price/save.do 空体／c3 price/delete.do 不存在 id → 均恒定拒绝，IT04- 行数仍=6。"""
    before = _price_count(db)
    expect(before == EXPECT_PRICE_ROWS,
           f"m04-s07-{case_no}：前置基线库侧读数价格库 IT04- 行数=6（接口测试设计 m04-s07 前置）→ 实际={before}")
    if form == "http400":
        status, resp, _text = api.post_raw(path, body)
        expect(status == EXPECT_HTTP_BAD_BODY
               and not (isinstance(resp, dict) and str(resp.get("code")) == EXPECT_CODE_OK),
               f"m04-s07-{case_no}：{path} 空 body 由框架请求编码层拒（HTTP 400、无 code=\"0\" 成功包络，"
               f"契约 API-m04-14＝@RequestBody 未标 required=false）（接口测试设计 m04-s07-{case_no} 预期）"
               f"→ 实际 HTTP={status} body={resp}")
    else:
        status, resp = api.post_do(path, ds.resolve_body(body))
        expect(status == EXPECT_HTTP_OK and str((resp or {}).get("code")) == EXPECT_CODE_REJECT,
               f"m04-s07-{case_no}：{path} 入参被忽略仍恒定拒绝 HTTP 200＋code=\"1\""
               f"（接口测试设计 m04-s07-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
        expect((resp or {}).get("msg") == EXPECT_MSG_PRICE_READONLY,
               f"m04-s07-{case_no}：msg 逐字=设备材料价格库为只读引用，本系统不向两库写入"
               f"（接口测试设计 m04-s07-{case_no} 预期；契约 SwMaterialPriceRefController.java:75-79）"
               f"→ 实际 msg={(resp or {}).get('msg')}")
        expect((resp or {}).get("data") is None,
               f"m04-s07-{case_no}：data=null 恒定失败态（接口测试设计 m04-s07-{case_no} 预期）"
               f"→ 实际 data={(resp or {}).get('data')}")
    after = _price_count(db)
    expect(before == after == EXPECT_PRICE_ROWS,
           f"m04-s07-{case_no}：库侧独立基准（价格库 IT04- 行数）调用前后不变=6（未新增种子行未删行）"
           f"（接口测试设计 m04-s07 还原口径）→ 实际 前={before} 后={after}")
