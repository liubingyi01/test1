# -*- coding: utf-8 -*-
"""m04-s10 排序字段白名单与方向校验（API-m04-08 `POST /material/item/load.do`）——只读场景。

设计页＝docs/itest/itestcases/m04_装置性材料匹配/m04-s10-load.html
数据源＝docs/itest/itestcases/_gen/m04.json#m04-s10（下面 CASES 逐行镜像其 cases[]，取值照抄设计原值）
响应包络＝契约表 API-m04-08（docs/itest/上游材料/字段级参数契约表.md:806-811）：`{code,msg,data}`，
行＝`data.items`、总数＝`data.count`；本接口的两类非法排序入参＝HTTP 200＋code="1"＋逐字 msg：
`不支持的排序字段: {sortName}`（契约表.md:808，SortParamSanitizer.java:101-103，绝不透传到 Mapper）、
`排序方向仅支持 asc / desc: {sortOrder}`（契约表.md:809，SortParamSanitizer.java:88-94）。
白名单＝实体 SwMaterialItem 及其父类字段名（camelCase），命中后改写 t.UPPER_SNAKE 再拼 ORDER BY（:803）。

前置＝接口测试设计 m04-s10 前置：工程 P01 明细 17 行且 unit_price 含唯一最低 0.5 与唯一最高 99.5。
本场景 mode＝只读查询＝脚本对接口与库只读；还原走 ds 夹具 yield 之后的 IT04- 前缀清理（conftest.cleanup）。
"""
import pytest

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/item/load.do"

EXPECT_HTTP_OK = 200            # 契约表.md:807：业务失败同样回 HTTP 200（＋code="1"）
EXPECT_CODE_OK = "0"            # 契约表.md:807：成功码
EXPECT_CODE_FAIL = "1"          # 契约表.md:807：业务失败码（排序入参非法即此档）
# 接口测试设计 m04-s10 前置：工程 P01 明细 17 行（pageSize 缺省 20＞17，整表落当页）
EXPECT_ITEM_TOTAL = 17
# 接口测试设计 m04-s10-c1：unitPrice 唯一最低 0.5（数据面 IT04-单价最低行）、唯一最高 99.5（IT04-单价最高行）
EXPECT_UNIT_PRICE_MIN = 0.5
EXPECT_UNIT_PRICE_MAX = 99.5
# 接口测试设计 m04-s10-c2 预期：msg 逐字＝不支持的排序字段: unit_price（契约表.md:808）
EXPECT_MSG_BAD_FIELD_COL = "不支持的排序字段: unit_price"
# 接口测试设计 m04-s10-c3 预期：msg 前缀逐字，后接 sortName 原值逐字透出（契约表.md:808）
EXPECT_MSG_BAD_FIELD_PREFIX = "不支持的排序字段: "
# 接口测试设计 m04-s10-c4 预期：msg 逐字＝排序方向仅支持 asc / desc: up（契约表.md:809）
EXPECT_MSG_BAD_ORDER_UP = "排序方向仅支持 asc / desc: up"
# 设计记号：c3 的 sortName 原值＝200 个 a 组成的串，经 ds.sym 取真值
SYM_LONG_SORT = "<200 个 a 组成的串>"

