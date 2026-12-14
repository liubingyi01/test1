# -*- coding: utf-8 -*-
"""m01-s06 工程列表分页查询·筛选与排序（API-m01-05 POST /submission/project/load.do，JSON）。

设计页＝docs/itest/itestcases/m01_送审资料导入/m01-s06-load.html
数据源＝docs/itest/itestcases/_gen/m01.json（15 条用例＝OAT 单参数取值，逐函数镜像 cases[] c1…c15，
取值与逐用例预期逐行照抄；独立基准一律现取 SQL 快照，禁拿被测响应自算自证）。
红线②还原＝前置经单工程导入自建 ITEST_M01 前缀工程 2 条＋1 条 DB 置 cost_file_type=SETTLEMENT
（写自建行），模块结束 cleanup 夹具清理文件行→工程行→批次行（SETTLEMENT 随工程行删除一并消失）。
"""
import re

import pytest

import m01_common as m01
from common.api import is_ok
from common.db import execute as sql_exec, query as sql_query
from common.expect import expect

pytestmark = pytest.mark.m01

XLSX = m01.xlsx_bytes()
LOAD = "/submission/project/load.do"
SEED_A_NAME = "ITEST_M01_s06_110kV甲工程"
SEED_B_NAME = "ITEST_M01_s06_220kV乙工程"

# 参数集镜像（＝设计 cases[] 的 params 文本，函数体逐条使用）：
# c1 条件=空对象{}；c2 projectName=ITEST_M01；c3 voltageLevel=110kV；c4 costFileType=SETTLEMENT；
# c5 processStatus=PENDING；c6 batchNo=自建行 batch_no；c7 id=自建工程 id；c8 batchId=自建行 batch_id；
# c9 pageOffset=2,pageSize=1；c10 pageOffset=1,pageSize=500；c11 pageOffset=0,pageSize=20；
# c12 beginNum=5,pageSize=20；c13 sortName=dropTable；c14 sortName=createTime,sortOrder=up；
# c15 sortName=createTime,sortOrder=asc
_CREATED = {"batch_nos": []}


@pytest.fixture(scope="module")
def m01_module_cleanup(db):
    """红线②：模块级收尾，删除本模块 ITEST_M01 自建工程/文件与其批次行（还原，含 SETTLEMENT 造数行）。"""
    yield
    m01.cleanup(db, _CREATED["batch_nos"])
    _CREATED["batch_nos"].clear()


@pytest.fixture(scope="module")
def seed(api, db, m01_module_cleanup):
    """前置（设计 precondition）：单工程导入自建 110kV／220kV 工程各 1 条，1 条 DB 置 SETTLEMENT（写自建行）。"""
    out = {"batch_nos": []}
    for name, file_name in ((SEED_A_NAME, "ITEST_M01_s06_110kV甲工程表样.xlsx"),
                            (SEED_B_NAME, "ITEST_M01_s06_220kV乙工程表样.xlsx")):
        st, body = m01.import_single(api, [(file_name, XLSX)], project_name=name)
        expect(st == 200 and is_ok(body),
               "s06 前置：建档工程 %s code=\"0\"（接口测试设计 m01-s06 前置）→ 实际 HTTP=%s code=%s msg=%s"
               % (name, st, (body or {}).get("code"), (body or {}).get("msg")))
        d = body["data"]
        out["batch_nos"].append(d.get("batchNo"))
        _CREATED["batch_nos"].append(d.get("batchNo"))
        if name == SEED_A_NAME:
            out["a"] = d
        else:
            out["b"] = d
    n = sql_exec(db, "UPDATE %s SET cost_file_type='SETTLEMENT' WHERE id=%%s" % m01.T_PROJECT,
                 (out["a"]["projectId"],), intent="造数：自建 110kV 工程置 cost_file_type=SETTLEMENT（只写自建行）")
    expect(n == 1, "s06 前置：SETTLEMENT 造数只影响自建工程 1 行（接口测试设计 m01-s06 前置）→ 实际影响 %s 行" % n)
    return out


