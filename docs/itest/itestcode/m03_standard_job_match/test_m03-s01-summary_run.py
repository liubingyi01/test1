# -*- coding: utf-8 -*-
"""m03-s01 匹配重算主链路（mode 等价类＋projectId 三类违例）——设计页 m03-s01-summary_run.html 的脚本镜像。

参数集＝接口测试设计 docs/itest/itestcases/_gen/m03.json `scenes[s01].cases[]` 逐行镜像（7 行），
路径与取值域＝同件 contract[] API-m03-07；接口侧数值断言的独立基准＝db_m03 库内读数（红线③）。
业务实值＝运行期环境变量 BWTEST_PROJECT_ID（缺项由 conftest 记因 skip，禁猜补＝缺陷 test-m03-02）。
"""
import pytest

import api_m03
import db_m03
from common.expect import expect

SCENE = "m03-s01"
API_ID = "API-m03-07"

# 参数集＝cases[] 原文镜像（no／params／expect 逐行照抄，禁扫目录凑用例）
CASES = [
    {"no": "m03-s01-c01", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=ALL",
     "expect": "HTTP 200＋code=「0」；data.projectId=实值；matchedCount+unmatchedCount＝本轮落库行数、"
               "multiCandidateCount＝candidate_count>1 行数；status 恒 SUCCESS 且 failReason=null"},
    {"no": "m03-s01-c02", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=quota",
     "expect": "code=「0」；mode=quota 与 mode=QUOTA 两次回执的三计数完全相同（大小写归一）"},
    {"no": "m03-s01-c03", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}（不上送 mode）",
     "expect": "code=「0」；缺省 mode 与显式 mode=ALL 的三计数一致（mode 选填、静默按 ALL 全量重算）"},
    {"no": "m03-s01-c04", "kind": "异常", "violate": "缺必填",
     "params": "mode=ALL（整条不上送 projectId）",
     "expect": "HTTP 200＋code=「1」＋msg=「工程ID不能为空」；该工程落库行数与调用前相同"},
    {"no": "m03-s01-c05", "kind": "异常", "violate": "不存在",
     "params": "projectId=P-NOT-EXIST-0001&mode=ALL",
     "expect": "HTTP 200＋code=「1」＋msg=「工程不存在：P-NOT-EXIST-0001」（全角冒号＋拼入原值）；禁断 403/500"},
    {"no": "m03-s01-c06", "kind": "异常", "violate": "空值",
     "params": "projectId=&mode=ALL",
     "expect": "HTTP 200＋code=「1」＋msg=「工程ID不能为空」，与 c04 同分支，不得断成「工程不存在：」"},
    {"no": "m03-s01-c07", "kind": "异常", "violate": "格式",
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=Quota2",
     "expect": "code=「0」不报错：非法 mode 静默退回 ALL 全量重算，三计数与 c01 相同；data.status=「SUCCESS」"},
]


def restore_match(api, pid):
    """还原（设计件 scenes[s01].restore）：重算按 project_id 先删后插且幂等，收尾再跑一次 mode=ALL
    使落库回到收敛态；禁手工清理。"""
    api.post_do(api_m03.url_with(API_ID, projectId=pid, mode="ALL"), {})


