# -*- coding: utf-8 -*-
"""跨模块通用 HTTP 客户端：bwTicket 鉴权头＋防重放三件套＋BwResult 包络判定。

契约来源（博微(bw)框架通用口径；具体取值以本项目被测系统实测为准）：
- 认证头 bwTicket（前端 config tokenName）；
- 防重放 timestamp/nonce/signature＝md5("{timestamp}={nonce}function")
  （SafeVerifyInterceptor＋前端 request.js 同款实测口径）；
- 响应包络 BwResult {code,msg,data}，code 字符串 '0' 成功 / '1' 业务失败 / '401' 身份失效。
"""
import hashlib
import random
import time

import requests
import urllib3

import config
from common import trace

urllib3.disable_warnings()


def replay_headers():
    """防重放三件套（safeVerify 开启时后端强校验，未开启时多余但无害）。"""
    timestamp = str(int(time.time() * 1000))
    nonce = "".join(str(random.randint(0, 9)) for _ in range(6))
    return {
        "timestamp": timestamp,
        "nonce": nonce,
        "signature": hashlib.md5(f"{timestamp}={nonce}function".encode("utf-8")).hexdigest(),
    }


def is_ok(body):
    """BwResult 成功判定：code 缺省按 0；实测 code 为字符串（'0' 成功 / '1' 业务失败）。"""
    return str((body or {}).get("code", "0")) == "0"


class Api:
    """bw 框架接口客户端（token=None 即匿名/无效票据客户端）。"""

    def __init__(self, token=None):
        self.token = token
        self._session = requests.Session()

    def _headers(self, json_ct=True):
        headers = replay_headers()
        if json_ct:
            headers["Content-Type"] = "application/json;charset=UTF-8"
        if self.token:
            headers["bwTicket"] = self.token
        return headers

    def url(self, path):
        return config.BASE_URL + config.API_PREFIX + path

    def _log_http(self, method, path, req_brief, status, code=None, msg=None, resp_brief=None):
        """统一 INFO 留痕：method＋path＋请求体摘要＋HTTP 状态＋code＋msg＋响应体摘要（有则记）＋用例 nodeid；
        凭证脱敏由 trace.brief 兜底（bwTicket/tokenId 绝不落日志，§4.7）。"""
        trace.log.info("[HTTP] %s %s | 请求=%s | HTTP=%s code=%s msg=%s%s | 用例=%s",
                       method, path, req_brief, status, code,
                       trace.brief(msg, 80, secrets=(self.token,)) if msg else "-",
                       f" 响应={resp_brief}" if resp_brief else "", trace.nodeid())

    def _resp_field(self, path, obj, dump_obj=None):
        """响应体留痕字段（§2.15）：未超限＝原样进留痕；超限＝摘要＋全文相对链接。"""
        text, _, cut = trace.brief_ex(obj, trace.RESP_FIELD_LIMIT, secrets=(self.token,))
        if cut:
            link = trace.dump_body(path, obj if dump_obj is None else dump_obj, secrets=(self.token,))
            if link:
                text = text + " ｜全文=" + link
        return text

    def post_do(self, path, body):
        """POST .do JSON 请求，返回 (status_code, json_body)；业务错误为 HTTP 200＋code!=0。"""
        sent = body if body is not None else {}
        r = self._session.post(self.url(path), headers=self._headers(), json=sent,
                               verify=False, timeout=config.TIMEOUT)
        dump_obj = None
        try:
            resp = r.status_code, r.json()
        except ValueError:
            dump_obj = {"_non_json": True, "_content_type": r.headers.get("Content-Type"),
                        "_text": r.text}
            resp = r.status_code, {"_non_json": True, "_text": r.text[:500]}
        self._log_http("POST", path, trace.brief(sent, secrets=(self.token,)),
                       resp[0], (resp[1] or {}).get("code"), (resp[1] or {}).get("msg"),
                       resp_brief=self._resp_field(path, resp[1], dump_obj))
        return resp

    def post_stream(self, path, body=None, params=None, method="POST"):
        """POST/GET 文件流端点（template/export/exportReport），返回原始 Response；
        成功＝文件流，失败＝400/500 text/plain 或 JSON 包络，调用方先判 Content-Type。"""
        sent = body if body is not None else {}
        r = self._session.request(method, self.url(path), headers=self._headers(),
                                  json=sent, params=params,
                                  verify=False, timeout=config.TIMEOUT)
        self._log_http(method, path, trace.brief(sent, secrets=(self.token,)),
                       r.status_code,
                       resp_brief=f"流式响应 content-type={r.headers.get('Content-Type')} 字节数={len(r.content)}")
        return r

    def post_raw(self, path, text):
        """POST 原始文本体（坏 JSON 形态观察用），返回 (status_code, json_body|None, text)。"""
        r = self._session.post(self.url(path), headers=self._headers(), data=text.encode("utf-8"),
                               verify=False, timeout=config.TIMEOUT)
        try:
            resp = r.status_code, r.json(), r.text
        except ValueError:
            resp = r.status_code, None, r.text
        self._log_http("POST", path, trace.brief({"_raw": text}, secrets=(self.token,)),
                       resp[0], (resp[1] or {}).get("code") if resp[1] else None,
                       (resp[1] or {}).get("msg") if resp[1] else None,
                       resp_brief=self._resp_field(path, {"_text": resp[2][:200]}, {"_text": resp[2]}))
        return resp

    def probe(self):
        """闸门1只读探针：端点取自 config.PROBE_PATH（缺省值与覆盖方式见 config 登记），返回 (status, body)。"""
        return self.post_do(config.PROBE_PATH, {})
