# -*- coding: utf-8 -*-
"""m03-s09 重算幂等、工程隔离与落库守恒（BR-008）——设计页 m03-s09-misc.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s09].cases[]` 逐行镜像（5 行）。
本文件含写操作＝/matchjob/run.do 重算（本模块唯一写入口，按 project_id 先删后插且幂等），
每个用例走 try/finally ＋ restore_match 收尾再跑一次 mode=ALL，使落库回到收敛态（还原口径＝设计件 restore 段）。
"""
import pytest

import api_m03
import db_m03
from common.expect import expect

SCENE = "m03-s09"
API_ID = "API-m03-07"
COUNT_KEYS = ["matchedCount", "unmatchedCount", "multiCandidateCount"]

CASES = [
    {"no": "m03-s09-c01", "kind": "异常", "violate": "重复",
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=ALL（同一入参连续第 2、3 次调用）",
     "expect": "三次 code 均为「0」且三计数相同；该工程行数与首次重算后相同（先删后插等量）"},
    {"no": "m03-s09-c02", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=ALL ＋对照查 ${BWTEST_PROJECT_ID_OTHER} 指纹",
     "expect": "对照工程行数与 id 指纹不变；对照工程 summary 七项与重算前逐项相等（BR-008 工程级隔离）"},
    {"no": "m03-s09-c03", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=ALL ＋重算后立即查库",
     "expect": "库内行数＝matchedCount+unmatchedCount；match_status 只出现 MATCHED/UNMATCHED 两值"},
    {"no": "m03-s09-c04", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID_BIG}&mode=ALL（该工程定额条目数 >500 时执行）",
     "expect": "code=「0」且落库行数＝matchedCount+unmatchedCount（每批 500 分批插入不丢行不重复）"},
    {"no": "m03-s09-c05", "kind": "异常", "violate": "空值",
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=%20（mode 只上送一个空格）",
     "expect": "code=「0」而非参数报错：mode 归一后静默退 ALL，三计数与 mode=ALL 逐项相等"},
]


def restore_match(api, project):
    """还原：再跑一次 mode=ALL 使该工程落库回到收敛态（重算幂等＝还原手段，禁手工清理）。"""
    api.post_do(api_m03.url_with(API_ID, projectId=project, mode="ALL"), {})


