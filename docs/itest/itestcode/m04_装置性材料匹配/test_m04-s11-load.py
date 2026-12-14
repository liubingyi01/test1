# -*- coding: utf-8 -*-
"""m04-s11 明细条件筛选与 VO 投影字段面（API-m04-08 `POST /material/item/load.do`）——只读场景。

设计页＝docs/itest/itestcases/m04_装置性材料匹配/m04-s11-load.html
数据源＝docs/itest/itestcases/_gen/m04.json#m04-s11（下面 CASES 逐行镜像其 cases[]，取值照抄设计原值）
响应包络＝契约表 API-m04-08（docs/itest/上游材料/字段级参数契约表.md:806-811）：`{code,msg,data}`，
行＝`data.items`、总数＝`data.count`；空结果不是错误＝code="0"＋items=[]＋count=0（契约表.md:811）。
条件口径（契约表.md:793-800）：projectId/matchStatus 精确匹配；materialName／matchedName＝
`like concat('%',值,'%')` 且未做 `%`／`_` 通配符转义（SwMaterialItem_SqlMap.xml:90-95）。

前置＝接口测试设计 m04-s11 前置：工程 P01 明细 17 行（MATCHED 12／UNMATCHED 5、material_name 含「光缆」3 行、
matched_name 含「接续盒」4 行）＋工程 P05 明细 130 行（c4 核 projectId 参与条件）。
本场景 mode＝只读查询＝脚本对接口与库只读；还原走 ds 夹具 yield 之后的 IT04- 前缀清理（conftest.cleanup）。
"""
import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/item/load.do"

EXPECT_HTTP_OK = 200            # 契约表.md:807：成功与业务失败都回 HTTP 200
EXPECT_CODE_OK = "0"            # 契约表.md:807：成功码（空结果同样走成功档）
# 接口测试设计 m04-s11-c1：P01 内 MATCHED 12 行（三级 10＋二级 2），字典 SW_MATERIAL_MATCH_STATUS
EXPECT_MATCHED_ROWS = 12
# 接口测试设计 m04-s11-c2：P01 内 material_name 含「光缆」3 行
EXPECT_CABLE_ROWS = 3
# 接口测试设计 m04-s11-c3：P01 内 matched_name 含「接续盒」4 行（＝价格库 material_name 展示串，BR-005 三级命中）
EXPECT_JOINT_ROWS = 4
# 接口测试设计 m04-s11 前置：工程 P01 明细 17 行（c5 传 materialName＝% 时 like '%%' 命中全工程明细）
EXPECT_ITEM_TOTAL = 17
# 接口测试设计 m04-s11-c4：工程 P05 明细 130 行（projectId 参与条件）
EXPECT_P05_TOTAL = 130
# 接口测试设计 m04-s11-c4：pageSize=1 → 分页只截取当页 1 行
EXPECT_ONE_ROW = 1
# 接口测试设计 m04-s11-c6：查无＝空结果（count=0），不是错误态（契约表.md:811）
EXPECT_EMPTY_COUNT = 0
EXPECT_MATCH_STATUS = "MATCHED"     # 字典 SW_MATERIAL_MATCH_STATUS（契约表.md:795）
EXPECT_KEYWORD_CABLE = "光缆"       # 接口测试设计 m04-s11-c2 的模糊词
EXPECT_KEYWORD_JOINT = "接续盒"     # 接口测试设计 m04-s11-c3 的模糊词

