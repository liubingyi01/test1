# -*- coding: utf-8 -*-
"""m06-s09 多接口联动对账（API-m06-01 × API-m06-02 × API-m06-06 × API-m06-07，BR-002 只读直读不重算）。

设计页＝docs/itest/itestcases/m06_对比成果输出/m06-s09-load_index_exportableProjects.html，
参数集＝镜像数据源 cases[]；联动口径：展示值＝m05 落库直读（BR-002）；
matchedJobCount＝该工程 t_sw_compare_detail 行数（SwResult_SqlMap.xml:158）；
dicItems 读取路径同一（SwResultAppService.java:276-287）。
"""
import pytest

import db_m06
from common.expect import expect

pytestmark = pytest.mark.m06

COMPARE_PATH = "/result/compare/load.do"
MATERIAL_PATH = "/result/material/load.do"
INDEX_PATH = "/result/index.do"
EXPORTABLE_PATH = "/result/exportableProjects.do"


def _post(api, path, body):
    status, resp = api.post_do(path, body)
    return status, resp, (resp or {}).get("data") or {}


def test_m06_s09_c1_compare_replay_idempotent(api):
    """镜像 m06-s09-c1｜场景＝compare/load 重放幂等（请求体 {"projectId":"m06test-P-A"}）｜
    expect=两次响应 code、data.count=25、items 行序与逐行取值完全一致（重放不改服务端状态，BR-002）。"""
    status1, resp1, data1 = _post(api, COMPARE_PATH, {"projectId": db_m06.PID_A})
    status2, resp2, data2 = _post(api, COMPARE_PATH, {"projectId": db_m06.PID_A})
    expect(status1 == status2 == 200 and str(resp1.get("code")) == str(resp2.get("code")) == "0",
           "m06-s09-c1：两次请求均成功 code=\"0\"（契约成功码）→ 实际 code=%s/%s" % (resp1.get("code"), resp2.get("code")))
    expect(data1.get("count") == 25,
           "m06-s09-c1：两次 count=25（接口测试设计 m06-s09 基准：种子 25 行，重放不变）→ 实际 %s/%s"
           % (data1.get("count"), data2.get("count")))
    expect(resp1 == resp2,
           "m06-s09-c1：重放响应逐字节一致（接口测试设计 m06-s09 基准：BR-002 展示口径＝落库直读不重算，无副作用）→ 差异样例=%s"
           % ({k: (data1.get(k), data2.get(k)) for k in ("count",) if data1.get(k) != data2.get(k)}
              or [i for i, (a, b) in enumerate(zip(data1.get("items") or [], data2.get("items") or [])) if a != b][:2]))


def test_m06_s09_c2_cross_api_same_source(api):
    """镜像 m06-s09-c2｜场景＝跨接口同源对账（compare/load {P-A} × exportableProjects {"projectName":"m06test-配电站A"}）｜
    expect=compare data.count=25 与 exportableProjects 中 P-A 行 matchedJobCount=25 相等
    （已匹配作业数＝该工程对比明细行数，口径唯一，SwResult_SqlMap.xml:158；BR-002）。"""
    _s1, _r1, cmp_data = _post(api, COMPARE_PATH, {"projectId": db_m06.PID_A})
    _s2, _r2, exp_data = _post(api, EXPORTABLE_PATH, {"projectName": "m06test-配电站A"})
    rows = [it for it in (exp_data.get("items") or []) if it.get("projectId") == db_m06.PID_A]
    expect(len(rows) == 1,
           "m06-s09-c2：清单中 P-A 恰 1 行（接口测试设计 m06-s09 基准：名称等值命中唯一工程）→ 实际 %s 行" % len(rows))
    expect(cmp_data.get("count") == 25 and rows and rows[0].get("matchedJobCount") == 25,
           "m06-s09-c2：compare.count=25＝matchedJobCount=25＝t_sw_compare_detail 行数（接口测试设计 m06-s09 基准：BR-002 口径唯一）→ 实际 %s/%s"
           % (cmp_data.get("count"), rows[0].get("matchedJobCount") if rows else None))


def test_m06_s09_c3_material_snapshot_and_index_stable(api, db):
    """镜像 m06-s09-c3｜场景＝material 快照一致＋index 门禁稳定（两接口各二次请求）｜
    expect=material count=5 与快照一致；index canExport=true 两次一致且 dicItems 五组内容两次一致
    （字典读取路径同一，SwResultAppService.java:276-287；只读无副作用 BR-002）。"""
    _s1, _r1, mat1 = _post(api, MATERIAL_PATH, {"projectId": db_m06.PID_A})
    _s2, _r2, mat2 = _post(api, MATERIAL_PATH, {"projectId": db_m06.PID_A})
    db_count = db_m06.count_material(db, db_m06.PID_A)
    expect(mat1.get("count") == mat2.get("count") == 5 and db_count == 5,
           "m06-s09-c3：material count=5 两次一致＝SQL 快照 5（接口测试设计 m06-s09 基准：种子材料 5 行，BR-002 直读）→ 实际 %s/%s/%s"
           % (mat1.get("count"), mat2.get("count"), db_count))
    _s3, _r3, idx1 = _post(api, INDEX_PATH, {"projectId": db_m06.PID_A})
    _s4, _r4, idx2 = _post(api, INDEX_PATH, {"projectId": db_m06.PID_A})
    expect(idx1.get("canExport") is True and idx2.get("canExport") is True,
           "m06-s09-c3：index canExport=true 两次一致（接口测试设计 m06-s09 基准：DONE 工程门禁恒开）→ 实际 %s/%s"
           % (idx1.get("canExport"), idx2.get("canExport")))
    expect(idx1.get("dicItems") == idx2.get("dicItems") and len(idx1.get("dicItems") or []) >= 5,
           "m06-s09-c3：dicItems 五组内容两次一致（接口测试设计 m06-s09 基准：字典读取路径同一，SwResultAppService.java:276-287）→ 实际组数=%s"
           % len(idx1.get("dicItems") or []))
