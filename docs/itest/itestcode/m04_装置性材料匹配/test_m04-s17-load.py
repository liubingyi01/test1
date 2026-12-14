# -*- coding: utf-8 -*-
"""m04-s17 价格库分页缺省、上限与页码归一（API-m04-19 `POST /material/price/load.do`）。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s17-load.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s17`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-19 段（`docs/itest/上游材料/字段级参数契约表.md:954-979`）：
pageSize 缺省或 <1→20、>100 夹到 100（SwMaterialAppService.java:781-788、:136、:139）；
pageOffset 1 起页码，>1 折算行偏移 (pageOffset−1)×pageSize、<1 归一为 1
（PageParamSupport.java:52-60、SwMaterialAppService.java:789-792）；
默认排序 t.category_l1, t.category_l2, t.spec_model, t.id（SwMaterialPriceRef_SqlMap.xml:28）；
总数 data.count 与分页共用同一 SELECT_PARAMETER 条件段（SwMaterialPriceRef_SqlMap.xml:137-149）。

本文件对库只读（load.do 不写库）＝yield 后本文件不写任何 DELETE，
还原由模块结束的 ds 夹具按 IT04- 前缀 cleanup（conftest.cleanup）。
"""
import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/price/load.do"

EXPECT_HTTP_OK = 200        # 契约表 §〇：成功＝HTTP 200＋code="0"（非法分页归一不报错）
EXPECT_PAGE_SIZE = 20       # 接口测试设计 m04-s17-c1/c4/c5：pageSize 缺省或 <1 取默认 20（SwMaterialAppService.java:781-788、:136）
EXPECT_PAGE_CAP = 100       # 契约常量 MAX_PAGE_SIZE＝pageSize 夹到上限 100（SwMaterialAppService.java:139；接口测试设计 m04-s17-c3）＝无数据面推演，保留常量即可
EXPECT_PRICE_TOTAL = 130    # 设计侧对照值＝接口测试设计 m04-s17 数据面：价格库 IT04- 种子 130 行；独立基准＝ds.count_price() 库侧现取
EXPECT_TAIL_ROWS = 10       # 设计侧对照值＝接口测试设计 m04-s17-c2：pageOffset=7/pageSize=20 末页行数＝130−6×20；独立基准＝库侧总行数现取−整页数×页宽
EXPECT_ROW_OFFSET = 120     # 接口测试设计 m04-s17-c2：行偏移＝(pageOffset−1)×pageSize＝(7−1)×20（PageParamSupport.java:52-60）

BASE_BODY = {"pageOffset": 1, "pageSize": 20}   # 设计 request 体＝分页基线（c4/c5 归一对照锚点）

# 库侧独立基准读数：总数走 ds.count_price()（夹具方法）；序基准走下列默认排序 SQL
# （默认排序取证＝契约表 API-m04-19 段 SwMaterialPriceRef_SqlMap.xml:28）
SQL_DEFAULT_ORDER = ("SELECT id FROM t_sw_material_price_ref WHERE id LIKE 'IT04-%%'"
                     " ORDER BY category_l1, category_l2, spec_model, id")