# 镜像 _gen/m04.json#m04-s10 cases[]：4 行＝4 条用例；取值照抄（sortName 记号发请求前经 ds.resolve_body 换真值）
CASES = [
    ("c1", {"projectId": "P01", "sortName": "unitPrice", "sortOrder": "asc"}),
    ("c2", {"projectId": "P01", "sortName": "unit_price", "sortOrder": "DESC"}),
    ("c3", {"projectId": "P01", "sortName": SYM_LONG_SORT, "sortOrder": "DESC"}),
    ("c4", {"projectId": "P01", "sortName": "unitPrice", "sortOrder": "up"}),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s10 前置（P01 明细 17 行，单价含 0.5／99.5 两个边界取值）；只读场景，还原走 ds 夹具 IT04- 前缀清理。"""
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
def test_m04_s10_load_sort(api, ds, db, case_no, case_params):
    """c1 白名单命中改写排序／c2 传 SQL 列名／c3 超长串原值逐字透出／c4 非法排序方向。"""
    status, resp = api.post_do(PATH, ds.resolve_body(case_params))
    code = str((resp or {}).get("code"))
    msg = str((resp or {}).get("msg"))
    expect(status == EXPECT_HTTP_OK,
           f"m04-s10-{case_no}：契约表.md:807 成功与业务失败均回 HTTP 200（接口测试设计 m04-s10-{case_no} 预期）"
           f"→ 实际 HTTP={status}")

    if case_no == "c1":
        # 库侧独立基准：同工程明细总行数（计数类基准库侧现取，不拿被测响应自算）
        base_total = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item WHERE project_id=%s",
                           (ds.pid("P01"),),
                           intent="m04 s10-c1：库侧 P01 明细总行数（独立基准）")[0]["n"]
        expect(code == EXPECT_CODE_OK,
               "m04-s10-c1：白名单字段 unitPrice→改写 t.UNIT_PRICE 后查询成功（契约表.md:803）"
               f"（接口测试设计 m04-s10-c1 预期）→ 实际 code={code} msg={msg}")
        items = _items_of(resp)
        expect(len(items) == base_total == EXPECT_ITEM_TOTAL,
               "m04-s10-c1：17 行明细全部落在当页（pageSize 缺省 20＞17），与库侧同条件 COUNT 一致（独立基准）"
               f"（接口测试设计 m04-s10-c1 预期③）→ 实际 items 长度={len(items)} 库侧={base_total}")
        first_price = (items[0] or {}).get("unitPrice") if items else None
        last_price = (items[-1] or {}).get("unitPrice") if items else None
        expect(first_price is not None and float(first_price) == pytest.approx(EXPECT_UNIT_PRICE_MIN),
               "m04-s10-c1：sortOrder=asc → 首行 unitPrice＝全表唯一最低 0.5"
               "（接口测试设计 m04-s10-c1 预期①）→ 实际 items[0].unitPrice=" + repr(first_price))
        expect(last_price is not None and float(last_price) == pytest.approx(EXPECT_UNIT_PRICE_MAX),
               "m04-s10-c1：sortOrder=asc → 末行 unitPrice＝全表唯一最高 99.5"
               "（接口测试设计 m04-s10-c1 预期②）→ 实际 items[-1].unitPrice=" + repr(last_price))
        expect(_count_of(resp) == base_total == EXPECT_ITEM_TOTAL,
               "m04-s10-c1：count＝P01 明细总行数 17，与库侧同条件 COUNT 一致（独立基准）"
               f"（接口测试设计 m04-s10-c1 预期③）→ 实际 count={_count_of(resp)} 库侧={base_total}")
        return

    # c2／c3／c4：非法排序入参＝业务失败态（code="1"＋HTTP 200）＋逐字 msg
    expect(code == EXPECT_CODE_FAIL,
           f"m04-s10-{case_no}：非法排序入参落业务失败档 code=\"1\"（契约表.md:807-809）"
           f"（接口测试设计 m04-s10-{case_no} 预期）→ 实际 code={code} msg={msg}")
    if case_no == "c2":
        expect(msg == EXPECT_MSG_BAD_FIELD_COL,
               "m04-s10-c2：msg 逐字＝不支持的排序字段: unit_price（接口测试设计 m04-s10-c2 预期②）"
               f"→ 实际 msg={msg}")
        data = (resp or {}).get("data")
        expect(not ((data or {}).get("items")),
               "m04-s10-c2：非法排序字段绝不透传到 Mapper＝失败响应不返回 items（接口测试设计 m04-s10-c2 预期③）"
               f"→ 实际 data={data}")
        return
    if case_no == "c3":
        long_name = ds.sym(SYM_LONG_SORT)
        expect(msg == EXPECT_MSG_BAD_FIELD_PREFIX + long_name,
               "m04-s10-c3：msg 逐字＝不支持的排序字段: ＋原值（200 个 a）逐字透出（接口测试设计 m04-s10-c3 预期）"
               f"→ 实际 msg 前缀={msg[:len(EXPECT_MSG_BAD_FIELD_PREFIX)]}、msg 长度={len(msg)}")
        return
    expect(msg == EXPECT_MSG_BAD_ORDER_UP,
           "m04-s10-c4：msg 逐字＝排序方向仅支持 asc / desc: up（接口测试设计 m04-s10-c4 预期）"
           f"→ 实际 msg={msg}")
