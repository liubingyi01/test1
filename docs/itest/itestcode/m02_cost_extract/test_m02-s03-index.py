# -*- coding: utf-8 -*-
"""m02-s03 定额条目页初始化（字典 sourceTable 两码值逐项核对）——设计页 m02-s03-index.html 的脚本镜像。

参数集＝接口测试设计 docs/itest/itestcases/_gen/m02.json `scenes[s03].cases[]` 逐行镜像（3 行 c01..c03），
端点＝同件 contract[] API-m02-05（c02 对照端点＝API-m02-03），路径一律经 api_m02.path() 取，禁写端点字面量。
基准来源＝db_m02 库内读数与契约常量的同源比对（红线③）：字典项数／键名＝接口测试设计 m02-s03 预期＋组装锚
SwExtractAppService.java:177-189、:198-203；两码值＝api_m02.SOURCE_TABLE_A／B（码表 SW_QUOTA_SOURCE
＝docs/sql/02-dict.sql:83-84，与 db_m02.quota_source_tables 的落库取值域同码表），禁拿被测响应自算自证。
业务实值＝运行期环境变量 BWTEST_PROJECT_ID／夹具取样（缺项由 conftest 记因 skip＝缺陷 test-m03-02，禁猜补）。
本场景纯只读（框架 ExtendController 继承的页面初始化端点，无业务入参、无写库面）＝READ_ONLY；
落库前置由 run_base 夹具跑一次 run.do，还原由 conftest 的 run_converge 负责（设计件 restore＝无落库面需还原）。
全模块禁断 403／500（本模块 7 端点仅登录态、代码无 403 分支）。
"""
import pytest

import api_m02
import db_m02
from common.expect import expect

READ_ONLY = True
SCENE = "m02-s03"
API_ID = "API-m02-05"               # 定额页初始化（契约表 §m02；前端 web/src/api/extract.js:44-48）
API_PROPOSAL_ID = "API-m02-03"      # 工作量页初始化（c02 同形态对照端点，路径仍经 api_m02.path() 取）

# 独立基准常量（红线③）＝契约常量与码表取值，非业务实值：
EXPECTED_DIC_ITEMS = 1              # 基准＝接口测试设计 m02-s03-c01（组装锚 SwExtractAppService.java:177-189）
EXPECTED_PROPOSAL_DIC_ITEMS = 0     # 基准＝接口测试设计 m02-s03-c02（SwProposalAppService.java:57-59 返回空列表）
DIC_NAME = "sourceTable"            # 键名须＝定额页搜索列 prop（web/src/views/extract/result/custom.js:13-17）
DIC_VALUE_KEYS = (api_m02.SOURCE_TABLE_A,
                  api_m02.SOURCE_TABLE_B)   # 码表 SW_QUOTA_SOURCE 两码值（docs/sql/02-dict.sql:83-84）

# 参数集＝cases[] 原文镜像（no／params／expect 逐行照抄，禁扫目录凑用例）
CASES = [
    {"no": "m02-s03-c01", "kind": "正常", "violate": None,
     "params": "请求体整体={}（同前端 initSwQuotaIndex 形态）",
     "expect": "HTTP 200＋code=「0」；data.dicItems 长度为 1 且 name=sourceTable，values 两项 value＝"
               "TABLE_3A／TABLE_3B（组装 SwExtractAppService.java:177-189、:198-203）"},
    {"no": "m02-s03-c02", "kind": "正常", "violate": None,
     "params": "请求体整体={}，与 API-m02-03（/extract/proposal/index.do）同形态对照",
     "expect": "本端点 dicItems 长度=1、proposal 端点 dicItems 长度=0——两侧 getDics 实现不同"
               "（SwExtractAppService.java:177-189 返回字典项、SwProposalAppService.java:57-59 返回空列表）；"
               "前端按 item.name→values 写入 selectUpdate（web/src/views/extract/result/index.vue:203-207）"},
    {"no": "m02-s03-c03", "kind": "异常", "violate": "缺必填",
     "params": "不带 bwTicket 请求头，请求体整体仍为 {}",
     "expect": "HTTP 401 未登录（bwTicket 缺失/过期口径＝web/src/utils/request.js:94）；"
               "框架侧 403／业务失败映射本仓无源码＝不断（契约表 §m02 API-m02-05 错误码枚举行）"},
]


def _index(client, api_id):
    """index 端点＝@RequestBody 型：请求体整体上送 {}（前端 initSwQuotaIndex({}) 同款形态）。"""
    return client.post_do(api_m02.path(api_id), {})


def _values_of(dics):
    """取唯一字典项的 values[].value（框架键面＝{name, values}，其余 data 键本仓无源码＝不断）。"""
    first = dics[0] if dics else {}
    return [v.get("value") for v in (first.get("values") or [])]


