# -*- coding: utf-8 -*-
"""m02 裸 SQL 集中件（脚本红线③：接口侧数值断言一律以本件的库内读数为独立基准）。

表与列名正本＝`docs/sql/01-ddl.sql:100-124`（t_sw_quota_item）／`:129-147`（t_sw_proposal_item）
与 `docs/itest/上游材料/表结构.md` §m02（两表均**无唯一键**：同 quota_code 多行并存、同 work_item 靠 row_no 区分）。
取数口径正本＝`SwQuotaItem_SqlMap.xml`（概览计数 :117-119、未取到编码计数 :122-125、清单 :110-114、
分页 countByExample :229-232、条件段 source_table :75-77／quota_code :78-80／item_name like :81-83／row_no :84-86、
默认序 `ORDER BY t.row_no ASC, t.id ASC` :28）与 `SwProposalItem_SqlMap.xml`
（概览计数 :101-103、分页 countByExample :189-193、条件段 project_id :66-68／source_file_id :69-71／work_item like :72-74）。

本模块只读库：写面唯一入口＝`/extract/run.do`（按 project_id 先删后插且幂等），还原走接口自身，
禁本件出现任何写 SQL（设计件 overview.notes ③）。
"""
from common.db import query

SQL_QUOTA_COUNT = "select count(*) as c from t_sw_quota_item where project_id=%s"
SQL_QUOTA_UNMATCHED_COUNT = ("select count(*) as c from t_sw_quota_item where project_id=%s "
                             "and quota_code is null")
SQL_QUOTA_UNMATCHED_LIST = ("select row_no, source_table, item_name, unit, quantity, data_issue "
                            "from t_sw_quota_item where project_id=%s and quota_code is null "
                            "order by row_no asc, id asc")
SQL_QUOTA_SUMMARY_ROWS = ("select count(*) as c from t_sw_quota_item where project_id=%s "
                          "and data_issue like '%%汇总行%%'")
SQL_QUOTA_DEFAULT_IDS = ("select id from t_sw_quota_item where project_id=%s "
                         "order by row_no asc, id asc limit %s offset %s")
SQL_QUOTA_SOURCE_TABLES = "select distinct source_table as s from t_sw_quota_item where project_id=%s"
SQL_QUOTA_CODE_ONE = ("select quota_code from t_sw_quota_item where project_id=%s "
                      "and quota_code is not null order by row_no asc, id asc limit 1")
SQL_QUOTA_ITEM_NAME_ONE = ("select item_name from t_sw_quota_item where project_id=%s "
                           "and item_name is not null order by row_no asc, id asc limit 1")
SQL_QUOTA_ROWNO_ONE = ("select row_no from t_sw_quota_item where project_id=%s and row_no is not null "
                       "order by row_no asc, id asc limit 1")
SQL_PROJECTS_WITH_QUOTA = ("select project_id from t_sw_quota_item group by project_id "
                           "having count(*) > 0 order by project_id")

SQL_PROPOSAL_COUNT = "select count(*) as c from t_sw_proposal_item where project_id=%s"
SQL_PROPOSAL_COUNT_ALL = "select count(*) as c from t_sw_proposal_item"
SQL_PROPOSAL_WORKITEM_NOTNULL = ("select count(*) as c from t_sw_proposal_item where project_id=%s "
                                 "and work_item is not null")
SQL_PROPOSAL_BY_FILE = "select count(*) as c from t_sw_proposal_item where source_file_id=%s"
SQL_PROPOSAL_FILE_ID_ONE = ("select source_file_id from t_sw_proposal_item where project_id=%s "
                            "and source_file_id is not null order by row_no asc, id asc limit 1")
SQL_PROPOSAL_WORK_ITEM_ONE = ("select work_item from t_sw_proposal_item where project_id=%s "
                              "and work_item is not null order by row_no asc, id asc limit 1")
SQL_PROJECTS_WITH_PROPOSAL = ("select project_id from t_sw_proposal_item group by project_id "
                              "having count(*) > 0 order by project_id")


def _one(db, sql, params=()):
    rows = query(db, sql, params, intent="m02 接口侧数值断言取库内独立基准读数")
    return rows[0] if rows else {}


def quota_count_where(db, pid, clause, params=()):
    """按附加条件统计该工程定额行数（每个筛选项 data.count 的基准；clause 只允许本件常量片段）。"""
    sql = "select count(*) as c from t_sw_quota_item where project_id=%%s and %s" % clause
    return int(_one(db, sql, (pid,) + tuple(params)).get("c") or 0)


def quota_count(db, pid):
    """该工程 t_sw_quota_item 落库行数（＝overview.quotaRowCount 与 quota/load.count 的基准）。"""
    return int(_one(db, SQL_QUOTA_COUNT, (pid,)).get("c") or 0)


def quota_unmatched_count(db, pid):
    """quota_code IS NULL 行数（＝overview.unmatchedCodeCount／run.unmatchedCodeCount／清单长度基准，
    口径 SwQuotaItem_SqlMap.xml:122-125）。"""
    return int(_one(db, SQL_QUOTA_UNMATCHED_COUNT, (pid,)).get("c") or 0)


def quota_unmatched_rows(db, pid):
    """未取到定额编码清单的库内真值（不分页，API-m02-07 断言基准，口径 :110-114）。"""
    return list(query(db, SQL_QUOTA_UNMATCHED_LIST, (pid,), intent="m02 未取到定额编码清单库内真值"))


def quota_summary_rows(db, pid):
    """data_issue 含「汇总行」的行数（reason=汇总行 计数的基准，判定 SwExtractAppService.java:988-993）。"""
    return int(_one(db, SQL_QUOTA_SUMMARY_ROWS, (pid,)).get("c") or 0)


