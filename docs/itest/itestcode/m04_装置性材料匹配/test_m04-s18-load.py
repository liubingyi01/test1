# -*- coding: utf-8 -*-
"""m04-s18 价格库排序白名单与方向校验（API-m04-19 `POST /material/price/load.do`）。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s18-load.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s18`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-19 段（`docs/itest/上游材料/字段级参数契约表.md:954-979`）：
sortName 白名单＝实体 SwMaterialPriceRef 及父类 camelCase 字段名，命中改写 t.UPPER_SNAKE 拼 ORDER BY，
不在白名单→IllegalArgumentException 拒绝、不透传到 Mapper（SortParamSanitizer.java:84-107）；
sortOrder 仅 asc／desc（大小写不敏感）（SortParamSanitizer.java:88-94）；
失败＝HTTP 200＋code="1"，msg 逐字透出 e.getMessage()（SwMaterialPriceRefController.java:175-177）：
`不支持的排序字段: {sortName}`／`排序方向仅支持 asc / desc: {sortOrder}`。

本文件对库只读（load.do 不写库、注入串在参数清洗层被拒）＝yield 后本文件不写任何 DELETE，
还原由模块结束的 ds 夹具按 IT04- 前缀 cleanup（conftest.cleanup）。
"""
import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/price/load.do"

EXPECT_HTTP_OK = 200        # 契约表 §〇＋API-m04-19 错误码枚举：业务失败也回 HTTP 200＋code="1"（不抛 500）
EXPECT_PAGE_SIZE = 20       # 接口测试设计 m04-s18 request 体：pageSize=20 首页（数据面 130 行 > 20）
EXPECT_PRICE_TOTAL = 130    # 接口测试设计 m04-s18-c5：注入被拒未透传，库侧行数仍＝价格库 IT04- 种子 130 行

BASE_BODY = {"pageOffset": 1, "pageSize": 20}   # 设计 request 体＝分页段（排序用例只在其上叠加排序键）

# 库侧同条件独立基准读数（注入未改库的取证通道）
SQL_COUNT_IT04 = "SELECT COUNT(*) AS n FROM t_sw_material_price_ref WHERE id LIKE 'IT04-%%'"

# 镜像 _gen/m04.json#m04-s18 cases[]：5 行＝5 条用例，sortName/sortOrder 照抄设计原值；
# fail_msg＝设计逐字文案（契约表 API-m04-19 错误码枚举行），成功用例记 None
CASES = [
    ("c1", "materialName", "ASC", "ci", None),
    ("c2", "unit", "desc", "unit_desc", None),
    ("c3", "std_price; DROP TABLE", "desc", "fail", "不支持的排序字段: std_price; DROP TABLE"),
    ("c4", "stdPrice", "ascending", "fail", "排序方向仅支持 asc / desc: ascending"),
    ("c5", "stdPrice desc", "desc", "fail_inject", "不支持的排序字段: stdPrice desc"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s18 前置（同 m04-s17：价格库重置为 IT04- 前缀种子 130 行，只读查询场景）。"""
    ds.setup_price(130)
    yield
    # 还原：ds 夹具 yield 之后按 IT04- 前缀清理本模块价格库造数（conftest.cleanup），本文件自身不写库


def _items_of(body):
    return ((body or {}).get("data") or {}).get("items") or []


def _ids_of(items):
    return [it.get("id") for it in items]


@pytest.mark.parametrize("case_no, sort_name, sort_order, form, fail_msg", CASES, ids=[c[0] for c in CASES])
def test_m04_s18_sort(api, db, ds, case_no, sort_name, sort_order, form, fail_msg):
    """c1 sortOrder 大小写不敏感／c2 unit 命中白名单改写排序／
    c3 注入串、c4 非法方向、c5 带空格拼接串均拒绝且 msg 逐字，注入不透传到 Mapper。"""
    body_req = ds.resolve_body(dict(BASE_BODY, sortName=sort_name, sortOrder=sort_order))
    status, body = api.post_do(PATH, body_req)
    if fail_msg is not None:
        expect(status == EXPECT_HTTP_OK and str((body or {}).get("code")) == "1"
               and (body or {}).get("msg") == fail_msg,
               f"m04-s18-{case_no}：排序参数在清洗层被拒＝HTTP 200＋code=\"1\"＋msg 逐字透出"
               f"（接口测试设计 m04-s18-{case_no} 预期，契约表 API-m04-19 错误码枚举："
               f"SwMaterialPriceRefController.java:175-177）"
               f" → 实际 HTTP={status} code={(body or {}).get('code')} msg={(body or {}).get('msg')}")
        if form == "fail_inject":
            db_total = query(db, SQL_COUNT_IT04, (), intent="m04 价格库行数（独立基准）")[0]["n"]
            expect(db_total == EXPECT_PRICE_TOTAL,
                   "m04-s18-c5：注入串未透传到 Mapper，价格库 IT04- 行数不变=130"
                   "（接口测试设计 m04-s18-c5 预期）"
                   f" → 实际库侧={db_total}")
        return
    expect(status == EXPECT_HTTP_OK and str((body or {}).get("code")) == "0",
           f"m04-s18-{case_no}：sortName 命中白名单＋方向合法 → code=\"0\""
           f"（接口测试设计 m04-s18-{case_no} 预期）"
           f" → 实际 HTTP={status} code={(body or {}).get('code')} msg={(body or {}).get('msg')}")
    items = _items_of(body)
    ids = _ids_of(items)
    if form == "ci":
        # 对照调用＝同参 sortOrder="asc"（大小写不敏感取证：ASC 与 asc 两次响应逐行相同）
        _, asc_body = api.post_do(PATH, ds.resolve_body(dict(BASE_BODY, sortName=sort_name, sortOrder="asc")))
        asc_ids = _ids_of(_items_of(asc_body))
        expect(len(ids) == EXPECT_PAGE_SIZE and len(asc_ids) == EXPECT_PAGE_SIZE,
               f"m04-s18-c1：ASC／asc 两次响应各取首页 20 行"
               f"（接口测试设计 m04-s18-c1 对照前提）→ 实际 ASC={len(ids)} 行 asc={len(asc_ids)} 行")
        names = [it.get("materialName") for it in items]
        expect(names == sorted(names),
               "m04-s18-c1：items 按 materialName 升序（响应字段自序校验；"
               f"接口测试设计 m04-s18-c1 预期）→ 实际首尾={names[:1]}…{names[-1:]}")
        expect(ids == asc_ids,
               "m04-s18-c1：sortOrder=ASC 与 asc 的响应 id 序列相同＝方向大小写不敏感"
               "（SortParamSanitizer.java:88-94；接口测试设计 m04-s18-c1 预期）"
               f" → 实际 ASC 首尾={ids[:2]}…{ids[-2:]} asc 首尾={asc_ids[:2]}…{asc_ids[-2:]}")
    else:  # unit_desc
        expect(len(ids) == EXPECT_PAGE_SIZE,
               f"m04-s18-c2：unit 命中白名单正常返回首页 20 行（基准＝接口测试设计 m04-s18-c2）"
               f" → 实际={len(ids)} 行")
        units = [it.get("unit") for it in items]
        expect(units == sorted(units, reverse=True),
               "m04-s18-c2：items 按 unit 降序（unit 在白名单内、改写 t.UNIT 拼 ORDER BY，"
               f"SortParamSanitizer.java:101-104；响应字段自序校验；基准＝接口测试设计 m04-s18-c2）"
               f" → 实际 unit 序列={units}")
