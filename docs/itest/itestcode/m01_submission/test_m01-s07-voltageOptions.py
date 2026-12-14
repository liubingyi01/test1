# -*- coding: utf-8 -*-
"""m01-s07 电压等级选项查询（API-m01-06 POST /submission/project/voltageOptions.do，JSON）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s07-voltageOptions.html
数据源＝docs/itest/itestcases/_gen/m01.json（参数集镜像 cases[]＝1 行，请求体 {}）。
红线②还原＝前置经单工程导入自建 110kV／220kV 工程各 1 条，模块结束 cleanup 夹具清理（还原）。
"""
import re

import pytest

import m01_common as m01
from common.api import is_ok
from common.expect import expect

pytestmark = pytest.mark.m01

XLSX = m01.xlsx_bytes()
# 参数镜像（设计 cases m01-s07-c1.params）：请求体={}
REQ_BODY = {}

_CREATED = {"batch_nos": []}


@pytest.fixture(scope="module")
def m01_module_cleanup(db):
    """红线②：模块级收尾，删除本模块 ITEST_M01 自建工程/文件与批次行（还原）。"""
    yield
    m01.cleanup(db, _CREATED["batch_nos"])
    _CREATED["batch_nos"].clear()


@pytest.fixture(scope="module")
def seed_voltage(api, m01_module_cleanup):
    """前置（设计 step1）：单工程导入建档 110kV 与 220kV 工程各 1 条（名称带电压）。"""
    for proj, fname in (("ITEST_M01_s07_110kV电压工程", "ITEST_M01_s07_110kV电压工程表样.xlsx"),
                        ("ITEST_M01_s07_220kV电压工程", "ITEST_M01_s07_220kV电压工程表样.xlsx")):
        st, body = m01.import_single(api, [(fname, XLSX)], project_name=proj)
        expect(st == 200 and is_ok(body),
               "s07 前置：建档 %s code=\"0\"（接口测试设计 m01-s07 前置）→ 实际 HTTP=%s code=%s msg=%s"
               % (proj, st, (body or {}).get("code"), (body or {}).get("msg")))
        _CREATED["batch_nos"].append(body["data"].get("batchNo"))


def test_m01_s07_voltage_options(api, seed_voltage):
    """m01-s07-c1：电压数组含自建两档、每元素 {数值}kV、无重复、按数值升序（契约 CAST DECIMAL 升序）。"""
    status, body = api.post_do("/submission/project/voltageOptions.do", REQ_BODY)
    expect(status == 200 and is_ok(body),
           "s07-c1：电压选项 code=\"0\"（接口测试设计 m01-s07-c1 预期）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, (body or {}).get("code"), (body or {}).get("msg")))
    data = (body or {}).get("data")
    expect(isinstance(data, list) and "110kV" in data and "220kV" in data,
           "s07-c1：data 数组同时含「110kV」与「220kV」＝自建两档均出现（接口测试设计 m01-s07-c1 预期①）→ 实际=%s" % data)
    expect(all(re.match(r"^\d+(\.\d+)?kV$", str(x)) for x in data),
           "s07-c1：每元素匹配 {数值}kV 格式（需求册 BR-006，契约 API-m01-06）→ 实际=%s" % data)
    expect(len(data) == len(set(data)),
           "s07-c1：数组无重复值＝SQL 去重（契约 API-m01-06 DISTINCT，接口测试设计 m01-s07-c1 预期②）→ 实际=%s" % data)
    nums = [float(str(x)[:-2]) for x in data]
    expect(nums == sorted(nums),
           "s07-c1：按去掉 kV 后数值升序（契约 API-m01-06 CAST DECIMAL 升序，接口测试设计 m01-s07-c1 预期③）→ 实际=%s" % nums)
