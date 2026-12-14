# -*- coding: utf-8 -*-
"""m04-s05 材料明细单行写入口只读拒绝（add/save/delete）——API-m04-01/02/03。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s05-add_save_delete.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s05`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-01/02/03 行（`docs/itest/上游材料/字段级参数契约表.md:673-716`）：
三个写入口恒定失败态 code="1"＋msg 逐字固定文案＋data=null
（取证 `SwMaterialItemController.java:153-155`，入参被方法体忽略、不参与校验、不落库）；
空 body＝`@RequestBody` 未标 required=false → HTTP 400 框架请求编码层拒绝（契约 API-m04-02 行），不进业务分支。
用例↔端点映射＝设计原文引用一一对应：c1→/material/add.do（合法业务体照抄设计 request 段），
c2→/material/save.do（设计 c2 预期引契约 API-m04-02＝save.do），c3→/material/delete.do（不存在 id，"count 仍=17 未删任何行"）。

前置＝接口测试设计 m04-s05 前置：工程 P01 明细行数=17（ds.setup_detail 基线，只读探针）；
本场景不落库（被测三端点恒定拒绝、无写动作），还原由本目录 conftest 的 ds 夹具 yield 之后按 IT04- 前缀清理兜底。
"""
import pytest

from common.expect import expect

pytestmark = pytest.mark.m04

EXPECT_HTTP_OK = 200          # 契约表 §〇：业务失败也回 HTTP 200＋code="1"（不是 403、不是 500）
EXPECT_HTTP_BAD_BODY = 400    # 契约 API-m04-01/02/03：@RequestBody 未标 required=false → 空 body＝框架请求编码层拒
EXPECT_CODE_REJECT = "1"      # 契约表 §〇：失败 code="1"（恒定失败态，成功分支代码路径不可达）
EXPECT_CODE_OK = "0"          # 契约表 §〇：成功 code="0"（只读拒绝面不得出现）
# 契约表 API-m04-01 msg 逐字（取证 SwMaterialItemController.java:154，API-m04-02/03 同文案）
EXPECT_MSG_ITEM_READONLY = "材料明细仅由 /material/run.do 重算写入，不支持单行新增/修改/删除"
EXPECT_ITEM_ROWS = 17         # 接口测试设计 m04-s05 前置：P01 明细行数=17（ds.setup_detail("P01") 落 12+5 行基线）

# 镜像 _gen/m04.json#m04-s05 cases[]：3 行＝3 条用例；request 取值逐字照抄设计原值（""＝空体走 post_raw）
CASES = [
    ("c1", "/material/add.do",
     {"materialName": "IT04-光缆接续盒", "projectId": "P01", "quantity": 2}, "reject"),
    ("c2", "/material/save.do", "", "http400"),
    ("c3", "/material/delete.do", {"id": "IT04-NOT-EXIST"}, "reject"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s05 前置（工程 P01 明细 17 行，只读探针基线）。"""
    ds.setup_detail("P01")
    yield
    # 还原＝本场景不落库（被测写入口恒定拒绝、无写动作）；还原由 ds 夹具 yield 之后按 IT04- 前缀清理兜底（conftest）


@pytest.mark.parametrize("case_no, path, body, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s05_write_entries_readonly_rejected(api, ds, case_no, path, body, form):
    """c1 add.do 合法业务体／c2 save.do 空体／c3 delete.do 不存在 id → 均恒定拒绝，明细行数仍=17。"""
    before = ds.count_items("P01")
    expect(before == EXPECT_ITEM_ROWS,
           f"m04-s05-{case_no}：前置基线库侧读数 P01 明细行数=17（接口测试设计 m04-s05 前置）→ 实际={before}")
    if form == "http400":
        status, resp, _text = api.post_raw(path, body)
        expect(status == EXPECT_HTTP_BAD_BODY
               and not (isinstance(resp, dict) and str(resp.get("code")) == EXPECT_CODE_OK),
               f"m04-s05-{case_no}：{path} 空 body 由框架请求编码层拒（HTTP 400、无 code=\"0\" 成功包络，"
               f"契约 API-m04-02＝@RequestBody 未标 required=false）（接口测试设计 m04-s05-{case_no} 预期）"
               f"→ 实际 HTTP={status} body={resp}")
    else:
        status, resp = api.post_do(path, ds.resolve_body(body))
        expect(status == EXPECT_HTTP_OK and str((resp or {}).get("code")) == EXPECT_CODE_REJECT,
               f"m04-s05-{case_no}：{path} 入参被忽略仍恒定拒绝 HTTP 200＋code=\"1\""
               f"（接口测试设计 m04-s05-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
        expect((resp or {}).get("msg") == EXPECT_MSG_ITEM_READONLY,
               f"m04-s05-{case_no}：msg 逐字=材料明细仅由 /material/run.do 重算写入，不支持单行新增/修改/删除"
               f"（接口测试设计 m04-s05-{case_no} 预期；契约 SwMaterialItemController.java:153-155）"
               f"→ 实际 msg={(resp or {}).get('msg')}")
        expect((resp or {}).get("data") is None,
               f"m04-s05-{case_no}：data=null 恒定失败态（接口测试设计 m04-s05-{case_no} 预期）"
               f"→ 实际 data={(resp or {}).get('data')}")
    after = ds.count_items("P01")
    expect(before == after == EXPECT_ITEM_ROWS,
           f"m04-s05-{case_no}：库侧独立基准（ds.count_items）调用前后 P01 明细行数不变=17（未新增未删行）"
           f"（接口测试设计 m04-s05 还原口径）→ 实际 前={before} 后={after}")
