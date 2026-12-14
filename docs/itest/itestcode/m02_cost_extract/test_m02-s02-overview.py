# -*- coding: utf-8 -*-
"""m02-s02 提取概览七字段与 50% 阈值黄条（分母归零、不校验工程存在性）——设计页 m02-s02-overview.html 的脚本镜像。

参数集＝接口测试设计 docs/itest/itestcases/_gen/m02.json `scenes[s02].cases[]` 逐行镜像（7 行 c01…c07），
端点与取值域＝同件 contract[] API-m02-02（概览查询，query 通道传参，头 bwTicket）。
数值断言基准＝db_m02 库内读数（红线③唯一基准来源）：三项计数＝db_m02.quota_count／quota_unmatched_count／
proposal_count，unmatchedRatio＝db_m02.unmatched_ratio(库内 U, 库内 Q) 复算（算法锚 SwExtractAppService.java:609-614，
分母为 0 时恒 0.00），黄条位＝「库内 Q>0 且 ratio>=api_m02.WARNING_RATIO」（判定锚 :617、阈值常量 :97）。
业务实值＝运行期环境变量 BWTEST_*（缺项由 conftest 夹具记因 skip，禁猜补＝缺陷 docs/itest/bug/LARI-4-8mod/test-m03-02.md）。
本场景纯只读（设计件 scenes[s02].restore：只读查询无落库面需还原）：落库前置＝run_base 夹具（会话级跑一次
/extract/run.do 收敛），还原由 conftest 的 run_converge 负责，本文件不含任何写操作与还原逻辑。
全模块禁断 403／500（7 端点全部仅登录态、无接口级权限注解、代码无 403 分支＝契约表 §m02 各接口 auth/err_impl 行）。
"""
from decimal import Decimal

import pytest

import api_m02
import db_m02
from common.expect import expect

READ_ONLY = True   # 纯只读脚本（红线②豁免声明）：本文件零写面，落库前置由 run_base／run_converge 承担

SCENE = "m02-s02"
API_ID = "API-m02-02"

# 参数集＝cases[] 原文镜像（no／kind／violate／params／expect 逐行照抄，禁扫目录凑用例）
CASES = [
    {"no": "m02-s02-c01", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}（在册，Q>0 且 U>0）",
     "expect": "code=「0」；data.quotaRowCount＝库侧该工程行数、data.unmatchedCodeCount＝该工程 quota_code IS NULL "
               "行数、data.proposalRowCount＝t_sw_proposal_item 该工程行数"
               "（SQL 口径 SwQuotaItem_SqlMap.xml:117-119/:122-125、SwProposalItem_SqlMap.xml:101-103）"},
    {"no": "m02-s02-c02", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}（在册，U/Q 比值可复算）",
     "expect": "code=「0」；data.unmatchedRatio＝(unmatchedCodeCount/quotaRowCount*100) 保留两位小数 HALF_UP"
               "（复算基准＝同接口 c01 的库侧行数，算法 SwExtractAppService.java:609-614）；"
               "data.showYellowWarning 与「quotaRowCount>0 且 unmatchedRatio>=50.00」一致（:617）"},
    {"no": "m02-s02-c03", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID_2}（第二个在册工程，用于工程隔离复核）",
     "expect": "code=「0」；三项计数只按 ${BWTEST_PROJECT_ID_2} 统计＝库侧该工程三条 SQL 行数，"
               "且与 ${BWTEST_PROJECT_ID} 的概览三项计数互不污染"
               "（SQL 条件恒带 project_id=?，SwQuotaItem_SqlMap.xml:117-119、SwProposalItem_SqlMap.xml:101-103）；"
               "黄条位与该工程自身比值自洽（SwExtractAppService.java:617）"},
    {"no": "m02-s02-c04", "kind": "异常", "violate": "不存在",
     "params": "projectId=P-NOT-EXIST-0001",
     "expect": "HTTP 200＋code=「0」（本接口不校验工程是否存在，SwExtractAppService.java:596-598 对比 run.do 的 "
               ":231-234）；data 七字段为全 0 概览＝quotaRowCount/unmatchedCodeCount/proposalRowCount 均 0、"
               "unmatchedRatio=0.00、showYellowWarning=false、warningText=null、hasTechPlan=false"
               "（ExtractOverviewVO.java:29-47）"},
    {"no": "m02-s02-c05", "kind": "异常", "violate": "空值",
     "params": "projectId=（上送空串）",
     "expect": "HTTP 200＋code=「1」＋msg=工程ID不能为空（SwExtractAppService.java:596-598 → "
               "SwExtractController.java:84-86）；不返回 data 对象"},
    {"no": "m02-s02-c06", "kind": "异常", "violate": "缺必填",
     "params": "整条不上送 projectId 键",
     "expect": 'HTTP 400 参数绑定失败——@RequestParam("projectId") required 默认 true'
               "（契约表 §m02 API-m02-02 projectId 行、SwExtractController.java:81）"},
    {"no": "m02-s02-c07", "kind": "异常", "violate": "缺必填",
     "params": "不带 bwTicket 请求头，projectId=${BWTEST_PROJECT_ID}",
     "expect": "HTTP 401 未登录（bwTicket 缺失/过期口径＝web/src/utils/request.js:94）；"
               "概览端点连 @OperateLog 都没有、无权限注解，禁断 403（SwExtractController.java:80）"},
]


