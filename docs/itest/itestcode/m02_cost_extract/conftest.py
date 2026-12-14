# -*- coding: utf-8 -*-
"""m02 模块私夹具：业务实值注入（运行期环境变量／库内取样）＋读接口场景的"已重算"前置。

数据前置口径＝接口测试设计 `docs/itest/itestcases/_gen/m02.json` 各场景 precondition 原文；
实值缺项＝逐条记因 skip（缺陷 test-m03-02：测试数据构建.md／全局数据.md 不在盘，禁猜补实值），
服务与登录不可用＝由套件根 conftest 闸门1终止会话，不在本件降级。

写面唯一入口＝`/extract/run.do`（按 project_id 先删后插且幂等）：本件的 `run_base` 前置与
`run_converge` 会话收尾还原均走接口自身，禁手工 DELETE（设计件 overview.notes ③）。
"""
import os
import sys

import pytest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import api_m02  # noqa: E402
import db_m02  # noqa: E402
from common.expect import expect  # noqa: E402

MISSING_NOTE = ("缺运行期实值 %s＝测试数据未登记（docs/itest/测试文档/测试数据构建.md 不在盘，"
                "缺陷 docs/itest/bug/LARI-4-8mod/test-m03-02.md），禁凭业务常识猜补")


def _keyword_of(text, take=6):
    """取样串的安全化：去掉 LIKE 通配符后取前 take 个字符，保证是原值的真子串。"""
    cleaned = "".join(ch for ch in (text or "") if ch not in "%_\\").strip()
    return cleaned[:take] or None


@pytest.fixture(scope="session")
def pid():
    """在册工程 ID（设计件 data 段 ${BWTEST_PROJECT_ID}）。"""
    val = api_m02.env("BWTEST_PROJECT_ID")
    if not val:
        pytest.skip(MISSING_NOTE % "BWTEST_PROJECT_ID")
    return val


@pytest.fixture(scope="session")
def pid2(pid, db):
    """第二个在册工程 ID（s02-c03／s08-c02 工程隔离对照 ${BWTEST_PROJECT_ID_2}；缺则库内取样）。"""
    val = api_m02.env("BWTEST_PROJECT_ID_2")
    if val and val != pid:
        return val
    both = [p for p in set(db_m02.projects_with_quota(db)) & set(db_m02.projects_with_proposal(db))
            if p != pid]
    if not both:
        pytest.skip("库内只有单一落库工程＝缺第二工程前置（缺陷 test-m03-02 记因），无法核对工程隔离")
    return both[0]


@pytest.fixture(scope="session")
def quota_code(pid, db):
    """该工程一条真实定额编码（quota/load.do quotaCode 等值过滤取样）。"""
    val = api_m02.env("BWTEST_QUOTA_CODE")
    if val:
        return val
    val = db_m02.quota_code_one(db, pid)
    if not val:
        pytest.skip("该工程 t_sw_quota_item 无带定额编码的落库行＝前置数据不足（缺陷 test-m03-02 记因）")
    return val


@pytest.fixture(scope="session")
def item_keyword(pid, db):
    """该工程一条真实项目名称的安全子串（itemName 模糊过滤取样 ${BWTEST_ITEM_KEYWORD}）。"""
    val = api_m02.env("BWTEST_ITEM_KEYWORD")
    if val:
        return val
    val = _keyword_of(db_m02.quota_item_name_one(db, pid))
    if not val:
        pytest.skip("该工程 t_sw_quota_item.item_name 全空＝前置数据不足（缺陷 test-m03-02 记因）")
    return val


@pytest.fixture(scope="session")
def row_no(pid, db):
    """该工程一个真实原表行号（quota/load.do rowNo 等值过滤取样）。"""
    val = db_m02.quota_row_no_one(db, pid)
    if val is None:
        pytest.skip("该工程 t_sw_quota_item.row_no 全空＝前置数据不足（缺陷 test-m03-02 记因）")
    return val


@pytest.fixture(scope="session")
def work_item(pid, db):
    """该工程一条真实工作事项的安全子串（proposal/load.do workItem 模糊过滤取样）。"""
    val = api_m02.env("BWTEST_WORK_ITEM")
    if val:
        return val
    val = _keyword_of(db_m02.proposal_work_item_one(db, pid))
    if not val:
        pytest.skip("该工程 t_sw_proposal_item.work_item 全空＝前置数据不足（缺陷 test-m03-02 记因）")
    return val


@pytest.fixture(scope="session")
def source_file_id(pid, db):
    """该工程一个真实来源文件 ID（proposal/load.do sourceFileId 等值过滤取样）。"""
    val = api_m02.env("BWTEST_SOURCE_FILE_ID")
    if val:
        return val
    val = db_m02.proposal_source_file_id_one(db, pid)
    if not val:
        pytest.skip("该工程 t_sw_proposal_item.source_file_id 全空＝前置数据不足（缺陷 test-m03-02 记因）")
    return val


@pytest.fixture(scope="session")
def run_base(api, pid):
    """只读场景公共前置：对工程跑一次 mode=ALL 重算，返回回执三计数（读接口断言的落库前置）。

    重算＝本模块唯一写入口（设计件 overview.notes ③），按 project_id 先删后插且幂等；
    会话收尾由 run_converge 再跑一次使落库回到收敛态（还原口径，禁手工清理）。
    """
    status, body = api.post_do(api_m02.url_with("API-m02-01", projectId=pid, mode="ALL"), {})
    expect(status == 200 and api_m02.code_of(body) == "0",
           '前置重算应成功（基准＝契约表 API-m02-01 成功包络 code="0"）'
           "→ 实际 HTTP=%s code=%s msg=%s" % (status, api_m02.code_of(body), api_m02.msg_of(body)))
    data = api_m02.data_of(body) or {}
    return {"quotaRowCount": data.get("quotaRowCount"), "proposalRowCount": data.get("proposalRowCount"),
            "unmatchedCodeCount": data.get("unmatchedCodeCount")}


@pytest.fixture(scope="session", autouse=True)
def run_converge(api):
    """会话收尾还原：末了再跑一次 mode=ALL，使两表回到收敛态（重算幂等＝还原手段）。"""
    yield
    pid_val = api_m02.env("BWTEST_PROJECT_ID")
    if pid_val:
        api.post_do(api_m02.url_with("API-m02-01", projectId=pid_val, mode="ALL"), {})
