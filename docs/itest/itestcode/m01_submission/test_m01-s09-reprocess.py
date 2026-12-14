# -*- coding: utf-8 -*-
"""m01-s09 失败工程重新处理（API-m01-07 POST /submission/project/reprocess.do，query 通道）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s09-reprocess.html
数据源＝docs/itest/itestcases/_gen/m01.json（4 条用例镜像 cases[] c1…c4，逐用例预期逐行照抄）。
红线②还原＝前置经单工程导入建档 1 条后 DB 造数置 FAILED＋fail_reason（只写自建行），
模块结束 cleanup 夹具删除自建文件行→工程行→批次行（重置状态随工程行删除一并消失）。
时序噪声注：异步队列可能把 PENDING 推向 RUNNING/DONE——状态断言在 reprocess 返回后立即执行。
"""
import pytest

import m01_common as m01
from common.api import is_ok
from common.db import execute as sql_exec, query as sql_query
from common.expect import expect

pytestmark = pytest.mark.m01

XLSX = m01.xlsx_bytes()
REPROCESS = "/submission/project/reprocess.do"
SEED_NAME = "ITEST_M01_s09失败重处理工程"
SEED_FILE = "ITEST_M01_s09失败重处理工程结算书.xlsx"
FAIL_REASON = "ITEST_M01 失败原因"

# 参数镜像（设计 cases[] params）：c1 projectId=自建 FAILED 工程 id；c2 projectId=ITEST_M01_NO_SUCH；
# c3 projectId=三个空格串；c4 projectId=c1 重置后的同一工程 id
_CREATED = {"batch_nos": []}


@pytest.fixture(scope="module")
def m01_module_cleanup(db):
    """红线②：模块级收尾，删除本模块自建工程/文件与批次行（还原，含 FAILED 造数行）。"""
    yield
    m01.cleanup(db, _CREATED["batch_nos"])
    _CREATED["batch_nos"].clear()


@pytest.fixture(scope="module")
def failed_project(api, db, m01_module_cleanup):
    """前置（设计 precondition）：单工程导入建档 1 条，DB 造数置 FAILED＋进度 66＋fail_reason 非空。"""
    st, body = m01.import_single(api, [(SEED_FILE, XLSX)], project_name=SEED_NAME)
    expect(st == 200 and is_ok(body),
           "s09 前置：建档工程 code=\"0\"（接口测试设计 m01-s09 前置）→ 实际 HTTP=%s code=%s msg=%s"
           % (st, (body or {}).get("code"), (body or {}).get("msg")))
    pid = body["data"]["projectId"]
    _CREATED["batch_nos"].append(body["data"].get("batchNo"))
    n = sql_exec(db,
                 "UPDATE %s SET process_status='FAILED', process_progress=66, fail_reason=%%s WHERE id=%%s"
                 % m01.T_PROJECT, (FAIL_REASON, pid),
                 intent="造数：自建工程置 FAILED＋fail_reason（只写自建行，跑后随场景删除）")
    expect(n == 1, "s09 前置：FAILED 造数只影响自建工程 1 行（接口测试设计 m01-s09 前置）→ 实际影响 %s 行" % n)
    row = sql_query(db, "SELECT process_status, fail_reason FROM %s WHERE id=%%s" % m01.T_PROJECT, (pid,),
                    intent="对账：造数后自建工程状态（SQL 独立快照）")[0]
    expect(row["process_status"] == "FAILED" and row["fail_reason"] == FAIL_REASON,
           "s09 前置：造数后该行为 FAILED 且 fail_reason 非空（接口测试设计 m01-s09 前置）→ 实际=%r" % (row,))
    return pid


def _reprocess(api, project_id):
    return m01.query_post(api, REPROCESS, {"projectId": project_id})


