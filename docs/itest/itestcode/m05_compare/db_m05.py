# -*- coding: utf-8 -*-
"""m05 模块私有 DB helper：裸 SQL 唯一落点（表名/列名正本＝docs/itest/上游材料/表结构.md §m05）。

取数口径（写域红线：零造数、只读探测＋契约允许的重算）：
- m05 无独立造数入口：明细/汇总两表唯一写入口＝/compare/run.do（契约 §m05-07 先删后插重算），
  故脚本前置＝对真实工程做 run.do 重算（同源数据幂等再生，无增量污染），工程候选来自库内探测；
- 数量/排序/集合类断言的独立基准一律走本文件 SQL（红线③：禁拿被测响应自算自证）；
- t_sw_job_match 等 m03 域表列名不在 m05 契约取证面内＝本文件不触碰，改由 run.do 响应判定匹配态。
"""
from urllib.parse import quote

from common import db as _db

T_DETAIL = "t_sw_compare_detail"
T_SUMMARY = "t_sw_compare_summary"
T_PROJECT = "t_sw_project"

# 契约常量（数值断言基准；来源逐条＝字段级参数契约表 §m05 行，禁手改实值）
CONTRACT_DEFAULT_THRESHOLD = 10      # 契约 §m05-07/§m05-11：配置零命中回退默认 10
CONTRACT_PAGE_DEFAULT = 20           # 契约 §m05-08/§m05-19：pageSize 缺省/归一 20
CONTRACT_PAGE_MAX = 100              # 契约 §m05-08/§m05-19：pageSize>100 钳制 100
CONTRACT_REASON_MAX_LEN = 500        # 契约 §m05-10：diffReason ≤500 字


