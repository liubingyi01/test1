# -*- coding: utf-8 -*-
"""m03-s08 标准作业条目分页核对（只读条目库＋排序白名单）——设计页 m03-s08-misc.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s08].cases[]` 逐行镜像（11 行）；
count／首行／条件行数一律取 db_m03 的库内读数作独立基准。本文件纯查询＝READ_ONLY。
条目库实值正本＝docs/sql/03-init-data.sql LARI-15 段（预置 12 条、source_lib 全为 SAMPLE、
quota_code=Q-GLK-110 重复 3 条、job_name 含「隔离开关」4 条）。
"""
import pytest

import api_m03
import db_m03
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s08"
API_ID = "API-m03-19"

# StdJobVO 投影键集合（正本＝StdJobVO.java:22-53 字段清单 ＋ SwStdJobRefAppService.java:141-154）
VO_KEYS = {"id", "jobCode", "jobName", "quotaCode", "voltageLevel", "deviceType",
           "jobUnit", "laborQuota", "materialQuota", "machineQuota", "totalQuota"}
# 隐藏列：VO 不上送（StdJobVO.java:9-11 类注释）
HIDDEN_KEYS = {"sourceLib", "syncTime", "creator", "creatorUserId", "createTime", "updateTime"}
# 缺省页大小与上限（契约表 API-m03-19 pageSize 行，取证 SwStdJobRefAppService.java:40/:43、:121-128）
DEFAULT_PAGE_SIZE = 20
MAX_PAGE_SIZE = 100
JOB_NAME_PART = "隔离开关"
VOLTAGE = "110kV"
DEVICE = "变压器"
SOURCE_LIB = "SAMPLE"

CASES = [
    {"no": "m03-s08-c01", "kind": "正常", "violate": None, "params": "body={}（全缺省）",
     "expect": "items.length=min(20,全表行数)、count＝全表行数、items[0].jobCode＝库内 job_code 最小值"},
    {"no": "m03-s08-c02", "kind": "正常", "violate": None, "params": "body={\"jobCode\":<真实条目编码>}",
     "expect": "items.length=1 且 jobCode 等值命中、count=1（唯一键 uk_job_code）"},
    {"no": "m03-s08-c03", "kind": "正常", "violate": None, "params": "body={\"quotaCode\":<重复定额编码>}",
     "expect": "items.length≥2 且每项 quotaCode 等值（一码多条目 BR-002）"},
    {"no": "m03-s08-c04", "kind": "正常", "violate": None,
     "params": "body={\"jobName\":\"隔离开关\",\"pageOffset\":1,\"pageSize\":2}",
     "expect": "items 每项含子串「隔离开关」；count＝库内 like 行数＝4（>pageSize，count 不随 pageSize 变）"},
    {"no": "m03-s08-c05", "kind": "正常", "violate": None,
     "params": "body={\"voltageLevel\":\"110kV\",\"deviceType\":\"变压器\"}",
     "expect": "items 每项两列均等值（AND），count＝库内两条件行数"},
    {"no": "m03-s08-c06", "kind": "正常", "violate": None, "params": "body={\"sourceLib\":\"SAMPLE\"}",
     "expect": "count＝库内 source_lib='SAMPLE' 行数，但 items[] 内不出现 sourceLib/syncTime 键（VO 裁剪）"},
    {"no": "m03-s08-c07", "kind": "正常", "violate": None,
     "params": "body={\"pageOffset\":2,\"pageSize\":5,\"sortName\":\"jobCode\",\"sortOrder\":\"DESC\"}",
     "expect": "items.length＝min(5, max(0,count-5))；items 的 jobCode 序列为逆序（方向大小写不敏感）"},
    {"no": "m03-s08-c08", "kind": "异常", "violate": "边界值", "params": "body={\"pageOffset\":-1,\"pageSize\":0}",
     "expect": "code=「0」而非报错：pageSize=0 归一 20、pageOffset=-1 归一第 1 页，items 与全缺省逐条相同"},
    {"no": "m03-s08-c09", "kind": "异常", "violate": "边界值", "params": "body={\"pageOffset\":1,\"pageSize\":500}",
     "expect": "code=「0」；items.length=min(100,count)——500 夹到上限 100 而非整表返回"},
    {"no": "m03-s08-c10", "kind": "异常", "violate": "格式", "params": "body={\"sortName\":\"drop table\"}",
     "expect": "HTTP 200＋code=「1」＋msg=「不支持的排序字段: drop table」＋data=null（禁断 500）"},
    {"no": "m03-s08-c11", "kind": "异常", "violate": "格式",
     "params": "body={\"sortName\":\"jobCode\",\"sortOrder\":\"descending\"}",
     "expect": "HTTP 200＋code=「1」＋msg=「排序方向仅支持 asc / desc: descending」＋data=null"},
]


