# -*- coding: utf-8 -*-
"""m02 工程造价信息提取——端点路径与请求构造（脚本侧唯一入口，禁在测试文件里现拼路径）。

取值正本＝接口测试设计 `docs/itest/itestcases/_gen/m02.json` 的 `contract[]`（API-m02-01…API-m02-07），
其上游＝开发提供的 `docs/itest/上游材料/接口清单.md`＋`字段级参数契约表.md`（基线 commit 5e0fb57），
表结构＝`docs/itest/上游材料/表结构.md` §m02（`t_sw_quota_item`／`t_sw_proposal_item`）。

包络＝`BwResult{code,msg,data}`：成功 `code="0"`、业务失败 `code="1"` 且 HTTP 仍 200。
错误文案字段名正本＝`msg`（`docs/itest/上游材料/接口清单.md:147`、`:179`「契约表中的错误文案一律以 msg 为准」；
契约表 §m02 各章写作 `message`＝同指该字段）＝本件 `msg_of()` 取 `msg`，禁按 `message` 断言。
本模块 7 个端点全部「仅登录态、无接口级权限注解、代码无 403 分支」＝全模块禁断 403／500。

业务实值（工程 ID／定额编码／事项关键字／来源文件 ID）：`docs/itest/测试文档/测试数据构建.md` 与
`全局数据.md` 不在盘（缺陷 `docs/itest/bug/LARI-4-8mod/test-m03-02.md`）＝脚本侧不写死任何实值，
一律取运行期环境变量 `BWTEST_PROJECT_ID`／`BWTEST_PROJECT_ID_2`／`BWTEST_QUOTA_CODE`／
`BWTEST_ITEM_KEYWORD`／`BWTEST_WORK_ITEM`／`BWTEST_SOURCE_FILE_ID`，缺项由夹具逐条记因，禁猜补。
"""
import os

# 参数缺省哨兵＝"整条不上送"（与"上送空串"是两条不同的用例，禁混用）
OMIT = object()

# ---- 端点路径（＝契约表 §m02 逐条镜像；类级前缀 /extract 取证 SwExtractController.java:34）----
PATHS = {
    "API-m02-01": "/extract/run.do",                      # 唯一写入口（SwExtractController.java:54-65）
    "API-m02-02": "/extract/overview.do",                 # 结果概览（:80-87）
    "API-m02-03": "/extract/proposal/index.do",           # 工作量页初始化（框架继承，getDics 恒空）
    "API-m02-04": "/extract/proposal/load.do",            # 工作量分页（:91-105）
    "API-m02-05": "/extract/quota/index.do",              # 定额页初始化（dicItems 仅 sourceTable）
    "API-m02-06": "/extract/quota/load.do",               # 定额分页（:94-108）
    "API-m02-07": "/extract/quota/unmatchedCode.do",      # 未取到定额编码清单（:122-129，不分页）
}

# 写入口清单（设计件 overview.notes ③：7 端点里唯一写面＝run.do，其余 6 个只读）
WRITE_APIS = ["API-m02-01"]

# ---- 违例输入常量（＝设计件 cases[].params 原文；属构造的违例取值，非业务实值）----
NOT_EXIST_PID = "P-NOT-EXIST-0001"
BAD_SORT_FIELD = "xyzNotAField"                # 排序白名单外字段（SortParamSanitizer.java:103）
BAD_SORT_ORDER = "ascending"                   # 排序方向非法（SortParamSanitizer.java:88-94）
BAD_SORT_ORDER_UPPER = "ASCX"
SOURCE_TABLE_A = "TABLE_3A"                    # 字典 SW_QUOTA_SOURCE（docs/sql/02-dict.sql:83-84）
SOURCE_TABLE_B = "TABLE_3B"
SOURCE_TABLE_OUT = "TABLE_9Z"                  # 字典域外取值：后端不校验枚举，只查不到数据
UNMATCHED_REASON_SUMMARY = "汇总行"             # reason 枚举一（SwExtractAppService.java:988-993）
UNMATCHED_REASON_FALLBACK = "无定额编码"         # reason 兜底枚举二