# 镜像 _gen/m04.json#m04-s17 cases[]：6 行＝6 条用例，请求体取值照抄设计原值
CASES = [
    ("c1", {"pageOffset": 1, "pageSize": 20}, "base"),
    ("c2", {"pageOffset": 7, "pageSize": 20}, "offset"),
    ("c3", {"pageOffset": 1, "pageSize": 500}, "cap"),
    ("c4", {"pageOffset": 0, "pageSize": 20}, "norm_page"),
    ("c5", {"pageOffset": 1, "pageSize": -5}, "norm_size"),
    ("c6", {"pageOffset": 999, "pageSize": 20}, "overflow"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s17 前置（价格库重置为 IT04- 前缀种子 130 行，只读查询场景）。"""
    ds.setup_price(130)
    yield
    # 还原：ds 夹具 yield 之后按 IT04- 前缀清理本模块价格库造数（conftest.cleanup），本文件自身不写库


def _items_of(body):
    return ((body or {}).get("data") or {}).get("items") or []


def _ids_of(items):
    return [it.get("id") for it in items]


@pytest.mark.parametrize("case_no, body_req, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s17_load_paging(api, db, ds, case_no, body_req, form):
    """c1 首页默认序／c2 pageOffset=7 末页折算／c3 pageSize=500 夹到 100／
    c4 pageOffset=0 归一首页／c5 pageSize=-5 归一默认 20／c6 超末页空页不报错。"""
    base_ids = None
    if form in ("norm_page", "norm_size"):
        # 先取基线响应＝pageOffset=1、pageSize=20（设计 c4/c5「与基线逐行相同」对照锚点）
        b_status, b_body = api.post_do(PATH, ds.resolve_body(BASE_BODY))
        expect(b_status == EXPECT_HTTP_OK and str((b_body or {}).get("code")) == "0",
               f"m04-s17-{case_no}：基线请求（pageOffset=1、pageSize=20）HTTP 200＋code=\"0\""
               f"（接口测试设计 m04-s17-c4/c5 预期）→ 实际 HTTP={b_status} code={(b_body or {}).get('code')}")
        base_ids = _ids_of(_items_of(b_body))
        expect(len(base_ids) == EXPECT_PAGE_SIZE,
               f"m04-s17-{case_no}：基线首页行数=20（接口测试设计 m04-s17-c4/c5 对照基线）"
               f" → 实际={len(base_ids)} 行")

    status, body = api.post_do(PATH, ds.resolve_body(body_req))
    expect(status == EXPECT_HTTP_OK and str((body or {}).get("code")) == "0",
           f"m04-s17-{case_no}：load.do HTTP 200＋code=\"0\"，非法分页参数归一后不报错"
           f"（接口测试设计 m04-s17-{case_no} 预期）"
           f" → 实际 HTTP={status} code={(body or {}).get('code')} msg={(body or {}).get('msg')}")
    data = (body or {}).get("data") or {}
    items = data.get("items") or []
    ids = _ids_of(items)

    if form == "base":
        db_total = ds.count_price()   # 独立基准：库侧价格库总行数现取（本场景数据面只由 IT04- 行构成）
        expect(data.get("count") == db_total == EXPECT_PRICE_TOTAL,
               "m04-s17-c1：data.count=130 双侧比对（独立基准＝库侧价格库总行数现取 ds.count_price()，"
               "总数与分页共用同一条件段，SwMaterialPriceRef_SqlMap.xml:137-149；"
               f"设计侧对照＝接口测试设计 m04-s17-c1）→ 实际 API count={data.get('count')} 库侧={db_total}")
        expect(len(items) == EXPECT_PAGE_SIZE,
               f"m04-s17-c1：pageOffset=1/pageSize=20 首页 items 长度=20"
               f"（接口测试设计 m04-s17-c1 预期）→ 实际={len(items)}")
        order_rows = query(db, SQL_DEFAULT_ORDER + " LIMIT %s", (EXPECT_PAGE_SIZE,),
                           intent="m04 全量默认序首页 id 序列（独立基准）")
        expect(ids == [r["id"] for r in order_rows],
               "m04-s17-c1：首页 items 顺序＝默认排序 category_l1、category_l2、spec_model、id"
               "（契约表 API-m04-19 默认序取证 SwMaterialPriceRef_SqlMap.xml:28；"
               f"接口测试设计 m04-s17-c1 预期）→ 实际首尾 id={ids[:2]}…{ids[-2:]}")
    elif form == "offset":
        db_total = ds.count_price()   # 独立基准：库侧价格库总行数现取，末页行数由它派生、不写死
        tail_rows = db_total - (body_req["pageOffset"] - 1) * EXPECT_PAGE_SIZE   # 末页＝总数−前 6 整页（pageOffset=7 取自设计参数）
        expect(len(items) == tail_rows == EXPECT_TAIL_ROWS,
               "m04-s17-c2：末页 items 长度=10 双侧比对（独立基准＝库侧总行数现取 ds.count_price()−(pageOffset−1)×pageSize；"
               f"设计侧对照＝接口测试设计 m04-s17-c2：130−6×20）"
               f" → 实际 API={len(items)} 库侧派生={tail_rows}（库侧总数={db_total}）")
        anchor = query(db, SQL_DEFAULT_ORDER + " LIMIT %s, 1", (EXPECT_ROW_OFFSET,),
                       intent="m04 全量默认序第 121 行（独立基准）")
        expect(bool(anchor) and bool(ids) and ids[0] == anchor[0]["id"],
               "m04-s17-c2：items[0].id＝全量默认序第 121 行 id（行偏移 (pageOffset−1)×pageSize=120，"
               "PageParamSupport.java:52-60；默认序取证 SwMaterialPriceRef_SqlMap.xml:28；"
               f"接口测试设计 m04-s17-c2 预期）→ 实际 items[0].id={ids[:1]} 库侧第 121 行={[r['id'] for r in anchor]}")
    elif form == "cap":
        db_total = ds.count_price()   # 独立基准：库侧价格库总行数现取（设计侧对照 EXPECT_PRICE_TOTAL 只作常量比对）
        expect(len(items) == EXPECT_PAGE_CAP,
               "m04-s17-c3：pageSize=500 被夹到上限 100，items 长度=100"
               "（契约常量 MAX_PAGE_SIZE＝SwMaterialAppService.java:139；接口测试设计 m04-s17-c3 预期）"
               f" → 实际={len(items)}")
        expect(data.get("count") == db_total == EXPECT_PRICE_TOTAL,
               "m04-s17-c3：夹取不改总数，data.count=130 双侧比对"
               "（独立基准＝库侧价格库总行数现取 ds.count_price()，总数与分页共用同一条件段，"
               f"SwMaterialPriceRef_SqlMap.xml:137-149；设计侧对照＝接口测试设计 m04-s17-c3）"
               f" → 实际 API count={data.get('count')} 库侧={db_total}")
    elif form in ("norm_page", "norm_size"):
        expect(len(items) == EXPECT_PAGE_SIZE,
               f"m04-s17-{case_no}：非法分页归一后首页 items 长度=20（默认页宽）"
               f"（接口测试设计 m04-s17-{case_no} 预期）→ 实际={len(items)}")
        expect(ids == base_ids,
               f"m04-s17-{case_no}：归一后响应与基线（pageOffset=1、pageSize=20）逐行相同"
               f"（对比的是两次响应的 id 序列；接口测试设计 m04-s17-{case_no} 预期）"
               f" → 实际首尾 id={ids[:2]}…{ids[-2:]} 基线首尾={base_ids[:2]}…{base_ids[-2:]}")
    else:  # overflow
        db_total = ds.count_price()   # 独立基准：库侧价格库总行数现取
        expect(items == [],
               f"m04-s17-c6：pageOffset=999 超出末页不报错，items=[]"
               f"（接口测试设计 m04-s17-c6 预期）→ 实际={len(items)} 行")
        expect(data.get("count") == db_total == EXPECT_PRICE_TOTAL,
               "m04-s17-c6：超末页 data.count=130 不变，双侧比对（独立基准＝库侧价格库总行数现取 "
               "ds.count_price()，总数口径与条件段一致，SwMaterialPriceRef_SqlMap.xml:137-149；"
               f"设计侧对照＝接口测试设计 m04-s17-c6）→ 实际 API count={data.get('count')} 库侧={db_total}")