# 镜像 _gen/m04.json#m04-s11 cases[]：6 行＝6 条用例；projectId 记号发请求前经 ds.resolve_body 换真值
CASES = [
    ("c1", {"projectId": "P01", "matchStatus": "MATCHED", "pageSize": 100}),
    ("c2", {"projectId": "P01", "materialName": "光缆", "pageSize": 100}),
    ("c3", {"projectId": "P01", "matchedName": "接续盒", "pageSize": 100}),
    ("c4", {"projectId": "P05", "pageSize": 1}),
    ("c5", {"projectId": "P01", "materialName": "%", "pageSize": 100}),
    ("c6", {"projectId": "P01", "materialName": "IT04-不存在名称", "pageSize": 100}),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s11 前置（P01 明细 17 行匹配分布＋P05 明细 130 行）；只读场景，还原走 ds 夹具 IT04- 前缀清理。"""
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


@pytest.mark.parametrize("case_no, case_params", CASES, ids=[c[0] for c in CASES])
def test_m04_s11_load_filter(api, ds, db, case_no, case_params):
    """c1 matchStatus／c2 materialName／c3 matchedName／c4 projectId＋pageSize／c5 通配符／c6 查无。"""
    project_sym = case_params["projectId"]
    status, resp = api.post_do(PATH, ds.resolve_body(case_params))
    expect(status == EXPECT_HTTP_OK and str((resp or {}).get("code")) == EXPECT_CODE_OK,
           f"m04-s11-{case_no}：条件查询成功包络 HTTP 200＋code=\"0\"（契约表.md:807）"
           f"（接口测试设计 m04-s11-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
    items = _items_of(resp)
    count = _count_of(resp)

    if case_no == "c1":
        # 库侧独立基准：同工程同 match_status 条件段的行数（与接口条件段一致）
        base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item "
                         "WHERE project_id=%s AND match_status=%s",
                     (ds.pid(project_sym), EXPECT_MATCH_STATUS),
                     intent="m04 s11-c1：库侧同工程 MATCHED 行数（独立基准）")[0]["n"]
        expect(count == base == EXPECT_MATCHED_ROWS,
               "m04-s11-c1：matchStatus=MATCHED → count＝12，与库侧同条件 COUNT 一致（独立基准）"
               f"（接口测试设计 m04-s11-c1 预期）→ 实际 count={count} 库侧={base}")
        bad_rows = [it.get("id") for it in items
                    if it.get("matchStatus") != EXPECT_MATCH_STATUS or it.get("stdPrice") is None]
        expect(not bad_rows,
               "m04-s11-c1：每行 matchStatus=MATCHED 且 stdPrice 非空（BR-006 命中价格库才取标准单价）"
               f"（接口测试设计 m04-s11-c1 预期）→ 实际首轮不符行={bad_rows[:3]}")
        return

    if case_no == "c2":
        # 库侧独立基准：与接口同口径的 material_name 模糊条件段行数
        base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item "
                         "WHERE project_id=%s AND material_name LIKE CONCAT('%%', %s, '%%')",
                     (ds.pid(project_sym), EXPECT_KEYWORD_CABLE),
                     intent="m04 s11-c2：库侧同工程材料名含光缆的行数（独立基准）")[0]["n"]
        expect(count == base == EXPECT_CABLE_ROWS,
               f"m04-s11-c2：materialName 模糊词「{EXPECT_KEYWORD_CABLE}」→ count＝3，"
               f"与库侧同条件 COUNT 一致（独立基准）（接口测试设计 m04-s11-c2 预期）"
               f"→ 实际 count={count} 库侧={base}")
        expect(all(EXPECT_KEYWORD_CABLE in (it.get("materialName") or "") for it in items),
               f"m04-s11-c2：每行 materialName 均含子串「{EXPECT_KEYWORD_CABLE}」"
               f"（接口测试设计 m04-s11-c2 预期）→ 实际材料名集合={[it.get('materialName') for it in items]}")
        return

    if case_no == "c3":
        base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item "
                         "WHERE project_id=%s AND matched_name LIKE CONCAT('%%', %s, '%%')",
                     (ds.pid(project_sym), EXPECT_KEYWORD_JOINT),
                     intent="m04 s11-c3：库侧同工程匹配库名含接续盒的行数（独立基准）")[0]["n"]
        expect(count == base == EXPECT_JOINT_ROWS,
               f"m04-s11-c3：matchedName 模糊词「{EXPECT_KEYWORD_JOINT}」→ count＝4，"
               f"与库侧同条件 COUNT 一致（独立基准）（接口测试设计 m04-s11-c3 预期）"
               f"→ 实际 count={count} 库侧={base}")
        expect(all(EXPECT_KEYWORD_JOINT in (it.get("matchedName") or "") for it in items),
               f"m04-s11-c3：每行 matchedName 均含「{EXPECT_KEYWORD_JOINT}」（BR-005 三级匹配结果）"
               f"（接口测试设计 m04-s11-c3 预期）→ 实际匹配库名集合={[it.get('matchedName') for it in items]}")
        return

    if case_no == "c4":
        base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item WHERE project_id=%s",
                     (ds.pid(project_sym),),
                     intent="m04 s11-c4：库侧 P05 明细总行数（独立基准）")[0]["n"]
        expect(len(items) == EXPECT_ONE_ROW,
               "m04-s11-c4：pageSize=1 → 分页只截取当页 1 行（接口测试设计 m04-s11-c4 预期②）"
               f"→ 实际 items 长度={len(items)}")
        expect(count == base == EXPECT_P05_TOTAL,
               "m04-s11-c4：projectId=P05 参与条件 → count＝P05 明细总行数 130（不等于 P01 的 17），"
               f"与库侧同条件 COUNT 一致（独立基准）（接口测试设计 m04-s11-c4 预期①）"
               f"→ 实际 count={count} 库侧={base}")
        return

    if case_no == "c5":
        # 库侧独立基准：like '%%' 未转义＝等价全工程明细（本数据面 material_name 17 行均非空）
        base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item "
                         "WHERE project_id=%s AND material_name IS NOT NULL",
                     (ds.pid(project_sym),),
                     intent="m04 s11-c5：库侧同工程材料名非空行数（独立基准）")[0]["n"]
        expect(count == base == EXPECT_ITEM_TOTAL,
               "m04-s11-c5：materialName 传通配符（like 未做转义）→ 命中全工程明细 count＝17 行，"
               f"与库侧同条件 COUNT 一致（独立基准）（接口测试设计 m04-s11-c5 预期）"
               f"→ 实际 count={count} 库侧={base}")
        return

    # c6：查无＝空结果不是错误（契约表.md:811）
    base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item "
                     "WHERE project_id=%s AND material_name LIKE CONCAT('%%', %s, '%%')",
                 (ds.pid(project_sym), case_params["materialName"]),
                 intent="m04 s11-c6：库侧同工程查无关键词的行数（独立基准）")[0]["n"]
    expect(items == [] and count == base == EXPECT_EMPTY_COUNT,
           "m04-s11-c6：materialName 查无 → code=\"0\"＋items=[]＋count=0（空结果不是错误态）"
           f"（接口测试设计 m04-s11-c6 预期）→ 实际 items={items} count={count} 库侧={base}")
