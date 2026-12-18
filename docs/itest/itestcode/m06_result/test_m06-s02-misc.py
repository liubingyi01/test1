# -*- coding: utf-8 -*-
"""m06-s02 分页双键与越界归一（API-m06-01 POST /result/compare/load.do 的 pageNo/pageOffset/pageSize 面）。

设计页＝docs/itest/itestcases/m06_对比成果输出/m06-s02-misc.html，
参数集＝镜像数据源 cases[]；分页口径基准＝SwResultAppService.java:812-817/:832-834/:854-862
（pageSize 夹紧 20..100、pageOffset 双键 >1 时胜出、非正数回落第 1 页）。
"""
import pytest

import db_m06
from common.expect import expect

pytestmark = pytest.mark.m06

PATH = "/result/compare/load.do"


def _post(api, body):
    status, resp = api.post_do(PATH, body)
    return status, resp, (resp or {}).get("data") or {}


def _items(data):
    return data.get("items") or []


def test_m06_s02_c1_page_no_third_page(api, db):
    """镜像 m06-s02-c1｜params=+pageNo=3,pageSize=10｜expect=count=25、items 5 行、首行＝默认排序第 21 行
    （beginNum=(3-1)×10=20，SwResultAppService.java:854-862/:832-834）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "pageNo": 3, "pageSize": 10})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s02-c1：翻页查询成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("count") == 25,
           "m06-s02-c1：count=25 与分页入参无关恒为全量（接口测试设计 m06-s02 基准：种子 25 行）→ 实际 count=%s" % data.get("count"))
    items = _items(data)
    expect(len(items) == 5,
           "m06-s02-c1：第 3 页 10 条窗口下 25 行数据余 5 行（接口测试设计 m06-s02 基准：beginNum=20）→ 实际 %s 行" % len(items))
    snap21 = float(db_m06.snapshot_compare_default(db, db_m06.PID_A)[20]["diff_total"])
    expect(float(items[0].get("diffTotal")) == snap21,
           "m06-s02-c1：首行＝默认口径快照第 21 行 diff_total（接口测试设计 m06-s02 基准，SQL 直读比序）→ 实际首行=%s 期望=%s"
           % (items[0].get("diffTotal"), snap21))


def test_m06_s02_c2_page_offset_wins(api):
    """镜像 m06-s02-c2｜params=+pageOffset=2,pageNo=5,pageSize=10｜expect=10 行与只传 pageNo=2 的第 2 页逐行一致
    （双键同时 >1 时 pageOffset 胜出，SwResultAppService.java:855-857；正证 SwResultAppServiceQueryTest.java:158-181）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "pageOffset": 2, "pageNo": 5, "pageSize": 10})
    status_ref, resp_ref, data_ref = _post(api, {"projectId": db_m06.PID_A, "pageNo": 2, "pageSize": 10})
    expect(status == 200 and status_ref == 200 and str(resp.get("code")) == "0",
           "m06-s02-c2：双键请求与对照请求均成功（契约成功码）→ 实际 HTTP=%s/%s code=%s/%s"
           % (status, status_ref, resp.get("code"), resp_ref.get("code")))
    items, items_ref = _items(data), _items(data_ref)
    expect(len(items) == 10,
           "m06-s02-c2：items 10 行（接口测试设计 m06-s02 基准：pageOffset=2 生效停第 2 页窗口）→ 实际 %s 行" % len(items))
    expect([it.get("diffTotal") for it in items] == [it.get("diffTotal") for it in items_ref],
           "m06-s02-c2：双键并存时 pageOffset 胜出＝与只传 pageNo=2 的响应逐行一致（接口测试设计 m06-s02 基准，"
           "同库快照自对照）→ 实际 offset 页序=%s" % [it.get("diffTotal") for it in items])


def test_m06_s02_c3_page_size_zero_normalized(api):
    """镜像 m06-s02-c3｜params=+pageSize=0｜expect=不报错、items 20 行（pageSize≤0 静默归一缺省 20，
    SwResultAppService.java:812-817）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "pageSize": 0})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s02-c3：pageSize=0 不报错仍成功（归一不拒绝，接口测试设计 m06-s02 基准）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(len(_items(data)) == 20,
           "m06-s02-c3：items 20 行＝缺省页大小（接口测试设计 m06-s02 基准：≤0 归一为 20，SwResultAppService.java:812-817）→ 实际 %s 行"
           % len(_items(data)))


def test_m06_s02_c4_page_size_over_clamped(api):
    """镜像 m06-s02-c4｜params=+pageSize=500｜expect=不报错、items 25 行＝count 全量（>100 夹紧 100 不拒绝，
    种子仅 25 行故全量，SwResultAppService.java:812-817）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "pageSize": 500})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s02-c4：pageSize=500 夹紧不拒绝（接口测试设计 m06-s02 基准）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    items = _items(data)
    expect(len(items) == 25 and len(items) == data.get("count"),
           "m06-s02-c4：items 25 行＝count 全量（接口测试设计 m06-s02 基准：夹紧 100＞种子 25 行，一页装完）→ 实际 %s 行 count=%s"
           % (len(items), data.get("count")))


def test_m06_s02_c5_page_no_negative_falls_back(api):
    """镜像 m06-s02-c5｜params=+pageNo=-1｜expect=与不传 pageNo 的第 1 页响应一致（非正数不满足 pageNo>1
    回落第 1 页，SwResultAppService.java:854-862）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "pageNo": -1})
    status_ref, resp_ref, data_ref = _post(api, {"projectId": db_m06.PID_A})
    expect(status == 200 and status_ref == 200 and str(resp.get("code")) == "0",
           "m06-s02-c5：负页码请求成功不报错（契约成功码）→ 实际 HTTP=%s/%s code=%s/%s"
           % (status, status_ref, resp.get("code"), resp_ref.get("code")))
    items, items_ref = _items(data), _items(data_ref)
    expect(len(items) == 20 and [it.get("diffTotal") for it in items] == [it.get("diffTotal") for it in items_ref],
           "m06-s02-c5：pageNo=-1 与缺省第 1 页 20 行逐行一致（接口测试设计 m06-s02 基准：同库自对照）→ 实际 %s 行" % len(items))
