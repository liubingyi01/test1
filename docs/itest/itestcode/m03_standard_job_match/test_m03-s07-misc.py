# -*- coding: utf-8 -*-
"""m03-s07 匹配汇总计数七项自洽与跨接口对账——设计页 m03-s07-misc.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s07].cases[]` 逐行镜像（6 行）；
七项计数基准＝db_m03 的 SQL 同条件 count 读数，交叉对账＝API-m03-08 match/load.do（多接口联动场景）。
本文件纯查询＝READ_ONLY。
"""
import pytest

import api_m03
import db_m03
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s07"
API_ID = "API-m03-12"

SEVEN = ["quotaTotal", "quotaMatched", "quotaUnmatched",
         "proposalTotal", "proposalMatched", "proposalUnmatched", "multiCandidateCount"]

CASES = [
    {"no": "m03-s07-c01", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}",
     "expect": 'HTTP 200＋code=「0」；七项齐备且两条自洽式成立；quotaTotal＝库内 source_type=QUOTA 行数'},
    {"no": "m03-s07-c02", "kind": "正常", "violate": None,
     "params": 'summary ＋对照组 load.do body={"projectId":..., "sourceType":"QUOTA","matchStatus":"MATCHED"}',
     "expect": "quotaMatched＝load.do 该组合条件 count；proposalUnmatched 同法对 PROPOSAL＋UNMATCHED"},
    {"no": "m03-s07-c03", "kind": "正常", "violate": None,
     "params": 'summary ＋对照组 load.do body={"projectId":..., "candidateMoreThanOne":true}',
     "expect": "multiCandidateCount＝load.do candidateMoreThanOne=true 的 count（两处共用 candidate_count>1）"},
    {"no": "m03-s07-c04", "kind": "异常", "violate": "缺必填",
     "params": "（整条不上送 projectId）",
     "expect": 'HTTP 200＋code=「1」＋msg=「工程ID不能为空」；data 不返回半截计数对象'},
    {"no": "m03-s07-c05", "kind": "异常", "violate": "空值",
     "params": "projectId=（空串）",
     "expect": 'HTTP 200＋code=「1」＋msg=「工程ID不能为空」，不得返回七个 0 的成功包络'},
    {"no": "m03-s07-c06", "kind": "异常", "violate": "不存在",
     "params": "projectId=P-NOT-EXIST-0001",
     "expect": 'HTTP 200＋code=「0」＋七项全为 0（不校验工程存在性，与 run.do 文案不同路径）'},
]


def _summary(api, **query_kw):
    status, body = api.post_do(api_m03.url_with(API_ID, **query_kw), {})
    return status, body