def _items(body):
    return ((body or {}).get("data") or {}).get("items") or []


def _count(body):
    return int(((body or {}).get("data") or {}).get("count") or 0)


def _ids(items):
    return [it.get("id") for it in items]


def test_m01_s06_c1_empty_condition_baseline(api, db, seed):
    """c1 条件=空对象{}：count=SQL 全表 COUNT 基准，items≤20（pageSize 缺省），投影字段齐。"""
    n_all = sql_query(db, "SELECT COUNT(*) AS n FROM %s" % m01.T_PROJECT, (),
                      intent="对账：工程表全表行数（SQL 独立基准）")[0]["n"]
    status, body = api.post_do(LOAD, {})
    expect(status == 200 and is_ok(body),
           "s06-c1：空条件查询 code=\"0\"（接口测试设计 m01-s06-c1 预期）→ 实际 HTTP=%s code=%s msg=%s"
           % (status, (body or {}).get("code"), (body or {}).get("msg")))
    items = _items(body)
    expect(_count(body) == int(n_all),
           "s06-c1：data.count=SQL 全表 COUNT(*)（独立基准，接口测试设计 m01-s06-c1 预期①）→ 接口=%s SQL=%s"
           % (_count(body), n_all))
    expect(len(items) <= 20,
           "s06-c1：items 行数≤20＝pageSize 缺省 20（契约 API-m01-05 分页缺省）→ 实际=%s" % len(items))
    if items:
        missing = {"id", "projectName", "processStatus", "batchNo", "createTime"} - set(items[0])
        expect(not missing,
               "s06-c1：items 行含 id/projectName/processStatus/batchNo/createTime（接口测试设计 m01-s06-c1 预期②）"
               "→ 缺=%s" % sorted(missing))
        expect(re.match(r"^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$", str(items[0]["createTime"])),
               "s06-c1：createTime 为 yyyy-MM-dd HH:mm:ss 字符串（接口测试设计 m01-s06-c1 预期②）→ 实际=%r"
               % items[0]["createTime"])


def test_m01_s06_c2_project_name_fuzzy(api, db, seed):
    """c2 projectName=ITEST_M01：每行含模糊词，count=SQL 同条件 COUNT，自建 2 条均在 items。"""
    n_like = sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE project_name LIKE %%s" % m01.T_PROJECT,
                       ("%%" + m01.PREFIX + "%%",),
                       intent="对账：projectName 模糊同条件行数（SQL 独立基准）")[0]["n"]
    _st, body = api.post_do(LOAD, {"projectName": m01.PREFIX})
    items = _items(body)
    expect(all(m01.PREFIX in str(it.get("projectName")) for it in items) and items,
           "s06-c2：返回行 projectName 全部含 ITEST_M01（接口测试设计 m01-s06-c2 预期①）→ 实际=%s"
           % _ids(items))
    expect(_count(body) == int(n_like),
           "s06-c2：data.count=SQL COUNT project_name LIKE %ITEST_M01%（独立基准，接口测试设计 m01-s06-c2 预期②）"
           "→ 接口=%s SQL=%s" % (_count(body), n_like))
    seed_ids = {seed["a"]["projectId"], seed["b"]["projectId"]}
    expect(seed_ids <= set(_ids(items)),
           "s06-c2：自建 2 条工程均在 items＝默认 create_time DESC 首页（接口测试设计 m01-s06-c2 预期③）→ 实际=%s"
           % _ids(items))


def test_m01_s06_c3_voltage_filter(api, db, seed):
    """c3 voltageLevel=110kV：每行 110kV，count=SQL 同条件，自建 110kV 工程命中。"""
    n_sql = sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE voltage_level='110kV'" % m01.T_PROJECT, (),
                      intent="对账：voltage_level=110kV 同条件行数（SQL 独立基准）")[0]["n"]
    _st, body = api.post_do(LOAD, {"voltageLevel": "110kV"})
    items = _items(body)
    expect(all(it.get("voltageLevel") == "110kV" for it in items),
           "s06-c3：返回行 voltageLevel 全部=110kV（接口测试设计 m01-s06-c3 预期①）→ 实际=%s"
           % sorted({it.get("voltageLevel") for it in items}))
    expect(_count(body) == int(n_sql),
           "s06-c3：data.count=SQL COUNT voltage_level='110kV'（独立基准，接口测试设计 m01-s06-c3 预期②）"
           "→ 接口=%s SQL=%s" % (_count(body), n_sql))
    expect(seed["a"]["projectId"] in _ids(items),
           "s06-c3：自建 110kV 工程命中（接口测试设计 m01-s06-c3 预期③）→ 实际=%s" % _ids(items))


