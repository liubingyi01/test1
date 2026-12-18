# -*- coding: utf-8 -*-
"""m04-s06 材料明细批量与编辑写入口只读拒绝（deleteBatch/edit/update）——API-m04-04/05/06。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s06-deleteBatch_edit_update.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s06`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-04/05/06 行（`docs/itest/上游材料/字段级参数契约表.md:718-757`）：
三入口与方法体同族共用 `readOnlyRejected()`（取证 `SwMaterialItemController.java:153-155`），
恒定 code="1"＋msg 逐字固定文案＋data=null；edit.do 不再有框架回显 `data.item`／`data.dicItems`
（契约 API-m04-05 行，取证 `SwMaterialItemController.java:133`）；IdsReq 属框架 jar，请求体以 {} 占位、字段名不写死；
空 body＝HTTP 400 框架请求编码层拒绝（契约 API-m04-06：@RequestBody 未标 required=false）。
用例↔端点映射：c2 设计原文点名「deleteBatch.do 传空 IdsReq」→ /material/deleteBatch.do；
c3 设计原文引契约 API-m04-06 → /material/update.do（空体）；c1 合法业务体（含 <已匹配明细id>，
设计前置注明"供 edit.do 传 id 用"）→ /material/edit.do＝API-m04-05 唯一覆盖场景即 s06（coverage 读数）。

前置＝接口测试设计 m04-s06 前置：工程 P01 明细行数=17 且含 match_status=MATCHED 行；
本场景不落库（被测端点恒定拒绝、无写动作），还原由本目录 conftest 的 ds 夹具 yield 之后按 IT04- 前缀清理兜底。
"""
import pytest

from common.expect import expect

pytestmark = pytest.mark.m04

EXPECT_HTTP_OK = 200          # 契约表 §〇：业务失败也回 HTTP 200＋code="1"（不是 403、不是 500）
EXPECT_HTTP_BAD_BODY = 400    # 契约 API-m04-06：@RequestBody 未标 required=false → 空 body＝框架请求编码层拒
EXPECT_CODE_REJECT = "1"      # 契约表 §〇：失败 code="1"（恒定失败态，成功分支代码路径不可达）
EXPECT_CODE_OK = "0"          # 契约表 §〇：成功 code="0"（只读拒绝面不得出现）
# 契约表 API-m04-04/05/06 同文案（取证 SwMaterialItemController.java:154，调用点 :121/:133/:145）
EXPECT_MSG_ITEM_READONLY = "材料明细仅由 /material/run.do 重算写入，不支持单行新增/修改/删除"
EXPECT_ITEM_ROWS = 17         # 接口测试设计 m04-s06 前置：P01 明细行数=17（ds.setup_detail("P01") 落 12+5 行基线）

# 镜像 _gen/m04.json#m04-s06 cases[]：3 行＝3 条用例；request 取值逐字照抄设计原值（""＝空体走 post_raw）
CASES = [
    ("c1", "/material/edit.do", {"id": "<已匹配明细id>", "quantity": 9}, "reject"),
    ("c2", "/material/deleteBatch.do", {}, "reject"),
    ("c3", "/material/update.do", "", "http400"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s06 前置（P01 明细 17 行，含 MATCHED 行供 edit.do 传 id）。"""
    ds.setup_detail("P01")
    yield
    # 还原＝本场景不落库（被测写入口恒定拒绝、无写动作）；还原由 ds 夹具 yield 之后按 IT04- 前缀清理兜底（conftest）


@pytest.mark.parametrize("case_no, path, body, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s06_batch_edit_update_readonly_rejected(api, ds, case_no, path, body, form):
    """c1 edit.do 合法业务体／c2 deleteBatch.do 空 IdsReq／c3 update.do 空体 → 均恒定拒绝，明细行数仍=17。"""
    before = ds.count_items("P01")
    expect(before == EXPECT_ITEM_ROWS,
           f"m04-s06-{case_no}：前置基线库侧读数 P01 明细行数=17（接口测试设计 m04-s06 前置）→ 实际={before}")
    if form == "http400":
        status, resp, _text = api.post_raw(path, body)
        expect(status == EXPECT_HTTP_BAD_BODY
               and not (isinstance(resp, dict) and str(resp.get("code")) == EXPECT_CODE_OK),
               f"m04-s06-{case_no}：{path} 空 body 由框架请求编码层拒（HTTP 400、无 code=\"0\" 成功包络，"
               f"契约 API-m04-06＝@RequestBody 未标 required=false）（接口测试设计 m04-s06-{case_no} 预期）"
               f"→ 实际 HTTP={status} body={resp}")
    else:
        status, resp = api.post_do(path, ds.resolve_body(body))
        expect(status == EXPECT_HTTP_OK and str((resp or {}).get("code")) == EXPECT_CODE_REJECT,
               f"m04-s06-{case_no}：{path} 入参被忽略仍恒定拒绝 HTTP 200＋code=\"1\""
               f"（接口测试设计 m04-s06-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
        expect((resp or {}).get("msg") == EXPECT_MSG_ITEM_READONLY,
               f"m04-s06-{case_no}：msg 逐字=材料明细仅由 /material/run.do 重算写入，不支持单行新增/修改/删除"
               f"（接口测试设计 m04-s06-{case_no} 预期；契约 SwMaterialItemController.java:153-155）"
               f"→ 实际 msg={(resp or {}).get('msg')}")
        expect((resp or {}).get("data") is None,
               f"m04-s06-{case_no}：data=null 恒定失败态（edit 无框架 item/dicItems 回显）"
               f"（接口测试设计 m04-s06-{case_no} 预期；契约 API-m04-05 行）"
               f"→ 实际 data={(resp or {}).get('data')}")
    after = ds.count_items("P01")
    expect(before == after == EXPECT_ITEM_ROWS,
           f"m04-s06-{case_no}：库侧独立基准（ds.count_items）调用前后 P01 明细行数不变=17（未改数量未删行）"
           f"（接口测试设计 m04-s06 还原口径）→ 实际 前={before} 后={after}")
