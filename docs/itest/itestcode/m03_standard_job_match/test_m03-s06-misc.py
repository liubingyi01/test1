# -*- coding: utf-8 -*-
"""m03-s06 候选标准作业条目查看（两条取数路径＋selected 判定）——设计页 m03-s06-misc.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s06].cases[]` 逐行镜像（6 行）。
主键取样：设计件要求"由 API-m03-08 现取，不写死"＝本件用 db_m03 的 SQL 同条件取样（同口径且可复核），
候选真值基准＝t_sw_job_match.candidate_ids 拆集＋t_sw_std_job_ref 行（表结构.md §m03）。本文件纯查询。
"""
import pytest

import api_m03
import db_m03
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s06"
API_ID = "API-m03-11"
ZERO_UUID = "00000000-0000-0000-0000-000000000000"

CASES = [
    {"no": "m03-s06-c01", "kind": "正常", "violate": None,
     "params": "matchId=${BWTEST_MATCH_ID}（candidate_count>1 且 job_id 非空）",
     "expect": 'HTTP 200＋code=「0」；data 长度>1 且＝该行 candidate_count；selected=true 恰 1 条且 '
               "jobId＝该行 job_id；totalQuota 与 t_sw_std_job_ref.total_quota 逐行相等"},
    {"no": "m03-s06-c02", "kind": "正常", "violate": None,
     "params": "matchId=${BWTEST_MATCH_ID_UNMATCHED}（未匹配行）",
     "expect": "code=「0」；data 每项 selected 为 false 且类型是布尔而非 null；该行无项为 true"},
    {"no": "m03-s06-c03", "kind": "正常", "violate": None,
     "params": "matchId=${BWTEST_MATCH_ID} 连续调用两次",
     "expect": "两次 data 的 jobId 序列与 selected 分布逐项相同（只读无副作用）"},
    {"no": "m03-s06-c04", "kind": "异常", "violate": "缺必填",
     "params": "（整条不上送 matchId）",
     "expect": 'HTTP 200＋code=「1」＋msg=「匹配结果ID不能为空」；禁断 400/403/500'},
    {"no": "m03-s06-c05", "kind": "异常", "violate": "空值",
     "params": "matchId=（空串）",
     "expect": 'HTTP 200＋code=「1」＋msg=「匹配结果ID不能为空」，与 c04 同分支，不得断成「匹配结果不存在：」'},
    {"no": "m03-s06-c06", "kind": "异常", "violate": "不存在",
     "params": "matchId=00000000-0000-0000-0000-000000000000",
     "expect": 'HTTP 200＋code=「1」＋msg=「匹配结果不存在：00000000-…-000000000000」（全角冒号＋拼入原值）'},
]


