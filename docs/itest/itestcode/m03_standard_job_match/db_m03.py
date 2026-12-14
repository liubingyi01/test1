# -*- coding: utf-8 -*-
"""m03 裸 SQL 集中件（脚本红线③：接口侧数值断言一律以本件的库内读数为独立基准）。

表与列名正本＝`docs/sql/01-ddl.sql`（t_sw_job_match :208-233、t_sw_std_job_ref :163-180）
与 `docs/itest/上游材料/表结构.md` §m03；默认排序正本＝`SwJobMatch_SqlMap.xml:31`
（t.source_type ASC, t.source_name ASC, t.id ASC）与 `SwStdJobRef_SqlMap.xml:28`（t.job_code ASC, t.id ASC）。
本模块只读库：写面唯一入口＝/matchjob/run.do 重算（还原走接口自身，禁本件出现任何写 SQL）。
"""
from common.db import query

SQL_MATCH_COUNT = ("select count(*) as c from t_sw_job_match where project_id=%s")
SQL_MATCH_MULTI = ("select count(*) as c from t_sw_job_match where project_id=%s "
                   "and candidate_count > 1")
SQL_MATCH_COUNT_OTHER = ("select count(*) as c from t_sw_job_match where project_id<>%s")
SQL_MATCH_BY_TYPE_STATUS = ("select count(*) as c from t_sw_job_match "
                            "where project_id=%s and source_type=%s and match_status=%s")
SQL_MATCH_DEFAULT_FIRST = ("select id from t_sw_job_match where project_id=%s "
                           "order by source_type asc, source_name asc, id asc limit 1")
SQL_MATCH_PAGE_IDS = ("select id from t_sw_job_match where project_id=%s "
                      "order by source_type asc, source_name asc, id asc limit %s offset %s")
SQL_MATCH_UNMATCHED = ("select source_type, source_code, source_name, unmatch_reason, data_issue "
                       "from t_sw_job_match where project_id=%s and match_status='UNMATCHED' "
                       "order by source_type asc, source_name asc, id asc")
SQL_MATCH_UNMATCHED_BY_TYPE = ("select source_type, source_code, source_name, unmatch_reason, data_issue "
                               "from t_sw_job_match where project_id=%s and match_status='UNMATCHED' "
                               "and source_type=%s "
                               "order by source_type asc, source_name asc, id asc")
SQL_MATCH_ONE = ("select id, job_id, match_status, source_type, candidate_count, candidate_ids, job_name, "
                 "source_code, source_name, match_status from t_sw_job_match where project_id=%s "
                 "and match_status=%s order by source_type asc, source_name asc, id asc limit 1")
SQL_MULTI_ONE = ("select id, candidate_ids, candidate_count from t_sw_job_match where project_id=%s "
                 "and candidate_count > 1 order by source_type asc, source_name asc, id asc limit 1")
SQL_MULTI_JOB_ONE = ("select id, job_id, candidate_ids, candidate_count from t_sw_job_match "
                     "where project_id=%s and candidate_count > 1 and job_id is not null "
                     "order by source_type asc, source_name asc, id asc limit 1")
SQL_QUOTA_CODE_ONE = "select source_code from t_sw_job_match where project_id=%s and source_code is not null limit 1"
SQL_MATCH_ROWS_NAMED = ("select count(*) as c from t_sw_job_match where project_id=%s "
                        "and source_name is not null")
SQL_MATCH_ROWS_LIKE = ("select count(*) as c from t_sw_job_match where project_id=%s "
                       "and source_name like concat('%%',%s,'%%')")
SQL_MATCH_JOB_ID_ONE = ("select job_id from t_sw_job_match where project_id=%s and job_id is not null "
                        "order by source_type asc, source_name asc, id asc limit 1")
SQL_MATCH_ROWS_BY_JOB = "select count(*) as c from t_sw_job_match where project_id=%s and job_id=%s"
SQL_STDJOB_NAME_BY_ID = "select job_name from t_sw_std_job_ref where id=%s"
SQL_STDJOB_COUNT = "select count(*) as c from t_sw_std_job_ref"
SQL_STDJOB_DEFAULT_FIRST = "select id, job_code from t_sw_std_job_ref order by job_code asc, id asc limit 1"
SQL_STDJOB_PAGE = ("select id, job_code, job_name, quota_code, voltage_level, device_type, job_unit, "
                   "labor_quota, material_quota, machine_quota, total_quota from t_sw_std_job_ref "
                   "order by job_code asc, id asc limit %s offset %s")
