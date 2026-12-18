# -*- coding: utf-8 -*-
"""m04-s16 候选价格集合与 selected 标记（API-m04-12 `POST /material/item/candidates.do`）。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s16-candidates.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s16`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-12 行（`docs/itest/上游材料/字段级参数契约表.md:855-866`）：
`itemId` query 通道仅非空校验，null／trim 后空串→code="1"＋msg 逐字＝材料明细ID不能为空
（`SwMaterialAppService.java:485-487`）；明细不存在（:489-493）、price_ref_id 为 NULL（:494-497）、
价格库行已删除＝三种「查无」均 code="0"＋data=[]（非 null）；
`data[]`＝priceRefId/materialCode/matchedName/specModel/unit/stdPrice 六键＋selected 布尔
（`MaterialCandidateVO.java:20-38`；selected＝行 id 等于明细 price_ref_id，`SwMaterialAppService.java:511`）。
候选口径＝按已选价格库记录的大类/小类回查同口径记录（`SwMaterialAppService.java:498-499`，无 LIMIT 不分页）；
取数经 LocalMaterialPriceProvider 缓存 `sw:matprice:all`（TTL 1 小时，:48、:51），执行时若受陈旧缓存干扰按环境缺陷上报。

本文件对库只读（candidates.do 不写库），价格库种子还原走 conftest `ds` 夹具 yield 后按 IT04- 前缀清理。
"""
import pytest
from urllib.parse import quote, urlencode

from common.expect import expect

pytestmark = pytest.mark.m04
READ_ONLY = True  # 纯只读查询脚本（红线②申报：本文件无写动作，还原全部由 ds 夹具承担）

PATH = "/material/item/candidates.do"

EXPECT_HTTP_OK = 200                       # 契约表 §〇：业务失败也回 HTTP 200＋code="1"
EXPECT_CODE_FAIL = "1"                     # 契约 API-m04-12：code="1" 唯一分支
EXPECT_MSG_ITEM_EMPTY = "材料明细ID不能为空"  # 逐字文案（SwMaterialAppService.java:485-487）
EXPECT_CAND_COUNT = 4        # 接口测试设计 m04-s16-c1：四候选组＝价格库 IT04-PR-001..004 独占 (大类E,E9) 组合＝恰 4 行
EXPECT_SELECTED_TRUE = 1     # 接口测试设计 m04-s16 步骤1：恰 1 行 selected=true 且该行＝明细 price_ref_id
EXPECT_EMPTY_ROWS = 0        # 接口测试设计 m04-s16-c3/c4：查无情形→ data=[]
# MaterialCandidateVO 六键（契约表.md:865：priceRefId/materialCode/matchedName/specModel/unit/stdPrice 非空）
EXPECT_CAND_FIELDS = ["matchedName", "materialCode", "priceRefId", "specModel", "stdPrice", "unit"]

