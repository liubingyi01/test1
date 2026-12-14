# -*- coding: utf-8 -*-
"""m03-s04 匹配结果查询区字典初始化（两组下拉逐项）——设计页 m03-s04-misc.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s04].cases[]` 逐行镜像（3 行）；
字典逐项取值基准＝docs/itest/上游材料/表结构.md §m03 码表 SW_MATCH_SOURCE／SW_MATCH_STATUS
与 docs/sql/02-dict.sql:100-101、:107-108（结构取证 SwJobMatchAppService.java:177-191、:200-205）。
本文件纯查询＝READ_ONLY。
"""
import pytest

import api_m03
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s04"
API_ID = "API-m03-09"

# 期望字典＝表结构.md 码表逐字镜像（基准常量，非响应自算自证）
EXPECT_DICS = [
    {"name": "sourceType", "options": [("QUOTA", "定额条目"), ("PROPOSAL", "技术实施方案")]},
    {"name": "matchStatus", "options": [("MATCHED", "已匹配"), ("UNMATCHED", "未匹配")]},
]

CASES = [
    {"no": "m03-s04-c01", "kind": "正常", "violate": None,
     "params": "body={}　（Content-Type: application/json）",
     "expect": 'HTTP 200＋code=「0」；dicItems 恰两组，name 依序 sourceType／matchStatus，'
               "options 的 value 依序 QUOTA/PROPOSAL 与 MATCHED/UNMATCHED，label 依序 定额条目/技术实施方案 "
               "与 已匹配/未匹配"},
    {"no": "m03-s04-c02", "kind": "正常", "violate": None,
     "params": 'body={"sortName":"sourceType","sortOrder":"asc"}',
     "expect": 'code=「0」且 dicItems 与 c01 完全一致（组数、顺序、value/label 全等）——getDics 忽略入参'},
    {"no": "m03-s04-c03", "kind": "异常", "violate": "空值",
     "params": "0 字节请求体（整段 body 缺失，Content-Type: application/json）",
     "expect": 'HTTP 400 绑定失败，非 HTTP 200＋code=「1」（本接口无 try/catch、仓内无业务失败文案可证）'},
]


def _dics(body):
    return (api_m03.data_of(body) or {}).get("dicItems") or []


def _shape(body):
    """dicItems → 可对比结构（组名＋各组 value/label 依序）。"""
    return [{"name": g.get("name"),
             "options": [(o.get("value"), o.get("label")) for o in (g.get("options") or [])]}
            for g in _dics(body)]


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03"])
def test_m03_s04_match_index(api, case):
    """一参数化行＝设计用例一行（c01…c03 ↔ m03-s04-c{K}）。"""
    # 组数与逐项取值基准＝表结构.md 码表＋docs/sql/02-dict.sql 登记（EXPECT_DICS 为库内基准常量）
    if case["no"] == "m03-s04-c01":
        status, body = api.post_do(api_m03.path(API_ID), {})
        expect(status == 200 and api_m03.code_of(body) == "0",
               '空对象请求体应 HTTP 200＋code="0" → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(len(_dics(body)) == len(EXPECT_DICS),
               "dicItems 恰两组（基准＝表结构.md §m03 两组码表） → 实际 %s 组" % len(_dics(body)))
        expect(_shape(body) == EXPECT_DICS,
               "两组字典的 name 顺序与 options 的 value/label 逐字一致（基准＝码表登记值）"
               " → 实际 %s" % (_shape(body),))

    elif case["no"] == "m03-s04-c02":
        _, base_body = api.post_do(api_m03.path(API_ID), {})
        status, body = api.post_do(api_m03.path(API_ID), {"sortName": "sourceType", "sortOrder": "asc"})
        expect(status == 200 and api_m03.code_of(body) == "0",
               '额外上送排序参数仍应 code="0"（本接口未经 SortParamSanitizer 净化） → 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(body)))
        expect(_shape(body) == _shape(base_body) == EXPECT_DICS,
               "字典不随入参变化（getDics 忽略 method 入参，契约表 API-m03-09 code_note）"
               " → 带参 %s vs 空参 %s" % (_shape(body), _shape(base_body)))

    else:  # m03-s04-c03
        status, json_body, text = api.post_raw(api_m03.path(API_ID), "")
        expect(status == 400,
               "0 字节请求体＝绑定层 HTTP 400（契约表 §〇 请求编码行） → 实际 HTTP=%s" % status)
        expect(not (status == 200 and api_m03.code_of(json_body) == "1"),
               '绑定失败不得表现为 HTTP 200＋code="1" 业务失败包络 → 实际 HTTP=%s code=%s body=%s'
               % (status, api_m03.code_of(json_body), (text or "")[:60]))