SQL_STDJOB_JOB_CODE_ONE = "select job_code from t_sw_std_job_ref order by job_code asc limit 1"
SQL_STDJOB_QUOTA_CODE_ONE = "select quota_code from t_sw_std_job_ref where quota_code is not null limit 1"
SQL_KEYWORD_COUNT = "select count(*) as c from t_sw_std_job_keyword"


def _one(db, sql, params=()):
    rows = query(db, sql, params, intent="m03 接口侧数值断言取库内独立基准读数")
    return rows[0] if rows else {}


def match_count_where(db, pid, clause, params=()):
    """按附加条件统计该工程行数（每个筛选项的 data.count 基准；clause 只允许本件常量片段）。"""
    sql = "select count(*) as c from t_sw_job_match where project_id=%%s and %s" % clause
    return int(_one(db, sql, (pid,) + tuple(params)).get("c") or 0)


def match_rows(db, pid):
    """该工程 t_sw_job_match 落库行数（＝run.do 回执 matchedCount+unmatchedCount 的基准）。"""
    return int(_one(db, SQL_MATCH_COUNT, (pid,)).get("c") or 0)


def match_multi(db, pid):
    """candidate_count>1 行数（＝run.do 回执 multiCandidateCount 与 summary 的 multiCandidateCount 基准）。"""
    return int(_one(db, SQL_MATCH_MULTI, (pid,)).get("c") or 0)


def match_rows_other_project(db, pid):
    """本工程以外的行数（删除条件只按 project_id，基准＝SwJobMatch_SqlMap.xml:238）。"""
    return int(_one(db, SQL_MATCH_COUNT_OTHER, (pid,)).get("c") or 0)


def match_id_fingerprint(db, pid):
    """该工程 id 集合指纹（幂等与隔离判据：本表无业务唯一键，用行集指纹而非主键去重）。"""
    row = _one(db, "select group_concat(id order by id) as fp, count(*) as c "
                   "from t_sw_job_match where project_id=%s", (pid,))
    return {"fp": row.get("fp") or "", "rows": int(row.get("c") or 0)}


def match_status_values(db, pid):
    """该工程落库的 match_status 取值集合（码表 SW_MATCH_STATUS 只应有 MATCHED/UNMATCHED）。"""
    rows = query(db, "select distinct match_status as s from t_sw_job_match where project_id=%s",
                 (pid,), intent="m03 match_status 取值域读数（码表 SW_MATCH_STATUS 对账）")
    return {r["s"] for r in rows}


def match_dirty_matched(db, pid):
    """已匹配但 job_id 为空的脏行数（单事务无中间态判据，SwJobMatchAppService.java:231）。"""
    return int(_one(db, "select count(*) as c from t_sw_job_match where project_id=%s "
                        "and match_status='MATCHED' and job_id is null", (pid,)).get("c") or 0)


def match_count_by_type_status(db, pid, source_type, status):
    """summary 七计数的库内基准（口径 SwJobMatchAppService.java:642-661）。"""
    return int(_one(db, SQL_MATCH_BY_TYPE_STATUS, (pid, source_type, status)).get("c") or 0)


def match_default_first_id(db, pid):
    """默认排序首行主键（基准＝SwJobMatch_SqlMap.xml:31）。"""
    return _one(db, SQL_MATCH_DEFAULT_FIRST, (pid,)).get("id")


def match_page_ids(db, pid, limit, offset):
    """库内默认序真值分页 id 序列（分页与翻页一致性基准）。"""
    rows = query(db, SQL_MATCH_PAGE_IDS, (pid, limit, offset), intent="m03 分页真值序列（库内默认序）")
    return [r["id"] for r in rows]


def match_unmatched(db, pid, source_type=None):
    """未匹配清单库内真值（不分页，API-m03-10 断言基准）。"""
    if source_type:
        return list(query(db, SQL_MATCH_UNMATCHED_BY_TYPE, (pid, source_type),
                          intent="m03 未匹配清单真值（含来源过滤）"))
    return list(query(db, SQL_MATCH_UNMATCHED, (pid,), intent="m03 未匹配清单真值"))


def match_one(db, pid, status):
    """取一条指定匹配状态的落库行（candidates／load 单条断言的取样基准）。"""
    return _one(db, SQL_MATCH_ONE, (pid, status))


def match_multi_one(db, pid):
    """取一条多候选落库行（candidate_ids 回查基准，SwJobMatchAppService.java:617-627）。"""
    return _one(db, SQL_MULTI_ONE, (pid,))


def match_multi_with_job(db, pid):
    """取一条 candidate_count>1 且 job_id 非空的落库行（candidates.do 回查路径取样基准）。"""
    return _one(db, SQL_MULTI_JOB_ONE, (pid,))


