# -*- coding: utf-8 -*-
"""m02-s07 未取到定额编码清单（全量不分页、reason 枚举、与概览计数同口径）——设计页 m02-s07-unmatchedCode_overview.html 的脚本镜像。

参数集＝接口测试设计 docs/itest/itestcases/_gen/m02.json `scenes[s07].cases[]` 逐行镜像（8 行 c01…c08），
端点与取值域＝同件 contract[] API-m02-07（未取到定额编码清单，query 通道传参，头 bwTicket；对照端点 API-m02-02）。
数值断言基准＝db_m02 库内读数（红线③唯一基准来源）：清单长度＝db_m02.quota_unmatched_count，
逐行真值＝db_m02.quota_unmatched_rows（同序 row_no asc, id asc），reason=汇总行 计数＝db_m02.quota_summary_rows
（判定锚 SwExtractAppService.java:988-993，兜底枚举＝无定额编码），键面＝api_m02.UNMATCHED_VO_KEYS。
业务实值＝运行期环境变量 BWTEST_*（缺项由 conftest 夹具记因 skip，禁猜补＝缺陷 docs/itest/bug/LARI-4-8mod/test-m03-02.md）。
本场景纯只读（设计件 scenes[s07].restore：只读查询无落库面需还原，禁手工 UPDATE 置空 quota_code 造数）：
落库前置＝run_base 夹具（会话级跑一次 /extract/run.do 收敛），还原由 conftest 的 run_converge 负责。
全模块禁断 403／500（7 端点全部仅登录态、无接口级权限注解、代码无 403 分支＝契约表 §m02 各接口 auth/err_impl 行）。
"""
import pytest

import api_m02
import db_m02
from common.expect import expect

READ_ONLY = True   # 纯只读脚本（红线②豁免声明）：本文件零写面，落库前置由 run_base／run_converge 承担

SCENE = "m02-s07"
API_ID = "API-m02-07"

# 参数集＝cases[] 原文镜像（no／kind／violate／params／expect 逐行照抄，禁扫目录凑用例）
CASES = [
    {"no": "m02-s07-c01", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}（在册且含未取到编码行）",
     "expect": "HTTP 200＋code=「0」；len(data)＝库侧 project_id=入参 AND quota_code IS NULL 的行数"
               "（SwQuotaItem_SqlMap.xml:110-114）；data 为数组非 null（SwExtractAppService.java:639-643）"},
    {"no": "m02-s07-c02", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=1&pageSize=10（清单长度 >10 时执行）",
     "expect": "code=「0」；返回行数与不分页时相同（本接口无分页通道，DAO 查询无 LIMIT，"
               "SwQuotaItem_SqlMap.xml:110-114；前端弹窗 :paging=false，web/src/views/extract/result/index.vue:105）"},
    {"no": "m02-s07-c03", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}（核 reason 枚举逐项）",
     "expect": "每项 reason ∈ {汇总行, 无定额编码}；data_issue 含「汇总行」的行 reason=汇总行、"
               "其余（含 data_issue 为 null）落兜底文案 无定额编码（判定 SwExtractAppService.java:988-993）；"
               "reason=汇总行 的行数＝库侧 data_issue LIKE '%汇总行%' 行数（BR-004）"},
    {"no": "m02-s07-c04", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}（核六字段键面）",
     "expect": "每项含 rowNo/sourceTable/itemName/unit/quantity/reason 六个键"
               "（UnmatchedCodeVO.java:22-37、赋值 SwExtractAppService.java:646-651）；"
               "sourceTable ∈ {TABLE_3A, TABLE_3B}（字典 SW_QUOTA_SOURCE）"},
    {"no": "m02-s07-c05", "kind": "异常", "violate": "不存在",
     "params": "projectId=P-NOT-EXIST-0001",
     "expect": "HTTP 200＋code=「0」＋data 为空数组（长度 0、非 null）——本接口不校验工程是否存在"
               "（SwExtractAppService.java:635-643），不得断 code=「1」或 403"},
    {"no": "m02-s07-c06", "kind": "异常", "violate": "空值",
     "params": "projectId=（上送空串）",
     "expect": "HTTP 200＋code=「1」＋msg=工程ID不能为空（SwExtractAppService.java:635-637 → "
               "SwQuotaController.java:126-128，Controller 仅捕获 IllegalArgumentException）"},
    {"no": "m02-s07-c07", "kind": "异常", "violate": "缺必填",
     "params": "整条不上送 projectId 键",
     "expect": 'HTTP 400 参数绑定失败——@RequestParam("projectId") required 默认 true'
               "（SwQuotaController.java:123、契约表 §m02 API-m02-07 projectId 行）"},
    {"no": "m02-s07-c08", "kind": "异常", "violate": "缺必填",
     "params": "不带 bwTicket 请求头，projectId=${BWTEST_PROJECT_ID}",
     "expect": "HTTP 401 未登录（bwTicket 缺失/过期口径＝web/src/utils/request.js:94）；"
               "方法上仅 @PostMapping、无权限注解，禁断 403（SwQuotaController.java:122）"},
]