def _load(api, **fields):
    body = api_m03.body_of(**fields)
    return api.post_do(api_m03.path(API_ID), body)


def _items(data):
    return (data or {}).get("items") or []


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES,
                         ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07", "c08", "c09", "c10", "c11"])
def test_m03_s08_stdjob_load(api, db, std_job_code, case):
    """一参数化行＝设计用例一行（c01…c11 ↔ m03-s08-c{K}）。"""
    # 数值断言基准＝db_m03 的库内 count/默认序读数（独立于被测响应），
    # 口径正本＝契约表 API-m03-19 行＋SwStdJobRef_SqlMap.xml:28 默认排序。
    if case["no"] == "m03-s08-c01":
        total = db_m03.std_job_count(db)
        first = db_m03.std_job_default_first(db)
        status, body = _load(api)
        data = api_m03.data_of(body)
        items = _items(data)
        expect(status == 200 and api_m03.code_of(body) == "0",
               'HTTP 200＋code="0" → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(data.get("count") == total,
               "count＝t_sw_std_job_ref 全表行数（基准＝SQL count(*)） → 实际 %s vs 库内 %s"
               % (data.get("count"), total))
        expect(len(items) == min(DEFAULT_PAGE_SIZE, total),
               "缺省页大小 20 生效（基准＝契约 API-m03-19 pageSize 行，夹逼源码 SwStdJobRefAppService.java:121-128）"
               " → 实际 items=%s，库内总行数=%s" % (len(items), total))
        expect(items and items[0]["jobCode"] == first.get("job_code"),
               "首行＝库内默认序（t.job_code ASC, t.id ASC）首行 job_code → 实际 %s vs 库内 %s"
               % (items and items[0].get("jobCode"), first.get("job_code")))
        expect(all(set(it.keys()) <= (VO_KEYS | HIDDEN_KEYS) for it in items),
               "items[] 只含 StdJobVO 投影键（基准＝StdJobVO.java:22-53 字段清单）→ 实际首行键 %s"
               % (items and sorted(items[0].keys()),))

    elif case["no"] == "m03-s08-c02":
        status, body = _load(api, jobCode=std_job_code)
        data = api_m03.data_of(body)
        items = _items(data)
        base = db_m03.std_job_count(db, "job_code=%s", (std_job_code,))
        expect(status == 200 and api_m03.code_of(body) == "0",
               '唯一键等值命中 → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(base == 1 and data.get("count") == 1 and len(items) == 1,
               "uk_job_code 唯一 → count=items.length=库内行数=1（基准＝SQL count(*)，docs/sql/01-ddl.sql:182）"
               " → 实际 count=%s items=%s 库内=%s" % (data.get("count"), len(items), base))
        expect(items and items[0]["jobCode"] == std_job_code,
               "items[0].jobCode 等值命中入参 → 实际 %s vs 入参 %s"
               % (items and items[0].get("jobCode"), std_job_code))

    elif case["no"] == "m03-s08-c03":
        dup = db_m03.std_job_dup_quota_code(db)
        if not dup:
            pytest.skip("t_sw_std_job_ref 无 quota_code 重复行＝BR-002 前置数据不足（缺陷 test-m03-02 记因）")
        _, body = _load(api, quotaCode=dup)
        data = api_m03.data_of(body)
        items = _items(data)
        base = db_m03.std_job_count(db, "quota_code=%s", (dup,))
        expect(base >= 2,
               "前置：quota_code 非唯一、存在一码多条目（基准＝docs/sql/01-ddl.sql:183 普通索引＋BR-002）"
               " → 库内 %s 重复 %s 行" % (dup, base))
        expect(len(items) == min(MAX_PAGE_SIZE, base),
               "等值命中行数＝库内同条件行数（基准＝SQL count(*)） → 实际 items=%s vs 库内 %s"
               % (len(items), base))
        expect(items and all(it["quotaCode"] == dup for it in items),
               "items[] 的 quotaCode 全部等于入参 → 实际 %s" % (items and [it.get("quotaCode") for it in items][:5],))

    elif case["no"] == "m03-s08-c04":
        _, body = _load(api, jobName=JOB_NAME_PART, pageOffset=1, pageSize=2)
        data = api_m03.data_of(body)
        items = _items(data)
        base = db_m03.std_job_count(db, "job_name like concat('%',%s,'%')", (JOB_NAME_PART,))
        expect(base > 2,
               "前置：like 命中行数需 >pageSize=2 才能证 count 不随分页变化（基准＝SQL count(*)）"
               " → 库内命中 %s 行" % base)
        expect(len(items) == 2,
               "第 1 页 pageSize=2 生效 → 实际 items=%s vs pageSize=2" % (len(items),))
        expect(data.get("count") == base,
               "count＝库内 job_name like 行数、不随 pageSize 变化（基准＝SQL count(*)）"
               " → 实际 count=%s vs 库内 %s" % (data.get("count"), base))
        expect(items and all(JOB_NAME_PART in (it["jobName"] or "") for it in items),
               "like 语义＝items 每项 jobName 含子串 → 实际 %s"
               % (items and [it.get("jobName") for it in items][:3],))

    elif case["no"] == "m03-s08-c05":
        _, body = _load(api, voltageLevel=VOLTAGE, deviceType=DEVICE)
        data = api_m03.data_of(body)
        items = _items(data)
        base = db_m03.std_job_count(db, "voltage_level=%s and device_type=%s", (VOLTAGE, DEVICE))
        if base == 0:
            pytest.skip("条目库无 voltage_level=110kV 且 device_type=变压器 的预置行＝数据前置不足"
                        "（样例正本 docs/sql/03-init-data.sql，缺陷 test-m03-02 记因）")
        expect(len(items) == min(DEFAULT_PAGE_SIZE, base) and data.get("count") == base,
               "两等值条件 AND：items/count＝库内两条件行数（基准＝SQL count(*)）"
               " → 实际 items=%s count=%s vs 库内 %s" % (len(items), data.get("count"), base))
        expect(items and all(it["voltageLevel"] == VOLTAGE and it["deviceType"] == DEVICE for it in items),
               "items[] 两列均命中（两列非字典、不校验合法性，SwStdJobRef_SqlMap.xml:79-84）→ 实际 %s"
               % (items and [(it.get("voltageLevel"), it.get("deviceType")) for it in items][:3],))

    elif case["no"] == "m03-s08-c06":
        _, body = _load(api, sourceLib=SOURCE_LIB)
        data = api_m03.data_of(body)
        items = _items(data)
        base = db_m03.std_job_count(db, "source_lib=%s", (SOURCE_LIB,))
        expect(data.get("count") == base,
               "count＝库内 source_lib=SAMPLE 行数（基准＝SQL count(*)，样例见 docs/sql/03-init-data.sql）"
               " → 实际 count=%s vs 库内 %s" % (data.get("count"), base))
        expect(items and not (set(items[0].keys()) & HIDDEN_KEYS),
               "响应 VO 已裁剪 sourceLib/syncTime/审计列（基准＝StdJobVO.java:9-11 类注释"
               "＋投影 SwStdJobRefAppService.java:141-154）→ 实际首行键 %s"
               % (items and sorted(items[0].keys()),))

    elif case["no"] == "m03-s08-c07":
        total = db_m03.std_job_count(db)
        _, body = _load(api, pageOffset=2, pageSize=5, sortName="jobCode", sortOrder="DESC")
        data = api_m03.data_of(body)
        items = _items(data)
        expect(len(items) == min(5, max(0, total - 5)),
               "第 2 页行偏移＝(pageOffset-1)*pageSize（基准＝PageParamSupport.java:52-54＋库内总行数 %s）"
               " → 实际 items=%s vs 期望 %s" % (total, len(items), min(5, max(0, total - 5))))
        codes = [it["jobCode"] for it in items]
        expect(codes == sorted(codes, reverse=True),
               "sortOrder=DESC 归一生效、items 按 jobCode 逆序（大小写不敏感，SortParamSanitizer.java:88-94）"
               " → 实际序列 %s" % (codes[:5],))

    elif case["no"] == "m03-s08-c08":
        _, default_body = _load(api)
        _, body = _load(api, pageOffset=-1, pageSize=0)
        data = api_m03.data_of(body)
        items = _items(data)
        base_items = _items(api_m03.data_of(default_body))
        expect(api_m03.code_of(body) == "0",
               '越界分页不报错、走归一路径 → 实际 code=%s msg=%s'
               % (api_m03.code_of(body), (body or {}).get("msg")))
        expect([it["id"] for it in items] == [it["id"] for it in base_items],
               "pageSize=0 归一 20、pageOffset=-1 归一第 1 页（基准＝SwStdJobRefAppService.java:121-128"
               "＋PageParamSupport.java:52-54 的归一口径）→ 实际 %s 条 vs 全缺省 %s 条"
               % (len(items), len(base_items)))

    elif case["no"] == "m03-s08-c09":
        total = db_m03.std_job_count(db)
        _, body = _load(api, pageOffset=1, pageSize=500)
        data = api_m03.data_of(body)
        items = _items(data)
        expect(len(items) == min(MAX_PAGE_SIZE, total),
               "pageSize=500 夹到上限 100 而非整表返回（基准＝契约 API-m03-19 pageSize 行，"
               "常量 SwStdJobRefAppService.java:40/:43）→ 实际 items=%s，夹逼上界=%s，库内总行数=%s"
               % (len(items), MAX_PAGE_SIZE, total))

    elif case["no"] == "m03-s08-c10":
        status, body = _load(api, sortName="drop table")
        expect(status == 200 and api_m03.code_of(body) == "1",
               '排序白名单不命中 → HTTP 200＋code="1"（禁断 403/500）→ 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(body)))
        expect(body["msg"] == "不支持的排序字段: drop table",
               "msg 逐字（基准＝契约表 API-m03-19 err_impl 行，文案 SortParamSanitizer.java:103）"
               " → 实际 msg=%s" % (body and body["msg"]))
        expect(api_m03.data_of(body) is None,
               "失败包络 data=null，不退化返回数据 → 实际 data=%s" % (api_m03.data_of(body),))

    else:  # m03-s08-c11
        status, body = _load(api, sortName="jobCode", sortOrder="descending")
        expect(status == 200 and api_m03.code_of(body) == "1",
               '方向违例同样走业务失败包络 → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(body["msg"] == "排序方向仅支持 asc / desc: descending",
               "msg 逐字含空格与斜杠（基准＝契约表 API-m03-19 err_impl 行，文案 SortParamSanitizer.java:91）"
               " → 实际 msg=%s" % (body and body["msg"]))
        expect(api_m03.data_of(body) is None,
               "不退化为默认排序返回数据 → 实际 data=%s" % (api_m03.data_of(body),))
