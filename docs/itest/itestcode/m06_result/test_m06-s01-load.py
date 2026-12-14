# -*- coding: utf-8 -*-
"""m06-s01 作业对比汇总分页（API-m06-01 POST /result/compare/load.do）。

设计页＝docs/itest/itestcases/m06_对比成果输出/m06-s01-load.html，
参数集＝镜像数据源 cases[]（no/params/expect 逐条照抄，禁扫目录凑用例）；
种子基准＝db_m06（25 行明细：超阈值7/正常15/数据不足3，接口测试设计 m06-s01 场景表）。
一 case 一函数：函数内断言＝设计 expect 的可执行镜像，失败即如实红（准绳＝需求＋接口测试设计）。
"""
import pytest

import db_m06
from common.expect import expect

pytestmark = pytest.mark.m06

PATH = "/result/compare/load.do"


def _post(api, body):
    status, resp = api.post_do(PATH, body)
    return status, resp, (resp or {}).get("data") or {}


def test_m06_s01_c1_default_page(api, db):
    """镜像 m06-s01-c1｜params={"projectId":"m06test-P-A"}｜expect=count=25、items 20（默认 pageSize=20，
    SwResultAppService.java:812-817）、行序＝threshold_flag ASC,diff_total DESC,id ASC（SwResult_SqlMap.xml:35-44）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s01-c1：查询成功返回 BwResult code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("count") == 25,
           "m06-s01-c1：data.count=25（接口测试设计 m06-s01 基准：P-A 种子对比明细 25 行）→ 实际 count=%s" % data.get("count"))
    items = data.get("items") or []
    expect(len(items) == 20,
           "m06-s01-c1：items 长度 20（接口测试设计 m06-s01 基准：默认 pageSize=20，SwResultAppService.java:812-817）→ 实际 %s 行" % len(items))
    snap = [float(r["diff_total"]) for r in db_m06.snapshot_compare_default(db, db_m06.PID_A)][:20]
    got = [float(it.get("diffTotal")) for it in items]
    expect(got == snap,
           "m06-s01-c1：行序＝默认口径 threshold_flag ASC, diff_total DESC, id ASC（接口测试设计 m06-s01 基准，"
           "对 t_sw_compare_detail 全量快照比序）→ 实际首页 diffTotal 序=%s" % got)


def test_m06_s01_c2_threshold_flag(api):
    """镜像 m06-s01-c2｜params=+thresholdFlag=OVER_THRESHOLD｜expect=count=7、每行 thresholdFlag=OVER_THRESHOLD
    （trimToNull 等值筛选，SwResultAppService.java:907-909）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "thresholdFlag": "OVER_THRESHOLD"})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s01-c2：筛选查询成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("count") == 7,
           "m06-s01-c2：data.count=7（接口测试设计 m06-s01 基准：种子 OVER_THRESHOLD 共 7 行）→ 实际 count=%s" % data.get("count"))
    items = data.get("items") or []
    expect(items and all(it.get("thresholdFlag") == "OVER_THRESHOLD" for it in items),
           "m06-s01-c2：items 每行 thresholdFlag=OVER_THRESHOLD（等值筛选不回混他值，接口测试设计 m06-s01 基准）"
           "→ 实际旗标集合=%s" % sorted({it.get("thresholdFlag") for it in items}))


def test_m06_s01_c3_hit_dimension_union(api):
    """镜像 m06-s01-c3｜params=+hitDimension=["LABOR","TOTAL"]｜expect=count=6（LABOR 4 ∪ TOTAL 3 去重双命中1，
    逐值 LIKE OR，SwResult_SqlMap.xml:98-104）、每行 hitDimensions 含 LABOR(人工) 或 TOTAL(合计)。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "hitDimension": ["LABOR", "TOTAL"]})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s01-c3：多值筛选成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("count") == 6,
           "m06-s01-c3：data.count=6（接口测试设计 m06-s01 基准：含人工4行∪含合计3行－双命中1行=6）→ 实际 count=%s" % data.get("count"))
    items = data.get("items") or []
    expect(items and all(("人工" in (it.get("hitDimensions") or "")) or ("合计" in (it.get("hitDimensions") or ""))
                         for it in items),
           "m06-s01-c3：items 每行 hitDimensions 命中 人工 或 合计（OR 语义，接口测试设计 m06-s01 基准）"
           "→ 实际命中维度串=%s" % sorted({it.get("hitDimensions") for it in items}))


def test_m06_s01_c4_cost_file_type_empty(api):
    """镜像 m06-s01-c4｜params=+costFileType=SETTLEMENT｜expect=count=0 且 items=null（P-A 为 BUDGET，exists 子查询
    按工程类型过滤，SwResult_SqlMap.xml:94-97；空集 items=null，SwResultAppService.java:240-241）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "costFileType": "SETTLEMENT"})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s01-c4：类型过滤为空仍是成功响应 code=\"0\"（契约空集不报错）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("count") == 0 and data.get("items") is None,
           "m06-s01-c4：count=0 且 items=null（接口测试设计 m06-s01 基准：P-A 造价类型 BUDGET≠SETTLEMENT，"
           "空集口径 items=null 非 []）→ 实际 count=%s items=%r" % (data.get("count"), data.get("items")))


