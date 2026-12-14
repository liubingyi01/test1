# -*- coding: utf-8 -*-
"""m04-s12 来源表与匹配级别筛选及主键定位（API-m04-08 `POST /material/item/load.do`）——只读场景。

设计页＝docs/itest/itestcases/m04_装置性材料匹配/m04-s12-load.html
数据源＝docs/itest/itestcases/_gen/m04.json#m04-s12（下面 CASES 逐行镜像其 cases[]，取值照抄设计原值）
响应包络＝契约表 API-m04-08（docs/itest/上游材料/字段级参数契约表.md:806-811）：`{code,msg,data}`，
行＝`data.items`、总数＝`data.count`；空结果不是错误＝code="0"＋items=[]＋count=0（契约表.md:811）。
条件口径（契约表.md:794-798）：sourceTable／quotaCode／id 均为精确匹配，码表外值不参与枚举校验、
只按精确匹配落空（SwMaterialItem_SqlMap.xml:81-83）；id 精确匹配主键（SwMaterialItem_SqlMap.xml:75-77）。

前置＝接口测试设计 m04-s12 前置：工程 P01 明细 17 行（source_table＝TABLE_3A 12 行／TABLE_3B 5 行，
quota_code=IT04-DE-001 唯一 1 行，其主键即设计记号 <明细id>）。
本场景 mode＝只读查询＝脚本对接口与库只读；还原走 ds 夹具 yield 之后的 IT04- 前缀清理（conftest.cleanup）。
"""
import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/item/load.do"

EXPECT_HTTP_OK = 200            # 契约表.md:807：成功与业务失败都回 HTTP 200
EXPECT_CODE_OK = "0"            # 契约表.md:807：成功码（码表外值/查无同样走成功档）
EXPECT_SOURCE_TABLE_3A = "TABLE_3A"     # 字典 SW_QUOTA_SOURCE（契约表.md:794）
EXPECT_SOURCE_TABLE_OFF_DICT = "TABLE_3X"   # 接口测试设计 m04-s12-c4：码表外取值
# 接口测试设计 m04-s12-c1：P01 内 source_table=TABLE_3A 12 行（TABLE_3B 5 行）
EXPECT_TABLE_3A_ROWS = 12
# 接口测试设计 m04-s12-c2：P01 内 quota_code=IT04-DE-001 唯一 1 行（其 id＝设计记号 <明细id>）
EXPECT_QUOTA_CODE = "IT04-DE-001"
# 接口测试设计 m04-s12-c2/c3：精确条件与主键定位都只回 1 行
EXPECT_ONE_ROW = 1
# 接口测试设计 m04-s12-c4/c5：码表外值与不存在主键 → count=0 的空结果（契约表.md:811）
EXPECT_EMPTY_COUNT = 0
SYM_ITEM_ID = "<明细id>"        # 设计记号→真实明细主键（quota_code=IT04-DE-001 那一行）

