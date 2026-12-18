# -*- coding: utf-8 -*-
"""m02-s01 造价文件提取重算主链路（mode 等价类＋projectId 违例族＋回执三计数对账）——设计页 m02-s01-run.html 的脚本镜像。

参数集＝接口测试设计 docs/itest/itestcases/_gen/m02.json `scenes[s01].cases[]` 逐行镜像（9 行，no／params／expect 原文照抄），
端点与取值域＝同件 contract[] API-m02-01（本模块唯一写入口，@RequestParam 走 query 通道，SwExtractController.java:54-65）。
接口侧数值断言的独立基准＝db_m02 库内 SQL 读数（红线③：quota_count＝SwQuotaItem_SqlMap.xml:117-119、
quota_unmatched_count＝:122-125、proposal_count＝SwProposalItem_SqlMap.xml:101-103），禁拿被测响应自算自证。
业务实值＝运行期环境变量 BWTEST_PROJECT_ID（缺项由 conftest 记因 skip，禁猜补＝缺陷 docs/itest/bug/LARI-4-8mod/test-m03-02.md）。
写库还原＝每条用例 finally 调本件 restore_extract（run.do 按 project_id 先删后插且幂等，收尾 mode=ALL 回收敛态），
禁手工 DELETE、禁任何写 SQL（设计件 scenes[s01].restore）。
"""
import pytest

import api_m02
import db_m02
from common.expect import expect

SCENE = "m02-s01"
API_ID = "API-m02-01"

# 契约常量＝data.status 三枚举（判定口径 SwExtractAppService.java:273-281：failed==0→SUCCESS、
# failed>=executed→FAILED、否则 PARTIAL）；本接口解析失败不报错，禁断恒 SUCCESS。
CONTRACT_RUN_STATUS = ("SUCCESS", "PARTIAL", "FAILED")

# 参数集＝cases[] 原文镜像（no／params／expect 逐行照抄，禁扫目录凑用例）
CASES = [
    {"no": "m02-s01-c01", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=ALL",
     "expect": "HTTP 200＋code=「0」；data.projectId 逐字＝入参原值（ExtractRunResp.java:24）；"
               "data.unmatchedCodeCount＝t_sw_quota_item 中 project_id=入参 AND quota_code IS NULL 的行数"
               "（SwQuotaItem_SqlMap.xml:122-125）；data.quotaRowCount 与 data.proposalRowCount 为非负整数"
               "（ExtractRunResp.java:27/:30）"},
    {"no": "m02-s01-c02", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=quota（小写形态上送）",
     "expect": "code=「0」；本轮 mode=quota 与 mode=QUOTA 两次回执的 data.quotaRowCount 相同"
               "——normalizeMode 做 trim().toUpperCase() 归一（SwExtractAppService.java:971-980）；"
               "data.projectId 仍逐字回填入参"},
    {"no": "m02-s01-c03", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}（整条不上送 mode）",
     "expect": "code=「0」；缺省 mode 的回执 data.quotaRowCount 与 c01 显式 mode=ALL 相同"
               "——mode 选填可 null，normalizeMode 将 null 归为 ALL（SwExtractAppService.java:971-980）"},
    {"no": "m02-s01-c04", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=PROPOSAL",
     "expect": "code=「0」；data.proposalRowCount＝本轮落库工作量条目数（ExtractRunResp.java:30、"
               "赋值 SwExtractAppService.java:270）＝SELECT count(*) FROM t_sw_proposal_item "
               "WHERE project_id=入参 的行数；data.status 按 failed/executed 判定"
               "（SwExtractAppService.java:273-281）"},
    {"no": "m02-s01-c05", "kind": "异常", "violate": "空值",
     "params": "projectId=（上送空串）&mode=ALL",
     "expect": "HTTP 200＋code=「1」＋msg=工程ID不能为空——空串经 trim().isEmpty() 判定，"
               "不得断成工程不存在文案（SwExtractAppService.java:228-230）；"
               "调用前后 t_sw_quota_item 该工程行数相同（未进入落库分支）"},
    {"no": "m02-s01-c06", "kind": "异常", "violate": "不存在",
     "params": "projectId=P-NOT-EXIST-0001&mode=ALL",
     "expect": "HTTP 200＋code=「1」＋msg=工程不存在：P-NOT-EXIST-0001（全角冒号且拼入入参原值，"
               "SwExtractAppService.java:231-234）；禁断 403／500——本接口无权限注解、代码无 403 分支"
               "（契约表 §m02 API-m02-01 错误码枚举行）"},
    {"no": "m02-s01-c07", "kind": "异常", "violate": "缺必填",
     "params": "mode=ALL（整条不上送 projectId 键）",
     "expect": 'HTTP 400 参数绑定失败——@RequestParam("projectId") 未标 required=false，请求进不到方法体'
               "（契约表 §m02 API-m02-01 projectId 行、SwExtractController.java:58）；不落库"},
    {"no": "m02-s01-c08", "kind": "异常", "violate": "格式",
     "params": "projectId=${BWTEST_PROJECT_ID}&mode=Quota2",
     "expect": "code=「0」不报错：非 ALL/QUOTA/PROPOSAL 的取值静默退回 ALL 全量重算，"
               "回执 data.quotaRowCount 与 c01 相同（SwExtractAppService.java:971-980）；不得断 code=「1」"},
    {"no": "m02-s01-c09", "kind": "异常", "violate": "缺必填",
     "params": "不带 bwTicket 请求头，projectId=${BWTEST_PROJECT_ID}&mode=ALL",
     "expect": "HTTP 401 未登录（bwTicket 缺失/过期口径＝web/src/utils/request.js:94；"
               "键名口径 web/src/config/index.js:72）；不落库"},
]


