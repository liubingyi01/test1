# -*- coding: utf-8 -*-
"""m03-s03 匹配结果条件过滤与码表外取值（白名单 if 拼接）——设计页 m03-s03-misc.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s03].cases[]` 逐行镜像（9 行）；
每个筛选项成对断言「items 逐行命中该条件」＋「data.count＝库内同条件 SQL 行数」（红线①③）。
本文件纯查询＝READ_ONLY。
"""
import pytest

import api_m03
import db_m03
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s03"
API_ID = "API-m03-08"

CASES = [
    {"no": "m03-s03-c01", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","sourceType":"QUOTA"}',
     "expect": 'code=「0」；items[].sourceType 全等于 QUOTA；count＝库内 project_id＋source_type=QUOTA 行数，'
               "且严格小于全量 count"},
    {"no": "m03-s03-c02", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","matchStatus":"UNMATCHED"}',
     "expect": 'code=「0」；items[].matchStatus 全等于 UNMATCHED 且逐行 unmatchReason 非空；'
               "count＝库内 match_status=UNMATCHED 行数"},
    {"no": "m03-s03-c03", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","sourceCode":"${BWTEST_QUOTA_CODE}"}',
     "expect": "code=「0」；items[].sourceCode 全等于该定额编码（等值而非前缀）；items[].sourceType 全为 QUOTA"},
    {"no": "m03-s03-c04", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","sourceName":"变电站"}',
     "expect": 'code=「0」；items[].sourceName 全部包含子串「变电站」；items.length ≤ 20'},
    {"no": "m03-s03-c05", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","candidateMoreThanOne":true}',
     "expect": 'code=「0」；items[].candidateCount 全部 > 1；count＝API-m03-12 summary 的 multiCandidateCount'},
    {"no": "m03-s03-c06", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","candidateMoreThanOne":false}',
     "expect": 'code=「0」；count＝全量 count——false 不追加条件，与不上送该键完全等价'},
    {"no": "m03-s03-c07", "kind": "正常", "violate": None,
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","jobId":"${BWTEST_JOB_ID}"}',
     "expect": 'code=「0」；count＝库内 project_id＋job_id 行数；items[].jobName 全等于该条目在 '
               "t_sw_std_job_ref.job_name 的原值（响应投影不含 jobId）"},
    {"no": "m03-s03-c08", "kind": "异常", "violate": "格式",
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","sourceType":"NOT_IN_DICT"}',
     "expect": 'code=「0」（非失败包络）＋items=[]＋count=0——SQL 只等值拼接、不校验字典合法性'},
    {"no": "m03-s03-c09", "kind": "异常", "violate": "格式",
     "params": '{"projectId":"${BWTEST_PROJECT_ID}","sourceName":"%"}',
     "expect": 'code=「0」；count＝该工程 source_name 非 NULL 的行数——like 未转义通配符，% 命中全部'},
]


def _load(api, **fields):
    return api.post_do(api_m03.path(API_ID), api_m03.body_of(**fields))


