# -*- coding: utf-8 -*-
"""m02-s08 提取落库与四个读接口的计数一致性（跨接口对账＋工程隔离＋BR-002 响应面）——设计页 m02-s08-run_overview_load.html 的脚本镜像。

参数集＝接口测试设计 docs/itest/itestcases/_gen/m02.json `scenes[s08].cases[]` 逐行镜像（5 行，no／params／expect 原文照抄），
端点＝同件 contract[] API-m02-01（唯一写入口 run.do，query 传参）＋API-m02-02／API-m02-06／API-m02-07（只读，
概览与清单走 query 通道、两个分页走 JSON body）。
接口侧数值断言的独立基准＝db_m02 库内 SQL 读数（红线③：quota_count＝SwQuotaItem_SqlMap.xml:117-119、
quota_unmatched_count＝:122-125、proposal_count＝SwProposalItem_SqlMap.xml:101-103、分页 countByExample＝:229-232/:189-193），
禁拿被测响应自算自证。业务实值＝运行期环境变量 BWTEST_PROJECT_ID／BWTEST_PROJECT_ID_2（缺项由 conftest 记因 skip，
禁猜补＝缺陷 docs/itest/bug/LARI-4-8mod/test-m03-02.md）。
写库还原＝每条用例 finally 调本件 restore_extract（mode=ALL 幂等回收敛态），禁手工 DELETE、禁任何写 SQL
（设计件 scenes[s08].restore）。
"""
import pytest

import api_m02
import db_m02
from common.expect import expect

SCENE = "m02-s08"
API_ID = "API-m02-01"          # 唯一写入口（query 传参）
API_OVERVIEW = "API-m02-02"    # 结果概览（query 传参）
API_PROPOSAL_LOAD = "API-m02-04"   # 工作量分页（JSON body）
API_QUOTA_LOAD = "API-m02-06"      # 定额分页（JSON body）
API_UNMATCHED = "API-m02-07"       # 未取到定额编码清单（query 传参、不分页）

# 契约常量＝run.data.status 三枚举（判定口径 SwExtractAppService.java:273-281）；禁断恒 SUCCESS。
CONTRACT_RUN_STATUS = ("SUCCESS", "PARTIAL", "FAILED")

# 参数集＝cases[] 原文镜像（no／params／expect 逐行照抄，禁扫目录凑用例）
CASES = [
    {"no": "m02-s08-c01", "kind": "正常", "violate": None,
     "params": "先 run.do projectId=${BWTEST_PROJECT_ID}&mode=ALL，再依次读 overview.do／quota/load.do／"
               "proposal/load.do／unmatchedCode.do 同工程",
     "expect": "四路计数两两相等：overview.quotaRowCount＝quota/load.data.count＝库侧该工程 count(*)；"
               "overview.proposalRowCount＝proposal/load.data.count＝库侧该工程 count(*)；"
               "overview.unmatchedCodeCount＝unmatchedCode.do 返回长度（SQL 口径 "
               "SwQuotaItem_SqlMap.xml:117-119/:229-232/:122-114 与 SwProposalItem_SqlMap.xml:101-103/:189-193）"},
    {"no": "m02-s08-c02", "kind": "正常", "violate": None,
     "params": "run.do 前后各调一次 overview.do?projectId=${BWTEST_PROJECT_ID_2}（未被重算的工程）",
     "expect": "两次概览的 quotaRowCount／unmatchedCodeCount／proposalRowCount 三项数值完全相同"
               "（SQL 条件恒带 project_id=?，SwQuotaItem_SqlMap.xml:117-119/:122-125、"
               "SwProposalItem_SqlMap.xml:101-103），跨工程零污染"},
    {"no": "m02-s08-c03", "kind": "正常", "violate": None,
     "params": "run.do projectId=${BWTEST_PROJECT_ID}&mode=ALL 的回执与 overview.do 对账",
     "expect": "run.data.unmatchedCodeCount＝overview.data.unmatchedCodeCount（run 侧口径＝落库后重查该工程全量、"
               "非本次增量，ExtractRunResp.java:33、赋值 SwExtractAppService.java:265/:271）；"
               "run.data.projectId 逐字回填入参（:268）"},
    {"no": "m02-s08-c04", "kind": "异常", "violate": "不存在",
     "params": "对 P-NOT-EXIST-0001 依次调 overview.do 与 unmatchedCode.do（不调 run.do）",
     "expect": "overview 返回 code=「0」＋三项计数 0 与 unmatchedRatio=0.00（SwExtractAppService.java:596-598、"
               ":609-614），unmatchedCode 返回 code=「0」＋空数组（:639-643），两路口径一致；"
               "run.do 对同一入参则返回 code=「1」＋工程不存在：P-NOT-EXIST-0001（对比 :231-234）"},
    {"no": "m02-s08-c05", "kind": "正常", "violate": None,
     "params": 'quota/load.do body={"projectId":"${BWTEST_PROJECT_ID}","pageOffset":1,"pageSize":20}'
               "（核 BR-002 响应字段面）",
     "expect": "items 每行含 repairFee 但不含 materialFee／totalFee／repairUnitPrice／rowNo／projectId 五个键"
               "（QuotaItemVO 赋值面止于 dataIssue，QuotaItemVO.java:23-50、赋值 SwExtractAppService.java:554-563）"
               "＝表三乙修缮单价只作参考展示、不参与成本合计（需求 §6.1 BR-002）"},
]


