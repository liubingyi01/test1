# -*- coding: utf-8 -*-
"""m01-s03 单工程导入同名复用（API-m01-02 POST /submission/singleImport.do，BR-007）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s03-singleImport.html
数据源＝docs/itest/itestcases/_gen/m01.json（参数集镜像 cases[]＝1 行，重复违例点）。
红线②还原＝前置＋导入均 ITEST_M01 自建，cleanup 夹具按记录批次＋前缀清理（还原）。
"""
import pytest

import m01_common as m01
from common.api import is_ok
from common.db import query as sql_query
from common.expect import expect

pytestmark = pytest.mark.m01

XLSX = m01.xlsx_bytes()
SAME_NAME = "ITEST_M01_同名复用工程"                       # 接口测试设计 m01-s03-c1 projectName 取值
SAME_FILE = "ITEST_M01_同名复用工程结算书.xlsx"              # 同用例 files 取值

_CREATED = {"batch_nos": []}


@pytest.fixture()
def cleanup_created(db):
    """红线②：前置与导入自建行全部 ITEST_M01 前缀，用例结束清理（文件行→工程行→批次行）。"""
    yield
    m01.cleanup(db, _CREATED["batch_nos"])
    _CREATED["batch_nos"].clear()


@pytest.fixture()
def first_import(api):
    """前置（设计 precondition）：先经单工程导入建档同名工程 1 条，记 projectId1/batchNo1。"""
    status, body = m01.import_single(api, [(SAME_FILE, XLSX)], project_name=SAME_NAME)
    expect(status == 200 and is_ok(body),
           "s03 前置：单工程导入建档同名工程 code=\"0\"（接口测试设计 m01-s03 前置）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, (body or {}).get("code"), (body or {}).get("msg")))
    return body["data"]


def test_m01_s03_singleImport_duplicated(api, db, cleanup_created, first_import):
    """m01-s03-c1：同名再导入 duplicated=true、新建另一条并以导入批次区分，不修改既有行（BR-007）。"""
    rows_before = sql_query(db, "SELECT id, batch_no FROM %s WHERE project_name=%%s" % m01.T_PROJECT,
                            (SAME_NAME,), intent="对账：前置同名工程行数快照（SQL 基准）")
    expect(len(rows_before) == 1,
           "s03-c1：前置同名工程恰 1 行（接口测试设计 m01-s03 前置）→ 实际 %s 行" % len(rows_before))

    status, body = m01.import_single(api, [(SAME_FILE, XLSX)], project_name=SAME_NAME)
    code, msg, data = str((body or {}).get("code")), (body or {}).get("msg"), (body or {}).get("data")
    expect(status == 200 and is_ok(body),
           "s03-c1：同名再导入仍受理 code=\"0\"（接口测试设计 m01-s03-c1 预期）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, code, msg))
    expect(data.get("duplicated") is True,
           "s03-c1：data.duplicated=true（需求册 BR-007 同名不覆盖、标记复用）→ 实际=%s" % data.get("duplicated"))
    expect(data.get("projectId") != first_import["projectId"],
           "s03-c1：新行 projectId≠前置 projectId1（BR-007 新建一条，不修改既有行）→ 新=%s 旧=%s"
           % (data.get("projectId"), first_import["projectId"]))
    _CREATED["batch_nos"].append(data.get("batchNo"))

    rows = sql_query(db, "SELECT batch_no FROM %s WHERE project_name=%%s" % m01.T_PROJECT,
                     (SAME_NAME,), intent="对账：导入后同名工程行数与批次分布（SQL 基准）")
    expect(len(rows) == 2,
           "s03-c1：该名称 t_sw_project 行数由 1 变 2（接口测试设计 m01-s03-c1 预期①）→ 实际 %s 行" % len(rows))
    batch_nos = {r["batch_no"] for r in rows}
    expect(len(batch_nos) == 2,
           "s03-c1：两行 batch_no 不同＝以导入批次区分（接口测试设计 m01-s03-c1 预期②）→ 实际=%s" % sorted(batch_nos))