def test_m06_s01_c5_sort_diff_total_asc(api):
    """镜像 m06-s01-c5｜params=+sortName=diffTotal,sortOrder=asc｜expect=20 行 diffTotal 非降序
    （白名单改写 ORDER BY，SortParamSanitizer.java:96-106）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "sortName": "diffTotal", "sortOrder": "asc"})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s01-c5：合法排序入参成功 code=\"0\"（契约白名单命中）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    items = data.get("items") or []
    expect(len(items) == 20,
           "m06-s01-c5：返回 20 行（接口测试设计 m06-s01 基准：缺省页大小 20 < 种子 25 行）→ 实际 %s 行" % len(items))
    got = [float(it.get("diffTotal")) for it in items]
    expect(got == sorted(got),
           "m06-s01-c5：diffTotal 非降序（asc 白名单改写 ORDER BY，接口测试设计 m06-s01 基准）→ 实际序=%s" % got)


def test_m06_s01_c6_blank_project_id(api):
    """镜像 m06-s01-c6｜params={"projectId":"  "}｜expect=HTTP 200，code="1"，msg=工程ID不能为空
    （trim 判空，SwResultAppService.java:800-801）。"""
    status, resp, _data = _post(api, {"projectId": "  "})
    expect(status == 200 and str(resp.get("code")) == "1",
           "m06-s01-c6：空白必填＝友好失败态 HTTP 200+code=\"1\"（接口清单 §3.1，非 4xx/5xx）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(resp.get("msg") == "工程ID不能为空",
           "m06-s01-c6：msg=工程ID不能为空（接口测试设计 m06-s01 基准文案，trim 后空白判空）→ 实际 msg=%s" % resp.get("msg"))


def test_m06_s01_c7_sort_injection_blocked(api, db):
    """镜像 m06-s01-c7｜params=+sortName="1;DROP TABLE t_sw_compare_detail"｜expect=code="1"、
    msg=不支持的排序字段: <原串>（白名单拦截于拼 SQL 前，SortParamSanitizer.java:101-104）、种子行数不变。"""
    injection = "1;DROP TABLE t_sw_compare_detail"
    before = db_m06.count_compare_detail(db, db_m06.PID_A)
    status, resp, _data = _post(api, {"projectId": db_m06.PID_A, "sortName": injection})
    expect(status == 200 and str(resp.get("code")) == "1",
           "m06-s01-c7：注入串在守卫层拒绝 HTTP 200+code=\"1\"（接口测试设计 m06-s01 基准，不进 SQL）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(resp.get("msg") == "不支持的排序字段: " + injection,
           "m06-s01-c7：msg 原文拼回注入串（接口测试设计 m06-s01 基准文案）→ 实际 msg=%s" % resp.get("msg"))
    after = db_m06.count_compare_detail(db, db_m06.PID_A)
    expect(before == after == 25,
           "m06-s01-c7：t_sw_compare_detail 中 P-A 行数前后不变＝25（接口测试设计 m06-s01 基准：注入未达库，"
           "SQL 直读行数快照）→ 实际 前=%s 后=%s" % (before, after))


def test_m06_s01_c8_bad_sort_order(api):
    """镜像 m06-s01-c8｜params=+sortOrder=ascending｜expect=code="1"、msg=排序方向仅支持 asc / desc: ascending
    （仅 asc/desc 大小写不敏感，SortParamSanitizer.java:88-94）。"""
    status, resp, _data = _post(api, {"projectId": db_m06.PID_A, "sortOrder": "ascending"})
    expect(status == 200 and str(resp.get("code")) == "1",
           "m06-s01-c8：非法排序方向＝友好失败态 code=\"1\"（接口测试设计 m06-s01 基准）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(resp.get("msg") == "排序方向仅支持 asc / desc: ascending",
           "m06-s01-c8：msg 原文拼回非法值（接口测试设计 m06-s01 基准文案）→ 实际 msg=%s" % resp.get("msg"))


def test_m06_s01_c9_unknown_project_converges_empty(api):
    """镜像 m06-s01-c9｜params={"projectId":"m06test-NOT-EXIST"}｜expect=code="0"、count=0、items=null
    （调用点无工程存在性校验，未知 ID 按空列表收敛，SwResultAppService.java:224）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_NOT_EXIST})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s01-c9：未知工程不报错（该接口无存在性校验，接口测试设计 m06-s01 基准）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(data.get("count") == 0 and data.get("items") is None,
           "m06-s01-c9：count=0 且 items=null（接口测试设计 m06-s01 基准：未知 ID 空集收敛口径）→ 实际 count=%s items=%r"
           % (data.get("count"), data.get("items")))