# 镜像 _gen/m04.json#m04-s16 cases[]：4 行＝4 条用例，参数取值照抄（form＝分支形态，c2 违例点「缺必填」）
CASES = [
    ("c1", {"itemId": "<明细id>"}, "list"),
    ("c2", {"itemId": ""}, "err"),
    ("c3", {"itemId": "IT04-NOT-EXIST"}, "empty"),
    ("c4", {"itemId": "<未匹配明细id>"}, "empty"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s16 前置（P01 明细 17 行含已匹配／未匹配行＋价格库 130 行种子，只读场景）。

    四候选组＝价格库 IT04-PR-001..004 同 (大类E, E9) 组合 4 行（数据面已按 categoryL1/L2 回查口径对齐）；
    <未匹配明细id> 行 price_ref_id IS NULL（数据面见 conftest）。
    """
    ds.setup_detail("P01")
    ds.setup_price(130)
    yield
    # 还原：只读场景，种子还原走 conftest ds 夹具——yield 之后按 IT04- 前缀清理明细与价格库种子（conftest.cleanup）


def _row_complete(row):
    """候选行六键非空且 selected 为布尔（MaterialCandidateVO.java:20-38）。"""
    return (all(row.get(k) is not None and row.get(k) != "" for k in EXPECT_CAND_FIELDS)
            and isinstance(row.get("selected"), bool))


@pytest.mark.parametrize("case_no, case_body, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s16_candidates(api, ds, case_no, case_body, form):
    """c1 已匹配明细→4 候选＋selected 唯一；c2 空串→code="1"；c3/c4 查无→[]。"""
    body = ds.resolve_body(case_body)
    status, resp = api.post_do("%s?%s" % (PATH, urlencode(body, quote_via=quote)), {})
    code = str((resp or {}).get("code"))
    data = (resp or {}).get("data")
    if form == "err":
        expect(status == EXPECT_HTTP_OK and code == EXPECT_CODE_FAIL
               and (resp or {}).get("msg") == EXPECT_MSG_ITEM_EMPTY,
               f"m04-s16-{case_no}：itemId 空串 → HTTP 200＋"
               "code=\"1\" 且 msg 逐字＝材料明细ID不能为空"
               f"（接口测试设计 m04-s16-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
        return
    expect(status == EXPECT_HTTP_OK and code == "0",
           f"m04-s16-{case_no}：candidates.do 查询 code=\"0\"（三种查无均不是错误，契约 API-m04-12）"
           f"（接口测试设计 m04-s16-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
    if form == "empty":
        if case_no == "c3":
            expect(ds.item_row(body["itemId"]) is None,
                   f"m04-s16-c3：库侧独立基准＝该明细 ID 不在 t_sw_material_item（数据面成立）"
                   f"→ 实际明细存在＝{ds.item_row(body['itemId']) is not None}")
        else:
            lib_item = ds.item_row(body["itemId"])  # 库侧独立基准：数据面该行 price_ref_id 为 NULL
            expect(lib_item is not None and lib_item.get("price_ref_id") is None,
                   f"m04-s16-c4：库侧独立基准＝该明细行存在且 price_ref_id IS NULL（数据面成立）"
                   f"→ 实际行={lib_item and lib_item.get('price_ref_id')}")
        expect(isinstance(data, list) and len(data) == EXPECT_EMPTY_ROWS,
               f"m04-s16-{case_no}：查无情形 → data 为空数组（非 null，SwMaterialAppService.java:489-497）"
               f"（接口测试设计 m04-s16-{case_no} 预期）→ 实际 data={data}")
        return
    # c1：候选集合＝4 行＋六键非空＋selected 恰 1 真（独立基准＝库侧明细行与价格库同组行数）
    item_id = body["itemId"]
    lib_item = ds.item_row(item_id)  # 库侧独立基准：明细行本体
    expect(lib_item is not None and bool(lib_item.get("price_ref_id")),
           f"m04-s16-c1：库侧独立基准＝<明细id> 存在且 price_ref_id 非空（MATCHED 行，数据面成立）"
           f"→ 实际行={lib_item and lib_item.get('price_ref_id')}")
    ref_id = lib_item["price_ref_id"]
    lib_n = ds.price_group_count(ref_id)  # 库侧独立基准＝与选中行同 categoryL1／categoryL2 的价格库行数
    expect(isinstance(data, list) and len(data) == lib_n == EXPECT_CAND_COUNT,
           f"m04-s16-c1：data 长度＝库侧同 categoryL1／categoryL2 候选行数＝设计四候选组（IT04-PR-001..004 独占"
           f"(大类E,E9) 组合）4 行；候选口径＝按选中价格库记录 categoryL1／categoryL2 回查"
           f"（SwMaterialAppService.java:498-499）（接口测试设计 m04-s16-c1 预期）"
           f"→ 实际 data={data if not isinstance(data, list) else len(data)} 库侧={lib_n} 行")
    expect(all(_row_complete(r) for r in data),
           f"m04-s16-c1：每行 priceRefId/materialCode/matchedName/specModel/unit/stdPrice 六项非空"
           f"且 selected 为布尔值（MaterialCandidateVO.java:20-38）（接口测试设计 m04-s16-c1 预期）"
           f"→ 实际行面={[sorted(r.keys()) for r in data]}")
    sel = [r for r in data if r.get("selected") is True]
    expect(len(sel) == EXPECT_SELECTED_TRUE and sel[0].get("priceRefId") == ref_id,
           f"m04-s16-c1：恰 1 行 selected=true 且该行 priceRefId＝库侧该明细的 price_ref_id（独立基准，"
           f"SwMaterialAppService.java:511）（接口测试设计 m04-s16 步骤1）"
           f"→ 实际 selected 行数={len(sel)} 库侧 price_ref_id={ref_id}")
