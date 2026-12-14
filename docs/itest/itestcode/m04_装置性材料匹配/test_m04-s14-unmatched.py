# -*- coding: utf-8 -*-
"""m04-s14 未匹配清单三值理由与不估价口径（API-m04-10 `POST /material/item/unmatched.do`）。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s14-unmatched.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s14`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-10 行（`docs/itest/上游材料/字段级参数契约表.md:829-840`）：
`projectId` 走 query 通道仅非空校验（`SwMaterialItemController.java:252`、`SwMaterialAppService.java:426-428`），
code="1" 唯一文案＝工程ID不能为空；`data[]`＝materialName/unit/quantity/reason/dataIssue 五键、无标准价字段
（`MaterialUnmatchedVO.java:20-32`，BR-008 未匹配留痕不估价）；reason 三值枚举由 data_issue 反推
（`SwMaterialAppService.java:712-723`，常量 :127、:130、:133）；本接口无「工程存在」校验，工程不存在＝code="0"＋data=[]
（契约表.md:840，与 run.do 的「工程不存在」文案不同源）；无数据返回空数组而非 null（:430-433）。
reason 由 data_issue 反推，判定串带全角逗号（契约表.md:839、SwMaterialAppService.java:712-723/:130）；
表结构.md:481 注释为无逗号写法＝注释与代码不一致，已登缺陷。

本文件对库只读（unmatched.do 不写库），还原统一由 conftest `ds` 夹具 yield 后按 IT04- 前缀清理，本文件不写库。
"""
import pytest
from urllib.parse import quote, urlencode

from common.db import query
from common.expect import expect

pytestmark = pytest.mark.m04
READ_ONLY = True  # 纯只读查询脚本（红线②申报：本文件无写动作，还原全部由 ds 夹具承担）

PATH = "/material/item/unmatched.do"

EXPECT_HTTP_OK = 200                  # 契约表 §〇：业务失败也回 HTTP 200＋code="1"
EXPECT_CODE_FAIL = "1"                # 契约 API-m04-10：code="1" 唯一分支
EXPECT_MSG_PID_EMPTY = "工程ID不能为空"  # 逐字文案（SwMaterialAppService.java:426-428）
EXPECT_UNMATCHED_ROWS = 5             # 接口测试设计 m04-s14-c1：P01 明细 UNMATCHED 5 行
EXPECT_EMPTY_ROWS = 0                 # 接口测试设计 m04-s14-c2/c4：该工程无明细行→ data=[]
# reason 三值枚举（由 data_issue 反推，SwMaterialAppService.java:712-723，常量 :127、:130、:133）
REASON_UNIT = "单位不一致"
REASON_QTY_MISSING = "数量缺失，无法计算"
REASON_NO_L3_HIT = "三级名称在价格库中无命中"
# 接口测试设计 m04-s14-c1：2 行「单位不一致」＋1 行「数量缺失，无法计算」＋2 行「三级名称在价格库中无命中」
EXPECT_REASON_DIST = {REASON_UNIT: 2, REASON_QTY_MISSING: 1, REASON_NO_L3_HIT: 2}
# MaterialUnmatchedVO 五键（契约表.md:839；无 stdPrice/stdTotalPrice/priceDiff，BR-008 不估价）
EXPECT_UNMATCHED_KEYS = ["dataIssue", "materialName", "quantity", "reason", "unit"]

# 镜像 _gen/m04.json#m04-s14 cases[]：4 行＝4 条用例，参数取值照抄（form＝分支形态，c3 违例点「缺必填」）
CASES = [
    ("c1", {"projectId": "P01"}, "list"),
    ("c2", {"projectId": "P03"}, "empty"),
    ("c3", {"projectId": ""}, "err"),
    ("c4", {"projectId": "P04NOTEXIST"}, "empty"),
]


@pytest.fixture(scope="module", autouse=True)
def _pre(ds):
    """前置＝接口测试设计 m04-s14 前置（P01 明细 17 行，UNMATCHED 5 行＝2×单位不一致＋1×数量缺失＋2×三级无命中）。

    本接口无工程存在校验（契约 API-m04-10，契约表.md:840），P03／P04NOTEXIST 都走「无明细行→data=[]」分支，
    工程行不造（s14 的 P03 不需要存在，统一口径）。
    """
    ds.setup_detail("P01")
    yield
    # 还原：只读场景，造数还原走 conftest ds 夹具——yield 之后按 IT04- 前缀清理本模块造数（conftest.cleanup）


def _reason_from_issue(issue):
    """data_issue → reason 反推（契约表.md:839；SwMaterialAppService.java:712-723 三值枚举）。"""
    text = issue or ""
    if REASON_UNIT in text:
        return REASON_UNIT
    if REASON_QTY_MISSING in text:
        return REASON_QTY_MISSING
    return REASON_NO_L3_HIT


