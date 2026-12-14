# -*- coding: utf-8 -*-
"""m01-s02 单工程导入建档（API-m01-02 POST /submission/singleImport.do，multipart）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s02-singleImport.html
数据源＝docs/itest/itestcases/_gen/m01.json（参数集逐行镜像 cases[]，ids 用 ASCII）。
红线②还原＝ITEST_M01 前缀自建＋cleanup 夹具（文件行→工程行→批次行）。
"""
import pytest

import m01_common as m01
from common.api import is_ok
from common.db import query as sql_query
from common.expect import expect

pytestmark = pytest.mark.m01

XLSX = m01.xlsx_bytes()
NAME_201 = "工" * 201          # 接口测试设计 m01-s02-c2：201 字工程名串（『工』重复 201 次）
FILE_A = "ITEST_M01_110kV测试工程结算书.xlsx"

CASES = [
    {"no": "c1", "files": [(FILE_A, XLSX)], "project_name": "",
     "expect": "code=\"0\"，data.projectId 非空、data.projectName=文件名主干（BR-005）、data.voltageLevel=110kV"
               "（BR-006）、data.duplicated=false、data.excludedFiles 为空数组、data.costFileType=null，"
               "且落库 PENDING 工程 1 行＋SINGLE 批次 1 行 status=SUCCESS"},
    {"no": "c2", "files": [(FILE_A, XLSX)], "project_name": NAME_201,
     "expect": "code=\"1\" 且 msg=工程名称长度不能超过 200，t_sw_project 行数与调用前一致"},
    {"no": "c3", "files": [("ITEST_M01_甲/x1.xlsx", XLSX), ("ITEST_M01_乙/x2.xlsx", XLSX)],
     "project_name": None,
     "expect": "code=\"1\" 且 msg=多个工程请使用『批量导入』（单工程导入只允许同一最小层级），t_sw_project 行数与调用前一致"},
]

_CREATED = {"batch_nos": []}


@pytest.fixture()
def cleanup_created(db):
    """红线②：本文件写场景全部 ITEST_M01 自建，用例结束按记录批次＋前缀清理（还原）。"""
    yield
    m01.cleanup(db, _CREATED["batch_nos"])
    _CREATED["batch_nos"].clear()


@pytest.mark.parametrize("case", CASES, ids=["c1", "c2", "c3"])
def test_m01_s02_singleImport(api, db, cleanup_created, case):
    """正向 c1 核同步建档包络＋双表落库；异常 c2/c5 违例点各一（超长／多父目录）。"""
    before = m01.project_count(db)
    fields = {} if case["project_name"] is None else {"projectName": case["project_name"]}
    status, body = m01.mp_post(api, "/submission/singleImport.do", fields=fields, files=case["files"])
    code, msg, data = str((body or {}).get("code")), (body or {}).get("msg"), (body or {}).get("data")

    if case["no"] == "c1":
        expect(status == 200 and is_ok(body),
               "s02-c1：单工程导入 1 个文件 code=\"0\"（接口测试设计 m01-s02-c1 预期）→ 实际 HTTP=%s code=%s msg=%s"
               % (status, code, msg))
        expect(bool(data.get("projectId")),
               "s02-c1：data.projectId 非空（接口测试设计 m01-s02-c1 预期①）→ 实际=%s" % data.get("projectId"))
        expect(data.get("projectName") == FILE_A[: -len(".xlsx")],
               "s02-c1：data.projectName=文件名主干（需求册 BR-005 名称推导）→ 实际=%s" % data.get("projectName"))
        expect(data.get("voltageLevel") == "110kV",
               "s02-c1：data.voltageLevel=110kV（需求册 BR-006 {数值}kV 推导）→ 实际=%s" % data.get("voltageLevel"))
        expect(data.get("duplicated") is False and data.get("excludedFiles") == [] and data.get("costFileType") is None,
               "s02-c1：duplicated=false、excludedFiles=[]、costFileType=null（契约 API-m01-02 响应字段）→ 实际=%s"
               % {k: data.get(k) for k in ("duplicated", "excludedFiles", "costFileType")})
        _CREATED["batch_nos"].append(data.get("batchNo"))
        proj = sql_query(db, "SELECT process_status FROM %s WHERE id=%%s" % m01.T_PROJECT,
                         (data["projectId"],), intent="对账：读回新建工程行处理状态（SQL 基准）")
        expect(proj and proj[0]["process_status"] == "PENDING",
               "s02-c1：新建工程落库 process_status=PENDING（接口测试设计 m01-s02-c1 预期②）→ 实际=%s"
               % (proj[0]["process_status"] if proj else None))
        batch = sql_query(db, "SELECT import_type, status FROM %s WHERE batch_no=%%s" % m01.T_BATCH,
                          (data.get("batchNo"),), intent="对账：读回单工程导入批次行类型与状态（SQL 基准）")
        expect(batch and batch[0]["import_type"] == "SINGLE" and batch[0]["status"] == "SUCCESS",
               "s02-c1：批次行 import_type=SINGLE 且同步终态 status=SUCCESS（接口测试设计 m01-s02-c1 预期③）→ 实际=%s"
               % (batch[0] if batch else None))
    else:
        expect(status == 200 and code == "1",
               "s02-%s：业务拒绝走 HTTP 200＋code=\"1\" 包络（契约 API-m01-02 错误契约）→ 实际 HTTP=%s code=%s"
               % (case["no"], status, code))
        want = {"c2": "工程名称长度不能超过 200", "c3": "多个工程请使用『批量导入』"}[case["no"]]
        expect(msg == want, "s02-%s：msg=%s（接口测试设计 m01-s02-%s 预期）→ 实际 msg=%s"
               % (case["no"], want, case["no"], msg))
        after = m01.project_count(db)
        expect(after == before,
               "s02-%s：拒绝后 t_sw_project 行数与调用前一致＝%s（SQL 快照基准）→ 实际=%s" % (case["no"], before, after))
