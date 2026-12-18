# -*- coding: utf-8 -*-
"""m04-s15 匹配汇总统计与金额对账（API-m04-11 `POST /material/summary.do`，路径无 /item 段）。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s15-summary.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s15`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-11 行（`docs/itest/上游材料/字段级参数契约表.md:842-853`）：
`data`＝MaterialSummaryVO 八字段（totalRows/matchedRows/unmatchedRows/level2Rows/excludedRows/
engineerTotal/stdTotal/priceDiffTotal，`MaterialSummaryVO.java:20-41`）；`projectId` query 通道仅非空校验，
trim 后空串→code="1"＋msg 逐字＝工程ID不能为空（`SwMaterialAppService.java:458-460`）；excludedRows 恒为 0
（`:466`，被排除行不落库，真实排除数只在 run.do 回执）；无数据工程＝code="0"＋全 0，不是错误（契约 API-m04-11）。
金额对账＝库侧同条件 SUM（独立基准，禁拿响应自算自证）：engineerTotal＝SUM(total_price)、stdTotal＝
SUM(std_total_price)、priceDiffTotal＝engineerTotal−stdTotal（BR-006/BR-007，`SwMaterialAppService.java:462-469`）。
精度口径：列 total_price/std_total_price＝DECIMAL(18,2)（表结构.md:470、:474），两侧各按两位小数对齐后比较。

本文件对库只读（summary.do 不写库），还原统一由 conftest `ds` 夹具 yield 后按 IT04- 前缀清理，本文件不写库。
"""
from decimal import Decimal

import pytest
from urllib.parse import quote, urlencode

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04
READ_ONLY = True  # 纯只读查询脚本（红线②申报：本文件无写动作，还原全部由 ds 夹具承担）

PATH = "/material/summary.do"

EXPECT_HTTP_OK = 200                  # 契约表 §〇：业务失败也回 HTTP 200＋code="1"
EXPECT_CODE_FAIL = "1"                # 契约 API-m04-11：code="1" 唯一分支
EXPECT_MSG_PID_EMPTY = "工程ID不能为空"  # 逐字文案（SwMaterialAppService.java:458-460）
# 行数口径＝接口测试设计 m04-s15-c1：P01 明细 17 行＝MATCHED 12（含 match_level=L2 共 2 行）＋UNMATCHED 5；
# excludedRows 恒 0（SwMaterialAppService.java:466）
EXPECT_TOTAL_ROWS = 17
EXPECT_MATCHED_ROWS = 12
EXPECT_UNMATCHED_ROWS = 5
EXPECT_LEVEL2_ROWS = 2
EXPECT_EXCLUDED_ROWS = 0
# 接口测试设计 m04-s15-c4：P04NOTEXIST 无数据工程＝全 0（行数 0＋金额 0，无数据不是错误）
EXPECT_EMPTY_ROWS = 0
EXPECT_ZERO_MONEY = Decimal("0.00")
MONEY_SCALE = Decimal("0.01")         # total_price DECIMAL(18,2) 两位小数口径（表结构.md:470）