@pytest.mark.parametrize("case_no, case_body, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s14_unmatched_list(api, ds, db, case_no, case_body, form):
    """c1 P01→5 行＋reason 三值分布；c2/c4 无明细行→[]；c3 空串→HTTP 200＋code="1"。"""
    body = ds.resolve_body(case_body)
    status, resp = api.post_do("%s?%s" % (PATH, urlencode(body, quote_via=quote)), {})
    code = str((resp or {}).get("code"))
    data = (resp or {}).get("data")
    if form == "err":
        expect(status == EXPECT_HTTP_OK and code == EXPECT_CODE_FAIL
               and (resp or {}).get("msg") == EXPECT_MSG_PID_EMPTY,
               f"m04-s14-{case_no}：projectId 空串 → HTTP 200＋"
               "code=\"1\" 且 msg 逐字＝工程ID不能为空（trim 后空串走同一校验）"
               f"（接口测试设计 m04-s14-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
        return
    expect(status == EXPECT_HTTP_OK and code == "0",
           f"m04-s14-{case_no}：unmatched.do 查询 code=\"0\"（本接口无工程存在校验，契约 API-m04-10）"
           f"（接口测试设计 m04-s14-{case_no} 预期）→ 实际 HTTP={status} body={resp}")
    lib_n = ds.count_items(body["projectId"])  # 库侧独立基准（同条件 COUNT）
    if form == "empty":
        expect(isinstance(data, list) and len(data) == lib_n == EXPECT_EMPTY_ROWS,
               f"m04-s14-{case_no}：该工程无明细行 → data 为空数组（非 null）且库侧同条件 0 行（独立基准）"
               f"（接口测试设计 m04-s14-{case_no} 预期）→ 实际 data={data} 库侧={lib_n} 行")
        return
    # c1：行数＋reason 分布（库侧同条件 GROUP BY 读数为基准）＋五键字段面＋逐行一致
    lib_dist = query(db, "SELECT data_issue, COUNT(*) AS n FROM t_sw_material_item"
                         " WHERE project_id=%s AND match_status='UNMATCHED' GROUP BY data_issue",
                     (body["projectId"],), intent="m04 s14-c1 库侧 data_issue 分布（独立基准）")
    lib_rows = query(db, "SELECT material_name, unit, quantity FROM t_sw_material_item"
                         " WHERE project_id=%s AND match_status='UNMATCHED'",
                     (body["projectId"],), intent="m04 s14-c1 库侧未匹配行逐行（独立基准）")
    lib_total = sum(r["n"] for r in lib_dist)
    lib_reason_dist = {}
    for r in lib_dist:
        key = _reason_from_issue(r["data_issue"])
        lib_reason_dist[key] = lib_reason_dist.get(key, 0) + r["n"]
    expect(isinstance(data, list) and len(data) == lib_total == EXPECT_UNMATCHED_ROWS,
           f"m04-s14-c1：data 长度＝库侧 match_status='UNMATCHED' 同条件总行数＝设计数据面 5 行（独立基准 GROUP BY）"
           f"（接口测试设计 m04-s14-c1 预期）→ 实际 data={data if not isinstance(data, list) else len(data)} 库侧={lib_total} 行")
    resp_dist = {}
    for row in data:
        key = str(row.get("reason"))
        resp_dist[key] = resp_dist.get(key, 0) + 1
    expect(resp_dist == EXPECT_REASON_DIST,
           f"m04-s14-c1：reason 分布＝2 行「单位不一致」＋1 行「数量缺失，无法计算」＋2 行「三级名称在价格库中无命中」"
           f"（由 data_issue 反推，SwMaterialAppService.java:712-723）"
           f"（接口测试设计 m04-s14-c1 预期）→ 实际分布={resp_dist}")
    expect(lib_reason_dist == EXPECT_REASON_DIST,
           f"m04-s14-c1：库侧 data_issue 同条件 GROUP BY 读数反推＝设计数据面分布（独立基准；不等＝前置造数与设计数据面不符，差异即缺陷）"
           f"→ 库侧分布={lib_reason_dist}")
    expect(all(sorted(row.keys()) == EXPECT_UNMATCHED_KEYS for row in data),
           f"m04-s14-c1：每个元素只有 materialName/unit/quantity/reason/dataIssue 五键，无标准价字段"
           f"（BR-008 不估价，MaterialUnmatchedVO.java:20-32）（接口测试设计 m04-s14 步骤2）"
           f"→ 实际字段面={[sorted(r.keys()) for r in data]}")
    lib_triples = sorted((r["material_name"], r["unit"],
                          None if r["quantity"] is None else float(r["quantity"])) for r in lib_rows)
    resp_triples = sorted((r.get("materialName"), r.get("unit"),
                           None if r.get("quantity") is None else float(r.get("quantity"))) for r in data)
    expect(resp_triples == lib_triples,
           f"m04-s14-c1：materialName/unit/quantity 与库内 match_status='UNMATCHED' 行逐行一致"
           f"（SwMaterialItem_SqlMap.xml:139-145）（接口测试设计 m04-s14 步骤1）"
           f"→ 实际={resp_triples} 库侧={lib_triples}")
