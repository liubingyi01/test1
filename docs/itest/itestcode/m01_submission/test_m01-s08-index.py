# -*- coding: utf-8 -*-
"""m01-s08 工程列表页字典初始化（API-m01-08 POST /submission/project/index.do，JSON）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s08-index.html
数据源＝docs/itest/itestcases/_gen/m01.json（1 条用例，请求体={}，镜像 cases[] c1）。
只读接口，无库内数据前置、无写库无需还原（restore＝只读）。
框架继承 CRUD 本仓无源码：只断本仓 getDics 覆盖内容（SwProjectAppService.java:228-248）
与前端消费键 data.dicItems[].name/values，框架外壳其余键不断言。
"""
import pytest

from common.api import is_ok
from common.expect import expect

pytestmark = pytest.mark.m01

READ_ONLY = True  # 本脚本纯查询不写库（红线②纯读豁免声明）

# 参数镜像（设计 cases m01-s08-c1.params）：请求体={}
REQ_BODY = {}
# 独立基准＝本仓 getDics 覆盖枚举（契约 API-m01-08／需求册字段字典，逐对 value/label）
CONTRACT_COST_FILE_TYPE = {("BUDGET", "概算"), ("SETTLEMENT", "结算"), ("ESTIMATE", "估算")}
CONTRACT_PROCESS_STATUS = {("PENDING", "待处理"), ("RUNNING", "处理中"),
                           ("DONE", "已完成"), ("FAILED", "失败")}


def _dic_item(body, name):
    items = ((body or {}).get("data") or {}).get("dicItems")
    items = items if isinstance(items, list) else []
    return next((it for it in items if isinstance(it, dict) and it.get("name") == name), None)


def test_m01_s08_c1_dic_items(api):
    """c1 请求体={}：code="0"；costFileType 三对＋processStatus 四对；无 voltageLevel 项。"""
    status, body = api.post_do("/submission/project/index.do", REQ_BODY)
    expect(status == 200 and is_ok(body),
           "s08-c1：字典初始化 code=\"0\"（接口测试设计 m01-s08-c1 预期）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, (body or {}).get("code"), (body or {}).get("msg")))
    items = ((body or {}).get("data") or {}).get("dicItems")
    expect(isinstance(items, list) and bool(items),
           "s08-c1：data.dicItems 为非空数组＝前端消费键（契约 API-m01-08）→ 实际=%r" % (items,))
    cost = _dic_item(body, "costFileType")
    process = _dic_item(body, "processStatus")
    expect(cost is not None and process is not None,
           "s08-c1：dicItems 同时存在 name=costFileType 与 name=processStatus 两项（契约 API-m01-08）→ 实际=%s"
           % [it.get("name") for it in items if isinstance(it, dict)])
    pairs_cost = {(v.get("value"), v.get("label")) for v in (cost or {}).get("values") or []
                  if isinstance(v, dict)}
    pairs_process = {(v.get("value"), v.get("label")) for v in (process or {}).get("values") or []
                     if isinstance(v, dict)}
    expect(CONTRACT_COST_FILE_TYPE <= pairs_cost,
           "s08-c1：costFileType.values ⊇ 独立基准三对 BUDGET概算/SETTLEMENT结算/ESTIMATE估算"
           "（契约 SW_COST_FILE_TYPE）→ 实际=%s" % sorted(pairs_cost))
    expect(CONTRACT_PROCESS_STATUS <= pairs_process,
           "s08-c1：processStatus.values ⊇ 独立基准四对 PENDING待处理/RUNNING处理中/DONE已完成/FAILED失败"
           "（契约 SW_PROJECT_STATUS）→ 实际=%s" % sorted(pairs_process))
    expect(all(not (isinstance(it, dict) and it.get("name") == "voltageLevel") for it in items),
           "s08-c1：dicItems 不存在 name=voltageLevel 项＝电压选项走独立接口 API-m01-06"
           "（接口测试设计 m01-s08-c1 预期）→ 实际=%s" % [it.get("name") for it in items if isinstance(it, dict)])