# 镜像 _gen/m04.json#m04-s12 cases[]：5 行＝5 条用例；记号（P01／<明细id>）发请求前经 ds.resolve_body 换真值
CASES = [
    ("c1", {"projectId": "P01", "sourceTable": "TABLE_3A", "pageSize": 100}),
    ("c2", {"projectId": "P01", "quotaCode": "IT04-DE-001", "pageSize": 100}),
    ("c3", {"id": "<明细id>", "pageSize": 100}),
    ("c4", {"projectId": "P01", "sourceTable": "TABLE_3X", "pageSize": 100}),
    ("c5", {"id": "IT04-NOT-EXIST", "pageSize": 100}),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s12 前置（P01 明细 17 行来源表与编制依据分布）；只读场景，还原走 ds 夹具 IT04- 前缀清理。"""
    ds.setup_detail("P01")
    yield
    # 还原：ds 夹具 yield 之后按 IT04- 前缀清理本模块造数（conftest.cleanup）


def _items_of(resp):
    """响应包络取行＝data.items（契约表.md:806）。"""
    return ((resp or {}).get("data") or {}).get("items") or []


def _count_of(resp):
    """响应包络取总数＝data.count（契约表.md:788、:806）。"""
    return ((resp or {}).get("data") or {}).get("count")


@pytest.mark.parametrize("case_no, case_params", CASES, ids=[c[0] for c in CASES])
def test_m04_s12_load_exact(api, ds, db, case_no, case_params):
    """c1 来源表精确筛选／c2 编制依据定位／c3 只传主键定位／c4 码表外值／c5 主键查无。"""
    body = ds.resolve_body(case_params)
    status, resp = api.post_do(PATH, body)
    expect(status == EXPECT_HTTP_OK and str((resp or {}).get("code")) == EXPECT_CODE_OK,
           f"m04-s12-{case_no}：精确条件查询成功包络 HTTP 200＋code=\"0\"（契约表.md:807、:811）"
           f"（接口测试设计 m04-s12-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
    items = _items_of(resp)
    count = _count_of(resp)

    if case_no == "c1":
        # 库侧独立基准：同工程同来源表条件段的行数
        base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item "
                         "WHERE project_id=%s AND source_table=%s",
                     (ds.pid("P01"), EXPECT_SOURCE_TABLE_3A),
                     intent="m04 s12-c1：库侧同工程表三甲行数（独立基准）")[0]["n"]
        expect(count == base == EXPECT_TABLE_3A_ROWS,
               "m04-s12-c1：sourceTable=TABLE_3A → count＝12，与库侧同条件 COUNT 一致（独立基准）"
               f"（接口测试设计 m04-s12-c1 预期）→ 实际 count={count} 库侧={base}")
        wrong = [it.get("id") for it in items if it.get("sourceTable") != EXPECT_SOURCE_TABLE_3A]
        expect(not wrong,
               "m04-s12-c1：每行 sourceTable=TABLE_3A（精确匹配不参与模糊）"
               f"（接口测试设计 m04-s12-c1 预期）→ 实际来源表不符行={wrong[:3]}")
        return

    if case_no == "c2":
        base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item "
                         "WHERE project_id=%s AND quota_code=%s",
                     (ds.pid("P01"), EXPECT_QUOTA_CODE),
                     intent="m04 s12-c2：库侧同工程该编制依据的行数（独立基准）")[0]["n"]
        expect(count == base == EXPECT_ONE_ROW,
               f"m04-s12-c2：quotaCode={EXPECT_QUOTA_CODE} → count＝1（唯一行），"
               f"与库侧同条件 COUNT 一致（独立基准）（接口测试设计 m04-s12-c2 预期①）"
               f"→ 实际 count={count} 库侧={base}")
        row = items[0] if items else {}
        expect(row.get("quotaCode") == EXPECT_QUOTA_CODE
               and row.get("id") == ds.sym(SYM_ITEM_ID),
               f"m04-s12-c2：items[0].quotaCode={EXPECT_QUOTA_CODE} 且 items[0].id＝设计记号 <明细id>"
               f"（接口测试设计 m04-s12-c2 预期②）→ 实际 quotaCode={row.get('quotaCode')}"
               f" id={row.get('id')} 期望 id={ds.sym(SYM_ITEM_ID)}")
        return

    if case_no == "c3":
        base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item WHERE id=%s",
                     (ds.sym(SYM_ITEM_ID),),
                     intent="m04 s12-c3：库侧该主键的行数（独立基准）")[0]["n"]
        expect("projectId" not in body,
               "m04-s12-c3：请求体只带主键条件、不带 projectId（接口测试设计 m04-s12-c3 前置口径）"
               f"→ 实际请求体键集={sorted(body.keys())}")
        expect(count == base == EXPECT_ONE_ROW,
               "m04-s12-c3：只传 id 时主键条件单独生效 → count＝1（SwMaterialItem_SqlMap.xml:75-77），"
               f"与库侧同条件 COUNT 一致（独立基准）（接口测试设计 m04-s12-c3 预期）"
               f"→ 实际 count={count} 库侧={base}")
        row = items[0] if items else {}
        expect(row.get("id") == ds.sym(SYM_ITEM_ID),
               "m04-s12-c3：命中的就是 <明细id> 那一行（主键精确定位）"
               f"（接口测试设计 m04-s12-c3 预期）→ 实际 id={row.get('id')} 期望={ds.sym(SYM_ITEM_ID)}")
        return

    if case_no == "c4":
        base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item "
                         "WHERE project_id=%s AND source_table=%s",
                     (ds.pid("P01"), EXPECT_SOURCE_TABLE_OFF_DICT),
                     intent="m04 s12-c4：库侧同工程码表外来源表的行数（独立基准）")[0]["n"]
        expect(items == [] and count == base == EXPECT_EMPTY_COUNT,
               "m04-s12-c4：sourceTable=TABLE_3X 码表外值不参与枚举校验、只按精确匹配落空 →"
               " code=\"0\"＋items=[]＋count=0（不是失败态）（接口测试设计 m04-s12-c4 预期）"
               f"→ 实际 items={items} count={count} 库侧={base}")
        return

    # c5：主键查无＝空结果不是错误（契约表.md:811）
    base = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item WHERE id=%s",
                 ("IT04-NOT-EXIST",),
                 intent="m04 s12-c5：库侧该不存在主键的行数（独立基准）")[0]["n"]
    expect(items == [] and count == base == EXPECT_EMPTY_COUNT,
           "m04-s12-c5：id=IT04-NOT-EXIST 查无 → code=\"0\"＋items=[]＋count=0（空结果不是错误态）"
           f"（接口测试设计 m04-s12-c5 预期）→ 实际 items={items} count={count} 库侧={base}")
