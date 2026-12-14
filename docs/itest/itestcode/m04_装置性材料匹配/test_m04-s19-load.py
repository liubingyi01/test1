# -*- coding: utf-8 -*-
"""m04-s19 价格库条件筛选与响应字段面（API-m04-19 `POST /material/price/load.do`）。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s19-load.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s19`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-19 段（`docs/itest/上游材料/字段级参数契约表.md:954-979`）：
id/materialCode/categoryL1/categoryL2/specModel 精确匹配（SwMaterialPriceRef_SqlMap.xml:64-78）；
materialName＝like concat('%',#{materialName},'%')，未做 %／_ 转义（:79-81）；
data＝PageResp{items[MaterialPriceVO 七键 id/categoryL1/categoryL2/specModel/materialName/unit/stdPrice],
count}，响应不含 materialCode/priceType/sourceLib/syncTime（SwMaterialAppService.java:757-766）；
查无命中＝code="0"＋items=[]＋count=0（本接口不做价格库可用性判定，SwMaterialAppService.java:397-414）。

计数基准＝库侧现取当独立基准、双侧比对（本场景数据面只由 IT04- 行构成）：组行数走
`ds.price_group_count(代表行id)`（同 categoryL1/categoryL2 计数），条件行数走 `ds.count_price(where, params)`；
EXPECT_* 设计常量只作设计侧对照。
本文件对库只读（load.do 不写库）＝yield 后本文件不写任何 DELETE，
还原由模块结束的 ds 夹具按 IT04- 前缀 cleanup（conftest.cleanup）。
"""
import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/price/load.do"

EXPECT_HTTP_OK = 200        # 契约表 §〇：成功与业务失败均 HTTP 200，靠 code 区分
EXPECT_PAGE_SIZE = 20       # 接口测试设计 m04-s19 request 体：pageSize=20（c1 命中 25 行＞20，仅核返回行）
EXPECT_A1_ROWS = 25         # 设计侧对照值＝接口测试设计 m04-s19-c1：大类A＋小类A1 精确命中 25 行；独立基准＝ds.price_group_count(组代表行)
EXPECT_JXH_ROWS = 6         # 设计侧对照值＝接口测试设计 m04-s19-c2：materialName 含「接续盒」6 行；独立基准＝ds.count_price(同 LIKE 条件)
EXPECT_ONE = 1              # 设计侧对照值＝接口测试设计 m04-s19-c3：materialCode 唯一键 uk_material_code 单行命中（docs/sql/01-ddl.sql:266）；独立基准＝库侧同键读数
EXPECT_NO_HIT = 0           # 设计侧对照值＝接口测试设计 m04-s19-c4/c6：精确/主键无命中＝items=[]＋count=0，非失败态；独立基准＝ds.count_price(同条件)
EXPECT_EMPTY = 0            # 设计侧对照值＝接口测试设计 m04-s19-c5：字面量对照串库内不存在→0 行；通配符命中→非空

BASE_BODY = {"pageOffset": 1, "pageSize": 20}   # 设计 request 体＝分页段（筛选用例只在其上叠加筛选键）

# 大类A/A1 组代表行（conftest.price_rows：i=5..29 共 25 行）＝price_group_count 独立基准锚点
GROUP_A1_PROBE = "IT04-PR-005"

# 字面量对照串（c5 用）：不含 %／_ 通配符、库内不存在该名称 → LIKE '%…%' 语义下 0 行
LITERAL_PROBE = "IT04-不存在名称"

# 契约表 API-m04-19 响应包络：MaterialPriceVO 七键，无 materialCode/priceType/sourceLib/syncTime
EXPECT_VO_KEYS = {"id", "categoryL1", "categoryL2", "specModel", "materialName", "unit", "stdPrice"}

