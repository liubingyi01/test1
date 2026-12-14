# -*- coding: utf-8 -*-
"""断言留痕设施（§2.14 断言逐条留痕）：`expect(cond, msg)` 先写一行 `[断言]` 留痕，再按原语义抛断言。

口径：
- 新生成脚本档一律用 `expect` 取代裸 assert（`assert` 只准留在本文件实现内）；
  存量脚本与历史轮不追溯重写、不返工（§2.14）；
- 预期/实测复用 §2.14「断言消息＝业务语言」的既有消息文案（形如「s07-c2：业务预期（接口测试设计 s07 预期②）
  → 实际返回 code=0 空数据」），按分隔词机械拆分，拆不出＝整条进预期侧、实测侧记 `-`，
  不要求调用方另写一份文案；显式传 expected/actual 时以传参为准；
- 一行＝一条断言，两侧各截 ≤120 字，绝不落响应体正文（§2.13 压输入）；
- FAIL 先写留痕再抛，junit 里的失败原因仍是 assert 消息（报告用例卡据此标红）。
"""
from common import trace

_SPLIT_WORDS = ("→ 实际", "→实际", "→ 实测", "→实测", "=> 实际", "→", "实际", "实测")


def _split(msg):
    """业务消息 →（预期, 实测）；拆不出实测侧时返回（整条, None）。"""
    for w in _SPLIT_WORDS:
        i = msg.find(w)
        if i > 0:
            exp = msg[:i].strip(" ：:")
            return (exp or msg), msg[i + len(w):].strip(" ：:")
    return msg, None


def expect(cond, msg, expected=None, actual=None):
    """一条断言＝一行留痕＋原语义断言（§2.14）。条件假＝留痕已写「判定=FAIL」后抛 AssertionError。"""
    text = str(msg)
    if expected is None:
        expected, act_in_msg = _split(text)
        if actual is None:
            actual = act_in_msg
    trace.assertion(expected, actual, bool(cond))
    assert cond, text
