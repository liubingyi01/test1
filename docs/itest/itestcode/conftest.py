# -*- coding: utf-8 -*-
"""套件级 conftest：sys.path 注入、闸门1登录探针、api/db 会话夹具。

按工程口径：预检不过禁止把整批 skip 当执行结果，故登录/探针失败终止会话；
探针与连通性类闸门 fail-fast 前至少重试一次（防单次网络抖动/服务瞬重启误杀整批，§2.14），
登录本身失败（凭证级缺口）允许直接终止。
"""
import glob
import os
import sys
import time

import pytest

SUITE_ROOT = os.path.dirname(os.path.abspath(__file__))
if SUITE_ROOT not in sys.path:
    sys.path.insert(0, SUITE_ROOT)

import config  # noqa: E402
from common import trace  # noqa: E402
from common.api import Api  # noqa: E402
from common.db import LoggedConnection  # noqa: E402
from skills.ssm.ssm_login import ssm_login  # noqa: E402


def pytest_configure(config):  # noqa: F811 - pytest 按参数名注入，函数内不引用同名 config 模块
    """超限响应体全文目录（§2.15）＝留痕日志所在运行目录下的 `response<日期>-<次数>`；
    次数＝当日第几次真实执行（按运行目录名排序取序号）。无 `--log-file`（手工跑 pytest）时落 `.scratch/`。"""
    log_file = config.getoption("log_file", None) or ""
    base = os.path.dirname(os.path.abspath(log_file)) if log_file else os.path.join(SUITE_ROOT, ".scratch")
    name = os.path.basename(base)
    date = name[:8] if name[:8].isdigit() else time.strftime("%Y%m%d")
    if log_file:
        runs = sorted(os.path.basename(p) for p in glob.glob(os.path.join(os.path.dirname(base), "%s-*" % date))
                      if os.path.isdir(p))
        seq = runs.index(name) + 1 if name in runs else len(runs) + 1
    else:
        seq = len(glob.glob(os.path.join(base, "response%s-*" % date))) + 1
    trace.set_body_dir(os.path.join(base, "response%s-%02d" % (date, seq)))


@pytest.fixture(autouse=True)
def _trace_current_test(request):
    """执行留痕：为当前用例注入 nodeid 上下文，之后 api/db/夹具的 INFO 留痕均带用例归属。"""
    trace.set_current_test(request.node.nodeid)
    trace.log.info("[留痕] 用例开始 %s", request.node.nodeid)
    yield
    trace.set_current_test(None)


@pytest.fixture(scope="session")
def token():
    """闸门1：SSM 登录 + 只读探针（端点取自 config.PROBE_PATH，200 且 code==0），重试后仍失败则终止会话。"""
    try:
        tk = ssm_login()
    except Exception as exc:  # noqa: BLE001
        pytest.exit(f"闸门1失败：SSM 登录不可用：{exc}", returncode=2)
    api = Api(tk)
    last_err = None
    for attempt in range(2):  # 首次＋重试一次，防单次抖动误杀全批（§2.14）
        try:
            status, body = api.probe()
            if status == 200 and str((body or {}).get("code")) == "0":
                break
            last_err = f"探针 {config.PROBE_PATH} 非 200/code==0：{status} {body}"
        except Exception as exc:  # noqa: BLE001
            last_err = f"探针请求异常：{exc}"
        if attempt == 0:
            time.sleep(3)
    else:
        pytest.exit(f"闸门1失败（重试后仍不可用）：{last_err}", returncode=2)
    return tk


@pytest.fixture(scope="session")
def api(token):
    return Api(token)


@pytest.fixture(scope="session")
def anon_api():
    """匿名客户端（无 bwTicket）：s16 鉴权守卫场景使用。"""
    return Api(None)


@pytest.fixture(scope="session")
def db():
    import pymysql
    conn = None
    last_err = None
    for attempt in range(2):  # 连通性闸门同样重试一次（§2.14）
        try:
            conn = pymysql.connect(host=config.DB_HOST, port=config.DB_PORT, user=config.DB_USER,
                                   password=config.DB_PASSWORD, database=config.DB_NAME,
                                   charset="utf8mb4", connect_timeout=10, autocommit=True,
                                   cursorclass=pymysql.cursors.DictCursor)
            break
        except Exception as exc:  # noqa: BLE001
            last_err = exc
            if attempt == 0:
                time.sleep(3)
    if conn is None:
        pytest.exit(f"闸门1失败（重试后仍不可用）：测试库直连（{config.DB_HOST}:{config.DB_PORT}/{config.DB_NAME}）：{last_err}",
                    returncode=2)
    yield LoggedConnection(conn)  # 只读日志代理：SQL 逐条 INFO 落 log_file，行为不变
    conn.close()