# 镜像 _gen/m04.json#m04-s19 cases[]：6 行＝6 条用例，筛选参数照抄设计原值
CASES = [
    ("c1", {"categoryL1": "大类A", "categoryL2": "A1"}, "cat_a1"),
    ("c2", {"materialName": "接续盒"}, "name_like"),
    ("c3", {"materialCode": "IT04-0001"}, "code_hit"),
    ("c4", {"categoryL1": "不存在的大类XYZ"}, "cat_miss"),
    ("c5", {"materialName": "%_"}, "wildcard"),
    ("c6", {"id": "IT04-NOT-EXIST-ID"}, "id_miss"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s19 前置（价格库重置为 IT04- 前缀种子 130 行，只读查询场景）。"""
    ds.setup_price(130)
    yield
    # 还原：ds 夹具 yield 之后按 IT04- 前缀清理本模块价格库造数（conftest.cleanup），本文件自身不写库


def _data_of(body):
    return (body or {}).get("data") or {}


@pytest.mark.parametrize("case_no, filters, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s19_filters(api, db, ds, case_no, filters, form):
    """c1 大类+小类两段精确／c2 名称模糊＋子串校验／c3 唯一编码单行＋库内一致／
    c4 无命中空集不失败／c5 %_ 按 SQL LIKE 通配生效非字面量／c6 主键无命中空集。"""
    body_req = ds.resolve_body(dict(BASE_BODY, **filters))
    status, body = api.post_do(PATH, body_req)
    expect(status == EXPECT_HTTP_OK and str((body or {}).get("code")) == "0",
           f"m04-s19-{case_no}：load.do 筛选查询 HTTP 200＋code=\"0\"（查无命中亦非失败态）"
           f"（接口测试设计 m04-s19-{case_no} 预期）"
           f" → 实际 HTTP={status} code={(body or {}).get('code')} msg={(body or {}).get('msg')}")
    data = _data_of(body)
    items = data.get("items") or []

    if form == "cat_a1":
        base_a1 = ds.price_group_count(GROUP_A1_PROBE)   # 独立基准：库侧现取与代表行同 (categoryL1,categoryL2) 组合的行数
        expect(data.get("count") == base_a1 == EXPECT_A1_ROWS,
               "m04-s19-c1：data.count=25 双侧比对（独立基准＝库侧同 categoryL1/categoryL2 计数 "
               f"ds.price_group_count({GROUP_A1_PROBE})；设计侧对照＝接口测试设计 m04-s19-c1）"
               f" → 实际 API count={data.get('count')} 库侧={base_a1}")
        expect(items and all(it.get("categoryL1") == body_req["categoryL1"]
                             and it.get("categoryL2") == body_req["categoryL2"] for it in items),
               "m04-s19-c1：categoryL1＋categoryL2 两段精确匹配，返回每行两字段均等于筛选值"
               "（SwMaterialPriceRef_SqlMap.xml:70-75；接口测试设计 m04-s19-c1 预期）"
               f" → 实际返回 {len(items)} 行")
        expect(items and all(set(it.keys()) == EXPECT_VO_KEYS for it in items),
               "m04-s19-c1：items 元素字段面＝MaterialPriceVO 七键，无 materialCode/priceType/sourceLib/syncTime"
               "（SwMaterialAppService.java:757-766；接口测试设计 m04-s19 步骤 2 字段面）"
               f" → 实际首行键集={sorted(items[0].keys()) if items else []}")
    elif form == "name_like":
        base_jxh = ds.count_price("material_name LIKE %s", ("%" + body_req["materialName"] + "%",))   # 独立基准：库侧同 LIKE 条件现取
        expect(data.get("count") == base_jxh == EXPECT_JXH_ROWS,
               "m04-s19-c2：data.count=6 双侧比对（独立基准＝库侧同 LIKE 条件行数 ds.count_price('material_name LIKE %s')，"
               f"条件段与 selectByPage 一致 SwMaterialPriceRef_SqlMap.xml:79-81；设计侧对照＝接口测试设计 m04-s19-c2）"
               f" → 实际 API count={data.get('count')} 库侧={base_jxh}")
        expect(items and all(body_req["materialName"] in (it.get("materialName") or "") for it in items),
               f"m04-s19-c2：like concat('%',…,'%') 模糊命中，每行 materialName 含子串「{body_req['materialName']}」"
               f"（SwMaterialPriceRef_SqlMap.xml:79-81；接口测试设计 m04-s19-c2 预期）"
               f" → 实际返回 {len(items)} 行")
    elif form == "code_hit":
        db_rows = query(db, "SELECT material_name FROM t_sw_material_price_ref WHERE material_code=%s",
                        (body_req["materialCode"],), intent="m04 唯一编码 IT04-0001 行（独立基准）")
        expect(len(db_rows) == EXPECT_ONE,
               "m04-s19-c3：materialCode 唯一键 uk_material_code 库侧单行命中（独立基准＝库侧同键读数；"
               "docs/sql/01-ddl.sql:266；接口测试设计 m04-s19-c3 数据面）"
               f" → 实际库侧={len(db_rows)} 行")
        expect(data.get("count") == len(db_rows) == EXPECT_ONE and len(items) == EXPECT_ONE,
               "m04-s19-c3：data.count=1 且 items 单行，双侧比对（独立基准＝库侧同键读数 len(db_rows)；"
               "唯一键精确匹配；接口测试设计 m04-s19-c3 预期）"
               f" → 实际 count={data.get('count')} items={len(items)} 行 库侧={len(db_rows)} 行")
        expect(items and db_rows and items[0].get("materialName") == db_rows[0]["material_name"],
               "m04-s19-c3：items[0].materialName 与库内该 material_code 行一致"
               "（响应不回显 materialCode，经库侧同键行对照；接口测试设计 m04-s19-c3 预期）"
               f" → 实际={items[0].get('materialName') if items else None}")
    elif form == "cat_miss":
        db_n = ds.count_price("category_l1=%s", (body_req["categoryL1"],))   # 独立基准：库侧同条件现取
        expect(data.get("count") == db_n == EXPECT_NO_HIT,
               "m04-s19-c4：data.count=0 双侧比对（独立基准＝库侧同条件行数 ds.count_price('category_l1=%s')；"
               "精确匹配无命中不产生失败态，SwMaterialAppService.java:397-414 无可用性判定；"
               f"设计侧对照＝接口测试设计 m04-s19-c4）→ 实际 API count={data.get('count')} 库侧={db_n}")
        expect(items == [],
               "m04-s19-c4：精确匹配无命中 items=[]（接口测试设计 m04-s19-c4 预期）"
               f" → 实际 items={len(items)} 行")
    elif form == "wildcard":
        # 主调用即通配串 "%_"（wild_rows）；对照调用＝库内不存在的字面量串（literal_rows），两变量异源
        wild_rows = items
        lit_status, lit_body = api.post_do(PATH, ds.resolve_body(dict(BASE_BODY, materialName=LITERAL_PROBE)))
        literal_rows = _data_of(lit_body).get("items") or []
        base_lit = ds.count_price("material_name LIKE %s", ("%" + LITERAL_PROBE + "%",))   # 独立基准：库侧同 LIKE 条件现取
        expect(lit_status == EXPECT_HTTP_OK and str((lit_body or {}).get("code")) == "0",
               f"m04-s19-c5：字面量对照串（{LITERAL_PROBE}）调用同样 code=\"0\""
               f"（接口测试设计 m04-s19-c5 对照前提）"
               f" → 实际 HTTP={lit_status} code={(lit_body or {}).get('code')}")
        expect(len(wild_rows) > EXPECT_EMPTY and len(literal_rows) == base_lit == EXPECT_EMPTY,
               "m04-s19-c5：通配符按 SQL LIKE 生效而非字面量——\"%_\" 命中非空行集，"
               f"而库内不存在的字面量串命中 0 行（未做 %／_ 转义，SwMaterialPriceRef_SqlMap.xml:79-81；"
               f"独立基准＝库侧字面量串同 LIKE 条件行数 ds.count_price 现取；"
               f"接口测试设计 m04-s19-c5 预期）"
               f" → 实际 wild_rows={len(wild_rows)} 行 literal_rows={len(literal_rows)} 行 库侧对照={base_lit} 行")
    else:  # id_miss
        db_n = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_price_ref WHERE id=%s",
                     (body_req["id"],), intent="m04 主键无命中行数（独立基准）")[0]["n"]
        expect(db_n == EXPECT_NO_HIT,
               "m04-s19-c6：库侧同条件读数基准＝该主键无行"
               "（接口测试设计 m04-s19-c6：count=0）"
               f" → 实际库侧={db_n}")
        expect(data.get("count") == db_n and items == [],
               "m04-s19-c6：主键无命中同属查无非错误，items=[]＋data.count=0"
               "（SwMaterialPriceRef_SqlMap.xml:64-66；接口测试设计 m04-s19-c6 预期）"
               f" → 实际 count={data.get('count')} items={len(items)} 行")
