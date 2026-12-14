# -*- coding: utf-8 -*-
"""m01-s01 批量导入送审资料（API-m01-01 POST /submission/batchImport.do，multipart）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s01-batchImport.html
数据源＝docs/itest/itestcases/_gen/m01.json（参数集逐行镜像 cases[]，ids 用 ASCII）。
红线②还原＝ITEST_M01 隔离前缀自建＋cleanup 夹具按记录 batch_no 删批次行、按前缀删工程/文件行。
"""
import pytest

import m01_common as m01
from common.api import is_ok
from common.db import query as sql_query
from common.expect import expect

pytestmark = pytest.mark.m01

XLSX = m01.xlsx_bytes()

# 参数集＝镜像设计数据源 cases[]（m01-s01-c1…c5），禁扫目录凑用例
CASES = [
    {"no": "c1", "files": [("ITEST_M01_110kV工程结算书.xlsx", XLSX)],
     "remark": "接口测试批量导入",
     "expect": "code=\"0\"，data.acceptedFiles=1、data.status=RUNNING、data.batchNo 长度=20、"
               "data.message=已受理 1 个文件，正在后台解析，且 t_sw_import_batch 落库 1 行 import_type=BATCH"},
    {"no": "c2", "files": [("ITEST_M01_110kV工程结算书.xlsx", XLSX)],
     "remark": "测" * 100,
     "expect": "code=\"0\" 且 data.acceptedFiles=1（DDL remark varchar(100) 上界通过），"
               "t_sw_import_batch.remark 长度=100"},
    {"no": "c3", "files": [("ITEST_M01_note.txt", m01.plain_bytes())],
     "remark": None,
     "expect": "code=\"1\" 且 msg=不支持的文件格式: ITEST_M01_note.txt（txt 在白名单 9 种扩展名之外），"
               "t_sw_import_batch 行数与调用前一致"},
    {"no": "c4", "files": [], "remark": "接口测试空文件列表",
     "expect": "code=\"1\" 且 msg=请选择要导入的送审资料，t_sw_import_batch 行数与调用前一致"},
    {"no": "c5", "files": [("ITEST_M01_110kV工程结算书.xlsx", XLSX)],
     "remark": "测" * 101,
     "expect": "code=\"1\" 且 msg=导入说明长度不能超过 100，t_sw_import_batch 行数与调用前一致"},
]

_CREATED = {"batch_nos": []}


@pytest.fixture()
def cleanup_created(db):
    """红线②：本文件写场景全部 ITEST_M01 自建，用例结束按记录批次＋前缀清理（先文件行→工程行→批次行）。"""
    yield
    m01.cleanup(db, _CREATED["batch_nos"])
    _CREATED["batch_nos"].clear()


def _post(api, case):
    fields = {} if case["remark"] is None else {"remark": case["remark"]}
    return m01.mp_post(api, "/submission/batchImport.do", fields=fields, files=case["files"])


@pytest.mark.parametrize("case", CASES, ids=["c1", "c2", "c3", "c4", "c5"])
def test_m01_s01_batchImport(api, db, cleanup_created, case):
    """一用例＝设计数据源一行：正向 c1/c2 核受理包络＋落库，异常 c3/c4/c5 核失败文案＋批次表行数不变。"""
    before = m01.batch_count(db)
    status, body = _post(api, case)
    code, msg, data = str((body or {}).get("code")), (body or {}).get("msg"), (body or {}).get("data")

    if case["no"] == "c1":
        expect(status == 200 and is_ok(body),
               "s01-c1：批量导入 1 个 xlsx code=\"0\"（接口测试设计 m01-s01-c1 预期）→ 实际 HTTP=%s code=%s msg=%s"
               % (status, code, msg))
        expect(int(data["acceptedFiles"]) == 1 and data["status"] == "RUNNING",
               "s01-c1：data.acceptedFiles=1 且 data.status=RUNNING（接口测试设计 m01-s01-c1 预期①）"
               "→ 实际 acceptedFiles=%s status=%s" % (data["acceptedFiles"], data["status"]))
        expect(len(str(data["batchNo"])) == 20,
               "s01-c1：data.batchNo 长度=20＝yyyyMMddHHmmss+6随机（契约 API-m01-01 批次号构成）→ 实际=%s" % data["batchNo"])
        expect(data["message"] == "已受理 1 个文件，正在后台解析",
               "s01-c1：data.message=已受理 1 个文件，正在后台解析（契约 API-m01-01 受理文案）→ 实际=%s" % data["message"])
        rows = sql_query(db, "SELECT batch_no, import_type FROM %s WHERE batch_no=%%s" % m01.T_BATCH,
                         (data["batchNo"],), intent="对账：按受理批次号查导入批次落库行（SQL 基准）")
        _CREATED["batch_nos"].append(data["batchNo"])
        expect(len(rows) == 1 and rows[0]["import_type"] == "BATCH",
               "s01-c1：t_sw_import_batch 按该批次号落库 1 行且 import_type=BATCH（接口测试设计 m01-s01-c1 预期②）"
               "→ 实际=%s" % rows)
    elif case["no"] == "c2":
        expect(status == 200 and is_ok(body),
               "s01-c2：remark 取 100 字上界 code=\"0\"（表结构 t_sw_import_batch.remark varchar(100)）→ 实际 code=%s msg=%s"
               % (code, msg))
        expect(int(data["acceptedFiles"]) == 1,
               "s01-c2：data.acceptedFiles=1（接口测试设计 m01-s01-c2 预期）→ 实际=%s" % data["acceptedFiles"])
        _CREATED["batch_nos"].append(data["batchNo"])
        rows = sql_query(db, "SELECT CHAR_LENGTH(remark) AS n FROM %s WHERE batch_no=%%s" % m01.T_BATCH,
                         (data["batchNo"],), intent="对账：读回批次行 remark 长度（SQL 基准）")
        expect(rows and int(rows[0]["n"]) == 100,
               "s01-c2：t_sw_import_batch.remark 长度=100（DDL varchar(100) 上界通过，SQL 基准）→ 实际=%s"
               % (rows[0]["n"] if rows else None))
    else:
        expect(status == 200 and code == "1",
               "s01-%s：业务拒绝走 HTTP 200＋code=\"1\" 包络（契约 API-m01-01 错误契约）→ 实际 HTTP=%s code=%s"
               % (case["no"], status, code))
        want = {"c3": "不支持的文件格式: ITEST_M01_note.txt",
                "c4": "请选择要导入的送审资料",
                "c5": "导入说明长度不能超过 100"}[case["no"]]
        expect(msg == want, "s01-%s：msg=%s（接口测试设计 m01-s01-%s 预期）→ 实际 msg=%s" % (case["no"], want, case["no"], msg))
        after = m01.batch_count(db)
        expect(after == before,
               "s01-%s：拒绝后 t_sw_import_batch 行数与调用前一致＝%s（SQL 快照基准）→ 实际=%s" % (case["no"], before, after))