def _run(api, **query):
    status, body = api.post_do(api_m03.url_with(API_ID, **query), {})
    return status, body


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07"])
def test_m03_s01_run(api, db, pid, case):
    """一参数化行＝设计用例一行（junit 参数号 c01…c07 与场景页用例号 m03-s01-c{K} 一一对应）。"""
    # 数值断言基准：契约表 API-m03-07 三计数口径（matchedCount+unmatchedCount＝落库行数、
    # multiCandidateCount＝candidate_count>1 行数）＋ db_m03 的 SQL 库内读数，禁拿响应自算自证。
    rows_before = db_m03.match_rows(db, pid)
    try:
        if case["no"] == "m03-s01-c01":
            status, body = _run(api, projectId=pid, mode="ALL")
            data = api_m03.data_of(body) or {}
            expect(status == 200 and api_m03.code_of(body) == "0",
                   'HTTP 200＋code="0" 重算成功 → 实际 HTTP=%s code=%s msg=%s'
                   % (status, api_m03.code_of(body), body and body.get("msg")))
            expect(data.get("projectId") == pid,
                   "回执 projectId 回显入参 → 实际 %s 期望 %s" % (data.get("projectId"), pid))
            expect(data.get("matchedCount") + data.get("unmatchedCount") == db_m03.match_rows(db, pid),
                   "matchedCount+unmatchedCount＝该工程 t_sw_job_match 落库行数（基准＝SQL count(*)）"
                   " → 实际 %s+%s vs 库内 %s" % (data.get("matchedCount"), data.get("unmatchedCount"),
                                               db_m03.match_rows(db, pid)))
            expect(data.get("multiCandidateCount") == db_m03.match_multi(db, pid),
                   "multiCandidateCount＝candidate_count>1 行数（基准＝SQL count(*) where candidate_count>1）"
                   " → 实际 %s vs 库内 %s" % (data.get("multiCandidateCount"), db_m03.match_multi(db, pid)))
            expect(data.get("status") == "SUCCESS" and data.get("failReason") is None,
                   'status 恒 SUCCESS 且 failReason=null（RUN_FAILED 常量全模块无写入点）'
                   " → 实际 status=%s failReason=%s" % (data.get("status"), data.get("failReason")))

        elif case["no"] == "m03-s01-c02":
            _, low = _run(api, projectId=pid, mode="quota")
            _, up = _run(api, projectId=pid, mode="QUOTA")
            dl, du = api_m03.data_of(low) or {}, api_m03.data_of(up) or {}
            expect(api_m03.code_of(low) == "0" and api_m03.code_of(up) == "0",
                   'mode=quota 与 mode=QUOTA 均应 code="0" → 实际 %s / %s'
                   % (api_m03.code_of(low), api_m03.code_of(up)))
            expect((dl.get("matchedCount"), dl.get("unmatchedCount"), dl.get("multiCandidateCount"))
                   == (du.get("matchedCount"), du.get("unmatchedCount"), du.get("multiCandidateCount")),
                   "mode 大小写归一（trim().toUpperCase()，契约表 API-m03-07 mode 行）"
                   "→ 小写三计数 %s vs 大写 %s" % ([dl.get("matchedCount"), dl.get("unmatchedCount"),
                                                   dl.get("multiCandidateCount")],
                                                  [du.get("matchedCount"), du.get("unmatchedCount"),
                                                   du.get("multiCandidateCount")]))
            expect(dl.get("matchedCount") + dl.get("unmatchedCount") == db_m03.match_rows(db, pid),
                   "mode=QUOTA 重算后落库行数与库内一致（基准＝SQL count(*)）"
                   " → 实际 %s vs 库内 %s" % (dl.get("matchedCount") + dl.get("unmatchedCount"),
                                            db_m03.match_rows(db, pid)))

        elif case["no"] == "m03-s01-c03":
            _, dflt = _run(api, projectId=pid, mode=api_m03.OMIT)
            _, all_ = _run(api, projectId=pid, mode="ALL")
            dd, da = api_m03.data_of(dflt) or {}, api_m03.data_of(all_) or {}
            expect(api_m03.code_of(dflt) == "0",
                   '不上送 mode 仍应 code="0"（mode 选填可 null） → 实际 code=%s msg=%s'
                   % (api_m03.code_of(dflt), dflt and dflt.get("msg")))
            expect((dd.get("matchedCount"), dd.get("unmatchedCount"), dd.get("multiCandidateCount"))
                   == (da.get("matchedCount"), da.get("unmatchedCount"), da.get("multiCandidateCount")),
                   "缺省 mode 静默按 ALL 全量重算（契约表 mode 行）→ 缺省 %s vs ALL %s"
                   % ([dd.get("matchedCount"), dd.get("unmatchedCount")],
                      [da.get("matchedCount"), da.get("unmatchedCount")]))

        elif case["no"] == "m03-s01-c04":
            status, body = _run(api, projectId=api_m03.OMIT, mode="ALL")
            expect(status == 200,
                   "必填缺失走业务失败包络而非 HTTP 错误（契约表 §〇 失败码行） → 实际 HTTP=%s" % status)
            expect(api_m03.code_of(body) == "1" and (body or {}).get("msg") == "工程ID不能为空",
                   'code="1"＋msg=工程ID不能为空 → 实际 code=%s msg=%s'
                   % (api_m03.code_of(body), body and body.get("msg")))
            expect(db_m03.match_rows(db, pid) == rows_before,
                   "必填校验先于先删后插，落库行数不变（基准＝调用前 SQL count(*) 快照）"
                   " → 实际 %s vs 调用前 %s" % (db_m03.match_rows(db, pid), rows_before))

        elif case["no"] == "m03-s01-c05":
            status, body = _run(api, projectId=api_m03.NOT_EXIST_PID, mode="ALL")
            expect(status == 200,
                   "工程不存在＝业务失败而非 403/500（契约表 §〇 失败码行） → 实际 HTTP=%s" % status)
            expect(api_m03.code_of(body) == "1"
                   and (body or {}).get("msg") == "工程不存在：%s" % api_m03.NOT_EXIST_PID,
                   'code="1"＋msg=工程不存在：<原值>（全角冒号） → 实际 code=%s msg=%s'
                   % (api_m03.code_of(body), body and body.get("msg")))
            expect(db_m03.match_rows(db, pid) == rows_before,
                   "不存在分支不进先删后插，本工程落库行数不变（基准＝调用前 SQL count(*) 快照）"
                   " → 实际 %s vs 调用前 %s" % (db_m03.match_rows(db, pid), rows_before))

        elif case["no"] == "m03-s01-c06":
            status, body = _run(api, projectId="", mode="ALL")
            expect(status == 200 and api_m03.code_of(body) == "1",
                   '空串 projectId → HTTP 200＋code="1" → 实际 HTTP=%s code=%s'
                   % (status, api_m03.code_of(body)))
            expect((body or {}).get("msg") == "工程ID不能为空",
                   "空串与缺省同分支（trim().isEmpty()），不得断成「工程不存在：」 → 实际 msg=%s"
                   % (body and body.get("msg")))

        else:  # m03-s01-c07
            status, body = _run(api, projectId=pid, mode="Quota2")
            _, all_ = _run(api, projectId=pid, mode="ALL")
            db2, da = api_m03.data_of(body) or {}, api_m03.data_of(all_) or {}
            expect(status == 200 and api_m03.code_of(body) == "0",
                   '非法 mode 不报错（契约表 code_note＝静默退回 ALL） → 实际 HTTP=%s code=%s'
                   % (status, api_m03.code_of(body)))
            expect(db2.get("status") == "SUCCESS",
                   '非法 mode 重算后 status 仍 SUCCESS → 实际 status=%s' % db2.get("status"))
            expect((db2.get("matchedCount"), db2.get("unmatchedCount"), db2.get("multiCandidateCount"))
                   == (da.get("matchedCount"), da.get("unmatchedCount"), da.get("multiCandidateCount")),
                   "非法 mode 三计数与 mode=ALL 相同（基准＝契约表 mode 行静默退化口径）"
                   "→ Quota2 %s vs ALL %s" % ([db2.get("matchedCount"), db2.get("unmatchedCount")],
                                             [da.get("matchedCount"), da.get("unmatchedCount")]))
    finally:
        restore_match(api, pid)