def test_m01_s06_c4_cost_file_type(api, db, seed):
    """c4 costFileType=SETTLEMENT：count=SQL COUNT 同条件，items 含 DB 造数工程。"""
    n_sql = sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE cost_file_type='SETTLEMENT'" % m01.T_PROJECT, (),
                      intent="对账：cost_file_type=SETTLEMENT 同条件行数（SQL 独立基准）")[0]["n"]
    _st, body = api.post_do(LOAD, {"costFileType": "SETTLEMENT"})
    items = _items(body)
    expect(_count(body) == int(n_sql),
           "s06-c4：data.count=SQL COUNT cost_file_type=SETTLEMENT（独立基准，接口测试设计 m01-s06-c4 预期①）"
           "→ 接口=%s SQL=%s" % (_count(body), n_sql))
    expect(all(it.get("costFileType") == "SETTLEMENT" for it in items)
           and seed["a"]["projectId"] in _ids(items),
           "s06-c4：每行 costFileType=SETTLEMENT 且 items 含 DB 造数工程（接口测试设计 m01-s06-c4 预期②）→ 实际=%s"
           % _ids(items))


def test_m01_s06_c5_process_status(api, db, seed):
    """c5 processStatus=PENDING：每行 PENDING，count=SQL 同条件（reprocess 断言后立即读数，容忍队列时序噪声）。"""
    n_sql = sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE process_status='PENDING'" % m01.T_PROJECT, (),
                      intent="对账：process_status=PENDING 同条件行数（SQL 独立基准）")[0]["n"]
    _st, body = api.post_do(LOAD, {"processStatus": "PENDING"})
    items = _items(body)
    expect(all(it.get("processStatus") == "PENDING" for it in items),
           "s06-c5：返回行 processStatus 全部=PENDING（接口测试设计 m01-s06-c5 预期①）→ 实际=%s"
           % sorted({it.get("processStatus") for it in items}))
    expect(_count(body) == int(n_sql),
           "s06-c5：data.count=SQL COUNT process_status='PENDING'（独立基准，接口测试设计 m01-s06-c5 预期②）"
           "→ 接口=%s SQL=%s" % (_count(body), n_sql))


def test_m01_s06_c6_batch_no_filter(api, db, seed):
    """c6 batchNo=自建工程行 batch_no：每行等于该值，items 行数=该批次工程数（SQL 基准）。"""
    bno = seed["a"]["batchNo"]
    n_sql = sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE batch_no=%%s" % m01.T_PROJECT, (bno,),
                      intent="对账：batch_no 同值行数（SQL 独立基准）")[0]["n"]
    _st, body = api.post_do(LOAD, {"batchNo": bno})
    items = _items(body)
    expect(items and all(it.get("batchNo") == bno for it in items),
           "s06-c6：返回行 batchNo 全部＝入参批次号（接口测试设计 m01-s06-c6 预期①）→ 实际=%s"
           % sorted({it.get("batchNo") for it in items}))
    expect(len(items) == int(n_sql),
           "s06-c6：items 行数=该批次工程数（独立基准＝SQL COUNT batch_no，接口测试设计 m01-s06-c6 预期②）"
           "→ 接口=%s SQL=%s" % (len(items), n_sql))


