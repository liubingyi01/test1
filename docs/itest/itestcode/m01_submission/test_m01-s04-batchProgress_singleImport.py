# -*- coding: utf-8 -*-
"""m01-s04 批次进度查询·含非法批次（API-m01-03 POST /submission/batchProgress.do，query 通道；前置 API-m01-02）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s04-batchProgress_singleImport.html
数据源＝docs/itest/itestcases/_gen/m01.json（参数集逐行镜像 cases[]，ids 用 ASCII）。
红线②还原＝前置批次 ITEST_M01 自建，cleanup 夹具按记录批次号删除（文件行→工程行→批次行）。
"""
import pytest

import m01_common as m01
from common.api import is_ok
from common.db import query as sql_query
from common.expect import expect

pytestmark = pytest.mark.m01

XLSX = m01.xlsx_bytes()

# 参数集＝镜像设计数据源 cases[]（m01-s04-c1…c3）；c1 batchId＝本轮单工程导入返回的 batchId（运行时取前置）
CASES = [
    {"no": "c1", "batch_id": "@seed",
     "expect": "code=\"0\"，data.batchNo 与库内该批次行 batch_no 一致（SQL 基准），data.status=SUCCESS、"
               "data.percent=100、data.total=1、data.done=1、data.errorMsg 为空"},
    {"no": "c2", "batch_id": m01.NOT_EXIST_ID,
     "expect": "code=\"1\" 且 msg=批次不存在：ITEST_M01_NO_SUCH"},
    {"no": "c3", "batch_id": m01.BLANK,
     "expect": "code=\"1\" 且 msg=批次ID不能为空"},
]

_CREATED = {"batch_nos": []}


@pytest.fixture()
def cleanup_created(db):
    """红线②：前置批次跑后删除（t_sw_project_file→t_sw_project→t_sw_import_batch，还原）。"""
    yield
    m01.cleanup(db, _CREATED["batch_nos"])
    _CREATED["batch_nos"].clear()


@pytest.fixture()
def seed_batch(api):
    """前置（设计 step1）：单工程导入上传 1 个 xlsx，同步完成＝终态批次，记 batchId/batchNo。"""
    status, body = m01.import_single(api, [("ITEST_M01_110kV进度工程结算书.xlsx", XLSX)])
    expect(status == 200 and is_ok(body),
           "s04 前置：单工程导入建批次 code=\"0\"（接口测试设计 m01-s04 前置）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, (body or {}).get("code"), (body or {}).get("msg")))
    data = body["data"]
    _CREATED["batch_nos"].append(data.get("batchNo"))
    return data


@pytest.mark.parametrize("case", CASES, ids=["c1", "c2", "c3"])
def test_m01_s04_batchProgress(api, db, cleanup_created, seed_batch, case):
    """正向 c1 核终态进度包络与库内批次行一致；异常 c2/c3 核两条失败文案逐字。"""
    batch_id = seed_batch["batchId"] if case["batch_id"] == "@seed" else case["batch_id"]
    status, body = m01.query_post(api, "/submission/batchProgress.do", {"batchId": batch_id})
    code, msg, data = str((body or {}).get("code")), (body or {}).get("msg"), (body or {}).get("data")

    if case["no"] == "c1":
        expect(status == 200 and is_ok(body),
               "s04-c1：查本轮批次进度 code=\"0\"（接口测试设计 m01-s04-c1 预期）→ 实际 HTTP=%s code=%s msg=%s"
               % (status, code, msg))
        rows = sql_query(db, "SELECT batch_no FROM %s WHERE id=%%s" % m01.T_BATCH,
                         (batch_id,), intent="对账：读回批次行的批次号（SQL 基准）")
        expect(rows and data.get("batchNo") == rows[0]["batch_no"],
               "s04-c1：data.batchNo 与库内该批次行 batch_no 一致（接口测试设计 m01-s04-c1 预期①，SQL 基准）"
               "→ 接口=%s 库=%s" % (data.get("batchNo"), rows[0]["batch_no"] if rows else None))
        expect(data.get("status") == "SUCCESS" and int(data.get("percent")) == 100,
               "s04-c1：单工程导入同步完成＝data.status=SUCCESS 且 percent=100（接口测试设计 m01-s04-c1 预期②）"
               "→ 实际 status=%s percent=%s" % (data.get("status"), data.get("percent")))
        expect(int(data.get("total")) == 1 and int(data.get("done")) == 1,
               "s04-c1：单工程批次 total=1 且 done=1（接口测试设计 m01-s04-c1 预期③）→ 实际 total=%s done=%s"
               % (data.get("total"), data.get("done")))
        expect(data.get("errorMsg") in (None, ""),
               "s04-c1：终态成功批次 data.errorMsg 为空（接口测试设计 m01-s04-c1 预期④）→ 实际=%r" % data.get("errorMsg"))
    else:
        expect(status == 200 and code == "1",
               "s04-%s：非法批次走 HTTP 200＋code=\"1\" 包络（契约 API-m01-03 错误契约）→ 实际 HTTP=%s code=%s"
               % (case["no"], status, code))
        want = {"c2": "批次不存在：ITEST_M01_NO_SUCH", "c3": "批次ID不能为空"}[case["no"]]
        expect(msg == want, "s04-%s：msg=%s（接口测试设计 m01-s04-%s 预期）→ 实际 msg=%s"
               % (case["no"], want, case["no"], msg))