def quota_page_ids(db, pid, limit, offset):
    """库内默认序真值分页 id 序列（分页与翻页不重叠的基准，默认序 SwQuotaItem_SqlMap.xml:28）。"""
    rows = query(db, SQL_QUOTA_DEFAULT_IDS, (pid, limit, offset), intent="m02 定额分页真值序列（库内默认序）")
    return [r["id"] for r in rows]


def quota_source_tables(db, pid):
    """该工程落库的 source_table 取值集合（字典 SW_QUOTA_SOURCE 只应有 TABLE_3A／TABLE_3B）。"""
    rows = query(db, SQL_QUOTA_SOURCE_TABLES, (pid,), intent="m02 source_table 取值域读数（码表对账）")
    return {r["s"] for r in rows}


def quota_count_by_source(db, pid, source_table):
    """等值条件 source_table 的行数（基准 SwQuotaItem_SqlMap.xml:75-77）。"""
    return quota_count_where(db, pid, "source_table=%s", (source_table,))


def quota_count_by_code(db, pid, quota_code):
    """等值条件 quota_code 的行数（BR-003 同编码多行并存，基准 :78-80）。"""
    return quota_count_where(db, pid, "quota_code=%s", (quota_code,))


def quota_count_by_item_like(db, pid, keyword):
    """模糊条件 item_name 的行数（like concat('%',#{itemName},'%')，基准 :81-83）。"""
    return quota_count_where(db, pid, "item_name like concat('%%',%s,'%%')", (keyword,))


def quota_count_by_row_no(db, pid, row_no):
    """等值条件 row_no 的行数（基准 :84-86）。"""
    return quota_count_where(db, pid, "row_no=%s", (row_no,))


def quota_code_one(db, pid):
    """该工程一条真实定额编码（quotaCode 等值过滤取样，禁写死业务实值）。"""
    return _one(db, SQL_QUOTA_CODE_ONE, (pid,)).get("quota_code")


def quota_item_name_one(db, pid):
    """该工程一条真实项目名称（itemName 模糊过滤取样）。"""
    return _one(db, SQL_QUOTA_ITEM_NAME_ONE, (pid,)).get("item_name")


def quota_row_no_one(db, pid):
    """该工程一个真实原表行号（rowNo 等值过滤取样）。"""
    return _one(db, SQL_QUOTA_ROWNO_ONE, (pid,)).get("row_no")


def projects_with_quota(db):
    """库内有定额落库行的工程 ID 清单（工程隔离对照取样，禁写死业务实值）。"""
    rows = query(db, SQL_PROJECTS_WITH_QUOTA, (), intent="m02 有定额落库行的工程清单（隔离对照取样）")
    return [r["project_id"] for r in rows]


def proposal_count(db, pid):
    """该工程 t_sw_proposal_item 行数（＝overview.proposalRowCount 与 proposal/load.count 的基准）。"""
    return int(_one(db, SQL_PROPOSAL_COUNT, (pid,)).get("c") or 0)


def proposal_count_all(db):
    """全表行数（projectId 上送空串＝条件不参与，跨工程并集的基准，口径 SwProposalItem_SqlMap.xml:66-68）。"""
    return int(_one(db, SQL_PROPOSAL_COUNT_ALL).get("c") or 0)


def proposal_count_where(db, pid, clause, params=()):
    """按附加条件统计该工程工作量行数（每个筛选项 data.count 的基准）。"""
    sql = "select count(*) as c from t_sw_proposal_item where project_id=%%s and %s" % clause
    return int(_one(db, sql, (pid,) + tuple(params)).get("c") or 0)


def proposal_count_workitem_like(db, pid, keyword):
    """work_item 含指定子串的行数（like concat 语义，基准 SwProposalItem_SqlMap.xml:72-74）。"""
    return proposal_count_where(db, pid, "work_item like concat('%%',%s,'%%')", (keyword,))


def proposal_count_workitem_notnull(db, pid):
    """work_item 非 NULL 行数（上送 workItem='%' → LIKE '%%%'，命中全集的基准）。"""
    return int(_one(db, SQL_PROPOSAL_WORKITEM_NOTNULL, (pid,)).get("c") or 0)


def proposal_count_by_file(db, source_file_id):
    """按来源文件 ID 的行数（等值条件，基准 SwProposalItem_SqlMap.xml:69-71）。"""
    return int(_one(db, SQL_PROPOSAL_BY_FILE, (source_file_id,)).get("c") or 0)


def proposal_source_file_id_one(db, pid):
    """该工程一个真实来源文件 ID（sourceFileId 等值过滤取样）。"""
    return _one(db, SQL_PROPOSAL_FILE_ID_ONE, (pid,)).get("source_file_id")


def proposal_work_item_one(db, pid):
    """该工程一条真实工作事项（workItem 模糊过滤取样）。"""
    return _one(db, SQL_PROPOSAL_WORK_ITEM_ONE, (pid,)).get("work_item")


def projects_with_proposal(db):
    """库内有工作量落库行的工程 ID 清单（双工程前置的取样源）。"""
    rows = query(db, SQL_PROJECTS_WITH_PROPOSAL, (), intent="m02 有工作量落库行的工程清单（双工程前置取样）")
    return [r["project_id"] for r in rows]


def unmatched_ratio(unmatched, quota_rows):
    """unmatchedRatio 的库侧复算基准（算法正本＝SwExtractAppService.java:609-614：
    分母为 0 直接给 0.00，否则 unmatched/quotaRows*100 保留两位小数 HALF_UP；
    入参一律取本件库内读数，禁拿被测响应自己算期望＝脚本红线③）。"""
    from decimal import Decimal, ROUND_HALF_UP
    if not quota_rows:
        return Decimal("0.00")
    return (Decimal(unmatched) * 100 / Decimal(quota_rows)).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