@pytest.mark.m02
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03"])
def test_m02_s03_quota_index(api, anon_api, db, pid, run_base, case):
    """一参数化行＝设计用例一行（junit 参数号 c01…c03 与场景页用例号 m02-s03-c{K} 一一对应）。"""
    # 基准：字典项数／键名／两码值＝接口测试设计 m02-s03 预期＋码表常量（组装锚 SwExtractAppService.java:177-189、
    # :198-203；码值锚 docs/sql/02-dict.sql:83-84），落库取值域另与 db_m02.quota_source_tables 库内读数对账，
    # 禁拿被测响应自己算期望（红线③）。run_base＝会话级落库前置（还原由 conftest.run_converge 负责）。
    if case["no"] == "m02-s03-c01":
        # c01：设计口径＝dicItems 仅一项 name=sourceTable、values 两项取码表两码值（组装 :177-189、dictValue :198-203）
        status, body = _index(api, API_ID)
        dics = api_m02.dic_items(body) or []
        first = dics[0] if dics else {}
        values = _values_of(dics)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '请求体整体上送 {} 应 HTTP 200＋code="0"（基准＝契约表 §m02 API-m02-05 错误码枚举行）'
               " → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(len(dics) == EXPECTED_DIC_ITEMS and first.get("name") == DIC_NAME,
               "data.dicItems 长度为 1 且唯一元素 name=sourceTable（基准＝接口测试设计 m02-s03-c01；"
               "组装锚 SwExtractAppService.java:177-189，键名须等于搜索列 prop＝custom.js:13-17）"
               " → 实际 项数=%s name=%s" % (len(dics), first.get("name")))
        expect(sorted(values) == sorted(DIC_VALUE_KEYS),
               "values 两项 value＝TABLE_3A／TABLE_3B（基准＝码表 SW_QUOTA_SOURCE＝docs/sql/02-dict.sql:83-84；"
               "dictValue 组装锚 SwExtractAppService.java:198-203） → 实际 %s" % (values,))
        # 同码表交叉核对：字典出口两码值须覆盖该工程落库的 source_table 取值域（BR-001 取数范围＝表三甲＋表三乙）
        in_db = db_m02.quota_source_tables(db, pid)
        expect(in_db <= set(DIC_VALUE_KEYS),
               "字典域与库内落库取值域同码表（基准＝db_m02.quota_source_tables 的 distinct SQL 读数；"
               "取数范围锚 docs/itest/上游材料/需求 BR-001＝表三甲＋表三乙）"
               " → 库内取值 %s vs 字典域 %s" % (sorted(in_db), sorted(DIC_VALUE_KEYS)))

    elif case["no"] == "m02-s03-c02":
        # c02：设计口径＝与 API-m02-03 同形态对照，本端点 1 项／proposal 端点 0 项（getDics 两侧实现不同）
        _, quota_body = _index(api, API_ID)
        status, proposal_body = _index(api, API_PROPOSAL_ID)
        q_dics = api_m02.dic_items(quota_body) or []
        p_dics = api_m02.dic_items(proposal_body) or []
        expect(status == 200 and api_m02.code_of(quota_body) == "0" and api_m02.code_of(proposal_body) == "0",
               '两页初始化同请求体形态均应 HTTP 200＋code="0"（基准＝契约表 §m02 API-m02-03／API-m02-05 行）'
               " → 实际 HTTP=%s quota code=%s proposal code=%s"
               % (status, api_m02.code_of(quota_body), api_m02.code_of(proposal_body)))
        expect(len(q_dics) == EXPECTED_DIC_ITEMS and len(p_dics) == EXPECTED_PROPOSAL_DIC_ITEMS,
               "本端点 dicItems 长度=1、proposal 端点长度=0（基准＝接口测试设计 m02-s03-c02；"
               "SwExtractAppService.java:177-189 返回字典项 vs SwProposalAppService.java:57-59 返回空列表）"
               " → 实际 quota=%s proposal=%s" % (len(q_dics), len(p_dics)))
        expect(sorted(_values_of(q_dics)) == sorted(DIC_VALUE_KEYS),
               "对照后本端点码值仍＝码表两码值（基准＝docs/sql/02-dict.sql:83-84，前端按 item.name→values 写入"
               " selectUpdate＝web/src/views/extract/result/index.vue:203-207） → 实际 %s" % (_values_of(q_dics),))

    else:  # m02-s03-c03
        # c03：设计口径＝缺 bwTicket → HTTP 401；框架侧 403／业务失败映射本仓无源码＝不断（禁断 403/500）
        status, body = _index(anon_api, API_ID)
        expect(status == 401,
               "缺 bwTicket 应 HTTP 401 未登录（基准＝接口测试设计 m02-s03-c03；bwTicket 缺失/过期口径"
               "＝web/src/utils/request.js:94） → 实际 HTTP=%s" % status)
        expect(api_m02.data_of(body) is None,
               "未登录响应无业务 data（红线①：HTTP 层断言必须带内容核对；框架侧 403／业务失败映射本仓无源码＝不断）"
               " → 实际 code=%s data=%s" % (api_m02.code_of(body), api_m02.data_of(body)))
