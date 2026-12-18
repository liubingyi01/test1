# -*- coding: utf-8 -*-
"""m03-s12 标准作业条目查询区初始化（空字典与匹配页字典对照）——设计页 m03-s12-index.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s12].cases[]` 逐行镜像（3 行）。
只断仓内可证面：stdJob/index.do 的 data.dicItems＝空数组（getDics 返回 new ArrayList<>()，
SwStdJobRefAppService.java:71-74），与 match/index.do 的两组字典（SwJobMatchAppService.java:177-191）作对照；
框架在 data 内另附的键（如 item）未取证＝不断言（设计件 expect_note 口径）。
"""
import pytest

import api_m03
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s12"

# 两组字典的期望条数（独立基准＝契约表 API-m03-09 dicItems 行：sourceType＋matchStatus 两组，
# 取证 SwJobMatchAppService.java:177-191；非接口自身返回值）
MATCH_DICT_GROUPS = 2
# stdJob/index.do 的字典条数（独立基准＝契约表 API-m03-20 行：getDics 返回空列表，
# 取证 SwStdJobRefAppService.java:71-74）
STDJOB_DICT_GROUPS = 0

CASES = [
    {"no": "m03-s12-c01", "kind": "正常", "violate": None,
     "params": "POST /matchjob/stdJob/index.do　body={}（Content-Type: application/json）",
     "expect": "HTTP 200＋code=「0」；data.dicItems 为长度 0 的数组而非 null（SwStdJobRefAppService.java:71-74）"},
    {"no": "m03-s12-c02", "kind": "正常", "violate": None,
     "params": "POST /matchjob/stdJob/index.do body={} ＋对照组 POST /matchjob/match/index.do body={}",
     "expect": "两次均 code=「0」；len(stdJob/index.dicItems)=0 且 len(match/index.dicItems)=2，差值来自各自 getDics 实现"},
    {"no": "m03-s12-c03", "kind": "正常", "violate": None, "params": "POST /matchjob/stdJob/index.do　body={} 连续调用两次",
     "expect": "两次 data.dicItems 均为空数组且 data 键集合相同——只读初始化无副作用"},
]


def _dic_items(body):
    """取 data.dicItems（未取证键不触碰，仅取契约表 rows 行可证的这一个键）。"""
    data = api_m03.data_of(body) or {}
    return data.get("dicItems")


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03"])
def test_m03_s12_stdjob_index_empty_dic(api, case):
    """一参数化行＝设计用例一行（c01…c03 ↔ m03-s12-c{K}）。"""
    # 数值基准正本＝契约表 API-m03-20／API-m03-09 的 dicItems 行（接口测试设计 §m03-s12 步骤 1/2），
    # 即上方 STDJOB_DICT_GROUPS=0 与 MATCH_DICT_GROUPS=2 两个常量，不取被测接口自身返回值互证。
    if case["no"] == "m03-s12-c02":
        status_s, body_s = api.post_do(api_m03.path("API-m03-20"), {})
        status_m, body_m = api.post_do(api_m03.path("API-m03-09"), {})
        expect(status_s == 200 and status_m == 200,
               "两个 index 端点均 HTTP 200（契约表 §〇 包络行） → 实际 %s / %s" % (status_s, status_m))
        expect(api_m03.code_of(body_s) == "0" and api_m03.code_of(body_m) == "0",
               '两个 index 端点均 code="0"（初始化无业务失败分支） → 实际 %s / %s'
               % (api_m03.code_of(body_s), api_m03.code_of(body_m)))
        items_s, items_m = _dic_items(body_s), _dic_items(body_m)
        expect(len(items_s) == STDJOB_DICT_GROUPS,
               "stdJob/index.do 的 dicItems 条数＝契约表 API-m03-20 行基准 0（本页无下拉数据源）"
               " → 实际 %s 项：%s" % (len(items_s), items_s))
        expect(len(items_m) == MATCH_DICT_GROUPS,
               "match/index.do 的 dicItems 条数＝契约表 API-m03-09 行基准 2（sourceType＋matchStatus）"
               " → 实际 %s 项：%s" % (len(items_m), [x.get("dictType") if isinstance(x, dict) else x for x in items_m]))
        return

    if case["no"] == "m03-s12-c03":
        status1, body1 = api.post_do(api_m03.path("API-m03-20"), {})
        status2, body2 = api.post_do(api_m03.path("API-m03-20"), {})
        expect(status1 == status2 == 200,
               "连续两次调用均 HTTP 200（只读初始化不受首次调用影响） → 实际 %s / %s" % (status1, status2))
        data1, data2 = api_m03.data_of(body1) or {}, api_m03.data_of(body2) or {}
        expect(set(data1) == set(data2),
               "两次 data 键集合完全相同＝无副作用（基准＝第一次调用的键集合，设计件 s12 步骤 3）"
               " → 首次 %s vs 二次 %s" % (sorted(data1), sorted(data2)))
        expect(_dic_items(body1) == _dic_items(body2) == [],
               "两次 dicItems 均为空数组（空数组而非 null，契约表 API-m03-20 行） → 实际 %s / %s"
               % (_dic_items(body1), _dic_items(body2)))
        return

    status, body = api.post_do(api_m03.path("API-m03-20"), {})
    expect(status == 200,
           "查询区初始化 HTTP 200（框架继承端点，禁按失败包络断言） → 实际 HTTP=%s" % status)
    expect(api_m03.code_of(body) == "0",
           'code="0"（无业务失败分支） → 实际 code=%s' % api_m03.code_of(body))
    items = _dic_items(body)
    expect(isinstance(items, list),
           "dicItems 为数组而非 null（契约表 API-m03-20 行：getDics 返回 new ArrayList<>()） → 实际类型 %s"
           % type(items).__name__)
    expect(len(items) == STDJOB_DICT_GROUPS,
           "dicItems 条数＝契约表 API-m03-20 行基准 0（条目页查询区无下拉数据源） → 实际 %s 项：%s"
           % (len(items), items))
