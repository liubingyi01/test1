# -*- coding: utf-8 -*-
"""ISC 单点登录（bwtest-isc-login 技能能力内联版，国网 SGCC 单点登录）。

技能自带的默认账号/密码/公钥/环境地址不入仓：本文件不含任何硬编码凭证或地址，
登录参数统一 `import config` 取用（环境变量 BWTEST_ISC_* 可覆盖），缺失即报错、
禁止用技能默认账号硬试。运行时 token 只在内存使用，不落盘、不入库、不进评论。
SM2/SM3 加密依赖同目录 index.js（勿改）；缺 gmssl 依赖按 requirements.txt 补齐。

仅在被测系统走 ISC SSO 时使用；SSM 账密环境请用 ../ssm/ssm_login.py。
"""
import hashlib
import json
import os
import random
import re
import string
import sys
import time

import execjs
import requests
import urllib3

try:
    from gmssl import func, sm3
except Exception:  # noqa
    sm3 = func = None

import config

urllib3.disable_warnings()

_JS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "index.js")
_CTX = None


def _ctx():
    global _CTX
    if _CTX is None:
        with open(_JS, "r", encoding="utf-8") as fh:
            _CTX = execjs.compile(fh.read())
    return _CTX


def _encrypt(combined_data, key):
    return _ctx().call("doEncrypt", combined_data, key, 1)


def _replay():
    ts = str(int(time.time() * 1000))
    nonce = "".join(str(random.randint(0, 9)) for _ in range(6))
    return ts, nonce, hashlib.md5(("%s=%sfunction" % (ts, nonce)).encode("utf-8")).hexdigest()


def _cfg(name, env, default=None):
    return os.getenv(env) or getattr(config, name, None) or default


class IscLogin:
    def __init__(self, isc_host, isc_port, server_ip, server_port, web_name,
                 web_do_login, username, password, isc_key):
        self.isc_host = isc_host
        self.isc_port = str(isc_port)
        self.server_ip = server_ip
        self.server_port = str(server_port)
        self.web_name = (web_name or "").lstrip("/")
        self.web_do_login = web_do_login
        self.username = username
        self.password = password
        self.isc_key = isc_key

    def do_login_url(self):
        return "http://" + self.server_ip + ":" + self.server_port + self.web_do_login

    def main(self):
        cookie, lt = self.request_login_page()
        if not cookie:
            raise RuntimeError("未能从 ISC 登录页获取 JSESSIONID cookie")
        cookie, location = self.request_isc_login(cookie, lt)
        if not location:
            raise RuntimeError("登录失败，请检查用户名及密码或其他 ISC 配置项")
        self.isc_location(location)
        return self.do_login(location)

    def _sso_url(self):
        return ("http://" + self.isc_host + ":" + self.isc_port + "/isc_sso/login?service=http://"
                + self.server_ip + ":" + self.server_port)

    def request_login_page(self):
        try:
            response = requests.get(self._sso_url())
        except Exception as e:
            raise RuntimeError("isc登录请求失败：%s" % e)
        cookie = re.findall(r"JSESSIONID=(.*?);", response.headers.get("Set-Cookie") or "")
        cookie = "JSESSIONID=" + cookie[0] if cookie else ""
        lt = re.findall(r'name="lt" value="(.*?)"', response.text)
        return cookie, (lt[0] if lt else "")

    def request_isc_login(self, cookie, lt):
        referer = self._sso_url() + ("/" + self.web_name if self.web_name else "")
        headers = {
            "Content-Type": "application/x-www-form-urlencoded",
            "Referer": referer,
            "Origin": "http://" + self.isc_host + ":" + self.isc_port,
            "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/127.0.0.0 Safari/537.36",
            "Cookie": cookie,
        }
        hash_value = sm3.sm3_hash(func.bytes_to_list(self.password.encode()))
        rand = "".join(random.choices(string.digits + string.ascii_letters, k=8)).lower()
        encrypted_data = _encrypt(hash_value + rand + self.password, self.isc_key)
        token_value = str(int(time.time() * 1000)) + "," + "".join(
            random.choices(string.digits + string.ascii_letters, k=10))
        token = token_value + "," + hashlib.md5(token_value.encode()).hexdigest()
        body = ("signature=&username=" + self.username + "&password=" + encrypted_data + "&lt=" + lt
                + "&execution=e1s1&token=" + token + "&_eventId=submit")
        response = requests.post(self._sso_url(), headers=headers, data=body, allow_redirects=False)
        if response.status_code != 302:
            raise RuntimeError("ISC 登录未返回 302 跳转（status=%s），请检查用户名/密码/配置，响应片段：%s"
                               % (response.status_code, response.text[:300]))
        ck = re.findall(r"JSESSIONID=(.*?);", response.headers.get("Set-Cookie") or "")
        return ("JSESSIONID=" + ck[0] if ck else ""), response.headers.get("Location")

    def isc_location(self, location):
        if "=" not in location:
            raise RuntimeError("未获取登录后的信息，请手动替换登录后的 token")
        requests.get(location)

    def do_login(self, location):
        url = self.do_login_url()
        t, nonce, signature = _replay()
        headers = {
            "Content-Type": "application/json;charset=UTF-8",
            "Referer": location,
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/127.0.0.0 Safari/537.36",
            "accept": "application/json, text/plain, */*",
            "nonce": nonce, "signature": signature, "timestamp": t,
        }
        if "=" not in location:
            raise RuntimeError("未获取登录后的信息，请手动替换登录后的 token")
        response = requests.post(url, headers=headers, json={"ticket": location.split("=")[1]}, allow_redirects=False)
        try:
            body = response.json()
        except ValueError:
            raise RuntimeError("登录接口返回非 JSON（status=%s），检查 server/web-do-login，响应片段：%s"
                               % (response.status_code, response.text[:300]))
        token = (body.get("data") or {}).get("tokenId") if body.get("data") else None
        if not token:
            raise RuntimeError("无 token 信息，登录接口响应：%s" % response.text[:500])
        return token