# ---- 固定文案（＝契约表 §m02 err_impl 逐字镜像；字段名口径见模块 docstring）----
ERR_PID_EMPTY = "工程ID不能为空"                                   # SwExtractAppService.java:228-230/:596-598/:635-637
ERR_NOT_EXIST_PREFIX = "工程不存在："                              # 全角冒号＋拼入入参原值（:231-234）
ERR_SORT_FIELD_PREFIX = "不支持的排序字段: "                       # SortParamSanitizer.java:103
ERR_SORT_ORDER_PREFIX = "排序方向仅支持 asc / desc: "              # SortParamSanitizer.java:88-94

# ---- 响应键面（VO 声明逐字镜像，禁凭页面列名推断）----
RUN_RESP_KEYS = ("projectId", "quotaRowCount", "proposalRowCount", "unmatchedCodeCount", "status",
                 "failReason")                                   # ExtractRunResp.java:24/:27/:30/:33/:36/:39
OVERVIEW_KEYS = ("quotaRowCount", "unmatchedCodeCount", "unmatchedRatio", "showYellowWarning",
                 "warningText", "proposalRowCount", "hasTechPlan")  # ExtractOverviewVO.java:29-47
QUOTA_VO_KEYS = ("id", "sourceTable", "quotaCode", "itemName", "unit", "quantity", "repairFee",
                 "laborFee", "machineFee", "dataIssue")          # QuotaItemVO.java:23-50
# VO 有意不输出的列（BR-002：修缮单价与合计列只落库不出口，表结构.md §m02 :200-201）
QUOTA_VO_ABSENT_KEYS = ("projectId", "materialFee", "totalFee", "repairUnitPrice", "rowNo")
PROPOSAL_VO_KEYS = ("id", "workItem", "keyword", "workQty", "workUnit", "sourceText", "dataIssue")
UNMATCHED_VO_KEYS = ("rowNo", "sourceTable", "itemName", "unit", "quantity",
                     "reason")                                   # UnmatchedCodeVO.java:22-37
PAGE_KEYS = ("items", "count")                                   # PageResp 可证两键

# 分页常量（SwExtractAppService.java:103/:106，归一逻辑 :531-544）
DEFAULT_PAGE_SIZE = 20
MAX_PAGE_SIZE = 100
WARNING_RATIO = 50.00                                            # 黄条阈值常量（SwExtractAppService.java:97）


def env(name):
    """运行期业务实值取值（BWTEST_*）；缺项返回 None，由夹具逐条记因，禁猜补。"""
    val = (os.environ.get(name) or "").strip()
    return val or None


def path(api_id):
    """按 api_id 取路径（镜像设计件 contract[]，禁在测试文件里写路径字面量）。"""
    return PATHS[api_id]


def url_with(api_id, **query):
    """query 传参型端点（@RequestParam）：整条缺省＝OMIT 跳过，空串＝显式上送 `key=`。"""
    parts = []
    for key, val in query.items():
        if val is OMIT:
            continue
        parts.append("%s=%s" % (key, "" if val is None else val))
    return path(api_id) + ("?" + "&".join(parts) if parts else "")


def body_of(**fields):
    """JSON body 传参型端点（@RequestBody）：OMIT＝键不上送（区别于上送 null／空串）。"""
    return {k: v for k, v in fields.items() if v is not OMIT}


def code_of(body):
    """包络 code 原样取字符串（契约表 §〇：code 为字符串，"0" 成功／"1" 业务失败，HTTP 仍 200）。

    无 `code` 键（HTTP 400 等非 JSON 错误体，`common/api.py` 回 `{"_non_json": true}` 兜底）＝返回 None，
    **不得回 "0"**：把「取不到 code」当成成功码，会让缺参 400 这类违例腿被默认值判成假绿（红线①同源）。
    """
    raw = (body or {}).get("code")
    return None if raw is None else str(raw)


def msg_of(body):
    """包络错误文案字段 `msg`（正本＝接口清单.md:147/:179；m02 章内写作 message＝同指该字段）。"""
    return (body or {}).get("msg")


def data_of(body):
    return (body or {}).get("data")


def items_of(body):
    """PageResp 的 items（count=0 时后端可能给 null，统一成 list 供逐行断言）。"""
    return ((data_of(body) or {}).get("items")) or []


def count_of(body):
    return (data_of(body) or {}).get("count")


def dic_items(body):
    """index 端点的 data.dicItems（框架键；本仓只可证该键）。"""
    return (data_of(body) or {}).get("dicItems")
