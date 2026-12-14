# -*- coding: utf-8 -*-
"""m03-s02 匹配结果分页与排序白名单（pageOffset/pageSize 夹逼＋排序违例）——设计页 m03-s02-misc.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s02].cases[]` 逐行镜像（7 行）；
分页真值与 count 的独立基准＝db_m03 的 SQL 库内默认序读数（红线③）。本文件纯查询＝READ_ONLY。
"""
import pytest

import api_m03
import db_m03
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s02"
API_ID = "API-m03-08"

CASES = [
    {"no": "m03-s02-c01", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}"}（pageOffset/pageSize 均缺省）',
     "expect": 'code=「0」；items.length=20、count＝该工程全行数；items[0].id＝库内默认排序首行主键'},
    {"no": "m03-s02-c02", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","pageOffset":2,"pageSize":10}',
     "expect": 'code=「0」；items.length=10 且 count 不随分页变化；items 的 id 与 pageOffset=1 的 10 条不重叠'},
    {"no": "m03-s02-c03", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","pageOffset":1,"pageSize":100}',
     "expect": "code=「0」；items.length=min(100, count)（边界值 100 原样生效）"},
    {"no": "m03-s02-c04", "kind": "异常", "violate": "边界值",
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","pageOffset":0,"pageSize":-5}',
     "expect": 'code=「0」而非报错：pageOffset<1 归一为第 1 页、pageSize<1 归一为 20，items.length=20 '
               "且与缺省页的 20 条 id 序列逐项相同"},
    {"no": "m03-s02-c05", "kind": "异常", "violate": "边界值",
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","pageOffset":1,"pageSize":101}',
     "expect": 'code=「0」；items.length=100——101 被夹到上限 100 而不是报错或整页返回 101 条'},
    {"no": "m03-s02-c06", "kind": "异常", "violate": "格式",
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","sortName":"notAField"}',
     "expect": 'HTTP 200＋code=「1」＋msg=「不支持的排序字段: notAField」，data=null；禁断 403/500'},
    {"no": "m03-s02-c07", "kind": "异常", "violate": "格式",
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","sortName":"sourceType","sortOrder":"up"}',
     "expect": 'HTTP 200＋code=「1」＋msg=「排序方向仅支持 asc / desc: up」（含空格与斜杠原样），data=null'},
]