def _items(body):
    return (api_m03.data_of(body) or {}).get("items") or []


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07", "c08", "c09"])
def test_m03_s03_match_load_filters(api, db, pid, quota_code, case):
    """一参数化行＝设计用例一行（c01…c09 ↔ m03-s03-c{K}）。"""
    # 数值断言基准＝db_m03 的 SQL 库内同条件行数（白名单 <if> 拼接 SwJobMatch_SqlMap.xml:83-103），
    # 契约表 API-m03-08 各行登记等值／like 语义；全量基线单独取一次 SQL count(*)。
    all_rows = db_m03.match_rows(db, pid)

    if case["no"] == "m03-s03-c01":
        status, body = _load(api, projectId=pid, sourceType="QUOTA")
        data = api_m03.data_of(body) or {}
        expect(status == 200 and api_m03.code_of(body) == "0",
               'code="0" → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(all(x["sourceType"] == "QUOTA" for x in _items(body)),
               "items[].sourceType 全部等于 QUOTA → 实际取值集合 %s"
               % sorted({x["sourceType"] for x in _items(body)}))
        base = db_m03.match_count_where(db, pid, "source_type=%s", ("QUOTA",))
        expect(data["count"] == base,
               "count＝库内 source_type=QUOTA 行数（基准＝SQL count(*)） → 实际 %s vs 库内 %s"
               % (data["count"], base))
        expect(base < all_rows,
               "等值筛选行数应小于全量（基准＝SQL count(*) 两个口径对比） → 条件行数 %s vs 全量 %s"
               % (base, all_rows))

    elif case["no"] == "m03-s03-c02":
        status, body = _load(api, projectId=pid, matchStatus="UNMATCHED")
        data = api_m03.data_of(body) or {}
        items = _items(body)
        expect(api_m03.code_of(body) == "0", 'code="0" → 实际 code=%s' % api_m03.code_of(body))
        expect(all(x["matchStatus"] == "UNMATCHED" for x in items),
               "items[].matchStatus 全部等于 UNMATCHED → 实际取值集合 %s"
               % sorted({x["matchStatus"] for x in items}))
        expect(all((x.get("unmatchReason") or "").strip() for x in items),
               "未匹配行逐行 unmatchReason 非空（未匹配留痕口径 BR-003） → 空原因行 %s"
               % [x for x in items if not (x.get("unmatchReason") or "").strip()][:1])
        expect(data["count"] == db_m03.match_count_where(db, pid, "match_status=%s", ("UNMATCHED",)),
               "count＝库内 match_status=UNMATCHED 行数（基准＝SQL count(*)） → 实际 %s vs 库内 %s"
               % (data["count"], db_m03.match_count_where(db, pid, "match_status=%s", ("UNMATCHED",))))

    elif case["no"] == "m03-s03-c03":
        status, body = _load(api, projectId=pid, sourceCode=quota_code)
        items = _items(body)
        expect(api_m03.code_of(body) == "0", 'code="0" → 实际 code=%s' % api_m03.code_of(body))
        expect(all(x["sourceCode"] == quota_code for x in items),
               "items[].sourceCode 全等于入参定额编码（等值而非前缀） → 实际 %s"
               % sorted({x["sourceCode"] for x in items})[:3])
        expect(all(x["sourceType"] == "QUOTA" for x in items),
               "命中行来源全为 QUOTA（BR-001 精确匹配只作用定额侧） → 实际 %s"
               % sorted({x["sourceType"] for x in items}))
        expect(len(items) == min(len(items), db_m03.match_count_where(db, pid, "source_code=%s", (quota_code,))),
               "items 行数≤库内同条件行数（缺省页大小截断，基准＝SQL count(*)）"
               " → 实际 %s vs 库内 %s"
               % (len(items), db_m03.match_count_where(db, pid, "source_code=%s", (quota_code,))))

    elif case["no"] == "m03-s03-c04":
        status, body = _load(api, projectId=pid, sourceName="变电站")
        data = api_m03.data_of(body) or {}
        items = _items(body)
        expect(api_m03.code_of(body) == "0", 'code="0" → 实际 code=%s' % api_m03.code_of(body))
        expect(all("变电站" in (x["sourceName"] or "") for x in items),
               "items[].sourceName 全部包含子串「变电站」（like concat('%',…,'%')） → 实际 %s"
               % [x["sourceName"] for x in items if "变电站" not in (x["sourceName"] or "")][:2])
        expect(len(items) <= 20,
               "items.length ≤ 缺省 pageSize 20（基准＝契约表 pageSize 行） → 实际 %s" % len(items))
        expect(data["count"] == db_m03.match_rows_like_name(db, pid, "变电站"),
               "count＝库内 source_name like '%变电站%' 行数（基准＝SQL count(*)） → 实际 %s vs 库内 %s"
               % (data["count"], db_m03.match_rows_like_name(db, pid, "变电站")))

    elif case["no"] == "m03-s03-c05":
        status, body = _load(api, projectId=pid, candidateMoreThanOne=True)
        data = api_m03.data_of(body) or {}
        _, sum_body = api.post_do(api_m03.url_with("API-m03-12", projectId=pid), {})
        sum_data = api_m03.data_of(sum_body) or {}
        items = _items(body)
        expect(api_m03.code_of(body) == "0", 'code="0" → 实际 code=%s' % api_m03.code_of(body))
        expect(all(x["candidateCount"] > 1 for x in items),
               "items[].candidateCount 全部 > 1（追加条件 t.candidate_count > 1） → 实际最小值 %s"
               % min([x["candidateCount"] for x in items], default=None))
        expect(data["count"] == db_m03.match_multi(db, pid) == sum_data.get("multiCandidateCount"),
               "count＝库内 candidate_count>1 行数＝summary 的 multiCandidateCount（同口径基准＝SQL count(*)）"
               " → 实际 %s / 库内 %s / summary %s"
               % (data["count"], db_m03.match_multi(db, pid), sum_data.get("multiCandidateCount")))

    elif case["no"] == "m03-s03-c06":
        status, body = _load(api, projectId=pid, candidateMoreThanOne=False)
        data = api_m03.data_of(body) or {}
        expect(api_m03.code_of(body) == "0", 'code="0" → 实际 code=%s' % api_m03.code_of(body))
        expect(data["count"] == all_rows,
               "candidateMoreThanOne=false 不追加条件，count 与全量相同（基准＝SQL count(*) 全量）"
               " → 实际 %s vs 全量 %s" % (data["count"], all_rows))

    elif case["no"] == "m03-s03-c07":
        job_id = db_m03.match_job_id_one(db, pid)
        if not job_id:
            pytest.skip("该工程无命中条目（job_id 全空）＝前置数据不足，记因于缺陷 test-m03-02")
        job_name = db_m03.std_job_name(db, job_id)
        status, body = _load(api, projectId=pid, jobId=job_id)
        data = api_m03.data_of(body) or {}
        items = _items(body)
        expect(api_m03.code_of(body) == "0", 'code="0" → 实际 code=%s' % api_m03.code_of(body))
        expect(data["count"] == db_m03.match_rows_by_job(db, pid, job_id),
               "count＝库内 project_id＋job_id 行数（基准＝SQL count(*)，SwJobMatch_SqlMap.xml:98-100）"
               " → 实际 %s vs 库内 %s" % (data["count"], db_m03.match_rows_by_job(db, pid, job_id)))
        expect(all(x["jobName"] == job_name for x in items),
               "items[].jobName 全等于该条目名称原值（响应投影不含 jobId，以 jobName 侧证） → 实际 %s"
               % sorted({x["jobName"] for x in items})[:3])

    elif case["no"] == "m03-s03-c08":
        status, body = _load(api, projectId=pid, sourceType="NOT_IN_DICT")
        data = api_m03.data_of(body) or {}
        expect(status == 200 and api_m03.code_of(body) == "0",
               '码表外取值不报错（SQL 层不校验合法性） → 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(body)))
        expect(data.get("items") == [], '码表外等值 items=[] → 实际 items=%s' % (data.get("items"),))
        expect(data["count"] == 0, '码表外等值 count=0 → 实际 count=%s' % (data["count"],))

    else:  # m03-s03-c09
        status, body = _load(api, projectId=pid, sourceName="%")
        data = api_m03.data_of(body) or {}
        expect(api_m03.code_of(body) == "0", 'like 通配符不报错 → 实际 code=%s' % api_m03.code_of(body))
        expect(data["count"] == db_m03.match_rows_named(db, pid),
               "sourceName=% 按 MySQL 语义命中 source_name 非 NULL 全部行（基准＝SQL count(*)，"
               "未转义通配符 SwJobMatch_SqlMap.xml:95-97） → 实际 %s vs 库内 %s"
               % (data["count"], db_m03.match_rows_named(db, pid)))
