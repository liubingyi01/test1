# -*- coding: utf-8 -*-
"""m06-s03 装置性材料明细分页（API-m06-02 POST /result/material/load.do）。

设计页＝docs/itest/itestcases/m06_对比成果输出/m06-s03-load.html，
参数集＝镜像数据源 cases[]；种子基准＝P-A 材料 5 行（MATCHED 3／UNMATCHED 2，名称含「电缆」2 行），
固定排序 source_table,source_row_no,id（SwResult_SqlMap.xml:217），UNMATCHED 空值不填占位
（SwResultController.java:126-128）。
"""
import pytest

import db_m06
from common.expect import expect

pytestmark = pytest.mark.m06

PATH = "/result/material/load.do"
_NULLABLE_FIELDS = ("matchedName", "stdPrice", "stdTotalPrice", "priceDiff")


def _post(api, body):
    status, resp = api.post_do(PATH, body)
    return status, resp, (resp or {}).get("data") or {}


def test_m06_s03_c1_default_and_unmatched_nulls(api):
    """镜像 m06-s03-c1｜params={"projectId":"m06test-P-A"}｜expect=count=5、items 5 行；UNMATCHED 2 行
    matchedName/stdPrice/stdTotalPrice/priceDiff 全 null，MATCHED 3 行同四字段非空。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s03-c1：材料清单查询成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("count") == 5,
           "m06-s03-c1：data.count=5（接口测试设计 m06-s03 基准：P-A 种子材料 5 行）→ 实际 count=%s" % data.get("count"))
    items = data.get("items") or []
    un = [it for it in items if it.get("matchStatus") == "UNMATCHED"]
    ma = [it for it in items if it.get("matchStatus") == "MATCHED"]
    expect(len(un) == 2 and len(ma) == 3,
           "m06-s03-c1：items 中 UNMATCHED 2 行、MATCHED 3 行（接口测试设计 m06-s03 种子基准）→ 实际 %s/%s"
           % (len(un), len(ma)))
    expect(un and all(it.get(f) is None for it in un for f in _NULLABLE_FIELDS),
           "m06-s03-c1：UNMATCHED 行 matchedName/stdPrice/stdTotalPrice/priceDiff 全为 null（后端不填占位值，"
           "接口测试设计 m06-s03 基准，SwResultController.java:126-128）→ 实际样例=%s" % (un[0] if un else None))
    expect(ma and all(it.get(f) is not None for it in ma for f in _NULLABLE_FIELDS),
           "m06-s03-c1：MATCHED 行同四字段均非空（与 UNMATCHED 构成分形对照，接口测试设计 m06-s03 基准）→ 实际样例=%s"
           % (ma[0] if ma else None))


def test_m06_s03_c2_match_status_filter(api):
    """镜像 m06-s03-c2｜params=+matchStatus=UNMATCHED｜expect=count=2、每行 matchStatus=UNMATCHED
    （等值筛选无枚举白名单，SwResult_SqlMap.xml:136-138）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "matchStatus": "UNMATCHED"})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s03-c2：状态筛选成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("count") == 2,
           "m06-s03-c2：data.count=2（接口测试设计 m06-s03 基准：种子 UNMATCHED 2 行）→ 实际 count=%s" % data.get("count"))
    items = data.get("items") or []
    expect(items and all(it.get("matchStatus") == "UNMATCHED" for it in items),
           "m06-s03-c2：items 每行 matchStatus=UNMATCHED（等值筛选，接口测试设计 m06-s03 基准）→ 实际状态集合=%s"
           % sorted({it.get("matchStatus") for it in items}))


def test_m06_s03_c3_material_name_like(api):
    """镜像 m06-s03-c3｜params=+materialName=电缆｜expect=count=2、每行 materialName 含「电缆」
    （前后模糊 LIKE concat，预编译无注入面，SwResult_SqlMap.xml:139-141）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "materialName": "电缆"})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s03-c3：名称模糊查询成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("count") == 2,
           "m06-s03-c3：data.count=2（接口测试设计 m06-s03 基准：名称含「电缆」的种子 2 行）→ 实际 count=%s" % data.get("count"))
    items = data.get("items") or []
    expect(items and all("电缆" in (it.get("materialName") or "") for it in items),
           "m06-s03-c3：items 每行 materialName 含「电缆」（前后模糊口径，接口测试设计 m06-s03 基准）→ 实际名称=%s"
           % [it.get("materialName") for it in items])


def test_m06_s03_c4_fixed_sort_page(api, db):
    """镜像 m06-s03-c4｜params=+pageNo=2,pageSize=2｜expect=items 2 行＝固定排序口径下第 3、4 行种子
    （无排序入参，SwResult_SqlMap.xml:217；pageNo 单键 >1 生效）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "pageNo": 2, "pageSize": 2})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s03-c4：翻页查询成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    items = data.get("items") or []
    snap = [r["material_name"] for r in db_m06.snapshot_material_fixed(db, db_m06.PID_A)][2:4]
    expect(len(items) == 2 and [it.get("materialName") for it in items] == snap,
           "m06-s03-c4：第 2 页 2 行＝固定排序（source_table,source_row_no,id）快照第 3、4 行"
           "（接口测试设计 m06-s03 基准，SQL 直读比序）→ 实际=%s 期望=%s"
           % ([it.get("materialName") for it in items], snap))


def test_m06_s03_c5_blank_project_id(api):
    """镜像 m06-s03-c5｜params={"projectId":" "}｜expect=HTTP 200，code="1"，msg=工程ID不能为空
    （与 compare/load 共用 trim 判空，SwResultAppService.java:800-801）。"""
    status, resp, _data = _post(api, {"projectId": " "})
    expect(status == 200 and str(resp.get("code")) == "1",
           "m06-s03-c5：空白必填＝友好失败态 HTTP 200+code=\"1\"（接口清单 §3.1）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(resp.get("msg") == "工程ID不能为空",
           "m06-s03-c5：msg=工程ID不能为空（接口测试设计 m06-s03 基准文案）→ 实际 msg=%s" % resp.get("msg"))


def test_m06_s03_c6_undict_match_status_converges_empty(api):
    """镜像 m06-s03-c6｜params=+matchStatus=NOT_A_DICT_CODE｜expect=count=0、items=null
    （SQL 无枚举校验，表外值等值匹配空集不报错，SwResult_SqlMap.xml:136-138；字典仅两码 docs/sql/02-dict.sql:129-130）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A, "matchStatus": "NOT_A_DICT_CODE"})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s03-c6：字典表外值不报错（等值筛选无白名单，接口测试设计 m06-s03 基准）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(data.get("count") == 0 and data.get("items") is None,
           "m06-s03-c6：count=0 且 items=null（接口测试设计 m06-s03 基准：空集收敛口径）→ 实际 count=%s items=%r"
           % (data.get("count"), data.get("items")))
