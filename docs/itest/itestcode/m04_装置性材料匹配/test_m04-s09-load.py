# -*- coding: utf-8 -*-
"""m04-s09 明细分页折算与 pageSize 钳制（API-m04-08 `POST /material/item/load.do`）——只读场景。

设计页＝docs/itest/itestcases/m04_装置性材料匹配/m04-s09-load.html
数据源＝docs/itest/itestcases/_gen/m04.json#m04-s09（下面 CASES 逐行镜像其 cases[]，取值照抄设计原值）
响应包络＝契约表 API-m04-08（docs/itest/上游材料/字段级参数契约表.md:806-811）：`{code,msg,data}`，
行＝`data.items`、总数＝`data.count`；业务失败＝HTTP 200＋code="1"；空结果不是错误（code="0"＋空行＋count=0）。
分页口径（契约表.md:788、:801-802）：pageOffset 为 1-based 页码，>1 折算行偏移 (pageOffset-1)×pageSize、
<1 归一为 1；pageSize 缺省或 <1 取 DEFAULT_PAGE_SIZE=20、>100 夹到 MAX_PAGE_SIZE=100；
`data.count` 由 countByExample 用与列表同一条件段统计（SwMaterialItem_SqlMap.xml:270-273）。

前置＝接口测试设计 m04-s09 前置：工程 P01 明细 17 行＋工程 P05 明细 130 行（ds.setup_detail 直插数据面）。
本场景 mode＝只读查询＝脚本对接口与库只读；还原走 ds 夹具 yield 之后的 IT04- 前缀清理（conftest.cleanup）。
"""
import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/item/load.do"

EXPECT_HTTP_OK = 200            # 契约表.md:807（同 §〇 错误码枚举）：成功与业务失败都回 HTTP 200
# 接口测试设计 m04-s09 前置：工程 P01 明细 17 行（conftest p01_items：表三甲 12＋表三乙 5）
EXPECT_ITEM_TOTAL_P01 = 17
# 接口测试设计 m04-s09 前置：工程 P05 明细 130 行（跨过 100 条上限，conftest p05_items）
EXPECT_ITEM_TOTAL_P05 = 130
# 接口测试设计 m04-s09-c1：对照页 pageOffset=1＝整页 10 行（请求 pageSize 与页宽断言同源）
EXPECT_PAGE1_ROWS = 10
# 接口测试设计 m04-s09-c1：17 行的第 2 页＝残页 17−1×10＝7 行（行偏移 (pageOffset-1)×pageSize）
EXPECT_PAGE2_ROWS = 7
# 接口测试设计 m04-s09-c1：两页 id 不重＝交集 0 行
EXPECT_OVERLAP_ROWS = 0
# 接口测试设计 m04-s09-c2：pageSize=0（<1）取 DEFAULT_PAGE_SIZE=20（SwMaterialAppService.java:781-788）
EXPECT_PAGE_DEFAULT = 20