def restore_extract(api, pid):
    """还原（设计件 scenes[s08].restore）：本场景含 run.do 写腿，收尾以 projectId=入参&mode=ALL 再跑一次
    使两表回到全量收敛态（重算按 project_id 先删后插且幂等）；禁手工 DELETE。"""
    api.post_do(api_m02.url_with(API_ID, projectId=pid, mode="ALL"), {})


def _run_all(api, pid):
    """run.do 全量重算腿（query 传参，空 body）。"""
    return api.post_do(api_m02.url_with(API_ID, projectId=pid, mode="ALL"), {})


def _overview(api, pid):
    """overview.do 读数腿（query 传参）。"""
    return api.post_do(api_m02.url_with(API_OVERVIEW, projectId=pid), {})


def _quota_load(api, pid):
    """quota/load.do 分页腿（JSON body，与前端结果页首屏同参）。"""
    return api.post_do(api_m02.path(API_QUOTA_LOAD),
                       api_m02.body_of(projectId=pid, pageOffset=1, pageSize=20))


def _proposal_load(api, pid):
    """proposal/load.do 分页腿（JSON body，与 quota/load 同条件）。"""
    return api.post_do(api_m02.path(API_PROPOSAL_LOAD),
                       api_m02.body_of(projectId=pid, pageOffset=1, pageSize=20))


def _unmatched(api, pid):
    """unmatchedCode.do 清单腿（query 传参，不分页）。"""
    return api.post_do(api_m02.url_with(API_UNMATCHED, projectId=pid), {})


def _three(data):
    """概览三项计数（顺序＝quotaRowCount／unmatchedCodeCount／proposalRowCount，
    键面基准＝ExtractOverviewVO.java:29-47）。"""
    d = data or {}
    return (d.get("quotaRowCount"), d.get("unmatchedCodeCount"), d.get("proposalRowCount"))