def _run_once(api, db, project, mode="ALL"):
    status, body = api.post_do(api_m03.url_with(API_ID, projectId=project, mode=mode), {})
    data = api_m03.data_of(body) or {}
    return status, body, data, {k: data.get(k) for k in COUNT_KEYS}, db_m03.match_rows(db, project)


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05"])
def test_m03_s09_run_idempotent(api, db, pid, case):
    """一参数化行＝设计用例一行（c01…c05 ↔ m03-s09-c{K}）。"""
    # 数值断言基准＝db_m03 的库内行数/指纹读数（独立于被测回执），口径＝契约表 API-m03-07 成功包络
    # ＋落库统计源码 SwJobMatchAppService.java:463-485、先删后插 :258、批插分片 :717-722。
    target = pid
    if case["no"] == "m03-s09-c04":
        target = api_m03.env("BWTEST_PROJECT_ID_BIG")
        if not target:
            pytest.skip("缺运行期实值 BWTEST_PROJECT_ID_BIG（定额条目数 >500 的工程）＝前置数据不足，"
                        "缺陷 docs/itest/bug/LARI-4-8mod/test-m03-02.md 记因")
    try:
        if case["no"] == "m03-s09-c01":
            _, _, _, counts1, rows1 = _run_once(api, db, target)
            _, b2, _, counts2, rows2 = _run_once(api, db, target)
            status, b3, _, counts3, rows3 = _run_once(api, db, target)
            expect(status == 200 and api_m03.code_of(b3) == "0",
                   '第 3 次重算仍走成功包络 → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(b3)))
            expect(counts1 == counts2 == counts3,
                   "重复调用幂等：三计数逐次相同（基准＝回执 MatchRunResp 三计数字段）"
                   " → 第1次 %s / 第2次 %s / 第3次 %s" % (counts1, counts2, counts3))
            expect(rows1 == rows2 == rows3,
                   "先删后插等量、行数不累积（基准＝SQL count(*) 读数，SwJobMatchAppService.java:258）"
                   " → 三次库内行数 %s / %s / %s" % (rows1, rows2, rows3))

        elif case["no"] == "m03-s09-c02":
            other = api_m03.env("BWTEST_PROJECT_ID_OTHER")
            if not other:
                pytest.skip("缺运行期实值 BWTEST_PROJECT_ID_OTHER（隔离对照工程）＝前置数据不足，"
                            "缺陷 docs/itest/bug/LARI-4-8mod/test-m03-02.md 记因")
            base_fp = db_m03.match_id_fingerprint(db, other)
            _, summary_before = api.post_do(api_m03.url_with("API-m03-12", projectId=other), {})
            _run_once(api, db, target)
            after_fp = db_m03.match_id_fingerprint(db, other)
            _, summary_after = api.post_do(api_m03.url_with("API-m03-12", projectId=other), {})
            expect(base_fp["rows"] == after_fp["rows"],
                   "对照工程行数不变（删除条件只含 project_id，基准＝SQL count(*)，SwJobMatch_SqlMap.xml:238）"
                   " → 重算前 %s vs 重算后 %s" % (base_fp["rows"], after_fp["rows"]))
            expect(base_fp["fp"] == after_fp["fp"],
                   "对照工程 id 集合指纹逐字节不变（基准＝group_concat(id ORDER BY id) 读数）"
                   " → 指纹长度 %s vs %s，是否相等 %s"
                   % (len(base_fp["fp"]), len(after_fp["fp"]), base_fp["fp"] == after_fp["fp"]))
            expect(api_m03.data_of(summary_before) == api_m03.data_of(summary_after),
                   "对照工程 summary 七项与重算前逐项相等（BR-008 工程级隔离，需求 §6.1 规则表）"
                   " → 前 %s / 后 %s" % (api_m03.data_of(summary_before), api_m03.data_of(summary_after)))

        elif case["no"] == "m03-s09-c03":
            status, body, data, counts, rows = _run_once(api, db, target)
            expect(status == 200 and api_m03.code_of(body) == "0",
                   'mode=ALL 重算应成功 → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
            expect(rows == (data.get("matchedCount") or 0) + (data.get("unmatchedCount") or 0),
                   "落库行数守恒：库内行数＝matchedCount+unmatchedCount（基准＝SQL count(*) 读数，"
                   "回执统计 SwJobMatchAppService.java:463-485） → 库内 %s vs 回执 %s+%s"
                   % (rows, data.get("matchedCount"), data.get("unmatchedCount")))
            expect(db_m03.match_status_values(db, target) <= {"MATCHED", "UNMATCHED"},
                   "落库 match_status 只出现码表 SW_MATCH_STATUS 两值（基准＝SQL distinct 读数，"
                   "docs/sql/02-dict.sql:107-108） → 实际取值 %s" % (db_m03.match_status_values(db, target),))
            expect(db_m03.match_dirty_matched(db, target) == 0,
                   "无「已匹配但 job_id 为空」的中间态行（单事务提交后才可被读到，"
                   "基准＝SQL count(*) 读数，事务边界 SwJobMatchAppService.java:231）"
                   " → 脏行数 %s" % (db_m03.match_dirty_matched(db, target),))

        elif case["no"] == "m03-s09-c04":
            status, body, data, counts, rows = _run_once(api, db, target)
            expect(status == 200 and api_m03.code_of(body) == "0",
                   '大工程重算应成功 → 实际 HTTP=%s code=%s msg=%s'
                   % (status, api_m03.code_of(body), (body or {}).get("msg")))
            expect(rows == (data.get("matchedCount") or 0) + (data.get("unmatchedCount") or 0),
                   "批插分片不丢行不重复：库内行数＝回执两计数之和（基准＝SQL count(*) 读数，"
                   "batchInsert 分片 SwJobMatchAppService.java:717-722） → 库内 %s vs 回执 %s+%s"
                   % (rows, data.get("matchedCount"), data.get("unmatchedCount")))

        else:  # m03-s09-c05
            _, _, _, all_counts, all_rows = _run_once(api, db, target, mode="ALL")
            status, body, data, blank_counts, blank_rows = _run_once(api, db, target, mode=" ")
            expect(status == 200 and api_m03.code_of(body) == "0",
                   'mode 只上送空格不报错、静默退 ALL（契约表 API-m03-07 mode 行，'
                   '归一 SwJobMatchAppService.java:826-835） → 实际 HTTP=%s code=%s'
                   % (status, api_m03.code_of(body)))
            expect(blank_counts == all_counts,
                   "mode 空白的三计数与 mode=ALL 逐项相等（基准＝同工程 mode=ALL 回执读数）"
                   " → 空白 %s vs ALL %s" % (blank_counts, all_counts))
            expect(blank_rows == all_rows,
                   "两种 mode 的落库行数相同（基准＝SQL count(*) 读数） → %s vs %s"
                   % (blank_rows, all_rows))
    finally:
        restore_match(api, target)