# 镜像 _gen/m04.json#m04-s15 cases[]：4 行＝4 条用例，参数取值照抄（form＝分支形态，c3 违例点「空值」）
CASES = [
    ("c1", {"projectId": "P01"}, "rows"),
    ("c2", {"projectId": "P01"}, "money"),
    ("c3", {"projectId": " "}, "err"),
    ("c4", {"projectId": "P04NOTEXIST"}, "zero"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s15 前置（P01 明细 17 行，MATCHED 行均已落 total_price/std_total_price，只读场景）。

    P04NOTEXIST 与 s14 前置差异＝本场景只依赖「该工程无明细行」，summary.do 亦无工程存在校验（契约 API-m04-11）。
    """
    ds.setup_detail("P01")
    yield
    # 还原：只读场景，造数还原走 conftest ds 夹具——yield 之后按 IT04- 前缀清理本模块造数（conftest.cleanup）


def _money(value):
    """金额 → Decimal 两位小数（DECIMAL(18,2) 对齐口径）；JSON 数字经 str 转 Decimal 免 float 噪声。"""
    return Decimal(str(value)).quantize(MONEY_SCALE)


@pytest.mark.parametrize("case_no, case_body, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s15_summary(api, ds, db, case_no, case_body, form):
    """c1 行数勾稽；c2 金额对库侧 SUM；c3 空格→code="1"；c4 无数据工程全 0。"""
    body = ds.resolve_body(case_body)
    status, resp = api.post_do("%s?%s" % (PATH, urlencode(body, quote_via=quote)), {})
    code = str((resp or {}).get("code"))
    data = (resp or {}).get("data")
    if form == "err":
        expect(status == EXPECT_HTTP_OK and code == EXPECT_CODE_FAIL
               and (resp or {}).get("msg") == EXPECT_MSG_PID_EMPTY,
               f"m04-s15-{case_no}：projectId 空格串 → HTTP 200＋"
               "code=\"1\" 且 msg 逐字＝工程ID不能为空（trim 后空串走同一校验）"
               f"（接口测试设计 m04-s15-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
        return
    expect(status == EXPECT_HTTP_OK and code == "0",
           f"m04-s15-{case_no}：summary.do 查询 code=\"0\"（无数据工程不是错误，契约 API-m04-11）"
           f"（接口测试设计 m04-s15-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
    if form == "zero":
        lib_n = ds.count_items(body["projectId"])  # 库侧独立基准：该工程明细 0 行
        expect(lib_n == EXPECT_EMPTY_ROWS,
               f"m04-s15-c4：库侧同条件 0 行（独立基准）→ 实际={lib_n} 行")
        expect(data.get("totalRows") == EXPECT_EMPTY_ROWS
               and data.get("matchedRows") == EXPECT_EMPTY_ROWS
               and data.get("unmatchedRows") == EXPECT_EMPTY_ROWS
               and data.get("level2Rows") == EXPECT_EMPTY_ROWS
               and _money(data.get("engineerTotal")) == EXPECT_ZERO_MONEY
               and _money(data.get("stdTotal")) == EXPECT_ZERO_MONEY
               and _money(data.get("priceDiffTotal")) == EXPECT_ZERO_MONEY,
               f"m04-s15-c4：无数据工程＝totalRows/matchedRows/unmatchedRows/level2Rows 均 0 且三金额均 0"
               f"（接口测试设计 m04-s15-c4 预期）→ 实际 data={data}")
        return
    if form == "rows":
        lib = query(db, "SELECT COUNT(*) AS total, "
                        "SUM(match_status='MATCHED') AS matched, "
                        "SUM(match_status='UNMATCHED') AS unmatched, "
                        "SUM(match_level='L2') AS level2 "
                        "FROM t_sw_material_item WHERE project_id=%s",
                    (body["projectId"],), intent="m04 s15-c1 库侧同条件行数勾稽（独立基准）")[0]
        expect(lib["total"] == EXPECT_TOTAL_ROWS and lib["matched"] == EXPECT_MATCHED_ROWS
               and lib["unmatched"] == EXPECT_UNMATCHED_ROWS and lib["level2"] == EXPECT_LEVEL2_ROWS,
               f"m04-s15-c1：库侧独立基准先自洽＝17 行＝12 已匹配＋5 未匹配、L2 共 2 行（接口测试设计 m04-s15 数据面）"
               f"→ 实际库侧={lib}")
        expect(data.get("totalRows") == EXPECT_TOTAL_ROWS
               and data.get("matchedRows") == EXPECT_MATCHED_ROWS
               and data.get("unmatchedRows") == EXPECT_UNMATCHED_ROWS,
               f"m04-s15-c1：totalRows=matchedRows＋unmatchedRows=17 且库侧同条件读数一致（独立基准）"
               f"（接口测试设计 m04-s15-c1 预期）→ 实际 data={data} 库侧={lib}")
        expect(data.get("level2Rows") == EXPECT_LEVEL2_ROWS,
               f"m04-s15-c1：level2Rows=match_level='L2' 行数＝2（SwMaterialItem_SqlMap.xml:118-160）"
               f"（接口测试设计 m04-s15-c1 预期）→ 实际 level2Rows={data.get('level2Rows')}")
        expect(data.get("excludedRows") == EXPECT_EXCLUDED_ROWS,
               f"m04-s15-c1：excludedRows 恒 0（被排除行不落库，真实排除数只在 run.do 回执，SwMaterialAppService.java:466）"
               f"（接口测试设计 m04-s15-c1 预期）→ 实际 excludedRows={data.get('excludedRows')}")
        return
    # form == "money"：金额基准库侧现取（同 project_id 条件 SUM，禁拿响应自算自证）
    lib = query(db, "SELECT SUM(total_price) AS engineer_total, SUM(std_total_price) AS std_total "
                    "FROM t_sw_material_item WHERE project_id=%s",
                (body["projectId"],), intent="m04 s15-c2 库侧同条件金额 SUM（独立基准）")[0]
    expect(_money(data.get("engineerTotal")) == _money(lib["engineer_total"]),
           f"m04-s15-c2：engineerTotal＝库侧 SUM(total_price)（DECIMAL(18,2) 两位对齐，表结构.md:470）"
           f"（接口测试设计 m04-s15-c2 预期）→ 实际响应={data.get('engineerTotal')} 库侧={lib['engineer_total']}")
    expect(_money(data.get("stdTotal")) == _money(lib["std_total"]),
           f"m04-s15-c2：stdTotal＝库侧 SUM(std_total_price)＝标准单价×数量合计（BR-006，表结构.md:474）"
           f"（接口测试设计 m04-s15-c2 预期）→ 实际响应={data.get('stdTotal')} 库侧={lib['std_total']}")
    expect(_money(data.get("priceDiffTotal"))
           == (_money(data.get("engineerTotal")) - _money(data.get("stdTotal"))).quantize(MONEY_SCALE),
           f"m04-s15-c2：priceDiffTotal＝engineerTotal−stdTotal（BR-007 勾稽，SwMaterialAppService.java:462-469）"
           f"（接口测试设计 m04-s15-c2 预期）→ 实际 priceDiffTotal={data.get('priceDiffTotal')} "
           f"engineerTotal={data.get('engineerTotal')} stdTotal={data.get('stdTotal')}")
