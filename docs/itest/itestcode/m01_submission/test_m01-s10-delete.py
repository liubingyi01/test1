# -*- coding: utf-8 -*-
"""m01-s10 删除工程级联与幂等（API-m01-09 POST /submission/project/delete.do，JSON）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s10-delete.html
数据源＝docs/itest/itestcases/_gen/m01.json（3 条用例镜像 cases[] c1…c3，逐用例预期逐行照抄）。
红线②还原＝自建工程即正向删除对象（删除即还原）；每条用例经单工程导入新建自有工程，
模块结束 cleanup 夹具兜底清理残留工程/文件行与批次行。异常腿无库内变化。
框架删除外壳的失败形态本仓无源码，不设失败文案腿（设计 note）；断言只核 HTTP 200 与两表行数。
"""
import pytest

import m01_common as m01
from common.api import is_ok
from common.db import query as sql_query
from common.expect import expect

pytestmark = pytest.mark.m01

XLSX = m01.xlsx_bytes()
DELETE = "/submission/project/delete.do"
SEED_NAME = "ITEST_M01_s10级联删除工程"
SEED_FILE = "ITEST_M01_s10级联删除工程结算书.xlsx"

# 参数镜像（设计 cases[] params）：c1 id=自建工程 id；c2 id=已删除工程的同一 id（重复删除）；c3 id=空串
_CREATED = {"batch_nos": []}


@pytest.fixture(scope="module")
def m01_module_cleanup(db):
    """红线②：模块级兜底收尾，删除残留的自建工程/文件与批次行（正向删除后通常已无残留）。"""
    yield
    m01.cleanup(db, _CREATED["batch_nos"])
    _CREATED["batch_nos"].clear()


@pytest.fixture()
def fresh_project(api, m01_module_cleanup):
    """前置（设计 precondition）：单工程导入自建工程 1 条（其 project_id 下挂 ≥1 行文件记录）。"""
    st, body = m01.import_single(api, [(SEED_FILE, XLSX)], project_name=SEED_NAME)
    expect(st == 200 and is_ok(body),
           "s10 前置：建档工程 code=\"0\"（接口测试设计 m01-s10 前置）→ 实际 HTTP=%s code=%s msg=%s"
           % (st, (body or {}).get("code"), (body or {}).get("msg")))
    data = body["data"]
    _CREATED["batch_nos"].append(data.get("batchNo"))
    return data


def _n_project(db, project_id):
    return int(sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE id=%%s" % m01.T_PROJECT, (project_id,),
                         intent="对账：t_sw_project 按工程 id 行数（SQL 独立快照）")[0]["n"])


def _n_files(db, project_id):
    return int(sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE project_id=%%s" % m01.T_FILE, (project_id,),
                         intent="对账：t_sw_project_file 按 project_id 行数（SQL 独立快照）")[0]["n"])


def test_m01_s10_c1_delete_cascade(api, db, fresh_project):
    """c1 自建工程 id：HTTP200 且 code="0"；删除后工程表该 id 行数=0、文件表该 project_id 行数=0（级联）。"""
    pid = fresh_project["projectId"]
    n_p0 = _n_project(db, pid)
    n_f0 = _n_files(db, pid)
    expect(n_p0 == 1 and n_f0 >= 1,
           "s10-c1 删除前 SQL 快照基准：工程 1 行、文件 ≥1 行（接口测试设计 m01-s10-c1 前置）→ 实际 工程=%s 文件=%s"
           % (n_p0, n_f0))
    status, body = api.post_do(DELETE, {"id": pid})
    expect(status == 200 and is_ok(body),
           "s10-c1：删除 code=\"0\"（框架外壳 data=null 不断言，接口测试设计 m01-s10-c1 预期）"
           "→ 实际 HTTP=%s code=%s msg=%s" % (status, (body or {}).get("code"), (body or {}).get("msg")))
    n_p1 = _n_project(db, pid)
    n_f1 = _n_files(db, pid)
    expect(n_p1 == 0 and n_f1 == 0,
           "s10-c1：删除后 t_sw_project 该 id 行数=0 且 t_sw_project_file 该 project_id 行数=0"
           "＝应用层级联清理（DDL 无外键，契约 API-m01-09，SQL 快照对账）→ 实际 工程=%s 文件=%s" % (n_p1, n_f1))


def test_m01_s10_c2_repeat_delete(api, db, fresh_project):
    """c2 重复删除同一 id：第二次仍 HTTP200，两表该工程行数仍=0（影响 0 行、无副作用）。"""
    pid = fresh_project["projectId"]
    st1, _b1 = api.post_do(DELETE, {"id": pid})
    expect(st1 == 200,
           "s10-c2 前置：首次删除该自建工程 HTTP 200（构造『已删除 id』，接口测试设计 m01-s10-c2 params）")
    status, _body = api.post_do(DELETE, {"id": pid})
    expect(status == 200,
           "s10-c2：重复删除同一 id 仍 HTTP 200（框架外壳，失败文案不设腿＝设计 note）→ 实际 HTTP=%s" % status)
    n_p = _n_project(db, pid)
    n_f = _n_files(db, pid)
    expect(n_p == 0 and n_f == 0,
           "s10-c2：第二次删除影响 0 行＝两表该工程行数仍=0 无副作用（契约 API-m01-09，SQL 快照对账）"
           "→ 实际 工程=%s 文件=%s" % (n_p, n_f))


def test_m01_s10_c3_blank_id_no_side_effect(api, db):
    """c3 id=空串：HTTP200 静默；t_sw_project 总行数与调用前一致、ITEST_M01 前缀行数不减少（无副作用）。"""
    n_all0 = int(sql_query(db, "SELECT COUNT(*) AS n FROM %s" % m01.T_PROJECT, (),
                           intent="对账：删除调用前工程表总行数（SQL 快照基准）")[0]["n"])
    n_pre0 = int(sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE project_name LIKE %%s" % m01.T_PROJECT,
                           (m01.PROJECT_LIKE,), intent="对账：调用前 ITEST_M01 前缀工程行数（SQL 快照基准）")[0]["n"])
    status, _body = api.post_do(DELETE, {"id": ""})
    expect(status == 200,
           "s10-c3：空 id 删除仍 HTTP 200（空 id 静默直接返回＝契约 API-m01-09，接口测试设计 m01-s10-c3 预期）→ 实际 HTTP=%s" % status)
    n_all1 = int(sql_query(db, "SELECT COUNT(*) AS n FROM %s" % m01.T_PROJECT, (),
                           intent="对账：删除调用后工程表总行数（SQL 快照对账）")[0]["n"])
    n_pre1 = int(sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE project_name LIKE %%s" % m01.T_PROJECT,
                           (m01.PROJECT_LIKE,), intent="对账：调用后 ITEST_M01 前缀工程行数（SQL 快照对账）")[0]["n"])
    expect(n_all1 == n_all0,
           "s10-c3：空 id 不触发删除＝t_sw_project 总行数与调用前一致（SQL 快照基准 %s）→ 调用后=%s" % (n_all0, n_all1))
    expect(n_pre1 >= n_pre0,
           "s10-c3：ITEST_M01 前缀工程行数不减少＝本调用无删除副作用（SQL 快照基准 %s）→ 调用后=%s" % (n_pre0, n_pre1))
