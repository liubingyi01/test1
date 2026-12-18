# -*- coding: utf-8 -*-
"""m03 模块私夹具：业务实值注入（运行期环境变量）＋读接口场景的"已重算"前置。

数据前置口径＝接口测试设计 `docs/itest/itestcases/_gen/m03.json` 各场景 precondition 原文；
实值缺项＝逐条记因 skip（缺陷 test-m03-02：测试数据构建.md／全局数据.md 不在盘，禁猜补实值），
服务与登录不可用＝由套件根 conftest 闸门1终止会话，不在本件降级。
"""
import os
import sys

import pytest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import api_m03  # noqa: E402
from common.expect import expect  # noqa: E402

MISSING_NOTE = ("缺运行期实值 %s＝测试数据未登记（docs/itest/测试文档/测试数据构建.md 不在盘，"
                "缺陷 docs/itest/bug/LARI-4-8mod/test-m03-02.md），禁凭业务常识猜补")


@pytest.fixture(scope="session")
def pid():
    """在册工程 ID（设计件 data 段 ${BWTEST_PROJECT_ID}）。"""
    val = api_m03.env("BWTEST_PROJECT_ID")
    if not val:
        pytest.skip(MISSING_NOTE % "BWTEST_PROJECT_ID")
    return val


@pytest.fixture(scope="session")
def quota_code(pid, db):
    """该工程一条真实定额编码（load.do sourceCode 等值过滤取样；优先环境变量，否则取库内真值）。"""
    val = api_m03.env("BWTEST_QUOTA_CODE")
    if val:
        return val
    import db_m03
    val = db_m03.quota_code_one(db, pid)
    if not val:
        pytest.skip("该工程 t_sw_job_match 无带定额编码的落库行＝前置数据不足（缺陷 test-m03-02 记因）")
    return val


@pytest.fixture(scope="session")
def std_job_code(db):
    """标准作业条目库一条真实 job_code（只读预置数据 docs/sql/03-init-data.sql）。"""
    val = api_m03.env("BWTEST_JOB_CODE")
    if val:
        return val
    import db_m03
    val = db_m03.std_job_code_one(db)
    if not val:
        pytest.skip("t_sw_std_job_ref 无预置条目＝前置数据不足（缺陷 test-m03-02 记因）")
    return val


@pytest.fixture(scope="session")
def std_job_id(db):
    """标准作业条目库一条真实主键（设计件 ${BWTEST_JOB_ID}；s11 删除/编辑/更新拒绝族取样）。"""
    val = api_m03.env("BWTEST_JOB_ID")
    if val:
        return val
    import db_m03
    val = db_m03.std_job_id_one(db)
    if not val:
        pytest.skip("t_sw_std_job_ref 无预置条目＝前置数据不足（缺陷 test-m03-02 记因）")
    return val


@pytest.fixture(scope="session")
def std_quota_code(db):
    """标准作业条目库一条真实 quota_code（BR-002 一码多条目侧取样）。"""
    val = api_m03.env("BWTEST_JOB_CODE") and api_m03.env("BWTEST_QUOTA_CODE")
    if val:
        return api_m03.env("BWTEST_QUOTA_CODE")
    import db_m03
    val = db_m03.std_job_quota_code_one(db)
    if not val:
        pytest.skip("t_sw_std_job_ref.quota_code 全空＝前置数据不足（缺陷 test-m03-02 记因）")
    return val


@pytest.fixture(scope="session")
def match_base(pid, api, db):
    """读接口场景公共前置：对工程跑一次 mode=ALL 重算，返回该工程落库行数（库内基准）。

    重算＝本模块唯一写入口，写入按 project_id 先删后插且幂等（SwJobMatchAppService.java:258、:231）；
    会话收尾由 match_converge 再跑一次使落库回到收敛态（还原口径，禁手工清理）。
    """
    import db_m03

    status, body = api.post_do(api_m03.url_with("API-m03-07", projectId=pid, mode="ALL"), {})
    expect(status == 200 and api_m03.code_of(body) == "0",
           '前置重算应成功（基准＝契约表 API-m03-07 成功包络 code="0"）'
           "→ 实际 HTTP=%s code=%s msg=%s" % (status, api_m03.code_of(body), (body or {}).get("msg")))
    return {"rows": db_m03.match_rows(db, pid)}


@pytest.fixture(scope="session", autouse=True)
def match_converge(api):
    """会话收尾还原：末了再跑一次 mode=ALL，使 t_sw_job_match 回到收敛态（重算幂等＝还原手段）。"""
    yield
    pid_val = api_m03.env("BWTEST_PROJECT_ID")
    if pid_val:
        api.post_do(api_m03.url_with("API-m03-07", projectId=pid_val, mode="ALL"), {})