def _candidates(api, **query_kw):
    status, body = api.post_do(api_m03.url_with(API_ID, **query_kw), {})
    return status, body


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06"])
def test_m03_s06_candidates(api, db, pid, case):
    """一参数化行＝设计用例一行（c01…c06 ↔ m03-s06-c{K}）。"""
    # 数值与集合断言基准＝db_m03 库内读数：多候选行的 candidate_ids 拆集、candidate_count，
    # 以及 t_sw_std_job_ref 行（契约表 API-m03-11 回查路径 SwJobMatchAppService.java:609-614）。

    if case["no"] == "m03-s06-c01":
        row = db_m03.match_multi_with_job(db, pid)
        if not row.get("id"):
            pytest.skip("该工程无 candidate_count>1 且 job_id 非空的落库行＝前置数据不足（记因 test-m03-02）")
        expect_ids = [x for x in (row.get("candidate_ids") or "").split(",") if x]
        status, body = _candidates(api, matchId=row["id"])
        data = api_m03.data_of(body) or []
        expect(status == 200 and api_m03.code_of(body) == "0",
               'HTTP 200＋code="0" → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(len(data) == row["candidate_count"] and len(data) > 1,
               "data 长度＝该行 candidate_count 且 >1（基准＝SQL 行读数） → 实际 %s vs 落库 %s"
               % (len(data), row["candidate_count"]))
        expect(sorted(x["jobId"] for x in data) == sorted(expect_ids),
               "候选 jobId 集合＝该行 candidate_ids 拆集（基准＝SQL 原文列值） → 实际 %s vs 落库 %s"
               % (sorted(x["jobId"] for x in data), sorted(expect_ids)))
        chosen = [x for x in data if x.get("selected")]
        expect(len(chosen) == 1 and chosen[0]["jobId"] == row["job_id"],
               "selected=true 恰 1 条且 jobId＝落库 job_id（判定式 SwJobMatchAppService.java:594）"
               " → 实际选中 %s 条 / job_id %s" % (len(chosen), row["job_id"]))
        ref = db_m03.std_job_by_ids(db, [x["jobId"] for x in data])
        expect(all(x["totalQuota"] == ref[x["jobId"]]["total_quota"] for x in data if x["jobId"] in ref),
               "totalQuota 与 t_sw_std_job_ref.total_quota 逐行相等（基准＝SQL 行读数） → 实际 %s"
               % [(x["jobId"], x["totalQuota"]) for x in data
                  if x["jobId"] in ref and x["totalQuota"] != ref[x["jobId"]]["total_quota"]][:2])

    elif case["no"] == "m03-s06-c02":
        row = db_m03.match_one(db, pid, "UNMATCHED")
        if not row.get("id"):
            pytest.skip("该工程无 UNMATCHED 落库行＝前置数据不足（记因 test-m03-02）")
        status, body = _candidates(api, matchId=row["id"])
        data = api_m03.data_of(body) or []
        expect(status == 200 and api_m03.code_of(body) == "0",
               '未匹配行仍可查候选 → HTTP 200＋code="0" → 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(body)))
        expect(all(isinstance(x["selected"], bool) for x in data),
               "selected 为布尔基本类型而非 null（CandidateVO.java:49） → 实际类型 %s"
               % sorted({type(x["selected"]).__name__ for x in data}))
        expect(not [x for x in data if x["selected"]],
               "该行 job_id 为 NULL 故无项 selected=true → 实际选中 %s 条"
               % len([x for x in data if x["selected"]]))

    elif case["no"] == "m03-s06-c03":
        row = db_m03.match_multi_with_job(db, pid)
        if not row.get("id"):
            pytest.skip("该工程无 candidate_count>1 且 job_id 非空的落库行＝前置数据不足（记因 test-m03-02）")
        _, first = _candidates(api, matchId=row["id"])
        _, second = _candidates(api, matchId=row["id"])
        d1 = [(x["jobId"], x["selected"]) for x in (api_m03.data_of(first) or [])]
        d2 = [(x["jobId"], x["selected"]) for x in (api_m03.data_of(second) or [])]
        expect(d1 == d2,
               "连续两次调用的 jobId 序列与 selected 分布逐项相同（只读无副作用） → 首次 %s vs 二次 %s"
               % (d1[:2], d2[:2]))
        expect(len(d1) == row["candidate_count"],
               "两次调用不改变候选条数（基准＝落库 candidate_count 行读数） → 实际 %s vs 落库 %s"
               % (len(d1), row["candidate_count"]))

    elif case["no"] == "m03-s06-c04":
        status, body = _candidates(api, matchId=api_m03.OMIT)
        expect(status == 200,
               "必填缺失＝业务失败包络而非 400/403/500（契约表 §〇 失败码行） → 实际 HTTP=%s" % status)
        expect(api_m03.code_of(body) == "1" and body["msg"] == "匹配结果ID不能为空",
               'code="1"＋msg=匹配结果ID不能为空 → 实际 code=%s msg=%s'
               % (api_m03.code_of(body), body and body["msg"]))

    elif case["no"] == "m03-s06-c05":
        status, body = _candidates(api, matchId="")
        expect(status == 200 and api_m03.code_of(body) == "1",
               '空串 matchId → HTTP 200＋code="1" → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(body["msg"] == "匹配结果ID不能为空",
               "空串与非空校验同分支，不得断成「匹配结果不存在：」 → 实际 msg=%s" % (body and body["msg"]))

    else:  # m03-s06-c06
        status, body = _candidates(api, matchId=ZERO_UUID)
        expect(status == 200 and api_m03.code_of(body) == "1",
               '全 0 UUID＝查不到记录的业务失败 → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(body["msg"] == "匹配结果不存在：%s" % ZERO_UUID,
               "msg 全角冒号且拼入入参原值（SwJobMatchAppService.java:576-579） → 实际 msg=%s"
               % (body and body["msg"]))
