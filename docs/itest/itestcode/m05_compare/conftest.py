# -*- coding: utf-8 -*-
"""m05 模块私有夹具：SQL 基线 helper＋重算工程探测（会话级一次，惰性实例化）。

前置来源口径：m05 唯一写入口＝/compare/run.do 重算（契约 §m05-07 先删后插，同源幂等再生），
本模块不造业务数据；P-run/P-empty 由 run.do 真实响应判定（非库表猜测）。
"""
import os
import sys

import pytest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from db_m05 import DbM05, probe_empty_project, probe_success_project  # noqa: E402


@pytest.fixture(scope="session")
def m05(db):
    """m05 SQL 基线读数面（独立基准，红线③）。"""
    return DbM05(db)


@pytest.fixture(scope="session")
def p_run(api, m05):
    """P-run：run.do 实测可得 SUCCESS 的工程（None＝库内无已匹配作业工程，场景按缺前置记因）。"""
    pid, _data = probe_success_project(api, m05)
    return pid


@pytest.fixture(scope="session")
def p_empty(api, m05):
    """P-empty：run.do 实测返回 EMPTY 的工程（t_sw_project 有行、无已匹配作业）。"""
    return probe_empty_project(api, m05)


@pytest.fixture(scope="session")
def detail_seed(api, m05, p_run):
    """明细查询类场景的种子事实：(工程ID, 明细总行数[SQL 基准])；行数取重算后 SQL 快照。"""
    if not p_run:
        return None
    return p_run, m05.detail_count(p_run)
