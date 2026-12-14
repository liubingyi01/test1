# -*- coding: utf-8 -*-
"""m03 标准作业条目匹配——端点路径与请求构造（脚本侧唯一入口，禁在测试文件里现拼路径）。

取值正本＝接口测试设计 `docs/itest/itestcases/_gen/m03.json` 的 `contract[]`（API-m03-01…API-m03-20），
其上游＝开发提供的 `docs/itest/上游材料/接口清单.md`＋`字段级参数契约表.md`（基线 commit 5e0fb57）。

业务实值（工程 ID／定额编码／条目编码／匹配结果 ID）：`docs/itest/测试文档/测试数据构建.md` 与
`全局数据.md` 不在盘（缺陷 `docs/itest/bug/LARI-4-8mod/test-m03-02.md`）＝脚本侧不写死任何实值，
一律取运行期环境变量 `BWTEST_PROJECT_ID`／`BWTEST_QUOTA_CODE`／`BWTEST_JOB_CODE`／`BWTEST_MATCH_ID`。
"""
import os

# 参数缺省哨兵＝"整条不上送"（与"上送空串"是两条不同的用例，禁混用）
OMIT = object()

# ---- 端点路径（＝契约表 §m03 逐条镜像；API-m03-01…06 匹配结果写端点、07 重算、08-12 查询、
#      13-18 标准作业条目写端点、19-20 条目查询）----
PATHS = {
    "API-m03-01": "/matchjob/add.do",
    "API-m03-02": "/matchjob/save.do",
    "API-m03-03": "/matchjob/delete.do",
    "API-m03-04": "/matchjob/deleteBatch.do",
    "API-m03-05": "/matchjob/edit.do",
    "API-m03-06": "/matchjob/update.do",
    "API-m03-07": "/matchjob/run.do",
    "API-m03-08": "/matchjob/match/load.do",
    "API-m03-09": "/matchjob/match/index.do",
    "API-m03-10": "/matchjob/match/unmatched.do",
    "API-m03-11": "/matchjob/match/candidates.do",
    "API-m03-12": "/matchjob/summary.do",
    "API-m03-13": "/matchjob/stdJob/add.do",
    "API-m03-14": "/matchjob/stdJob/save.do",
    "API-m03-15": "/matchjob/stdJob/delete.do",
    "API-m03-16": "/matchjob/stdJob/deleteBatch.do",
    "API-m03-17": "/matchjob/stdJob/edit.do",
    "API-m03-18": "/matchjob/stdJob/update.do",
    "API-m03-19": "/matchjob/stdJob/load.do",
    "API-m03-20": "/matchjob/stdJob/index.do",
}

# 匹配结果六个写端点（s10 拒绝族；契约表 code_note＝无 code="0" 路径，不得断 403/500）
MATCH_WRITE_APIS = ["API-m03-01", "API-m03-02", "API-m03-03", "API-m03-04", "API-m03-05", "API-m03-06"]
# 标准作业条目六个写端点（s11 拒绝族）
STDJOB_WRITE_APIS = ["API-m03-13", "API-m03-14", "API-m03-15", "API-m03-16", "API-m03-17", "API-m03-18"]

# 固定拒绝文案（＝契约表 err_impl 逐字镜像，取证 SwJobMatchController.java:161 / SwStdJobRefController.java:143）
REJECT_MATCH = "匹配结果仅由 /matchjob/run.do 重算写入，不支持单行新增/修改/删除"
REJECT_STDJOB = "标准作业条目由三库同步维护，业务侧只读，不支持单行新增/修改/删除"

# 违例输入常量（＝设计件 cases[].params 原文；非业务实值，属构造的违例取值）
NOT_EXIST_PID = "P-NOT-EXIST-0001"
NOT_EXIST_MATCH_ID = "M-NOT-EXIST-0001"
BAD_SORT_FIELD = "notAField"
BAD_SORT_ORDER = "up"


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
    """包络 code 原样取字符串（契约表 §〇：code 为字符串，"0" 成功／"1" 业务失败，HTTP 仍 200）。"""
    return str((body or {}).get("code", "0"))


def data_of(body):
    return (body or {}).get("data")