def isc_login(isc_host=None, isc_port=None, server_ip=None, server_port=None,
              web_name="", web_do_login=None, username=None, password=None, isc_key=None):
    """从 config（环境变量可覆盖）取参执行 ISC 登录，返回 tokenId。缺参数抛错，绝不硬试默认账号。"""
    if sm3 is None:
        raise RuntimeError("缺 gmssl 依赖：pip install gmssl")
    p = {
        "isc_host": isc_host or _cfg("ISC_HOST", "BWTEST_ISC_HOST"),
        "isc_port": isc_port or _cfg("ISC_PORT", "BWTEST_ISC_PORT", "22001"),
        "server_ip": server_ip or _cfg("ISC_SERVER_IP", "BWTEST_ISC_SERVER_IP"),
        "server_port": server_port or _cfg("ISC_SERVER_PORT", "BWTEST_ISC_SERVER_PORT"),
        "web_name": web_name or _cfg("ISC_WEB_NAME", "BWTEST_ISC_WEB_NAME", "") or "",
        "web_do_login": web_do_login or _cfg("ISC_WEB_DO_LOGIN", "BWTEST_ISC_WEB_DO_LOGIN", "/api/doLogin.do"),
        "username": username or _cfg("ISC_USER", "BWTEST_ISC_USER") or _cfg("LOGIN_USER", "BWTEST_USER"),
        "password": password or _cfg("ISC_PASSWORD", "BWTEST_ISC_PASSWORD") or _cfg("LOGIN_PASSWORD", "BWTEST_PASSWORD"),
        "isc_key": isc_key or _cfg("ISC_SM2_KEY", "BWTEST_ISC_SM2_KEY"),
    }
    missing = [k for k, v in p.items() if not v and k not in ("web_name",)]
    if missing:
        raise RuntimeError("ISC 登录参数缺失：%s（请在 itestcode/config.py 或环境变量登记测试环境值，禁止硬试默认账号）"
                           % ",".join(missing))
    return IscLogin(p["isc_host"], p["isc_port"], p["server_ip"], p["server_port"], p["web_name"],
                    p["web_do_login"], p["username"], p["password"], p["isc_key"]).main()


if __name__ == "__main__":
    try:
        tok = isc_login()
        print(json.dumps({"success": True, "token_len": len(tok)}, ensure_ascii=False))
    except Exception as e:
        print(json.dumps({"success": False, "error": str(e)[:300]}, ensure_ascii=False), file=sys.stderr)
        sys.exit(1)