def test_m01_s06_c7_id_filter(api, db, seed):
    """c7 id=自建工程 id：items 恰 1 行且 id 等于入参。"""
    pid = seed["a"]["projectId"]
    n_sql = sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE id=%%s" % m01.T_PROJECT, (pid,),
                      intent="对账：按工程 id 同条件行数（SQL 独立基准）")[0]["n"]
    _st, body = api.post_do(LOAD, {"id": pid})
    items = _items(body)
    expect(len(items) == int(n_sql) and n_sql == 1 and items and items[0].get("id") == pid,
           "s06-c7：按 id 过滤 items 行数=SQL 同条件 COUNT＝1 且 id 等于入参（表结构 id 主键唯一，"
           "接口测试设计 m01-s06-c7 预期）→ items=%s SQL=%s" % (_ids(items), n_sql))


def test_m01_s06_c8_batch_id_filter(api, db, seed):
    """c8 batchId=自建工程行 batch_id：count=SQL COUNT 同值；投影不含 batchId，行数按 SQL 基准核对。"""
    bid = seed["a"]["batchId"]
    n_sql = sql_query(db, "SELECT COUNT(*) AS n FROM %s WHERE batch_id=%%s" % m01.T_PROJECT, (bid,),
                      intent="对账：batch_id 同值行数（SQL 独立基准）")[0]["n"]
    _st, body = api.post_do(LOAD, {"batchId": bid})
    items = _items(body)
    expect(_count(body) == int(n_sql),
           "s06-c8：data.count=SQL COUNT batch_id 同值（独立基准，接口测试设计 m01-s06-c8 预期①）→ 接口=%s SQL=%s"
           % (_count(body), n_sql))
    expect(len(items) == int(n_sql),
           "s06-c8：len(items)=count＝按 SQL 基准核对（投影不含 batchId，接口测试设计 m01-s06-c8 预期②）→ items=%s"
           % len(items))


def test_m01_s06_c9_page2_disjoint(api, db, seed):
    """c9 pageOffset=2&pageSize=1：≤1 行、与第 1 页 id 不相交、两次 count 一致。"""
    _st, p1 = api.post_do(LOAD, {"pageOffset": 1, "pageSize": 1})
    _st2, p2 = api.post_do(LOAD, {"pageOffset": 2, "pageSize": 1})
    items2 = _items(p2)
    expect(len(items2) <= 1,
           "s06-c9：第 2 页 items 行数≤pageSize=1（契约 API-m01-05 分页，接口测试设计 m01-s06-c9 预期①）→ 实际=%s"
           % len(items2))
    expect(not (set(_ids(_items(p1))) & set(_ids(items2))),
           "s06-c9：第 2 页与第 1 页行 id 不相交（接口测试设计 m01-s06-c9 预期②）→ 页1=%s 页2=%s"
           % (_ids(_items(p1)), _ids(items2)))
    expect(_count(p1) == _count(p2),
           "s06-c9：两次 data.count 一致＝分页不改变总数（接口测试设计 m01-s06-c9 预期③）→ 页1=%s 页2=%s"
           % (_count(p1), _count(p2)))


def test_m01_s06_c10_page_size_clamped(api, db, seed):
    """c10 pageSize=500：len(items)=min(SQL 全表 COUNT, 100)（>100 被夹到 100，契约夹逼）。"""
    n_all = int(sql_query(db, "SELECT COUNT(*) AS n FROM %s" % m01.T_PROJECT, (),
                          intent="对账：工程表全表行数（SQL 独立基准）")[0]["n"])
    _st, body = api.post_do(LOAD, {"pageOffset": 1, "pageSize": 500})
    items = _items(body)
    expect(len(items) == min(n_all, 100),
           "s06-c10：len(items)=min(SQL 全表 COUNT,100)＝pageSize>100 夹到 100（契约 API-m01-05 分页夹逼，"
           "独立基准＝SQL）→ 接口=%s min=%s" % (len(items), min(n_all, 100)))