def _unmatched(client, **query):
    """清单＝query 传参端点（@RequestParam，锚 SwQuotaController.java:123）：OMIT＝整条不上送该键。"""
    return client.post_do(api_m02.url_with(API_ID, **query), {})


def _rows(body):
    """data 数组取值（契约＝BwResult<List<UnmatchedCodeVO>>）；非数组返回 None，交由类型断言点名。"""
    data = api_m02.data_of(body)
    return data if isinstance(data, list) else None


@pytest.mark.m02
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07", "c08"])
def test_m02_s07_unmatched_code(api, db, pid, run_base, anon_api, case):
    """一参数化行＝设计用例一行（junit 参数号 c01…c08 与场景页用例号 m02-s07-c{K} 一一对应）。"""
    # 数值断言基准一律来自 db_m02 库内读数（红线③）：quota_unmatched_count／quota_unmatched_rows／quota_summary_rows，
    # 禁拿清单响应自身或概览响应的另一处计数当期望（自算自证不作基准）。
    if case["no"] == "m02-s07-c01":
        # 设计口径 steps 1-2：清单长度只与库侧 quota_code IS NULL 行数比（清单 SQL 锚 SwQuotaItem_SqlMap.xml:110-114）
        n_db = db_m02.quota_unmatched_count(db, pid)
        status, body = _unmatched(api, projectId=pid)
        rows = _rows(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               'HTTP 200＋code="0" 清单查询成功（基准＝契约表 API-m02-07 成功包络，锚 SwQuotaController.java:122-129）'
               " → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(rows is not None,
               'data 为数组非 null（无数据＝空列表；基准＝契约表 API-m02-07 envelope 行，'
               "锚 SwExtractAppService.java:639-643、SwQuotaItemServiceImpl.java:104-109）"
               " → 实际 data 类型=%s" % type(api_m02.data_of(body)).__name__)
        expect(len(rows or []) == n_db,
               "清单长度＝库内 project_id=入参 AND quota_code IS NULL 的行数（基准＝db_m02.quota_unmatched_count "
               "库内读数，清单 SQL 口径 SwQuotaItem_SqlMap.xml:110-114、计数口径 :122-125）"
               " → 实际 %s vs 库内 %s" % (len(rows or []), n_db))

    elif case["no"] == "m02-s07-c02":
        # 设计口径：本接口无分页通道（DAO 查询无 LIMIT，锚 SwQuotaItem_SqlMap.xml:110-114；前端弹窗 :paging=false，
        # 锚 web/src/views/extract/result/index.vue:105）→ 上送 pageOffset/pageSize 后仍返回全量；
        # 数值基准取库内行数，与不分页响应的行数相等只作附证（不用响应互推当基准）
        n_db = db_m02.quota_unmatched_count(db, pid)
        _s0, body_all = _unmatched(api, projectId=pid)
        n_all = len(_rows(body_all) or [])
        status, body = _unmatched(api, projectId=pid, pageOffset=1, pageSize=10)
        rows = _rows(body) or []
        expect(status == 200 and api_m02.code_of(body) == "0",
               '上送分页参数仍 HTTP 200＋code="0"（基准＝契约表 §m02 API-m02-07 projectId 行：本端点无分页入参，'
               "锚 SwQuotaController.java:122-129） → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(len(rows) == n_db,
               "分页入参不参与查询：返回行数仍等于库内 quota_code IS NULL 行数（基准＝db_m02.quota_unmatched_count "
               "库内读数，DAO 无 LIMIT 锚 SwQuotaItem_SqlMap.xml:110-114） → 实际 %s vs 库内 %s"
               % (len(rows), n_db))
        expect(len(rows) == n_all,
               "上送 pageOffset=1&pageSize=10 后返回行数与不分页完全相同（基准＝接口测试设计 m02-s07-c02 预期，"
               "锚 SwQuotaItem_SqlMap.xml:110-114 无 LIMIT、前端弹窗 :paging=false "
               "web/src/views/extract/result/index.vue:105） → 分页 %s vs 不分页 %s" % (len(rows), n_all))

    elif case["no"] == "m02-s07-c03":
        # 设计口径 steps 4＋c03：reason 两枚举逐项，汇总行侧与库内 data_issue LIKE '%汇总行%' 对账
        # （判定锚 SwExtractAppService.java:988-993，兜底枚举＝无定额编码；BR-004）
        rows = _rows(_unmatched(api, projectId=pid)[1]) or []
        rows_db = db_m02.quota_unmatched_rows(db, pid)   # 库侧清单真值（同序 row_no asc, id asc，锚 :110-114 默认序 :28）
        reasons = [(r or {}).get("reason") for r in rows]
        enum_two = {api_m02.UNMATCHED_REASON_SUMMARY, api_m02.UNMATCHED_REASON_FALLBACK}
        expect(set(reasons) <= enum_two,
               "每项 reason 取值只落两个枚举（基准＝api_m02.UNMATCHED_REASON_SUMMARY／UNMATCHED_REASON_FALLBACK "
               "镜像判定枚举，判定锚 SwExtractAppService.java:988-993） → 实际取值集=%s" % sorted(map(str, set(reasons))))
        n_summary_db = db_m02.quota_summary_rows(db, pid)
        n_summary_api = sum(1 for x in reasons if x == api_m02.UNMATCHED_REASON_SUMMARY)
        expect(n_summary_api == n_summary_db,
               "reason=汇总行 的行数＝库侧 data_issue LIKE '%汇总行%' 行数（基准＝db_m02.quota_summary_rows 库内读数，"
               "SQL 口径 SwQuotaItem_SqlMap.xml；BR-004＋判定锚 SwExtractAppService.java:988-993）"
               " → 实际 %s vs 库内 %s" % (n_summary_api, n_summary_db))
        if len(rows) == len(rows_db):
            # 逐行对账：库内 data_issue 含「汇总行」→ 汇总行；其余（含 data_issue 为 null）→ 兜底文案
            for item, row in zip(rows, rows_db):
                exp_reason = (api_m02.UNMATCHED_REASON_SUMMARY
                              if api_m02.UNMATCHED_REASON_SUMMARY in (row.get("data_issue") or "")
                              else api_m02.UNMATCHED_REASON_FALLBACK)
                expect((item or {}).get("reason") == exp_reason,
                       "同序逐行 reason 与库侧 data_issue 判定一致（基准＝db_m02.quota_unmatched_rows 库内真值同序对账，"
                       "判定锚 SwExtractAppService.java:988-993） → 行 rowNo=%s 实际 reason=%s vs 期望 %s"
                       "（库内 data_issue=%s）"
                       % ((item or {}).get("rowNo"), (item or {}).get("reason"), exp_reason,
                          row.get("data_issue")))

    elif case["no"] == "m02-s07-c04":
        # 设计口径 steps 4＋c04：VO 六字段键面（锚 UnmatchedCodeVO.java:22-37、赋值 :646-651）；
        # sourceTable 取值域＝字典 SW_QUOTA_SOURCE 两值（api_m02 常量镜像 docs/sql/02-dict.sql:83-84）
        rows = _rows(_unmatched(api, projectId=pid)[1]) or []
        n_db = db_m02.quota_unmatched_count(db, pid)
        expect(len(rows) == n_db,
               "键面断言前先与库内清单行数对齐（基准＝db_m02.quota_unmatched_count 库内读数，"
               "SQL 口径 SwQuotaItem_SqlMap.xml:122-125） → 实际 %s vs 库内 %s" % (len(rows), n_db))
        for item in rows:
            expect(set(api_m02.UNMATCHED_VO_KEYS) <= set(item or {}),
                   "每项含 VO 六键 rowNo/sourceTable/itemName/unit/quantity/reason"
                   "（基准＝api_m02.UNMATCHED_VO_KEYS 镜像 UnmatchedCodeVO.java:22-37 的 VO 声明，"
                   "赋值锚 SwExtractAppService.java:646-651） → 实际键=%s" % sorted(item or {}))
        domain = {api_m02.SOURCE_TABLE_A, api_m02.SOURCE_TABLE_B}
        expect({(r or {}).get("sourceTable") for r in rows} <= domain,
               "sourceTable 取值域＝字典 SW_QUOTA_SOURCE 两值（基准＝api_m02.SOURCE_TABLE_A／SOURCE_TABLE_B 镜像码表 "
               "docs/sql/02-dict.sql:83-84，可与 db_m02.quota_source_tables 库内读数对账）"
               " → 实际取值集=%s" % sorted(str(x) for x in {(r or {}).get("sourceTable") for r in rows}))

    elif case["no"] == "m02-s07-c05":
        # 设计口径：清单同样不校验工程存在性（锚 SwExtractAppService.java:635-643）→ code="0"＋空数组非 null，
        # 不得断成 code="1" 或 403（本模块代码无 403 分支）
        status, body = _unmatched(api, projectId=api_m02.NOT_EXIST_PID)
        data = api_m02.data_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '不存在工程不报错＝HTTP 200＋code="0"（基准＝接口测试设计 m02-s07-c05 预期，'
               "锚 SwExtractAppService.java:635-643；禁断 code=「1」或 403） → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(isinstance(data, list) and len(data) == 0,
               "data 为空数组且非 null（基准＝契约表 API-m02-07 envelope「无数据为空列表（非 null）」＋"
               "db_m02 库内该工程 quota_code IS NULL 行数为 0，锚 SwExtractAppService.java:639-643、"
               "SwQuotaItemServiceImpl.java:104-109） → 实际 data=%s" % (data,))

    elif case["no"] == "m02-s07-c06":
        # 设计口径：空串走非空校验（trim().isEmpty() → IllegalArgumentException，锚 :635-637 → Controller :126-128
        # 仅捕获该异常，故 HTTP 仍 200）
        status, body = _unmatched(api, projectId="")
        expect(status == 200 and api_m02.code_of(body) == "1",
               '空串 projectId → HTTP 200＋code="1" 业务失败包络（基准＝契约表 §m02 API-m02-07 projectId 行 err 列，'
               "锚 SwExtractAppService.java:635-637） → 实际 HTTP=%s code=%s"
               % (status, api_m02.code_of(body)))
        expect(api_m02.msg_of(body) == api_m02.ERR_PID_EMPTY,
               "msg＝固定文案「工程ID不能为空」（基准＝api_m02.ERR_PID_EMPTY 镜像契约表 §m02 err_impl 原文，"
               "锚 SwExtractAppService.java:635-637 → SwQuotaController.java:126-128） → 实际 msg=%s"
               % (api_m02.msg_of(body),))
        expect(not isinstance(api_m02.data_of(body), list),
               "业务失败不返回清单数组（基准＝接口测试设计 m02-s07-c06 预期＋契约表 API-m02-07 envelope，"
               "锚 SwExtractAppService.java:635-637） → 实际 data=%s" % (api_m02.data_of(body),))

    elif case["no"] == "m02-s07-c07":
        # 设计口径：整条不上送 projectId＝Spring 绑定失败 HTTP 400（@RequestParam required 默认 true，锚 :123），
        # 与 c06「上送空串」两条通道不同（api_m02.OMIT 只跳整条键）
        status, body = _unmatched(api, projectId=api_m02.OMIT)
        expect(status == 400,
               "整条不上送 projectId → HTTP 400 参数绑定失败（基准＝契约表 §m02 API-m02-07 projectId 行 required=true，"
               "锚 SwQuotaController.java:123；代码无 403 分支＝禁断 403） → 实际 HTTP=%s" % status)
        expect(not isinstance(api_m02.data_of(body), list),
               "绑定失败不产出清单数组：响应体 data 为空（基准＝接口测试设计 m02-s07-c07 预期＋"
               "契约表 API-m02-07 envelope，锚 UnmatchedCodeVO.java:22-37 的响应键面） → 实际 data=%s"
               % (api_m02.data_of(body),))
        expect("code" not in (body or {}) or api_m02.code_of(body) != "0",
               '绑定失败响应体非成功包络（基准＝契约表 §〇 code 语义行＋接口测试设计 m02-s07-c07 预期，'
               "锚 SwQuotaController.java:123 的 @RequestParam 绑定） → 实际 code=%s" % (api_m02.code_of(body),))

    else:  # m02-s07-c08
        # 设计口径：无 bwTicket＝HTTP 401 未登录（口径 web/src/utils/request.js:94）；方法上仅 @PostMapping、
        # 无权限注解＝禁断 403（锚 SwQuotaController.java:122）
        status, body = anon_api.post_do(api_m02.url_with(API_ID, projectId=pid), {})
        expect(status == 401,
               "不带 bwTicket → HTTP 401 未登录（基准＝契约表 API-m02-07 auth 行「仅登录态」，"
               "bwTicket 缺失口径＝web/src/utils/request.js:94；本端点无接口级权限注解＝禁断 403，"
               "锚 SwQuotaController.java:122） → 实际 HTTP=%s" % status)
        expect(not isinstance(api_m02.data_of(body), list),
               "未登录不得返回清单数组（基准＝接口测试设计 m02-s07-c08 预期＋契约表 API-m02-07 envelope，"
               "锚 UnmatchedCodeVO.java:22-37） → 实际 data=%s" % (api_m02.data_of(body),))
        expect("code" not in (body or {}) or api_m02.code_of(body) != "0",
               '未登录响应体非成功包络（基准＝契约表 §〇 code 语义行「401 身份失效」＋接口测试设计 m02-s07-c08 '
               "预期，锚 web/src/utils/request.js:94） → 实际 code=%s msg=%s"
               % (api_m02.code_of(body), api_m02.msg_of(body)))