class DbM05:
    """m05 只读 SQL 基线读数（基准面）。写路径只有 cleanup_* 前缀清理函数（IT-m05-NOP 哨兵前缀）。"""

    def __init__(self, conn):
        self.conn = conn

    def query(self, sql, params=(), intent=None):
        return _db.query(self.conn, sql, params, intent)

    # ── 工程候选（run.do 重算目标探测面）────────────────────────────────
    def detail_projects_by_rows(self, limit=8):
        """按既有明细行数降序取候选工程ID：行数多者先试 run.do（契约 §m05-07 SUCCESS 前置）。"""
        rows = self.query(
            "SELECT project_id, COUNT(*) AS n FROM %s GROUP BY project_id ORDER BY n DESC LIMIT %d"
            % (T_DETAIL, limit),
            intent="m05 探测：按明细行数降序取重算候选工程")
        return [r["project_id"] for r in rows]

    def projects_without_summary(self, limit=12):
        """无汇总行的工程（EMPTY 探测候选）：run.do 打上去仍 EMPTY 者才是 P-empty。"""
        rows = self.query(
            "SELECT p.id FROM %s p WHERE p.id NOT IN "
            "(SELECT DISTINCT project_id FROM %s) ORDER BY p.id LIMIT %d" % (T_PROJECT, T_SUMMARY, limit),
            intent="m05 探测：无汇总行工程候选（EMPTY 分支前置）")
        return [r["id"] for r in rows]

    def project_name(self, project_id):
        rows = self.query("SELECT project_name FROM %s WHERE id=%%s" % T_PROJECT, (project_id,),
                          intent="m05 基线：读取工程名称（projectName exists 过滤用）")
        return rows[0]["project_name"] if rows else None

    # ── 明细表基线 ─────────────────────────────────────────────────────
    def detail_count(self, project_id):
        rows = self.query("SELECT COUNT(*) AS n FROM %s WHERE project_id=%%s" % T_DETAIL, (project_id,),
                          intent="m05 基线：该工程明细行数（SQL 独立基准）")
        return rows[0]["n"]

    def detail_count_flag(self, project_id, flag):
        rows = self.query("SELECT COUNT(*) AS n FROM %s WHERE project_id=%%s AND threshold_flag=%%s" % T_DETAIL,
                          (project_id, flag), intent="m05 基线：该工程指定 threshold_flag 明细行数（SQL 基准）")
        return rows[0]["n"]

    def detail_ids_by_flag(self, project_id, flag):
        rows = self.query("SELECT id FROM %s WHERE project_id=%%s AND threshold_flag=%%s" % T_DETAIL,
                          (project_id, flag), intent="m05 基线：按 threshold_flag 取明细行 id 集合")
        return [r["id"] for r in rows]

    def threshold_value_bad(self, project_id, expected):
        rows = self.query(
            "SELECT COUNT(*) AS bad FROM %s WHERE project_id=%%s AND threshold_value<>%%s" % T_DETAIL,
            (project_id, expected), intent="m05 基线：threshold_value 判定时刻快照列偏离期望值的行数（期望 0）")
        return rows[0]["bad"]

    def over_rows_ordered(self, project_id):
        """超阈值行 SQL 基准序（契约 §m05-12 排序＝diff_total DESC, id ASC）。"""
        return self.query(
            "SELECT id, diff_total FROM %s WHERE project_id=%%s AND threshold_flag='OVER_THRESHOLD' "
            "ORDER BY diff_total DESC, id ASC" % T_DETAIL, (project_id,),
            intent="m05 基线：超阈值行契约排序（overThreshold 清单对账基准）")

    def pick_detail_row(self, project_id, flag):
        rows = self.query(
            "SELECT id, version, diff_reason, job_name, job_match_id FROM %s "
            "WHERE project_id=%%s AND threshold_flag=%%s LIMIT 1" % T_DETAIL, (project_id, flag),
            intent="m05 前置探测：取指定 threshold_flag 的真实明细行（写用例定位/门控行）")
        return rows[0] if rows else None

    def detail_row(self, row_id):
        rows = self.query(
            "SELECT id, diff_reason, version, reason_editor, reason_edit_time, project_id, quota_code, "
            "job_match_id, job_name, threshold_flag, hit_dimensions FROM %s WHERE id=%%s" % T_DETAIL, (row_id,),
            intent="m05 基线：按 id 回读明细行全字段（写前后对账）")
        return rows[0] if rows else None

    def quota_candidates(self, project_id, limit=20):
        """精确过滤反向半可用编码：取「去掉尾3字后前缀不再命中其他编码」的候选（design s05-c9）。"""
        rows = self.query(
            "SELECT DISTINCT quota_code FROM %s WHERE project_id=%%s AND quota_code IS NOT NULL "
            "AND quota_code<>'' AND CHAR_LENGTH(quota_code)>=5 LIMIT %d" % (T_DETAIL, limit), (project_id,),
            intent="m05 前置探测：quotaCode 精确匹配候选编码")
        out = []
        for r in rows:
            code = r["quota_code"]
            prefix = code[:-3]
            hit = self.query(
                "SELECT COUNT(*) AS n FROM %s WHERE project_id=%%s AND quota_code LIKE %%s" % T_DETAIL,
                (project_id, prefix + "%"),
                intent="m05 前置探测：候选编码前缀的 LIKE 命中数（反向半可用性）")
            same = self.query(
                "SELECT COUNT(*) AS n FROM %s WHERE project_id=%%s AND quota_code=%%s" % T_DETAIL,
                (project_id, prefix),
                intent="m05 前置探测：前缀是否恰为另一真实编码（等值会命中则不可用作反向半）")
            if hit[0]["n"] == 1 and same[0]["n"] == 0 and "_" not in prefix and "%" not in prefix:
                out.append((code, prefix))
        return out

    def pick_job_match_id(self, project_id):
        rows = self.query(
            "SELECT job_match_id FROM %s WHERE project_id=%%s AND job_match_id IS NOT NULL AND job_match_id<>'' "
            "LIMIT 1" % T_DETAIL, (project_id,), intent="m05 前置探测：已知 jobMatchId 精确匹配候选")
        return rows[0]["job_match_id"] if rows else None

    def detail_count_jobmatch(self, project_id, job_match_id):
        rows = self.query("SELECT COUNT(*) AS n FROM %s WHERE project_id=%%s AND job_match_id=%%s" % T_DETAIL,
                          (project_id, job_match_id), intent="m05 基线：按 job_match_id 精确命中行数（SQL 基准）")
        return rows[0]["n"]

    def detail_count_quota_exact(self, project_id, quota_code):
        rows = self.query("SELECT COUNT(*) AS n FROM %s WHERE project_id=%%s AND quota_code=%%s" % T_DETAIL,
                          (project_id, quota_code), intent="m05 基线：quotaCode 全等命中行数（SQL 基准，口径③精确一致）")
        return rows[0]["n"]

    def pick_job_name_token(self, project_id):
        """jobName like 探测：真实行名取 2 字、剔除 SQL 通配符（契约 §m05-08 like 无转义口径）。"""
        rows = self.query(
            "SELECT job_name FROM %s WHERE project_id=%%s AND job_name IS NOT NULL AND CHAR_LENGTH(job_name)>=2 "
            "LIMIT 10" % T_DETAIL, (project_id,), intent="m05 前置探测：jobName 包含匹配候选名")
        for r in rows:
            tok = r["job_name"][:2].replace("%", "").replace("_", "")
            if len(tok) >= 2:
                return tok
        return None

    def pick_hit_dim_token(self, project_id):
        """hitDimension 包含匹配探测：hit_dimensions 顿号拆分首段（契约 §m05-08 多值整串口径）。"""
        rows = self.query(
            "SELECT hit_dimensions FROM %s WHERE project_id=%%s AND hit_dimensions IS NOT NULL "
            "AND hit_dimensions<>'' LIMIT 10" % T_DETAIL, (project_id,),
            intent="m05 前置探测：hitDimensions 包含匹配候选维度")
        for r in rows:
            for tok in str(r["hit_dimensions"]).split("、"):
                tok = tok.strip()
                if tok and "%" not in tok and "_" not in tok:
                    return tok
        return None

    # ── 汇总表基线 ─────────────────────────────────────────────────────
    def summary_count(self, project_id):
        rows = self.query("SELECT COUNT(*) AS n FROM %s WHERE project_id=%%s" % T_SUMMARY, (project_id,),
                          intent="m05 基线：该工程汇总行数（SQL 独立基准）")
        return rows[0]["n"]

    def summary_count_type(self, project_id, summary_type):
        rows = self.query("SELECT COUNT(*) AS n FROM %s WHERE project_id=%%s AND summary_type=%%s" % T_SUMMARY,
                          (project_id, summary_type), intent="m05 基线：该工程指定汇总类型行数（SQL 基准）")
        return rows[0]["n"]

    def summary_row(self, project_id):
        rows = self.query(
            "SELECT id, summary_type, object_key FROM %s WHERE project_id=%%s LIMIT 1" % T_SUMMARY, (project_id,),
            intent="m05 前置探测：取真实汇总行（id/objectKey 精确定位用）")
        return rows[0] if rows else None

    def summary_row_type(self, project_id, summary_type):
        rows = self.query(
            "SELECT id, summary_type, object_key FROM %s WHERE project_id=%%s AND summary_type=%%s LIMIT 1"
            % T_SUMMARY, (project_id, summary_type),
            intent="m05 前置探测：取指定类型真实汇总行（summaryType＋objectKey 两键并带定位）")
        return rows[0] if rows else None

    def project_with_rows_no_over(self):
        """P-none 探测：有明细行但零 OVER_THRESHOLD 行的工程（overThreshold 空态用例前置）。"""
        rows = self.query(
            "SELECT project_id FROM %s GROUP BY project_id "
            "HAVING SUM(CASE WHEN threshold_flag='OVER_THRESHOLD' THEN 1 ELSE 0 END)=0 LIMIT 1" % T_DETAIL,
            intent="m05 前置探测：有明细但无超阈值行的工程候选（P-none）")
        return rows[0]["project_id"] if rows else None

    def projects_like_name(self, token):
        rows = self.query(
            "SELECT id FROM %s WHERE project_name LIKE %%s" % T_PROJECT, ("%" + token + "%",),
            intent="m05 基线：工程名 like 命中工程集合（summary/load projectName exists 基准）")
        return {r["id"] for r in rows}

    def summary_ids_like_name(self, token):
        rows = self.query(
            "SELECT s.id FROM %s s WHERE EXISTS (SELECT 1 FROM %s p WHERE p.id=s.project_id AND p.project_name LIKE %%s)"
            % (T_SUMMARY, T_PROJECT), ("%" + token + "%",),
            intent="m05 基线：projectName exists 子查询命中汇总行 id 集合（SQL 对账基准）")
        return {r["id"] for r in rows}

    def null_diff_pct_bad(self, project_id):
        """零分母 NULL 语义基线（表结构 §m05：工程侧合计为 0 的行 diff_pct IS NULL）。"""
        rows = self.query(
            "SELECT COUNT(*) AS bad FROM %s WHERE project_id=%%s AND engineer_total=0 AND diff_pct IS NOT NULL"
            % T_SUMMARY, (project_id,), intent="m05 基线：零分母行 diff_pct 非 NULL 的违例计数（期望 0）")
        return rows[0]["bad"]

    # ── 清理（写用例还原面；只动本套件哨兵前缀，禁触真实数据）───────────
    def cleanup_noop_probe_rows(self):
        """拒绝回归自证清理：恒拒绝端点若违规写入，只会带 IT-m05-NOP- 哨兵 id；清扫之（正常应为 0 行）。"""
        n1 = _db.execute(self.conn, "DELETE FROM %s WHERE id LIKE 'IT-m05-NOP-%%'" % T_DETAIL,
                         intent="m05 清理：哨兵前缀违规写入行（恒拒绝场景，正常删除 0 行）")
        n2 = _db.execute(self.conn, "DELETE FROM %s WHERE id LIKE 'IT-m05-NOP-%%'" % T_SUMMARY,
                         intent="m05 清理：哨兵前缀违规写入行（恒拒绝场景，正常删除 0 行）")
        return n1 + n2


def run_api(api, project_id, threshold=None):
    """POST /compare/run.do（query 参数形态，契约 §m05-07：无 JSON body）。"""
    q = "projectId=" + quote(str(project_id), safe="")
    if threshold is not None:
        q += "&threshold=" + quote(str(threshold), safe="")
    return api.post_do("/compare/run.do?" + q, {})


def probe_success_project(api, m05):
    """P-run 探测：候选工程逐个 run.do，首个 status=SUCCESS 且明细>0 者即返回 (pid, data)。"""
    for pid in m05.detail_projects_by_rows():
        _st, j = run_api(api, pid)
        data = (j or {}).get("data") or {}
        if str((j or {}).get("code")) == "0" and data.get("status") == "SUCCESS" and (data.get("detailCount") or 0) > 0:
            return pid, data
    return None, None


def probe_empty_project(api, m05):
    """P-empty 探测：无汇总行工程候选逐个 run.do，首个 status=EMPTY 者即返回 pid。"""
    for pid in m05.projects_without_summary():
        _st, j = run_api(api, pid)
        data = (j or {}).get("data") or {}
        if str((j or {}).get("code")) == "0" and data.get("status") == "EMPTY":
            return pid
    return None