def restore_extract(api, pid):
    """还原（设计件 scenes[s01].restore）：重算按 project_id 先删后插且幂等，收尾再跑一次 mode=ALL
    使 t_sw_quota_item／t_sw_proposal_item 回到全量收敛态；本接口＝业务唯一写入口，禁手工 DELETE。"""
    api.post_do(api_m02.url_with(API_ID, projectId=pid, mode="ALL"), {})


def _run(api, **query):
    """query 传参型写入口（整条缺省＝api_m02.OMIT，上送空串＝显式 `""`，两者是不同用例）。"""
    return api.post_do(api_m02.url_with(API_ID, **query), {})


def _rows(db, pid):
    """两表落库行数的库内快照（红线③＝违例族「未进落库分支」的独立基准）。"""
    return (db_m02.quota_count(db, pid), db_m02.proposal_count(db, pid))


@pytest.mark.m02
@pytest.mark.parametrize("case", CASES,
                         ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07", "c08", "c09"])
def test_m02_s01_run(api, anon_api, db, pid, case):
    """一参数化行＝设计用例一行（junit 参数号 c01…c09 与场景页用例号 m02-s01-c{K} 一一对应）。"""
    # 数值断言基准＝db_m02 库内 SQL 读数＋契约表 API-m02-01 三计数口径（ExtractRunResp.java:27/:30/:33），
    # mode 等价类三条（c02/c03/c08）的基准＝同接口 mode=ALL 那次读数（锚 SwExtractAppService.java:971-980）。
    rows_before = _rows(db, pid)
    try:
        if case["no"] == "m02-s01-c01":
            # c01：mode=ALL 正向主链路 → 回执六字段逐项＋两表落库行数对库（基准＝SQL count(*) 读数）
            status, body = _run(api, projectId=pid, mode="ALL")
            data = api_m02.data_of(body) or {}
            expect(status == 200 and api_m02.code_of(body) == "0",
                   'HTTP 200＋code="0" 重算成功（契约表 §m02 API-m02-01 成功包络行）'
                   " → 实际 HTTP=%s code=%s msg=%s"
                   % (status, api_m02.code_of(body), api_m02.msg_of(body)))
            expect(data.get("projectId") == pid,
                   "data.projectId 逐字回填入参（基准＝契约 ExtractRunResp.java:24、"
                   "赋值 SwExtractAppService.java:268） → 实际 %s 期望 %s"
                   % (data.get("projectId"), pid))
            expect(data.get("unmatchedCodeCount") == db_m02.quota_unmatched_count(db, pid),
                   "unmatchedCodeCount＝该工程 quota_code IS NULL 行数（基准＝SQL count(*)，"
                   "口径 SwQuotaItem_SqlMap.xml:122-125＝落库后重查该工程全量、非本次增量）"
                   " → 实际 %s vs 库内 %s"
                   % (data.get("unmatchedCodeCount"), db_m02.quota_unmatched_count(db, pid)))
            expect(data.get("quotaRowCount") == db_m02.quota_count(db, pid)
                   and data.get("proposalRowCount") == db_m02.proposal_count(db, pid),
                   "quotaRowCount／proposalRowCount＝该工程两表落库行数（基准＝SQL count(*)，"
                   "口径 SwQuotaItem_SqlMap.xml:117-119、SwProposalItem_SqlMap.xml:101-103）"
                   " → 实际 %s/%s vs 库内 %s/%s"
                   % (data.get("quotaRowCount"), data.get("proposalRowCount"),
                      db_m02.quota_count(db, pid), db_m02.proposal_count(db, pid)))
            expect(all(isinstance(x, int) and x >= 0
                       for x in (data.get("quotaRowCount"), data.get("proposalRowCount"))),
                   "quotaRowCount／proposalRowCount 为非负整数（基准＝契约 Integer 计数面 "
                   "ExtractRunResp.java:27/:30） → 实际 %s/%s"
                   % (data.get("quotaRowCount"), data.get("proposalRowCount")))
            expect(data.get("status") in CONTRACT_RUN_STATUS,
                   "status 取三枚举之一（基准＝判定 failed==0→SUCCESS／failed>=executed→FAILED／否则 "
                   "PARTIAL，SwExtractAppService.java:273-281；禁断恒 SUCCESS） → 实际 status=%s"
                   % data.get("status"))
            expect(data.get("status") != "SUCCESS" or data.get("failReason") is None,
                   "status=SUCCESS 时 failReason 为 null（基准＝契约表 §m02 API-m02-01 err_impl 行、"
                   "文案判定 SwExtractAppService.java:282） → 实际 status=%s failReason=%s"
                   % (data.get("status"), data.get("failReason")))

        elif case["no"] == "m02-s01-c02":
            # c02：mode 小写形态 → trim().toUpperCase() 归一，quota/QUOTA/ALL 三次回执计数互等
            # （基准＝同接口 mode=ALL 那次读数＋库内行数，锚 SwExtractAppService.java:971-980）
            _, all_body = _run(api, projectId=pid, mode="ALL")
            status, low = _run(api, projectId=pid, mode="quota")
            _, up = _run(api, projectId=pid, mode="QUOTA")
            d_all = api_m02.data_of(all_body) or {}
            d_low, d_up = api_m02.data_of(low) or {}, api_m02.data_of(up) or {}
            expect(status == 200 and api_m02.code_of(low) == "0" and api_m02.code_of(up) == "0",
                   'mode=quota 与 mode=QUOTA 均应 code="0"（契约表 §m02 API-m02-01 mode 行＝大小写不敏感）'
                   " → 实际 %s / %s" % (api_m02.code_of(low), api_m02.code_of(up)))
            expect(d_low.get("quotaRowCount") == d_up.get("quotaRowCount")
                   == d_all.get("quotaRowCount") == db_m02.quota_count(db, pid),
                   "大小写归一后 quotaRowCount 互等且＝库内行数（基准＝同接口 mode=ALL 那次读数＋"
                   "SQL count(*)；normalizeMode 归一口径 SwExtractAppService.java:971-980）"
                   " → quota=%s QUOTA=%s ALL=%s 库内=%s"
                   % (d_low.get("quotaRowCount"), d_up.get("quotaRowCount"),
                      d_all.get("quotaRowCount"), db_m02.quota_count(db, pid)))
            expect(d_low.get("projectId") == pid and d_up.get("projectId") == pid,
                   "两次回执 projectId 仍逐字回填入参（基准＝契约 ExtractRunResp.java:24）"
                   " → 实际 %s / %s" % (d_low.get("projectId"), d_up.get("projectId")))

        elif case["no"] == "m02-s01-c03":
            # c03：整条不上送 mode（OMIT）→ normalizeMode(null)=ALL，回执与显式 mode=ALL 读数互等
            # （基准＝同接口 mode=ALL 那次读数，锚 SwExtractAppService.java:971-980）
            _, dflt = _run(api, projectId=pid, mode=api_m02.OMIT)
            status, all_body = _run(api, projectId=pid, mode="ALL")
            d_dflt, d_all = api_m02.data_of(dflt) or {}, api_m02.data_of(all_body) or {}
            expect(status == 200 and api_m02.code_of(dflt) == "0",
                   '整条不上送 mode 仍应 code="0"（契约表 §m02 API-m02-01 mode 行＝required=false 可 null）'
                   " → 实际 HTTP=%s code=%s msg=%s"
                   % (status, api_m02.code_of(dflt), api_m02.msg_of(dflt)))
            expect(d_dflt.get("quotaRowCount") == d_all.get("quotaRowCount")
                   == db_m02.quota_count(db, pid),
                   "缺省 mode 与显式 mode=ALL 的 quotaRowCount 互等且＝库内行数"
                   "（基准＝同接口 mode=ALL 那次读数＋SQL count(*)；null 归为 ALL "
                   "SwExtractAppService.java:971-980） → 缺省=%s ALL=%s 库内=%s"
                   % (d_dflt.get("quotaRowCount"), d_all.get("quotaRowCount"),
                      db_m02.quota_count(db, pid)))

        elif case["no"] == "m02-s01-c04":
            # c04：mode=PROPOSAL → proposalRowCount＝本轮落库工作量条目数（ExtractRunResp.java:30、
            # 赋值 SwExtractAppService.java:270），status 按 failed/executed 判定（:273-281）
            status, body = _run(api, projectId=pid, mode="PROPOSAL")
            data = api_m02.data_of(body) or {}
            expect(status == 200 and api_m02.code_of(body) == "0",
                   'mode=PROPOSAL 应 HTTP 200＋code="0"（契约表 §m02 API-m02-01 mode 行域内取值）'
                   " → 实际 HTTP=%s code=%s msg=%s"
                   % (status, api_m02.code_of(body), api_m02.msg_of(body)))
            expect(data.get("proposalRowCount") == db_m02.proposal_count(db, pid),
                   "proposalRowCount＝该工程 t_sw_proposal_item 行数（基准＝SQL count(*)，"
                   "口径 SwProposalItem_SqlMap.xml:101-103） → 实际 %s vs 库内 %s"
                   % (data.get("proposalRowCount"), db_m02.proposal_count(db, pid)))
            expect(data.get("status") in CONTRACT_RUN_STATUS,
                   "status 按 failed/executed 判定取三枚举之一（基准＝接口测试设计 m02-s01-c04 预期、"
                   "判定 SwExtractAppService.java:273-281） → 实际 status=%s" % data.get("status"))

        elif case["no"] == "m02-s01-c05":
            # c05：projectId 上送空串 → trim().isEmpty() 命中「工程ID不能为空」，与缺参同分支，
            # 不得断成「工程不存在：」（SwExtractAppService.java:228-230）
            status, body = _run(api, projectId="", mode="ALL")
            expect(status == 200 and api_m02.code_of(body) == "1",
                   '空串 projectId → HTTP 200＋code="1" 业务失败包络'
                   "（基准＝契约表 §m02 API-m02-01 projectId 行 err 列） → 实际 HTTP=%s code=%s"
                   % (status, api_m02.code_of(body)))
            expect(api_m02.msg_of(body) == api_m02.ERR_PID_EMPTY,
                   "msg 逐字＝工程ID不能为空（基准＝契约表 §m02 API-m02-01 err_impl 行、"
                   "SwExtractAppService.java:228-230） → 实际 msg=%s" % api_m02.msg_of(body))
            expect(not (api_m02.msg_of(body) or "").startswith(api_m02.ERR_NOT_EXIST_PREFIX),
                   "空串不得断成「工程不存在：」文案（基准＝契约 err_impl 两分支互斥、"
                   "SwExtractAppService.java:228-234） → 实际 msg=%s" % api_m02.msg_of(body))
            expect(_rows(db, pid) == rows_before,
                   "调用前后该工程两表行数相同＝未进入落库分支（基准＝调用前 SQL count(*) 快照）"
                   " → 实际 %s/%s vs 调用前 %s/%s" % (_rows(db, pid) + rows_before))

        elif case["no"] == "m02-s01-c06":
            # c06：工程不存在 → 工程不存在：<原值>（全角冒号＋拼入入参原值，
            # SwExtractAppService.java:231-234）；HTTP 层只允许 200 包络，禁断 403／500
            status, body = _run(api, projectId=api_m02.NOT_EXIST_PID, mode="ALL")
            expect(status == 200,
                   "工程不存在＝业务失败而非 HTTP 错误（基准＝契约表 §m02 API-m02-01 错误码枚举行＝"
                   "无权限注解、代码无 403 分支，禁断 403／500） → 实际 HTTP=%s" % status)
            expect(api_m02.code_of(body) == "1",
                   'code="1"（基准＝契约表 §m02 API-m02-01 err_impl 行） → 实际 code=%s msg=%s'
                   % (api_m02.code_of(body), api_m02.msg_of(body)))
            expect(api_m02.msg_of(body) == api_m02.ERR_NOT_EXIST_PREFIX + api_m02.NOT_EXIST_PID,
                   "msg 逐字＝工程不存在：<原样 projectId>（全角冒号＋拼入原值，基准＝"
                   "SwExtractAppService.java:231-234） → 实际 msg=%s" % api_m02.msg_of(body))
            expect(_rows(db, pid) == rows_before,
                   "不存在分支不进先删后插，本工程两表行数不变（基准＝调用前 SQL count(*) 快照）"
                   " → 实际 %s/%s vs 调用前 %s/%s" % (_rows(db, pid) + rows_before))

        elif case["no"] == "m02-s01-c07":
            # c07：整条不上送 projectId → @RequestParam 绑定失败 HTTP 400，请求进不到方法体
            # （契约表 §m02 API-m02-01 projectId 行＝required 默认 true，SwExtractController.java:58）
            status, body = _run(api, projectId=api_m02.OMIT, mode="ALL")
            expect(status == 400,
                   "缺 projectId＝Spring 绑定层 HTTP 400（基准＝契约表 §m02 API-m02-01 projectId 行、"
                   "SwExtractController.java:58） → 实际 HTTP=%s" % status)
            expect(api_m02.code_of(body) != "0",
                   '响应体不是成功包络（绑定失败不进方法体、无 code="0" 的 BwResult 业务回执，'
                   "基准＝契约 ExtractRunResp.java 回执面） → 实际 code=%s msg=%s"
                   % (api_m02.code_of(body), api_m02.msg_of(body)))
            expect(_rows(db, pid) == rows_before,
                   "绑定失败不落库（基准＝调用前 SQL count(*) 快照）"
                   " → 实际 %s/%s vs 调用前 %s/%s" % (_rows(db, pid) + rows_before))

        elif case["no"] == "m02-s01-c08":
            # c08：mode=Quota2 非法 → 静默退回 ALL 全量重算且不报错（normalizeMode，
            # SwExtractAppService.java:971-980），计数＝同接口 mode=ALL 那次读数；不得断 code="1"
            status, body = _run(api, projectId=pid, mode="Quota2")
            _, all_body = _run(api, projectId=pid, mode="ALL")
            d_bad, d_all = api_m02.data_of(body) or {}, api_m02.data_of(all_body) or {}
            expect(status == 200 and api_m02.code_of(body) == "0",
                   '非法 mode 不报错（基准＝契约表 §m02 API-m02-01 code_note＝静默退回 ALL，'
                   'SwExtractAppService.java:971-980；不得断 code="1"）'
                   " → 实际 HTTP=%s code=%s msg=%s"
                   % (status, api_m02.code_of(body), api_m02.msg_of(body)))
            expect(d_bad.get("quotaRowCount") == d_all.get("quotaRowCount")
                   == db_m02.quota_count(db, pid),
                   "非法 mode 的 quotaRowCount＝mode=ALL 那次读数＝库内行数"
                   "（基准＝同接口 mode=ALL 读数＋SQL count(*)；静默退 ALL 口径 "
                   "SwExtractAppService.java:971-980） → Quota2=%s ALL=%s 库内=%s"
                   % (d_bad.get("quotaRowCount"), d_all.get("quotaRowCount"),
                      db_m02.quota_count(db, pid)))

        else:  # m02-s01-c09
            # c09：不带 bwTicket（anon_api 匿名客户端）→ HTTP 401 未登录，不进业务分支、不落库；
            # 本接口无接口级权限注解、代码无 403 分支＝禁断 403／500
            status, body = anon_api.post_do(api_m02.url_with(API_ID, projectId=pid, mode="ALL"), {})
            expect(status == 401,
                   "未登录＝HTTP 401（基准＝契约表 §m02 API-m02-01 auth 行，bwTicket 缺失/过期口径 "
                   "web/src/utils/request.js:94、键名 web/src/config/index.js:72；禁断 403／500）"
                   " → 实际 HTTP=%s" % status)
            expect(not api_m02.data_of(body),
                   "401 响应体不返回业务 data（基准＝契约 ExtractRunResp.java:24-39 回执面只在鉴权通过后组装）"
                   " → 实际 data=%s" % (api_m02.data_of(body),))
            expect(_rows(db, pid) == rows_before,
                   "未登录不进落库分支，两表行数不变（基准＝调用前 SQL count(*) 快照）"
                   " → 实际 %s/%s vs 调用前 %s/%s" % (_rows(db, pid) + rows_before))
    finally:
        restore_extract(api, pid)