# 镜像 _gen/m04.json#m04-s09 cases[]：4 行＝4 条用例；projectId 为设计记号，发请求前经 ds.resolve_body 换真值
CASES = [
    ("c1", {"projectId": "P01", "pageOffset": 2, "pageSize": 10}),
    ("c2", {"projectId": "P05", "pageOffset": 1, "pageSize": 0}),
    ("c3", {"projectId": "P01", "pageOffset": 0, "pageSize": 10}),
    ("c4", {"projectId": "P05", "pageOffset": 999, "pageSize": 10}),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s09 前置（P01 明细 17 行＋P05 明细 130 行）；只读场景，还原走 ds 夹具 IT04- 前缀清理。"""
    ds.setup_detail("P01")
    ds.setup_detail("P05")
    yield
    # 还原：ds 夹具 yield 之后按 IT04- 前缀清理本模块造数（conftest.cleanup）


def _items_of(resp):
    """响应包络取行＝data.items（契约表.md:806）。"""
    return ((resp or {}).get("data") or {}).get("items") or []


def _count_of(resp):
    """响应包络取总数＝data.count（契约表.md:788、:806）。"""
    return ((resp or {}).get("data") or {}).get("count")


def _first_id(items):
    """当页首行主键（空页返回 None）。"""
    return (items[0] or {}).get("id") if items else None


@pytest.mark.parametrize("case_no, case_params", CASES, ids=[c[0] for c in CASES])
def test_m04_s09_load_page(api, ds, db, case_no, case_params):
    """c1 残页折算＋两页合并／c2 pageSize=0 钳到 20／c3 pageOffset=0 归一为 1／c4 越界页回空行。"""
    project_sym = case_params["projectId"]
    # 库侧独立基准：同工程明细总行数（计数类基准一律库侧现取，不拿被测响应自算）
    base_total = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item WHERE project_id=%s",
                       (ds.pid(project_sym),),
                       intent=f"m04 s09-{case_no}：库侧同工程明细总行数（独立基准）")[0]["n"]
    status, resp = api.post_do(PATH, ds.resolve_body(case_params))
    expect(status == EXPECT_HTTP_OK and str((resp or {}).get("code")) == "0",
           f"m04-s09-{case_no}：load.do 成功包络 HTTP 200＋code=\"0\"（契约表.md:807）"
           f"（接口测试设计 m04-s09-{case_no} 预期）→ 实际 HTTP={status} body={resp}")

    if case_no == "c1":
        items = _items_of(resp)
        expect(len(items) == EXPECT_PAGE2_ROWS,
               "m04-s09-c1：pageOffset=2 pageSize=10 打在 P01 的 17 行上＝残页 7 行（17−1×10）"
               "（接口测试设计 m04-s09-c1 预期①；PageParamSupport.java:52-60）"
               f"→ 实际 items 长度={len(items)}")
        expect(_count_of(resp) == base_total == EXPECT_ITEM_TOTAL_P01,
               "m04-s09-c1：count＝P01 明细总行数 17，与库侧同条件 COUNT 一致（独立基准）"
               f"（接口测试设计 m04-s09-c1 预期②）→ 实际 count={_count_of(resp)} 库侧={base_total}")
        # 对照页＝同条件 pageOffset=1（设计预期要求与第 1 页 10 行合并核不重不漏）
        _status_head, resp_head = api.post_do(PATH, ds.resolve_body(
            {"projectId": project_sym, "pageOffset": 1, "pageSize": EXPECT_PAGE1_ROWS}))
        head = _items_of(resp_head)
        expect(len(head) == EXPECT_PAGE1_ROWS,
               "m04-s09-c1：对照页 pageOffset=1 为整页 10 行（接口测试设计 m04-s09-c1 预期③）"
               f"→ 实际第 1 页长度={len(head)}")
        ids_tail = {it.get("id") for it in items}
        ids_head = {it.get("id") for it in head}
        base_ids = {r["id"] for r in query(
            db, "SELECT id FROM t_sw_material_item WHERE project_id=%s", (ds.pid(project_sym),),
            intent="m04 s09-c1：库侧同工程明细主键全集（独立基准）")}
        expect(len(ids_head & ids_tail) == EXPECT_OVERLAP_ROWS,
               "m04-s09-c1：第 1 页与第 2 页 id 不重（交集 0 行）（接口测试设计 m04-s09-c1 预期③）"
               f"→ 实际交集={sorted(ids_head & ids_tail)}")
        expect(ids_head | ids_tail == base_ids,
               "m04-s09-c1：两页合并共 17 行不漏＝与库侧同工程主键全集一致（独立基准）"
               f"（接口测试设计 m04-s09-c1 预期③）→ 实际合并={len(ids_head | ids_tail)} 行"
               f"（去重后）、库侧={len(base_ids)} 行")
        return

    if case_no == "c2":
        expect(len(_items_of(resp)) == EXPECT_PAGE_DEFAULT,
               "m04-s09-c2：pageSize=0（<1）钳制为 DEFAULT_PAGE_SIZE=20 → items 长度=20"
               "（接口测试设计 m04-s09-c2 预期①；SwMaterialAppService.java:781-788）"
               f"→ 实际 items 长度={len(_items_of(resp))}")
        expect(_count_of(resp) == base_total == EXPECT_ITEM_TOTAL_P05,
               "m04-s09-c2：count＝P05 明细总行数 130，与库侧同条件 COUNT 一致（独立基准）"
               f"（接口测试设计 m04-s09-c2 预期②）→ 实际 count={_count_of(resp)} 库侧={base_total}")
        return

    if case_no == "c3":
        _status_ref, resp_ref = api.post_do(PATH, ds.resolve_body(
            {"projectId": project_sym, "pageOffset": 1, "pageSize": EXPECT_PAGE1_ROWS}))
        first_zero = _first_id(_items_of(resp))
        first_one = _first_id(_items_of(resp_ref))
        expect(first_zero is not None and first_zero == first_one,
               "m04-s09-c3：pageOffset=0（<1）归一为 1 → 首行 id 与 pageOffset=1 相同"
               "（接口测试设计 m04-s09-c3 预期①；SwMaterialAppService.java:789-792）"
               f"→ 实际 pageOffset=0 首行={first_zero}、pageOffset=1 首行={first_one}")
        expect(_count_of(resp) == base_total == EXPECT_ITEM_TOTAL_P01,
               "m04-s09-c3：count＝P01 明细总行数 17，与库侧同条件 COUNT 一致（独立基准）"
               f"（接口测试设计 m04-s09-c3 预期②）→ 实际 count={_count_of(resp)} 库侧={base_total}")
        return

    # c4：pageOffset=999 越界页只回空行，总数口径与列表同一条件段（不是失败态）
    expect(_items_of(resp) == [],
           "m04-s09-c4：pageOffset=999 越界只回空行、不是失败态（接口测试设计 m04-s09-c4 预期①）"
           f"→ 实际 items={_items_of(resp)}")
    expect(_count_of(resp) == base_total == EXPECT_ITEM_TOTAL_P05,
           "m04-s09-c4：count 仍＝P05 明细总行数 130，总数口径与列表同一条件段"
           "（接口测试设计 m04-s09-c4 预期②；SwMaterialItem_SqlMap.xml:270-273）"
           f"→ 实际 count={_count_of(resp)} 库侧={base_total}")