def _overview(client, **query):
    """概览＝query 传参端点（@RequestParam，锚 SwExtractController.java:81）：OMIT＝整条不上送该键。"""
    return client.post_do(api_m02.url_with(API_ID, **query), {})


def _counts(data):
    """响应三计数元组（概览体取值，禁把本元组当基准——基准只取 _db_counts 的库内读数）。"""
    return (data.get("quotaRowCount"), data.get("unmatchedCodeCount"), data.get("proposalRowCount"))


def _db_counts(db, pid_):
    """库内独立基准三读数（SQL 口径 SwQuotaItem_SqlMap.xml:117-119／:122-125、SwProposalItem_SqlMap.xml:101-103）。"""
    return (db_m02.quota_count(db, pid_), db_m02.quota_unmatched_count(db, pid_), db_m02.proposal_count(db, pid_))


@pytest.mark.m02
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07"])
def test_m02_s02_overview(api, db, pid, run_base, anon_api, request, case):
    """一参数化行＝设计用例一行（junit 参数号 c01…c07 与场景页用例号 m02-s02-c{K} 一一对应）。"""
    # 数值断言基准一律来自 db_m02 库内读数＋契约常量（红线③）：Q/U/P 三条 count(*) 与 unmatched_ratio 复算，
    # 禁拿概览响应自己算期望（三计数之间、两工程响应之间互推＝自算自证，不作基准）。
    if case["no"] == "m02-s02-c01":
        # 设计口径：三项计数与库侧同条件三条 SQL 逐一对账（steps 1-2；赋值锚 SwExtractAppService.java:600/:601/:602）
        q, u, p = _db_counts(db, pid)
        status, body = _overview(api, projectId=pid)
        data = api_m02.data_of(body) or {}
        expect(status == 200 and api_m02.code_of(body) == "0",
               'HTTP 200＋code="0" 概览查询成功（基准＝契约表 API-m02-02 成功包络，'
               "锚 SwExtractController.java:80-87） → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(_counts(data) == (q, u, p),
               "三项计数＝库侧同条件三条 count(*) 行数（基准＝db_m02.quota_count／quota_unmatched_count／"
               "proposal_count 库内读数，SQL 口径 SwQuotaItem_SqlMap.xml:117-119、:122-125 与 "
               "SwProposalItem_SqlMap.xml:101-103；赋值锚 SwExtractAppService.java:600/:601/:602）"
               " → 实际 quota=%s unmatched=%s proposal=%s vs 库内 Q=%s U=%s P=%s"
               % (data.get("quotaRowCount"), data.get("unmatchedCodeCount"), data.get("proposalRowCount"),
                  q, u, p))

    elif case["no"] == "m02-s02-c02":
        # 设计口径：占比按库内 U/Q 复算（HALF_UP 两位小数、分母 0 → 0.00，锚 :609-614），黄条位＝Q>0 且 ratio>=50.00（:617）
        q, u, _p = _db_counts(db, pid)
        status, body = _overview(api, projectId=pid)
        data = api_m02.data_of(body) or {}
        ratio_exp = db_m02.unmatched_ratio(u, q)   # 库侧复算基准（入参一律取库内读数 U、Q）
        expect(status == 200 and api_m02.code_of(body) == "0",
               'HTTP 200＋code="0"（基准＝契约表 API-m02-02 成功包络，锚 SwExtractController.java:80-87）'
               " → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(data.get("unmatchedRatio") is not None,
               "unmatchedRatio 键在键面上必出口（基准＝api_m02.OVERVIEW_KEYS 镜像 ExtractOverviewVO.java:29-47）"
               " → 实际 data=%s" % sorted(data))
        expect(Decimal(str(data.get("unmatchedRatio"))) == ratio_exp,
               "unmatchedRatio＝U/Q*100 保留两位小数 HALF_UP、Q=0 时恒 0.00"
               "（基准＝db_m02.unmatched_ratio(库内 U=%s, 库内 Q=%s) 复算，算法锚 SwExtractAppService.java:609-614）"
               " → 实际 %s vs 期望 %s" % (u, q, data.get("unmatchedRatio"), ratio_exp))
        yellow_exp = q > 0 and ratio_exp >= Decimal(str(api_m02.WARNING_RATIO))
        expect(bool(data.get("showYellowWarning")) == yellow_exp,
               "showYellowWarning＝库内 Q>0 且 ratio>=阈值（基准＝db_m02 库内 Q/U 复算比值＋契约常量 "
               "api_m02.WARNING_RATIO=50.00；判定锚 SwExtractAppService.java:617、阈值常量 :97）"
               " → 实际 %s vs 期望 %s（库内 Q=%s U=%s ratio=%s）"
               % (data.get("showYellowWarning"), yellow_exp, q, u, ratio_exp))

    elif case["no"] == "m02-s02-c03":
        # 设计口径：SQL 条件恒带 project_id=?（锚 SwQuotaItem_SqlMap.xml:117-119、SwProposalItem_SqlMap.xml:101-103）
        # → 第二工程计数只等于它自己的库内行数，主工程计数不受影响＝工程隔离
        pid_b = request.getfixturevalue("pid2")   # 延迟解析：缺第二工程前置只让本条记因，不牵连同场景其它用例
        qb, ub, pb = _db_counts(db, pid_b)
        qa, ua, pa = _db_counts(db, pid)
        status, body_b = _overview(api, projectId=pid_b)
        _s2, body_a = _overview(api, projectId=pid)
        data_b = api_m02.data_of(body_b) or {}
        data_a = api_m02.data_of(body_a) or {}
        expect(status == 200 and api_m02.code_of(body_b) == "0",
               '第二工程概览同样 code="0"（基准＝契约表 API-m02-02 projectId 行：任意字符串不校验存在性，'
               "锚 SwExtractAppService.java:596-598） → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body_b), api_m02.msg_of(body_b)))
        expect(_counts(data_b) == (qb, ub, pb),
               "三项计数只按第二工程统计＝库侧该工程三条 count(*) 行数（基准＝db_m02 按 project_id 逐工程读数，"
               "SQL 口径 SwQuotaItem_SqlMap.xml:117-119、:122-125、SwProposalItem_SqlMap.xml:101-103）"
               " → 实际 %s vs 库内 %s" % (_counts(data_b), (qb, ub, pb)))
        expect(_counts(data_a) == (qa, ua, pa),
               "同批调用里主工程计数仍等于自身库内行数＝未被第二工程污染（基准＝db_m02 主工程三条 count(*) 读数，"
               "SQL 条件恒带 project_id=?，锚 SwQuotaItem_SqlMap.xml:117-119） → 实际 %s vs 库内 %s"
               % (_counts(data_a), (qa, ua, pa)))
        ratio_b = db_m02.unmatched_ratio(ub, qb)
        yellow_b = qb > 0 and ratio_b >= Decimal(str(api_m02.WARNING_RATIO))
        expect(bool(data_b.get("showYellowWarning")) == yellow_b,
               "黄条位与该工程自身比值自洽（基准＝db_m02 第二工程 U/Q 复算＋契约常量 WARNING_RATIO，"
               "判定锚 SwExtractAppService.java:617） → 实际 %s vs 期望 %s（库内 Q=%s U=%s ratio=%s）"
               % (data_b.get("showYellowWarning"), yellow_b, qb, ub, ratio_b))
        if (qb, ub, pb) != (qa, ua, pa):
            expect(_counts(data_b) != _counts(data_a),
                   "库内两工程行数不同 ⇒ 两侧概览计数必须不同（基准＝db_m02 两工程各自 count(*) 读数之差，"
                   "锚 SwQuotaItem_SqlMap.xml:117-119 条件段） → 第二工程 %s vs 主工程 %s"
                   % (_counts(data_b), _counts(data_a)))

    elif case["no"] == "m02-s02-c04":
        # 设计口径：概览不校验工程存在性（锚 SwExtractAppService.java:596-598，对比 run.do 的 :231-234）→ 全 0 概览不报错
        status, body = _overview(api, projectId=api_m02.NOT_EXIST_PID)
        data = api_m02.data_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '不存在工程不报错＝HTTP 200＋code="0"（基准＝接口测试设计 m02-s02-c04 预期：概览不校验存在性，'
               "锚 SwExtractAppService.java:596-598 对比 run.do 的 :231-234；禁断 403/500）"
               " → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(isinstance(data, dict) and set(api_m02.OVERVIEW_KEYS) <= set(data),
               "data 键面＝概览 VO 七键（基准＝api_m02.OVERVIEW_KEYS 镜像 ExtractOverviewVO.java:29-47 的 VO 声明）"
               " → 实际键=%s" % sorted(data or {}))
        expect(_counts(data or {}) == (0, 0, 0),
               "全 0 概览三计数（基准＝接口测试设计 m02-s02-c04 全 0 预期；库侧无该工程行＝db_m02 读数为 0，"
               "锚 SwQuotaItem_SqlMap.xml:117-119、SwProposalItem_SqlMap.xml:101-103） → 实际 %s"
               % (_counts(data or {}),))
        expect(Decimal(str((data or {}).get("unmatchedRatio"))) == Decimal("0.00"),
               "分母归零时占比恒 0.00（基准＝db_m02.unmatched_ratio(0, 0) 复算口径，"
               "算法锚 SwExtractAppService.java:609-614） → 实际 unmatchedRatio=%s"
               % ((data or {}).get("unmatchedRatio"),))
        expect((data or {}).get("showYellowWarning") is False and (data or {}).get("hasTechPlan") is False
               and (data or {}).get("warningText") is None,
               "黄条位／技术方案位为 false 且警示文案为 null（基准＝接口测试设计 m02-s02-c04 预期＋"
               "db_m02 库内 Q=0、P=0 推得，判定锚 SwExtractAppService.java:617/:623）"
               " → 实际 showYellowWarning=%s hasTechPlan=%s warningText=%s"
               % ((data or {}).get("showYellowWarning"), (data or {}).get("hasTechPlan"),
                  (data or {}).get("warningText")))

    elif case["no"] == "m02-s02-c05":
        # 设计口径：空串走非空校验分支（trim().isEmpty() → IllegalArgumentException，锚 :596-598 → Controller :84-86）
        status, body = _overview(api, projectId="")
        expect(status == 200 and api_m02.code_of(body) == "1",
               '空串 projectId → HTTP 200＋code="1" 业务失败包络（基准＝契约表 §m02 API-m02-02 projectId 行 err 列，'
               "锚 SwExtractAppService.java:596-598） → 实际 HTTP=%s code=%s"
               % (status, api_m02.code_of(body)))
        expect(api_m02.msg_of(body) == api_m02.ERR_PID_EMPTY,
               "msg＝固定文案「工程ID不能为空」（基准＝api_m02.ERR_PID_EMPTY 镜像契约表 §m02 err_impl 原文，"
               "锚 SwExtractAppService.java:596-598 → SwExtractController.java:84-86） → 实际 msg=%s"
               % (api_m02.msg_of(body),))
        expect(api_m02.data_of(body) is None or api_m02.data_of(body) == {},
               "业务失败不返回概览 data 对象（基准＝接口测试设计 m02-s02-c05 预期；概览七键键面见 "
               "ExtractOverviewVO.java:29-47） → 实际 data=%s" % (api_m02.data_of(body),))

    elif case["no"] == "m02-s02-c06":
        # 设计口径：整条不上送 projectId＝Spring 绑定失败 HTTP 400（@RequestParam required 默认 true，锚 :81），
        # 与 c05「上送空串」是两条不同通道，禁混用（api_m02.OMIT 只跳整条键）
        status, body = _overview(api, projectId=api_m02.OMIT)
        expect(status == 400,
               "整条不上送 projectId → HTTP 400 参数绑定失败（基准＝契约表 §m02 API-m02-02 projectId 行 required=true，"
               "锚 SwExtractController.java:81；代码无 403 分支＝禁断 403） → 实际 HTTP=%s" % status)
        expect(api_m02.data_of(body) is None,
               "绑定失败不产出概览体：响应体 data 为空（基准＝接口测试设计 m02-s02-c06 预期＋概览七键键面契约，"
               "锚 ExtractOverviewVO.java:29-47） → 实际 data=%s" % (api_m02.data_of(body),))
        expect("code" not in (body or {}) or api_m02.code_of(body) != "0",
               '绑定失败响应体非成功包络（基准＝接口测试设计 m02-s02-c06 预期：400 不进业务成功码，'
               "锚 SwExtractController.java:81-86 只捕获 IllegalArgumentException） → 实际 code=%s"
               % (api_m02.code_of(body),))

    else:  # m02-s02-c07
        # 设计口径：无 bwTicket＝HTTP 401 未登录（口径 web/src/utils/request.js:94）；端点无权限注解＝禁断 403（锚 :80）
        status, body = anon_api.post_do(api_m02.url_with(API_ID, projectId=pid), {})
        expect(status == 401,
               "不带 bwTicket → HTTP 401 未登录（基准＝契约表 API-m02-02 auth 行「仅登录态」，"
               "bwTicket 缺失口径＝web/src/utils/request.js:94；本端点无接口级权限注解＝禁断 403，"
               "锚 SwExtractController.java:80） → 实际 HTTP=%s" % status)
        expect(api_m02.data_of(body) is None,
               "未登录不得返回概览 data（基准＝接口测试设计 m02-s02-c07 预期＋概览七键键面，"
               "锚 ExtractOverviewVO.java:29-47） → 实际 data=%s" % (api_m02.data_of(body),))
        expect("code" not in (body or {}) or api_m02.code_of(body) != "0",
               '未登录响应体非成功包络（基准＝契约表 §〇 code 语义行「401 身份失效」＋接口测试设计 m02-s02-c07 '
               "预期，锚 web/src/utils/request.js:94） → 实际 code=%s msg=%s"
               % (api_m02.code_of(body), api_m02.msg_of(body)))
