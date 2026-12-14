# -*- coding: utf-8 -*-
"""SSM 账密登录（bwtest-ssm-login 技能能力内联版）。

技能自带的默认账号/密码/公钥不入仓：登录四要素统一 import config 取用
（config.py 登记测试环境口径，环境变量可覆盖）。运行时 token 只在内存使用，
不落盘、不入库、不进评论。SM.js 与技能一致（同目录，勿改）。
"""
import json
import os

import execjs
import requests
import urllib3

import config

urllib3.disable_warnings()

_SM_JS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "SM.js")
_CTX = None


def _ctx():
    global _CTX
    if _CTX is None:
        with open(_SM_JS, "r", encoding="utf-8") as fh:
            _CTX = execjs.compile(fh.read())
    return _CTX


def _encrypt(text, key):
    return _ctx().call("SG_sm2Encrypt", text, key)


def ssm_login(base=None, user=None, password=None, sm2_key=None):
    """执行 SSM 账密登录，返回 tokenId。失败抛 RuntimeError。"""
    url = base or config.LOGIN_URL
    headers = {
        "Accept": "application/json, text/plain, */*",
        "Accept-Language": "zh-CN,zh;q=0.9",
        "Cache-Control": "no-cache",
        "Content-Type": "application/json;charset=UTF-8",
        "Pragma": "no-cache",
        "User-Agent": ("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                       "(KHTML, like Gecko) Chrome/142.0.0.0 Safari/537.36"),
    }
    payload = {
        "loginName": _encrypt(user or config.LOGIN_USER, sm2_key or config.SM2_PUBLIC_KEY),
        "passWord": _encrypt(password or config.LOGIN_PASSWORD, sm2_key or config.SM2_PUBLIC_KEY),
        "randCode": "randKey",
        "randKey": "randKey",
    }
    resp = requests.post(url, headers=headers, data=json.dumps(payload, separators=(",", ":")),
                         verify=False, timeout=config.TIMEOUT)
    try:
        body = resp.json()
    except ValueError:
        raise RuntimeError(f"登录接口返回非 JSON（status={resp.status_code}）：{resp.text[:300]}")
    token = (body.get("data") or {}).get("tokenId") if isinstance(body.get("data"), dict) else None
    if not token:
        raise RuntimeError(f"无 token 信息，登录响应：{resp.text[:300]}")
    return token