@pytest.mark.m02
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05"])
def test_m02_s08_cross_endpoint_counts(api, db, pid, pid2, case):
    """一参数化行＝设计用例一行（junit 参数号 c01…c05 与场景页用例号 m02-s08-c{K} 一一对应）。"""
    # 数值断言基准＝db_m02 库内 SQL 读数（quota_count／quota_unmatched_count／proposal_count 与两个分页
    # countByExample 同条件段），四路读数各自对库，禁四路互算互证＝红线③。
    if case["no"] == "m02-s08-c01":
        # c01：run 后同工程四路读数 → 概览↔定额分页↔工作量分页↔未取到清单计数两两相等且各自＝库内读数
        # （SQL 口径 SwQuotaItem_SqlMap.xml:117-119/:229-232/:110-114/:122-125、
        #  SwProposalItem_SqlMap.xml:101-103/:189-193）
        try:
            status, run_body = _run_all(api, pid)
            expect(status == 200 and api_m02.code_of(run_body) == "0",
                   '前置重算应 HTTP 200＋code="0"（契约表 §m02 API-m02-01 成功包络行）'
                   " → 实际 HTTP=%s code=%s msg=%s"
                   % (status, api_m02.code_of(run_body), api_m02.msg_of(run_body)))
            run_data = api_m02.data_of(run_body) or {}
            expect(run_data.get("status") in CONTRACT_RUN_STATUS,
                   "run.data.status 取三枚举之一（基准＝判定 failed/executed，"
                   "SwExtractAppService.java:273-281；禁断恒 SUCCESS） → 实际 status=%s"
                   % run_data.get("status"))
            ov_status, ov_body = _overview(api, pid)
            _, q_body = _quota_load(api, pid)
            _, p_body = _proposal_load(api, pid)
            _, u_body = _unmatched(api, pid)
            expect(ov_status == 200 and api_m02.code_of(ov_body) == api_m02.code_of(q_body)
                   == api_m02.code_of(p_body) == api_m02.code_of(u_body) == "0",
                   '四路读接口均应 HTTP 200＋code="0"（契约表 §m02 API-m02-02/04/06/07 成功包络行）'
                   " → 实际 overview=%s quota=%s proposal=%s unmatched=%s"
                   % (ov_status, api_m02.code_of(q_body), api_m02.code_of(p_body), api_m02.code_of(u_body)))
            db_quota = db_m02.quota_count(db, pid)
            db_unmatched = db_m02.quota_unmatched_count(db, pid)
            db_proposal = db_m02.proposal_count(db, pid)
            ov_data = api_m02.data_of(ov_body) or {}
            un_rows = api_m02.data_of(u_body) or []
            expect(ov_data.get("quotaRowCount") == api_m02.count_of(q_body) == db_quota,
                   "overview.quotaRowCount＝quota/load.data.count＝库侧该工程行数"
                   "（基准＝SQL count(*)，口径 SwQuotaItem_SqlMap.xml:117-119/:229-232）"
                   " → 实际概览=%s 分页=%s vs 库内=%s"
                   % (ov_data.get("quotaRowCount"), api_m02.count_of(q_body), db_quota))
            expect(ov_data.get("proposalRowCount") == api_m02.count_of(p_body) == db_proposal,
                   "overview.proposalRowCount＝proposal/load.data.count＝库侧该工程行数"
                   "（基准＝SQL count(*)，口径 SwProposalItem_SqlMap.xml:101-103/:189-193）"
                   " → 实际概览=%s 分页=%s vs 库内=%s"
                   % (ov_data.get("proposalRowCount"), api_m02.count_of(p_body), db_proposal))
            expect(ov_data.get("unmatchedCodeCount") == db_unmatched
                   and len(un_rows) == db_unmatched,
                   "overview.unmatchedCodeCount＝unmatchedCode 清单长度＝库侧 quota_code IS NULL 行数"
                   "（基准＝SQL count(*) 与清单 SQL，口径 SwQuotaItem_SqlMap.xml:122-125/:110-114）"
                   " → 实际概览=%s 清单=%s vs 库内=%s"
                   % (ov_data.get("unmatchedCodeCount"), len(un_rows), db_unmatched))
            expect(isinstance(api_m02.items_of(q_body), list)
                   and isinstance(api_m02.items_of(p_body), list),
                   "两个分页端点 items 均为数组（基准＝契约 PageResp 可证键面 items/count）"
                   " → 实际定额首行=%s 工作量首行=%s"
                   % (api_m02.items_of(q_body)[:1], api_m02.items_of(p_body)[:1]))
        finally:
            restore_extract(api, pid)

    elif case["no"] == "m02-s08-c02":
        # c02：未被重算的第二工程 → run 前后概览三项计数完全相同（跨工程零污染，
        # SQL 条件恒带 project_id=?，SwQuotaItem_SqlMap.xml:117-119/:122-125、SwProposalItem_SqlMap.xml:101-103）
        try:
            ov_status, before = _overview(api, pid2)
            expect(ov_status == 200 and api_m02.code_of(before) == "0",
                   '第二工程概览基线应 HTTP 200＋code="0"（契约表 §m02 API-m02-02 成功包络行）'
                   " → 实际 HTTP=%s code=%s" % (ov_status, api_m02.code_of(before)))
            before_three = _three(api_m02.data_of(before))
            status, run_body = _run_all(api, pid)
            expect(status == 200 and api_m02.code_of(run_body) == "0",
                   '对 pid 重算应成功（基准＝契约表 §m02 API-m02-01 成功包络行） → 实际 HTTP=%s code=%s'
                   % (status, api_m02.code_of(run_body)))
            _, after = _overview(api, pid2)
            after_three = _three(api_m02.data_of(after))
            expect(before_three == after_three,
                   "run 前后 pid2 概览三项计数完全相同＝跨工程零污染（基准＝SQL 条件恒带 project_id=?，"
                   "口径 SwQuotaItem_SqlMap.xml:117-119/:122-125、SwProposalItem_SqlMap.xml:101-103）"
                   " → 前=%s vs 后=%s" % (before_three, after_three))
            expect(after_three == (db_m02.quota_count(db, pid2), db_m02.quota_unmatched_count(db, pid2),
                                   db_m02.proposal_count(db, pid2)),
                   "pid2 概览三项计数＝库侧该工程三条 SQL 读数（基准＝SQL count(*)，"
                   "口径 SwQuotaItem_SqlMap.xml:117-119/:122-125、SwProposalItem_SqlMap.xml:101-103）"
                   " → 实际=%s" % (after_three,))
        finally:
            restore_extract(api, pid)

    elif case["no"] == "m02-s08-c03":
        # c03：run 回执与 overview 对账 → unmatchedCodeCount 两路同源（落库后重查该工程全量、非本次增量，
        # ExtractRunResp.java:33、赋值 SwExtractAppService.java:265/:271）；projectId 逐字回填（:268）
        try:
            status, run_body = _run_all(api, pid)
            expect(status == 200 and api_m02.code_of(run_body) == "0",
                   '重算应 HTTP 200＋code="0"（契约表 §m02 API-m02-01 成功包络行） → 实际 HTTP=%s code=%s'
                   % (status, api_m02.code_of(run_body)))
            run_data = api_m02.data_of(run_body) or {}
            _, ov_body = _overview(api, pid)
            ov_data = api_m02.data_of(ov_body) or {}
            expect(api_m02.code_of(ov_body) == "0",
                   '概览读数应 code="0"（基准＝契约表 §m02 API-m02-02 成功包络行） → 实际 code=%s msg=%s'
                   % (api_m02.code_of(ov_body), api_m02.msg_of(ov_body)))
            expect(run_data.get("unmatchedCodeCount") == ov_data.get("unmatchedCodeCount")
                   == db_m02.quota_unmatched_count(db, pid),
                   "run.data.unmatchedCodeCount＝overview.unmatchedCodeCount＝库内读数"
                   "（基准＝SQL count(*) where quota_code is null，口径 SwQuotaItem_SqlMap.xml:122-125；"
                   "run 侧口径＝落库后重查全量 ExtractRunResp.java:33、赋值 SwExtractAppService.java:265/:271）"
                   " → run=%s overview=%s 库内=%s"
                   % (run_data.get("unmatchedCodeCount"), ov_data.get("unmatchedCodeCount"),
                      db_m02.quota_unmatched_count(db, pid)))
            expect(run_data.get("projectId") == pid,
                   "run.data.projectId 逐字回填入参（基准＝契约 ExtractRunResp.java:24、"
                   "赋值 SwExtractAppService.java:268） → 实际 %s 期望 %s"
                   % (run_data.get("projectId"), pid))
        finally:
            restore_extract(api, pid)

    elif case["no"] == "m02-s08-c04":
        # c04：不存在工程在两个只读接口上＝全 0 概览＋空清单（读接口不校验存在性，
        # SwExtractAppService.java:596-598、:609-614、:639-643）；run.do 同一入参才报业务失败（对比 :231-234）
        try:
            status, ov_body = _overview(api, api_m02.NOT_EXIST_PID)
            ov_data = api_m02.data_of(ov_body) or {}
            expect(status == 200 and api_m02.code_of(ov_body) == "0",
                   '读接口不校验工程存在性 → HTTP 200＋code="0"（基准＝契约表 §m02 API-m02-02 projectId 行、'
                   'SwExtractAppService.java:596-598） → 实际 HTTP=%s code=%s msg=%s'
                   % (status, api_m02.code_of(ov_body), api_m02.msg_of(ov_body)))
            expect(_three(ov_data) == (0, 0, 0),
                   "不存在工程概览三项计数全 0（基准＝接口测试设计 m02-s08-c04 预期＋SQL 条件 project_id=? "
                   "无命中，锚 SwExtractAppService.java:596-598、口径 SwQuotaItem_SqlMap.xml:117-119/:122-125）"
                   " → 实际=%s" % (_three(ov_data),))
            expect(float(ov_data.get("unmatchedRatio") or 0) == 0.0,
                   "分母为 0 时 unmatchedRatio＝0.00（基准＝算法 SwExtractAppService.java:609-614，"
                   "与 db_m02.unmatched_ratio 复算同口径） → 实际 %s" % ov_data.get("unmatchedRatio"))
            _, u_body = _unmatched(api, api_m02.NOT_EXIST_PID)
            un_data = api_m02.data_of(u_body)
            expect(api_m02.code_of(u_body) == "0" and isinstance(un_data, list) and not un_data,
                   '未取到编码清单返回 code="0"＋空数组（长度 0 且非 null；基准＝接口测试设计 m02-s08-c04 '
                   "预期、SwExtractAppService.java:639-643） → 实际 code=%s data=%s"
                   % (api_m02.code_of(u_body), un_data))
            run_status, run_body = api.post_do(api_m02.url_with(API_ID, projectId=api_m02.NOT_EXIST_PID,
                                                                mode="ALL"), {})
            expect(run_status == 200 and api_m02.code_of(run_body) == "1",
                   'run.do 对同一入参返回 HTTP 200＋code="1"（基准＝契约表 §m02 API-m02-01 错误码枚举行＝'
                   '无权限注解、代码无 403 分支，禁断 403／500） → 实际 HTTP=%s code=%s'
                   % (run_status, api_m02.code_of(run_body)))
            expect(api_m02.msg_of(run_body) == api_m02.ERR_NOT_EXIST_PREFIX + api_m02.NOT_EXIST_PID,
                   "msg 逐字＝工程不存在：<原样 projectId>（全角冒号＋拼入原值，基准＝"
                   "SwExtractAppService.java:231-234，与只读接口的全 0 口径相反＝对比 :596-598/:639-643）"
                   " → 实际 msg=%s" % api_m02.msg_of(run_body))
            expect(db_m02.quota_count(db, api_m02.NOT_EXIST_PID) == 0
                   and db_m02.proposal_count(db, api_m02.NOT_EXIST_PID) == 0,
                   "该入参在两表本就无落库行＝读接口全 0 的库侧独立基准（基准＝SQL count(*)）"
                   " → 实际定额=%s 工作量=%s"
                   % (db_m02.quota_count(db, api_m02.NOT_EXIST_PID),
                      db_m02.proposal_count(db, api_m02.NOT_EXIST_PID)))
        finally:
            restore_extract(api, pid)

    else:  # m02-s08-c05
        # c05：quota/load 响应键面 BR-002 → 每行含 repairFee、不含 QUOTA_VO_ABSENT_KEYS 五键
        # （QuotaItemVO.java:23-50、赋值 SwExtractAppService.java:554-563；需求 §6.1 BR-002）
        try:
            status, q_body = _quota_load(api, pid)
            expect(status == 200 and api_m02.code_of(q_body) == "0",
                   '定额分页应 HTTP 200＋code="0"（契约表 §m02 API-m02-06 成功包络行）'
                   " → 实际 HTTP=%s code=%s msg=%s"
                   % (status, api_m02.code_of(q_body), api_m02.msg_of(q_body)))
            expect(api_m02.count_of(q_body) == db_m02.quota_count(db, pid),
                   "data.count＝库侧该工程行数（基准＝SQL countByExample count(*)，"
                   "口径 SwQuotaItem_SqlMap.xml:229-232） → 实际 %s vs 库内 %s"
                   % (api_m02.count_of(q_body), db_m02.quota_count(db, pid)))
            items = api_m02.items_of(q_body)
            if not items:
                pytest.skip("该工程 mode=ALL 重算后定额侧 0 行＝前置数据不足（缺陷 test-m03-02 记因），"
                            "无行可核 BR-002 响应键面")
            expect(all("repairFee" in row and "dataIssue" in row for row in items),
                   "每行含 repairFee 与 dataIssue（基准＝QuotaItemVO 声明面 QuotaItemVO.java:23-50）"
                   " → 实际首行键面=%s" % sorted(items[0]))
            expect(all(not (set(api_m02.QUOTA_VO_ABSENT_KEYS) & set(row)) for row in items),
                   "每行不含 projectId/materialFee/totalFee/repairUnitPrice/rowNo 五键＝修缮单价与合计列只落库"
                   "不出口（基准＝需求 §6.1 BR-002、表结构.md §m02:200-201、键面 QuotaItemVO.java:23-50）"
                   " → 实际首行键面=%s" % sorted(items[0]))
        finally:
            restore_extract(api, pid)