def _load(api, **fields):
    return api.post_do(api_m03.path(API_ID), api_m03.body_of(**fields))


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07"])
def test_m03_s02_match_load(api, db, pid, case):
    """一参数化行＝设计用例一行（c01…c07 ↔ m03-s02-c{K}）。"""
    # 数值断言基准＝契约表 API-m03-08 分页口径（pageSize 缺省 20、>100 夹到 100、pageOffset 1 起页）
    # ＋ db_m03 的 SQL 库内默认序（t.source_type ASC, t.source_name ASC, t.id ASC）真值读数。
    all_rows = db_m03.match_rows(db, pid)

    if case["no"] == "m03-s02-c01":
        status, body = _load(api, projectId=pid)
        data = api_m03.data_of(body) or {}
        items = data.get("items") or []
        expect(status == 200 and api_m03.code_of(body) == "0",
               '缺省分页应 HTTP 200＋code="0" → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(data["count"] == all_rows,
               "count＝该工程 t_sw_job_match 全行数（基准＝SQL count(*)） → 实际 %s vs 库内 %s"
               % (data["count"], all_rows))
        expect(len(items) == 20 or len(items) == all_rows,
               "items.length＝缺省 pageSize 20（该工程行数不足 20 时取全量，基准＝契约表 pageSize 行）"
               " → 实际 %s（库内行数 %s）" % (len(items), all_rows))
        if all_rows:
            expect(items[0]["id"] == db_m03.match_default_first_id(db, pid),
                   "items[0].id＝库内默认排序首行主键（基准＝SwJobMatch_SqlMap.xml:31 的 SQL 读数）"
                   " → 实际 %s vs 库内 %s" % (items[0]["id"], db_m03.match_default_first_id(db, pid)))

    elif case["no"] == "m03-s02-c02":
        _, p1 = _load(api, projectId=pid, pageOffset=1, pageSize=10)
        status, p2 = _load(api, projectId=pid, pageOffset=2, pageSize=10)
        d1, d2 = api_m03.data_of(p1) or {}, api_m03.data_of(p2) or {}
        ids1 = [x["id"] for x in (d1.get("items") or [])]
        ids2 = [x["id"] for x in (d2.get("items") or [])]
        expect(status == 200 and api_m03.code_of(p2) == "0",
               '第 2 页应 code="0" → 实际 code=%s' % api_m03.code_of(p2))
        expect(len(ids2) == 10,
               "pageSize=10 → items.length=10（基准＝契约表 pageSize 行原样生效） → 实际 %s" % len(ids2))
        expect(d2["count"] == d1["count"] == all_rows,
               "count 不随分页变化（基准＝同条件 SQL count(*) 读数） → 第2页 %s／第1页 %s／库内 %s"
               % (d2["count"], d1["count"], all_rows))
        expect(not set(ids1) & set(ids2),
               "pageOffset=1 与 2 的 id 集合无交集（行偏移 (pageOffset-1)*pageSize） → 交集 %s"
               % sorted(set(ids1) & set(ids2)))

    elif case["no"] == "m03-s02-c03":
        status, body = _load(api, projectId=pid, pageOffset=1, pageSize=100)
        data = api_m03.data_of(body) or {}
        items = data.get("items") or []
        expect(status == 200 and api_m03.code_of(body) == "0",
               'pageSize=100 边界应 code="0" → 实际 code=%s' % api_m03.code_of(body))
        expect(len(items) == min(100, all_rows),
               "items.length=min(100, 全行数)（基准＝SQL count(*) 读数＋契约表上限 100）"
               " → 实际 %s vs 期望 %s" % (len(items), min(100, all_rows)))

    elif case["no"] == "m03-s02-c04":
        status, body = _load(api, projectId=pid, pageOffset=0, pageSize=-5)
        _, dflt = _load(api, projectId=pid)
        data = api_m03.data_of(body) or {}
        items = [x["id"] for x in (data.get("items") or [])]
        dfl_ids = [x["id"] for x in ((api_m03.data_of(dflt) or {}).get("items") or [])]
        expect(status == 200 and api_m03.code_of(body) == "0",
               '越界分页归一而非报错（契约表 pageOffset/pageSize 行） → 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(body)))
        expect(len(items) == len(dfl_ids),
               "pageOffset=0 与 pageSize=-5 归一为第 1 页 20 条（基准＝缺省页 items 行数）"
               " → 实际 %s vs 缺省 %s" % (len(items), len(dfl_ids)))
        expect(items == dfl_ids,
               "归一后的 id 序列与缺省页逐项相同（基准＝库内默认序 SQL 读数同源） → 首个差异 index=%s"
               % next((i for i, (a, b) in enumerate(zip(items, dfl_ids)) if a != b), "-"))

    elif case["no"] == "m03-s02-c05":
        status, body = _load(api, projectId=pid, pageOffset=1, pageSize=101)
        data = api_m03.data_of(body) or {}
        items = data.get("items") or []
        expect(status == 200 and api_m03.code_of(body) == "0",
               'pageSize=101 应夹逼而非报错 → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(len(items) == min(100, all_rows),
               "items.length＝夹到上限 100（基准＝契约表 pageSize 行 >100 夹到 100 ＋ SQL 行数）"
               " → 实际 %s vs 期望 %s" % (len(items), min(100, all_rows)))

    elif case["no"] == "m03-s02-c06":
        status, body = _load(api, projectId=pid, sortName=api_m03.BAD_SORT_FIELD)
        expect(status == 200,
               "排序字段不命中＝业务失败包络而非 403/500（契约表 §〇 失败码行） → 实际 HTTP=%s" % status)
        expect(api_m03.code_of(body) == "1" and body["msg"] == "不支持的排序字段: %s" % api_m03.BAD_SORT_FIELD,
               'code="1"＋msg=不支持的排序字段: notAField（逐字含冒号空格） → 实际 code=%s msg=%s'
               % (api_m03.code_of(body), body and body["msg"]))
        expect(api_m03.data_of(body) is None,
               "排序违例不退化默认排序，data=null → 实际 data=%s" % (api_m03.data_of(body),))

    else:  # m03-s02-c07
        status, body = _load(api, projectId=pid, sortName="sourceType", sortOrder=api_m03.BAD_SORT_ORDER)
        expect(status == 200 and api_m03.code_of(body) == "1",
               '排序方向违例 → HTTP 200＋code="1" → 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(body)))
        expect(body["msg"] == "排序方向仅支持 asc / desc: %s" % api_m03.BAD_SORT_ORDER,
               "msg 逐字含空格与斜杠（SortParamSanitizer.java:91 文案） → 实际 msg=%s" % (body and body["msg"]))
        expect(api_m03.data_of(body) is None,
               "方向违例 data=null（不退化默认排序） → 实际 data=%s" % (api_m03.data_of(body),))