def _load_count(api, **fields):
    _, body = api.post_do(api_m03.path("API-m03-08"), api_m03.body_of(**fields))
    return (api_m03.data_of(body) or {}).get("count")


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06"])
def test_m03_s07_summary(api, db, pid, case):
    """一参数化行＝设计用例一行（c01…c06 ↔ m03-s07-c{K}）。"""
    # 数值断言基准＝db_m03 的 SQL count(*) 同条件读数（契约表 API-m03-12 resp_fields 自洽式）；
    # 交叉对账＝API-m03-08 同条件 data.count。
    _, body = _summary(api, projectId=pid)
    data = api_m03.data_of(body) or {}

    if case["no"] == "m03-s07-c01":
        status, _ = _summary(api, projectId=pid)
        expect(status == 200 and api_m03.code_of(body) == "0",
               'HTTP 200＋code="0" → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(all(k in data and isinstance(data[k], int) for k in SEVEN),
               "七项计数齐备且均为 int 非 null（MatchSummaryVO 组装 SwJobMatchAppService.java:642-661）"
               " → 实际 %s" % {k: data.get(k) for k in SEVEN})
        expect(data["quotaTotal"] == data["quotaMatched"] + data["quotaUnmatched"],
               "自洽式 quotaTotal＝quotaMatched+quotaUnmatched（契约表 resp_fields 行）"
               " → 实际 %s vs %s+%s" % (data["quotaTotal"], data["quotaMatched"], data["quotaUnmatched"]))
        expect(data["proposalTotal"] == data["proposalMatched"] + data["proposalUnmatched"],
               "自洽式 proposalTotal＝proposalMatched+proposalUnmatched（契约表 resp_fields 行）"
               " → 实际 %s vs %s+%s" % (data["proposalTotal"], data["proposalMatched"],
                                      data["proposalUnmatched"]))
        expect(data["quotaTotal"] == db_m03.match_count_where(db, pid, "source_type=%s", ("QUOTA",)),
               "quotaTotal＝库内 source_type=QUOTA 行数（基准＝SQL count(*)） → 实际 %s vs 库内 %s"
               % (data["quotaTotal"], db_m03.match_count_where(db, pid, "source_type=%s", ("QUOTA",))))

    elif case["no"] == "m03-s07-c02":
        qm = _load_count(api, projectId=pid, sourceType="QUOTA", matchStatus="MATCHED")
        pu = _load_count(api, projectId=pid, sourceType="PROPOSAL", matchStatus="UNMATCHED")
        expect(data["quotaMatched"] == qm == db_m03.match_count_where(
            db, pid, "source_type=%s and match_status=%s", ("QUOTA", "MATCHED")),
            "quotaMatched＝load.do QUOTA＋MATCHED 的 count＝库内同条件行数（基准＝SQL count(*)）"
            " → summary %s / load %s / 库内 %s"
            % (data["quotaMatched"], qm,
               db_m03.match_count_where(db, pid, "source_type=%s and match_status=%s", ("QUOTA", "MATCHED"))))
        expect(data["proposalUnmatched"] == pu == db_m03.match_count_where(
            db, pid, "source_type=%s and match_status=%s", ("PROPOSAL", "UNMATCHED")),
            "proposalUnmatched＝load.do PROPOSAL＋UNMATCHED 的 count＝库内同条件行数（基准＝SQL count(*)）"
            " → summary %s / load %s" % (data["proposalUnmatched"], pu))

    elif case["no"] == "m03-s07-c03":
        multi_load = _load_count(api, projectId=pid, candidateMoreThanOne=True)
        base = db_m03.match_multi(db, pid)
        expect(data["multiCandidateCount"] == multi_load == base,
               "multiCandidateCount＝load.do candidateMoreThanOne=true 的 count＝库内 candidate_count>1 行数"
               "（基准＝SQL count(*)，两处共用判定） → summary %s / load %s / 库内 %s"
               % (data["multiCandidateCount"], multi_load, base))

    elif case["no"] == "m03-s07-c04":
        status, bad = _summary(api, projectId=api_m03.OMIT)
        expect(status == 200 and api_m03.code_of(bad) == "1",
               '必填缺失 → HTTP 200＋code="1" → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(bad)))
        expect(bad["msg"] == "工程ID不能为空",
               "msg=工程ID不能为空 → 实际 msg=%s" % (bad and bad["msg"]))
        expect(api_m03.data_of(bad) is None,
               "失败包络不返回半截计数对象 → 实际 data=%s" % (api_m03.data_of(bad),))

    elif case["no"] == "m03-s07-c05":
        status, bad = _summary(api, projectId="")
        expect(status == 200 and api_m03.code_of(bad) == "1",
               '空串与缺省同分支（trim().isEmpty()） → 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(bad)))
        expect(bad["msg"] == "工程ID不能为空",
               "不得返回七个 0 的成功包络 → 实际 msg=%s" % (bad and bad["msg"]))

    else:  # m03-s07-c06
        status, bad = _summary(api, projectId=api_m03.NOT_EXIST_PID)
        data_bad = api_m03.data_of(bad) or {}
        expect(status == 200 and api_m03.code_of(bad) == "0",
               '不存在的工程仍走成功包络（不校验存在性） → 实际 HTTP=%s code=%s msg=%s'
               % (status, api_m03.code_of(bad), bad and bad.get("msg")))
        expect(all(data_bad.get(k) == 0 for k in SEVEN),
               "七项全为 0（count 命中 0 行即组装全 0，契约表 err_impl 行） → 实际 %s"
               % {k: data_bad.get(k) for k in SEVEN})
