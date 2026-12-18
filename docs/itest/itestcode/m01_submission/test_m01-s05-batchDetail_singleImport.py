# -*- coding: utf-8 -*-
"""m01-s05 批次明细三清单（API-m01-04 POST /submission/batchDetail.do，query 通道；前置 API-m01-02）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s05-batchDetail_singleImport.html
数据源＝docs/itest/itestcases/_gen/m01.json（参数集逐行镜像 cases[]，ids 用 ASCII）。
红线②还原＝前置批次 ITEST_M01 自建，cleanup 夹具按记录批次号删除（还原）。
"""
import pytest

import m01_common as m01
from common.api import is_ok
from common.db import query as sql_query
from common.expect import expect

pytestmark = pytest.mark.m01

XLSX = m01.xlsx_bytes()
# 前置上传组（设计 precondition）：同层级目录 ITEST_M01_明细甲 含「ITEST_M01_结算书.xlsx」＋「ITEST_M01_附件.bt1」
SEED_FILES = [("ITEST_M01_明细甲/ITEST_M01_结算书.xlsx", XLSX),
              ("ITEST_M01_明细甲/ITEST_M01_附件.bt1", m01.plain_bytes())]

CASES = [
    {"no": "c1", "batch_id": "@seed",
     "expect": "code=\"0\"，data.batch.batchNo=库内该批次 batch_no（SQL 基准）、data.batch.status=SUCCESS，"
               "data.projects 1 行 projectName=ITEST_M01_明细甲 且 batchId=本批次、fileCount=2，data.excludedFiles 为空数组，"
               "data.unrecognizedFiles 含 ITEST_M01_附件.bt1 且其 reason 为「不支持的格式」或「未识别出文件类型」之一"},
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
    """前置（设计 step1）：单工程导入上传同目录两文件（xlsx＋bt1），工程名取最小层级文件夹名。"""
    status, body = m01.import_single(api, SEED_FILES)
    expect(status == 200 and is_ok(body),
           "s05 前置：同目录两文件单工程导入 code=\"0\"（接口测试设计 m01-s05 前置）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, (body or {}).get("code"), (body or {}).get("msg")))
    data = body["data"]
    expect(data.get("projectName") == "ITEST_M01_明细甲",
           "s05 前置：data.projectName=ITEST_M01_明细甲（需求册 BR-005 取最小层级文件夹名）→ 实际=%s" % data.get("projectName"))
    _CREATED["batch_nos"].append(data.get("batchNo"))
    return data


@pytest.mark.parametrize("case", CASES, ids=["c1", "c2", "c3"])
def test_m01_s05_batchDetail(api, db, cleanup_created, seed_batch, case):
    """正向 c1 核批次头＋工程行＋排除/未识别两清单直出；异常 c2/c3 核失败文案。"""
    batch_id = seed_batch["batchId"] if case["batch_id"] == "@seed" else case["batch_id"]
    status, body = m01.query_post(api, "/submission/batchDetail.do", {"batchId": batch_id})
    code, msg, data = str((body or {}).get("code")), (body or {}).get("msg"), (body or {}).get("data")

    if case["no"] == "c1":
        expect(status == 200 and is_ok(body),
               "s05-c1：查本轮批次明细 code=\"0\"（接口测试设计 m01-s05-c1 预期）→ 实际 HTTP=%s code=%s msg=%s"
               % (status, code, msg))
        rows = sql_query(db, "SELECT batch_no FROM %s WHERE id=%%s" % m01.T_BATCH,
                         (batch_id,), intent="对账：读回批次行的批次号（SQL 基准）")
        expect(rows and (data.get("batch") or {}).get("batchNo") == rows[0]["batch_no"],
               "s05-c1：data.batch.batchNo=库内该批次 batch_no（接口测试设计 m01-s05-c1 预期①，SQL 基准）→ 实际=%s"
               % (data.get("batch") or {}).get("batchNo"))
        expect((data.get("batch") or {}).get("status") == "SUCCESS",
               "s05-c1：data.batch.status=SUCCESS（单工程导入同步终态，接口测试设计 m01-s05-c1 预期②）→ 实际=%s"
               % (data.get("batch") or {}).get("status"))
        projects = data.get("projects") or []
        expect(len(projects) == 1 and projects[0].get("projectName") == "ITEST_M01_明细甲"
               and projects[0].get("batchId") == batch_id and int(projects[0].get("fileCount")) == 2,
               "s05-c1：data.projects 1 行 projectName=ITEST_M01_明细甲 且 batchId=本批次、fileCount=2"
               "（接口测试设计 m01-s05-c1 预期③）→ 实际=%s" % projects)
        expect(data.get("excludedFiles") == [],
               "s05-c1：data.excludedFiles 为空数组＝建档阶段不做择一（接口测试设计 m01-s05-c1 预期④）→ 实际=%s"
               % data.get("excludedFiles"))
        unrec = {u.get("fileName"): u.get("reason") for u in (data.get("unrecognizedFiles") or [])}
        expect("ITEST_M01_附件.bt1" in unrec
               and unrec["ITEST_M01_附件.bt1"] in ("不支持的格式", "未识别出文件类型"),
               "s05-c1：unrecognizedFiles 含 ITEST_M01_附件.bt1 且 reason 为契约两分支之一（契约 API-m01-04 "
               "fileTypeSource=NONE／fileType=OTHER）→ 实际=%s" % unrec)
    else:
        expect(status == 200 and code == "1",
               "s05-%s：非法批次走 HTTP 200＋code=\"1\" 包络（契约 API-m01-04 错误契约）→ 实际 HTTP=%s code=%s"
               % (case["no"], status, code))
        want = {"c2": "批次不存在：ITEST_M01_NO_SUCH", "c3": "批次ID不能为空"}[case["no"]]
        expect(msg == want, "s05-%s：msg=%s（接口测试设计 m01-s05-%s 预期）→ 实际 msg=%s"
               % (case["no"], want, case["no"], msg))