def test_m01_s09_c1_reprocess_reset(api, db, failed_project):
    """c1 失败工程 id：code="0" 且 data=null；库内重置 PENDING/进度0/fail_reason 空串，行数仍=1 不新增。"""
    status, body = _reprocess(api, failed_project)
    expect(status == 200 and is_ok(body) and (body or {}).get("data") is None,
           "s09-c1：重新处理 code=\"0\" 且 data=null（接口测试设计 m01-s09-c1 预期）→ 实际 HTTP=%s code=%s msg=%s data=%r"
           % (status, (body or {}).get("code"), (body or {}).get("msg"), (body or {}).get("data")))
    rows = sql_query(db,
                     "SELECT process_status, process_progress, fail_reason FROM %s WHERE id=%%s" % m01.T_PROJECT,
                     (failed_project,), intent="对账：reprocess 后该工程三字段（SQL 独立快照，立即执行避免异步噪声）")
    expect(len(rows) == 1
           and rows[0]["process_status"] == "PENDING"
           and int(rows[0]["process_progress"]) == 0
           and rows[0]["fail_reason"] == "",
           "s09-c1：该 id 行数=1、process_status=PENDING、process_progress=0、fail_reason 为空串（非 NULL）"
           "（需求册 §5 失败→待处理，SQL 快照基准）→ 实际=%r" % (rows,))
    n_cnt = sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE id=%%s" % m01.T_PROJECT, (failed_project,),
                      intent="对账：重新处理不新增工程行（SQL 独立基准）")[0]["n"]
    expect(int(n_cnt) == 1,
           "s09-c1：t_sw_project 该 id 行数仍=1＝不新增工程记录（接口测试设计 m01-s09-c1 预期）→ SQL COUNT=%s" % n_cnt)


def test_m01_s09_c2_not_exist(api):
    """c2 projectId=ITEST_M01_NO_SUCH：code="1" 且 msg=工程不存在：ITEST_M01_NO_SUCH（逐字）。"""
    status, body = _reprocess(api, m01.NOT_EXIST_ID)
    expect(status == 200 and (body or {}).get("code") == "1"
           and (body or {}).get("msg") == "工程不存在：" + m01.NOT_EXIST_ID,
           "s09-c2：不存在 id 返 code=\"1\" 且 msg 逐字＝工程不存在：{projectId}（契约 API-m01-07 文案基准，"
           "接口测试设计 m01-s09-c2 预期）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, (body or {}).get("code"), (body or {}).get("msg")))


def test_m01_s09_c3_blank_id(api):
    """c3 projectId=空白串：code="1" 且 msg=工程ID不能为空（逐字）。"""
    status, body = _reprocess(api, m01.BLANK)
    expect(status == 200 and (body or {}).get("code") == "1"
           and (body or {}).get("msg") == "工程ID不能为空",
           "s09-c3：空白 projectId 返 code=\"1\" 且 msg 逐字＝工程ID不能为空（契约 API-m01-07 文案基准，"
           "接口测试设计 m01-s09-c3 预期）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, (body or {}).get("code"), (body or {}).get("msg")))


def test_m01_s09_c4_reprocess_again_rejected(api, db, failed_project):
    """c4 c1 重置后的同一工程再调用：状态已 PENDING 非 FAILED → code="1" 且 msg=仅失败状态可重新处理（幂等）。"""
    row = sql_query(db, "SELECT process_status FROM %s WHERE id=%%s" % m01.T_PROJECT, (failed_project,),
                    intent="前置确认：c1 已把该自建工程重置为 PENDING（SQL 独立快照）")
    expect(bool(row) and row[0]["process_status"] == "PENDING",
           "s09-c4 前置：c1 已执行且该工程现态 PENDING（接口测试设计 m01-s09-c4 params=c1 重置后的同一工程）→ 实际=%r" % (row,))
    status, body = _reprocess(api, failed_project)
    expect(status == 200 and (body or {}).get("code") == "1"
           and (body or {}).get("msg") == "仅失败状态可重新处理",
           "s09-c4：非 FAILED 状态重复调用被拒 code=\"1\" 且 msg 逐字＝仅失败状态可重新处理"
           "（契约 API-m01-07 幂等，接口测试设计 m01-s09-c4 预期）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, (body or {}).get("code"), (body or {}).get("msg")))
