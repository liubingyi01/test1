# -*- coding: utf-8 -*-
"""m02-s06 工作量条目页初始化（getDics 空列表与非 null 口径）——设计页 m02-s06-index.html 的脚本镜像。

参数集＝接口测试设计 docs/itest/itestcases/_gen/m02.json `scenes[s06].cases[]` 逐行镜像（3 行，禁增删改）；
端点路径＝api_m02 唯一出口（镜像同件 contract[] API-m02-03／API-m02-05，禁在本文件写路径字面量）；
基准来源＝契约常量（本仓实现口径：工作量页 getDics 恒空列表 SwProposalAppService.java:57-59、定额页仅
sourceTable 一项 SwExtractAppService.java:177-189）——本场景无库面数值断言，db_m02 库内读数不适用（红线③以契约来源满足）；
业务实值＝无业务入参（请求体整体＝{}，前端 initSwProposalIndex({}) 形态 web/src/views/extract/result/index.vue:215），
设计前置只需登录态（前置原文＝「无业务入参、无写库面」）＝不依赖 run_base 落库前置，缺登录由 conftest 闸门1终止
（缺陷 test-m03-02 只涉业务实值缺项，不涉本场景）。
本文件纯查询＝READ_ONLY；框架产出的 data 其余键禁断（本仓无源码，契约表 §m02 API-m02-03 备注行）；
全模块禁断 403/500；401 腿附响应内容核对（红线①）。
"""
import pytest

import api_m02
import db_m02  # noqa: F401 —— 套件写要求统一导入；本场景数值基准＝契约常量，未消费库内读数
from common.expect import expect

READ_ONLY = True
SCENE = "m02-s06"
API_ID = "API-m02-03"
QUOTA_API_ID = "API-m02-05"

# 参数集＝cases[] 原文镜像（no／params／expect 逐行照抄，禁扫目录凑用例）
CASES = [
    {"no": "m02-s06-c01", "kind": "正常", "violate": None,
     "params": "请求体整体={}（同前端 initSwProposalIndex 形态）",
     "expect": "HTTP 200＋code=「0」；data.dicItems 长度为 0 且不为 null（本仓 getDics 实现 SwProposalAppService.java:57-59）；"
               "框架其余 data 键不断（本仓无源码，契约表 §m02 API-m02-03 备注行）"},
    {"no": "m02-s06-c02", "kind": "正常", "violate": None,
     "params": "请求体整体={}，与 API-m02-05（/extract/quota/index.do）逐项对照",
     "expect": "本端点 dicItems 长度=0、定额页长度=1（name=sourceTable）——两页下拉数据源差异由各自 getDics 实现决定"
               "（SwProposalAppService.java:57-59 对比 SwExtractAppService.java:177-189）"},
    {"no": "m02-s06-c03", "kind": "异常", "violate": "缺必填",
     "params": "不带 bwTicket 请求头，请求体整体仍为 {}",
     "expect": "HTTP 401 未登录（bwTicket 缺失/过期口径＝web/src/utils/request.js:94）；"
               "框架侧 403／业务失败映射本仓无源码＝不断（契约表 §m02 API-m02-03 错误码枚举行）"},
]


@pytest.mark.m02
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03"])
def test_m02_s06_proposal_index(api, anon_api, case):
    """一参数化行＝设计用例一行（junit 参数号 c01…c03 与用例号 m02-s06-c{K} 逐行对齐）。

    长度基准＝契约常量（两页 getDics 实现口径），框架产出的 data 其余键禁断（本仓无源码）。
    """
    if case["no"] == "m02-s06-c01":
        # 请求体整体＝{}（前端 initSwProposalIndex({}) 原样形态，web/src/views/extract/result/index.vue:215）
        status, body = api.post_do(api_m02.path(API_ID), {})
        dics = api_m02.dic_items(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               'HTTP 200＋code="0"（基准＝契约表 §m02 API-m02-03 错误码枚举行成功码，前端对失败静默吞掉不提示；'
               "接口测试设计 m02-s06-c01） → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(dics is not None and len(dics) == 0,
               "data.dicItems 长度为 0 且不为 null（基准＝本仓 getDics 恒返回空列表非 null，"
               "SwProposalAppService.java:57-59；接口测试设计 m02-s06-c01） → 实际 dicItems=%s" % (dics,))

    elif case["no"] == "m02-s06-c02":
        # 两页下拉数据源差异＝各自 getDics 实现：工作量页恒空（SwProposalAppService.java:57-59）
        # vs 定额页仅 sourceTable 一项（SwExtractAppService.java:177-189；接口测试设计 m02-s06-c02）
        _, own = api.post_do(api_m02.path(API_ID), {})
        _, quota = api.post_do(api_m02.path(QUOTA_API_ID), {})
        own_dics = api_m02.dic_items(own)
        quota_dics = api_m02.dic_items(quota)
        expect(own_dics is not None and len(own_dics) == 0,
               "本端点 dicItems 长度为 0 且不为 null（基准＝SwProposalAppService.java:57-59 getDics 恒空列表；"
               "接口测试设计 m02-s06-c02） → 实际 %s" % (own_dics,))
        expect(quota_dics is not None and len(quota_dics) == 1
               and quota_dics[0].get("name") == "sourceTable",
               "定额页 dicItems 长度=1 且 name=sourceTable（基准＝SwExtractAppService.java:177-189 唯一字典项 sourceTable；"
               "接口测试设计 m02-s06-c02） → 实际 %s" % (quota_dics,))

    else:  # m02-s06-c03
        # 匿名客户端（无 bwTicket）＝HTTP 401＋响应体无业务 data（红线①＝401 不独判状态码）；
        # 框架侧 403／业务失败映射本仓无源码＝不断（契约表 §m02 API-m02-03 错误码枚举行）
        status, body = anon_api.post_do(api_m02.path(API_ID), {})
        expect(status == 401 and api_m02.data_of(body) is None,
               'HTTP 401 未登录且响应体无业务 data（基准＝契约表 §m02 API-m02-03 错误码枚举行，bwTicket 缺失/过期口径'
               " web/src/utils/request.js:94；框架侧 403／业务失败映射本仓无源码＝不断） → 实际 HTTP=%s data=%s"
               % (status, api_m02.data_of(body)))