def test_m01_s06_c11_page_offset_zero(api, db, seed):
    """c11 pageOffset=0：归一为第 1 页，与 pageOffset=1&pageSize=20 逐行一致（契约归一口径）。"""
    _st, p0 = api.post_do(LOAD, {"pageOffset": 0, "pageSize": 20})
    _st2, p1 = api.post_do(LOAD, {"pageOffset": 1, "pageSize": 20})
    expect(_ids(_items(p0)) == _ids(_items(p1)),
           "s06-c11：pageOffset=0 与 pageOffset=1 首 20 行 id 序列一致＝<1 归一为 1（契约 API-m01-05 归一，"
           "接口测试设计 m01-s06-c11 预期）→ 页0=%s 页1=%s" % (_ids(_items(p0)), _ids(_items(p1))))


def test_m01_s06_c12_begin_num_ignored(api, db, seed):
    """c12 beginNum=5：框架 BaseModel @JsonIgnore，JSON 绑定无效＝与不传 beginNum 首页逐行一致。"""
    _st, with_b = api.post_do(LOAD, {"beginNum": 5, "pageSize": 20})
    _st2, plain = api.post_do(LOAD, {"pageSize": 20})
    expect(_ids(_items(with_b)) == _ids(_items(plain)),
           "s06-c12：beginNum 经 JSON 传入不改变首页＝@JsonIgnore 绑定无效（契约 API-m01-05，"
           "接口测试设计 m01-s06-c12 预期）→ 带参=%s 不带=%s" % (_ids(_items(with_b)), _ids(_items(plain))))


def test_m01_s06_c13_bad_sort_field(api, db, seed):
    """c13 sortName=dropTable：code=\"1\" 且 msg=不支持的排序字段: dropTable，data 为空。"""
    _st, body = api.post_do(LOAD, {"sortName": "dropTable"})
    expect(str((body or {}).get("code")) == "1"
           and (body or {}).get("msg") == "不支持的排序字段: dropTable",
           "s06-c13：msg=不支持的排序字段: dropTable＝未命中反射字段白名单（契约 API-m01-05 排序白名单，"
           "接口测试设计 m01-s06-c13 预期）→ 实际 code=%s msg=%s" % ((body or {}).get("code"), (body or {}).get("msg")))
    expect((body or {}).get("data") in (None, "", {}, []),
           "s06-c13：失败时 data 为空（接口测试设计 m01-s06-c13 预期）→ 实际=%r" % (body or {}).get("data"))


def test_m01_s06_c14_bad_sort_order(api, db, seed):
    """c14 sortOrder=up：code=\"1\" 且 msg=排序方向仅支持 asc / desc: up。"""
    _st, body = api.post_do(LOAD, {"sortName": "createTime", "sortOrder": "up"})
    expect(str((body or {}).get("code")) == "1"
           and (body or {}).get("msg") == "排序方向仅支持 asc / desc: up",
           "s06-c14：msg=排序方向仅支持 asc / desc: up（契约 API-m01-05 排序方向枚举，"
           "接口测试设计 m01-s06-c14 预期）→ 实际 code=%s msg=%s" % ((body or {}).get("code"), (body or {}).get("msg")))


def test_m01_s06_c15_sort_time_asc(api, db, seed):
    """c15 sortOrder=asc：items createTime 非降序，且前 N 行 id 序列与 SQL ORDER BY create_time ASC 快照一致。"""
    _st, body = api.post_do(LOAD, {"sortName": "createTime", "sortOrder": "asc", "pageSize": 20})
    items = _items(body)
    times = [str(it.get("createTime")) for it in items]
    expect(times == sorted(times),
           "s06-c15：items 的 createTime 非降序（接口测试设计 m01-s06-c15 预期①）→ 实际=%s" % times)
    sql_rows = sql_query(db, "SELECT id FROM %s ORDER BY create_time ASC, id ASC LIMIT %%s" % m01.T_PROJECT,
                         (len(items),), intent="对账：create_time 升序前 N 行 id 序列（SQL 独立基准快照）")
    expect(_ids(items) == [r["id"] for r in sql_rows],
           "s06-c15：前 %s 行 id 序列与 SQL ORDER BY create_time ASC 快照一致（独立基准，"
           "接口测试设计 m01-s06-c15 预期②）→ 接口=%s SQL=%s"
           % (len(items), _ids(items), [r["id"] for r in sql_rows]))
