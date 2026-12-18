# -*- coding: utf-8 -*-
"""m04-s08 价格库批量与编辑写入口只读拒绝（price deleteBatch/edit/update）——API-m04-16/17/18。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s08-deleteBatch_edit_update.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s08`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-16/17/18 行（`docs/itest/上游材料/字段级参数契约表.md:913-952`）：
三入口与方法体同族共用 `readOnlyRejected()`（取证 `SwMaterialPriceRefController.java:146-148`），
恒定 code="1"＋msg 逐字固定文案＋data=null；edit.do 不再有框架回显 `data.item`／`data.dicItems`
（契约 API-m04-17 行，取证 `SwMaterialPriceRefController.java:126`）；IdsReq 属框架 jar，请求体以 {} 占位、字段名不写死；
空 body＝HTTP 400 框架请求编码层拒绝（契约 API-m04-18：@RequestBody 未标 required=false）。
用例↔端点映射：c2 设计原文点名「deleteBatch.do 传空 IdsReq」→ /material/price/deleteBatch.do；
c3 设计原文引契约 API-m04-18 → /material/price/update.do（空体）；c1 合法业务体（含 <价格库id>）
→ /material/price/edit.do＝API-m04-17 唯一覆盖场景即 s08（coverage 读数；拒绝文案六写入口逐字同源、data=null 同判）。

前置＝接口测试设计 m04-s08 前置：价格库 6 行 IT04- 种子取 1 行 id 作 <价格库id>（ds.setup_price(6)，ds.sym 解析）；
本场景不写两库（BR-009，被测端点恒定拒绝、无写动作），
还原由本目录 conftest 的 ds 夹具 yield 之后按 IT04- 前缀清理兜底。
"""
import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

EXPECT_HTTP_OK = 200          # 契约表 §〇：业务失败也回 HTTP 200＋code="1"（不是 403、不是 500）
EXPECT_HTTP_BAD_BODY = 400    # 契约 API-m04-16/17/18：@RequestBody 未标 required=false → 空 body＝框架请求编码层拒
EXPECT_CODE_REJECT = "1"      # 契约表 §〇：失败 code="1"（恒定失败态，成功分支代码路径不可达）
EXPECT_CODE_OK = "0"          # 契约表 §〇：成功 code="0"（只读拒绝面不得出现）
# 契约表 API-m04-13 文案原文（取证 SwMaterialPriceRefController.java:147；API-m04-16/17/18 同文案，调用点 :114/:126/:138）
EXPECT_MSG_PRICE_READONLY = "设备材料价格库为只读引用，本系统不向两库写入"
EXPECT_PRICE_ROWS = 6         # 接口测试设计 m04-s08 前置：价格库 6 行 IT04- 种子（ds.setup_price(6)）

# 镜像 _gen/m04.json#m04-s08 cases[]：3 行＝3 条用例；request 取值逐字照抄设计原值（""＝空体走 post_raw）
CASES = [
    ("c1", "/material/price/edit.do", {"id": "<价格库id>", "stdPrice": 9.9}, "reject"),
    ("c2", "/material/price/deleteBatch.do", {}, "reject"),
    ("c3", "/material/price/update.do", "", "http400"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s08 前置（价格库 6 行 IT04- 种子，其中 1 行 id 供 edit.do 传参）。"""
    ds.setup_price(6)
    yield
    # 还原＝本场景不写两库（被测写入口恒定拒绝、无写动作）；还原由 ds 夹具 yield 之后按 IT04- 前缀清理兜底（conftest）


def _price_count(db):
    """IT04- 前缀价格库行数（独立基准；环境既有非 IT04- 行不属本轮数据面，不用全表 COUNT 对 6）。"""
    rows = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_price_ref WHERE id LIKE 'IT04-%'", (),
                 intent="m04 价格库 IT04- 行数（独立基准）")
    return rows[0]["n"]


@pytest.mark.parametrize("case_no, path, body, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s08_price_batch_edit_update_readonly_rejected(api, db, ds, case_no, path, body, form):
    """c1 price/edit.do 合法业务体／c2 price/deleteBatch.do 空 IdsReq／c3 price/update.do 空体 → 均恒定拒绝，IT04- 行数仍=6。"""
    before = _price_count(db)
    expect(before == EXPECT_PRICE_ROWS,
           f"m04-s08-{case_no}：前置基线库侧读数价格库 IT04- 行数=6（接口测试设计 m04-s08 前置）→ 实际={before}")
    if form == "http400":
        status, resp, _text = api.post_raw(path, body)
        expect(status == EXPECT_HTTP_BAD_BODY
               and not (isinstance(resp, dict) and str(resp.get("code")) == EXPECT_CODE_OK),
               f"m04-s08-{case_no}：{path} 空 body 由框架请求编码层拒（HTTP 400、无 code=\"0\" 成功包络，"
               f"契约 API-m04-18＝@RequestBody 未标 required=false）（接口测试设计 m04-s08-{case_no} 预期）"
               f"→ 实际 HTTP={status} body={resp}")
    else:
        status, resp = api.post_do(path, ds.resolve_body(body))
        expect(status == EXPECT_HTTP_OK and str((resp or {}).get("code")) == EXPECT_CODE_REJECT,
               f"m04-s08-{case_no}：{path} 入参被忽略仍恒定拒绝 HTTP 200＋code=\"1\""
               f"（接口测试设计 m04-s08-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
        expect((resp or {}).get("msg") == EXPECT_MSG_PRICE_READONLY,
               f"m04-s08-{case_no}：msg 逐字=设备材料价格库为只读引用，本系统不向两库写入"
               f"（接口测试设计 m04-s08-{case_no} 预期；契约 SwMaterialPriceRefController.java:146-148）"
               f"→ 实际 msg={(resp or {}).get('msg')}")
        expect((resp or {}).get("data") is None,
               f"m04-s08-{case_no}：data=null 恒定失败态（edit 无框架 item/dicItems 回显）"
               f"（接口测试设计 m04-s08-{case_no} 预期；契约 API-m04-17 行）"
               f"→ 实际 data={(resp or {}).get('data')}")
    after = _price_count(db)
    expect(before == after == EXPECT_PRICE_ROWS,
           f"m04-s08-{case_no}：库侧独立基准（价格库 IT04- 行数）调用前后不变=6（std_price 未被改写、未删行）"
           f"（接口测试设计 m04-s08 还原口径）→ 实际 前={before} 后={after}")