def quota_code_one(db, pid):
    """该工程一条真实定额编码（load.do sourceCode 等值过滤的取样基准）。"""
    return _one(db, SQL_QUOTA_CODE_ONE, (pid,)).get("source_code")


def match_rows_named(db, pid):
    """source_name 非 NULL 行数（like '%' 通配符命中的基准，SwJobMatch_SqlMap.xml:95-97）。"""
    return int(_one(db, SQL_MATCH_ROWS_NAMED, (pid,)).get("c") or 0)


def match_rows_like_name(db, pid, keyword):
    """source_name 含指定子串的行数（模糊过滤 count 基准）。"""
    return int(_one(db, SQL_MATCH_ROWS_LIKE, (pid, keyword)).get("c") or 0)


def match_job_id_one(db, pid):
    """该工程一条真实命中条目 ID（jobId 等值过滤取样）。"""
    return _one(db, SQL_MATCH_JOB_ID_ONE, (pid,)).get("job_id")


def match_rows_by_job(db, pid, job_id):
    return int(_one(db, SQL_MATCH_ROWS_BY_JOB, (pid, job_id)).get("c") or 0)


def std_job_name(db, job_id):
    """条目 ID 对应的标准作业条目名称（响应 jobName 侧证的库内基准）。"""
    return _one(db, SQL_STDJOB_NAME_BY_ID, (job_id,)).get("job_name")


def std_job_by_ids(db, job_ids):
    """按主键集合取标准作业条目行（candidates.do 回查路径的库内基准：id → 行）。"""
    ids = [i for i in job_ids if i]
    if not ids:
        return {}
    marks = ",".join(["%s"] * len(ids))
    sql = "select id, job_code, job_name, total_quota, voltage_level, device_type from t_sw_std_job_ref " \
          "where id in (%s)" % marks
    rows = query(db, sql, tuple(ids), intent="m03 候选条目回查基准（按 candidate_ids 取行）")
    return {r["id"]: r for r in rows}


def std_job_count(db, clause=None, params=()):
    """标准作业条目库总行数／条件行数（stdJob/load.do 的 count 基准，表由 SQL 预置只读）。"""
    if clause:
        sql = "select count(*) as c from t_sw_std_job_ref where %%s" % clause
        return int(_one(db, sql, tuple(params)).get("c") or 0)
    return int(_one(db, SQL_STDJOB_COUNT).get("c") or 0)


def std_job_default_first(db):
    """默认排序首行（基准＝SwStdJobRef_SqlMap.xml:28）。"""
    return _one(db, SQL_STDJOB_DEFAULT_FIRST)


def std_job_page(db, limit, offset):
    """库内默认序真值分页行。"""
    return list(query(db, SQL_STDJOB_PAGE, (limit, offset), intent="m03 条目分页真值序列（库内默认序）"))


def std_job_code_one(db):
    return _one(db, SQL_STDJOB_JOB_CODE_ONE).get("job_code")


def std_job_dup_quota_code(db):
    """一码多条目取样：出现 ≥2 次的 quota_code（BR-002 侧基准，无则返回 None 由用例记因跳过）。"""
    row = _one(db, "select quota_code from t_sw_std_job_ref where quota_code is not null "
                   "group by quota_code having count(*) > 1 order by count(*) desc limit 1")
    return row.get("quota_code")


def std_job_quota_code_one(db):
    return _one(db, SQL_STDJOB_QUOTA_CODE_ONE).get("quota_code")


def std_job_codes(db):
    """全表 job_code 集合（uk_job_code 零写入指纹，基准＝docs/sql/01-ddl.sql:182 唯一键）。"""
    rows = query(db, "select job_code from t_sw_std_job_ref order by job_code", intent="m03 条目编码集合零写入指纹")
    return [r["job_code"] for r in rows]


def std_job_row(db, job_id):
    """按主键取条目整行关键列（写端点拒绝后逐列复核基准）。"""
    return _one(db, "select id, job_code, job_name, quota_code, voltage_level, device_type, total_quota "
                    "from t_sw_std_job_ref where id=%s", (job_id,))


def std_job_id_one(db):
    """一条真实条目主键（delete/edit/update 拒绝族的取样基准，禁写死业务实值）。"""
    return _one(db, "select id from t_sw_std_job_ref order by job_code asc, id asc limit 1").get("id")


def keyword_count(db):
    """关键字表行数（BR-005 关键字匹配侧的只读基线，用于说明数据前置）。"""
    return int(_one(db, SQL_KEYWORD_COUNT).get("c") or 0)
