# -*- coding: utf-8 -*-

"""执行留痕：当前用例 nodeid 上下文＋统一 INFO 记录器。



口径：

- 留痕只走 INFO，落 pytest `log_file`（pytest.ini），控制台不放开 INFO（不干扰执行入口流式解析）；

- 每条留痕自带当前用例 nodeid（root conftest autouse 夹具注入），场景名/s 号可直接检索；

- 凭证红线：bwTicket/tokenId 等运行时凭证一律脱敏，日志绝不落票据；

- 超限响应体全文＝独立文件：目录/文件名与 2MB 上限在本模块实现，链接进留痕；

- 断言逐条留痕：`[断言]` 行由 expect 设施经 assertion() 写出。

"""

import datetime

import json

import logging

import os

import re



log = logging.getLogger("itest")



_current = {"nodeid": "-"}



SENSITIVE_KEYS = ("bwticket", "token", "password", "pwd", "secret", "cookie", "authorization")



RESP_DIR_PREFIX = "response"

RESP_MAX_CHARS = 2000000

RESP_FIELD_LIMIT = 2000

ASSERT_FIELD_LIMIT = 120



_body = {"dir": None}





def set_body_dir(path):

    """运行目录下的响应体全文目录（§2.15），由 root conftest 在 pytest_configure 注入；未设＝不落盘。"""

    _body["dir"] = os.path.abspath(path) if path else None





def body_dir(create=False):

    """已配置的响应体全文目录（未落盘时目录可以尚不存在）；未配置＝None（全文不落盘）。"""

    d = _body["dir"]

    if not d:

        return None

    if create:

        os.makedirs(d, exist_ok=True)

    return d





def full_text(obj, secrets=()):

    """对象→可落盘全文（脱敏后 pretty JSON，压行不做）；凭证红线同 brief。"""

    data = mask(obj)

    try:

        text = json.dumps(data, ensure_ascii=False, indent=1, default=str)

    except (TypeError, ValueError):

        text = str(data)

    for s in secrets:

        if s and len(s) > 8:

            text = text.replace(s, "***")

    return text





def dump_body(name, obj, secrets=(), text=None):

    """超限响应体全文落盘（§2.15）→ 返回相对留痕/报告目录的链接；目录未设或写失败＝返回空串。"""

    d = body_dir(create=True)

    if not d:

        return ""

    body = text if text is not None else full_text(obj, secrets)

    origin = len(body)

    if origin > RESP_MAX_CHARS:

        body = body[:RESP_MAX_CHARS] + "\n…（超单文件上限截断，原长%d字符）" % origin

    now = datetime.datetime.now()

    base = "%s_%s_%s_%03d" % (re.sub(r"[^\w.\-]+", "_", (name or "resp")).strip("_"),

                              now.strftime("%Y%m%d"), now.strftime("%H%M%S"), now.microsecond // 1000)

    fname, i = base + ".json", 1

    while os.path.exists(os.path.join(d, fname)):

        i += 1

        fname = "%s_%d.json" % (base, i)

    try:

        with open(os.path.join(d, fname), "w", encoding="utf-8", newline="\n") as fh:

            fh.write(body)

    except OSError:

        return ""

    return "%s/%s" % (os.path.basename(d), fname)





def assertion(expected, actual=None, ok=True, limit=ASSERT_FIELD_LIMIT):

    """断言逐条留痕：一行＝一条断言，只记断言点本身，绝不带响应体正文。"""

    exp = brief(expected, limit)

    act = brief(actual, limit) if actual is not None else "-"

    log.info("[断言] 预期=%s | 实际=%s | 判定=%s", exp, act, "PASS" if ok else "FAIL")







def set_current_test(nodeid):

    """root conftest 在用例开始时注入 nodeid，结束复位（仅内存，不落盘）。"""

    _current["nodeid"] = nodeid or "-"





def nodeid():

    return _current["nodeid"]





def step(msg):

    """造数/还原等业务白话留痕（一行/段，前缀当前用例 nodeid）。"""

    log.info("[留痕] %s", msg)





def mask(value):

    """递归脱敏：敏感键（bwTicket/token/password…）值一律替换为 ***。"""

    if isinstance(value, dict):

        return {k: ("***" if isinstance(k, str) and any(s in k.lower() for s in SENSITIVE_KEYS) else mask(v))

                for k, v in value.items()}

    if isinstance(value, (list, tuple)):

        return [mask(v) for v in value]

    return value





def brief_ex(obj, limit=300, secrets=()):

    """同 brief，另返回（原长, 是否被截）＝调用方据此决定全文落盘（§2.15）。"""

    text = mask(obj)

    try:

        text = json.dumps(text, ensure_ascii=False, default=str)

    except (TypeError, ValueError):

        text = str(text)

    text = " ".join(text.split())

    for s in secrets:

        if s and len(s) > 8:

            text = text.replace(s, "***")

    origin = len(text)

    if origin > limit:

        return text[:limit] + f"…(截断,原长{origin})", origin, True

    return text, origin, False





def brief(obj, limit=300, secrets=()):

    """任意对象→单行摘要：脱敏（键＋已知票据明文）→压行→截断并标注原长。"""

    return brief_ex(obj, limit, secrets)[0]

