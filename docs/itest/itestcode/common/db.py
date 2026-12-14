# -*- coding: utf-8 -*-
"""测试库直连（仅基线核对 / IT- 前缀造数与还原）。连接参数统一取 config。

执行留痕：
- query/execute＝带 INFO 日志的查询/执行封装（SQL＋参数摘要＋返回/影响行数＋业务意图）；
- LoggedConnection/LoggedCursor＝root conftest `db` 夹具连接的只读日志代理——全部调用原样透传、
  仅每条 SQL 落一行 INFO，不改变任何 DB 行为；裸 SQL 仍只出现在各模块 db_m<NN>.py（§2.14 口径不变）。
SQL 业务意图：
- 每条 [DB] 行输出 `意图=...`（业务白话一句话＝这条 SQL 在干什么），删除行尾 `用例=` 尾段
  （用例归属仍由 root conftest「[留痕] 用例开始 <nodeid>」标记行定位，逐行不再重复）；
- 意图传递口径：调用方显式传 intent 参数（query/execute/代理 execute 直传），或经 `attach_intent`
  上下文对本作用域内的 SQL 统一标注意图（同 trace.set_current_test 的内存上下文模式）；
- 未显式标注时按 SQL 类型给保守兜底（FALLBACK_INTENT），兜底只作兜底，模块 db 脚本须逐函数显式传。
凭证红线（§4.7）：参数摘要统一走 trace 脱敏＋截断。
"""
import contextlib

import pymysql

import config
from common import trace


def connect():
    return pymysql.connect(host=config.DB_HOST, port=config.DB_PORT, user=config.DB_USER,
                           password=config.DB_PASSWORD, database=config.DB_NAME,
                           charset="utf8mb4", connect_timeout=10, autocommit=True,
                           cursorclass=pymysql.cursors.DictCursor)


FALLBACK_INTENT = {
    "查询": "未标注意图：查询数据库取数（调用方未标注业务动作，兜底留痕）",
    "执行": "未标注意图：向数据库写入/更新数据（调用方未标注业务动作，兜底留痕）",
    "删除": "未标注意图：删除数据库数据（调用方未标注业务动作，兜底留痕）",
}

_intent = {"text": None}


def set_intent(text):
    """标注当前作用域的 SQL 业务意图（仅内存）；execute 未显式传 intent 时取它。"""
    _intent["text"] = text


def current_intent():
    return _intent["text"]


@contextlib.contextmanager
def attach_intent(text):
    """对本作用域内发出的 SQL 统一标注业务意图，退出即复位（异常也复位，不留残值）。"""
    previous = _intent["text"]
    _intent["text"] = text
    try:
        yield text
    finally:
        _intent["text"] = previous


def _log_sql(kind, sql, params, count, intent=None):
    trace.log.info("[DB] %s | 意图=%s | SQL=%s | 参数=%s | %s=%s",
                   kind,
                   intent or current_intent() or FALLBACK_INTENT.get(kind, FALLBACK_INTENT["执行"]),
                   trace.brief(sql, 180), trace.brief(params, 200),
                   "返回行数" if kind == "查询" else "影响行数", count)


def _unwrap(conn):
    """取被 LoggedConnection 包装的裸连接：query/execute 自带留痕，避免代理重复记一行。"""
    return conn._conn if isinstance(conn, LoggedConnection) else conn


def query(conn, sql, params=(), intent=None):
    """带日志查询封装：返回 dict 行列表，INFO 记录 业务意图＋SQL＋参数摘要＋返回行数。"""
    cur = _unwrap(conn).cursor()
    cur.execute(sql, params)
    rows = cur.fetchall()
    _log_sql("查询", sql, params, len(rows), intent)
    return rows


def execute(conn, sql, params=(), intent=None):
    """带日志执行封装（INSERT/UPDATE/DELETE）：返回影响行数并 INFO 留痕（含业务意图）。"""
    cur = _unwrap(conn).cursor()
    n = cur.execute(sql, params)
    kind = "删除" if str(sql).lstrip()[:6].upper() == "DELETE" else "执行"
    _log_sql(kind, sql, params, n, intent)
    return n


class LoggedCursor:
    """游标日志代理：execute/executemany 落一行 INFO（含业务意图），其余属性/方法原样透传。"""

    def __init__(self, cur):
        self._cur = cur

    def execute(self, sql, args=None, *, intent=None):
        n = self._cur.execute(sql, args)
        first = str(sql).lstrip()[:6].upper()
        kind = "查询" if first == "SELECT" else ("删除" if first == "DELETE" else "执行")
        _log_sql(kind, sql, args, n, intent)
        return n

    def executemany(self, sql, args, *, intent=None):
        args = list(args)
        n = self._cur.executemany(sql, args)
        _log_sql("执行(批量)", sql, f"{len(args)} 组", n, intent)
        return n

    def __getattr__(self, name):
        return getattr(self._cur, name)

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return self._cur.__exit__(*exc)

    def __iter__(self):
        return iter(self._cur)


class LoggedConnection:
    """连接日志代理：cursor() 返回 LoggedCursor，其余（close/commit/autocommit…）原样透传。"""

    _itest_logged = True

    def __init__(self, conn):
        self._conn = conn

    def cursor(self, *args, **kwargs):
        return LoggedCursor(self._conn.cursor(*args, **kwargs))

    def __getattr__(self, name):
        return getattr(self._conn, name)
