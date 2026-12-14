# -*- coding: utf-8 -*-
"""m06 模块专用造数/还原库脚本：裸 SQL 只出现在本文件（套件 §2.14 口径，测试文件不写裸 SQL）。

基准（禁猜，全部有出处）：
- 列结构＝docs/itest/上游材料/表结构.md §m01/§m04/§m05 DDL 原文（m06 无自有表，读侧聚合 §m06）；
- 种子口径＝接口测试设计 docs/itest/itestcases/_gen/m06.json（P-A 25 明细：超阈值7/正常15/数据不足3，
  含 LABOR 4 行（其中 1 行 LABOR+TOTAL）、TOTAL 3 行且全为超阈值；P-A 材料 5 行：MATCHED 3/UNMATCHED 2，
  名称含「电缆」2 行；P-B DONE/结算 3 行；P-C RUNNING progress=40；P-D DONE 空表）；
- 幂等＝按 project_id 先删后插，无业务唯一键不用 upsert（表结构.md 附约束 2）；
- 工程表唯一键 uk_batch_folder(batch_no, folder_path)（表结构.md §m01），造数前先整体清理防残留撞键。
所有行 ID/名称带 m06test- 前缀，清理只按该前缀与四个 project_id 命中，不触碰其它模块数据。
"""
from common.db import execute, query

# —— 工程（t_sw_project）——
PID_A = "m06test-P-A"   # 配电站A：BUDGET/DONE，25 明细 + 5 材料，create_time 早于 B
PID_B = "m06test-P-B"   # 配电站B：SETTLEMENT/DONE，3 明细，create_time 晚于 A（exportableProjects 固定排序判据）
PID_C = "m06test-P-C"   # 在建C：RUNNING/progress=40/fail_reason NULL（index 门禁 + exportOne 未 DONE 拒绝）
PID_D = "m06test-P-D"   # 空数据D：DONE 但两表 0 行（仅表头导出 + BR-003 剔除）
PID_GHOST = "m06test-GHOST"        # 不存在工程：只用于报错文案，不落库
PID_NOT_EXIST = "m06test-NOT-EXIST"  # compare/load 未知 ID：无存在性校验按空集收敛，不落库
BATCH_ID = "m06test-BATCH-01"
BATCH_NO = "m06test-B20261214"
TASK_ID_UNKNOWN = "f0e1d2c3b4a5968778695a4b3c2d1e0f"  # s07-c1 内存注册表必无此任务（32hex）

_PROJECTS = [
    # (id, project_name, folder_path, cost_file_type, process_status, progress, fail_reason, create_time)
    (PID_A, "m06test-配电站A", "m06test/配电站A", "BUDGET", "DONE", 100, None, "2026-12-01 10:00:00"),
    (PID_B, "m06test-配电站B", "m06test/配电站B", "SETTLEMENT", "DONE", 100, None, "2026-12-02 10:00:00"),
    (PID_C, "m06test-在建C", "m06test/在建C", "BUDGET", "RUNNING", 40, None, "2026-12-03 10:00:00"),
    (PID_D, "m06test-空数据D", "m06test/空数据D", "BUDGET", "DONE", 100, None, "2026-12-04 10:00:00"),
]

# —— 对比明细（t_sw_compare_detail）P-A 25 行 ——
# 规格 (threshold_flag, hit_dimensions, diff_total)：与设计场景表逐格一致。
# LABOR(人工) 行＝d01,d04,d08,d23 共4；TOTAL(合计) 行＝d01,d02,d03 共3 且全为 OVER_THRESHOLD；
# LABOR∪TOTAL 去重＝6 行；OVER_THRESHOLD＝d01..d07 共7；diff_total 全局唯一（排序/文件行定位用）。
_DETAIL_A = [
    ("OVER_THRESHOLD", "人工、合计", 88.1111), ("OVER_THRESHOLD", "合计", 77.2222),
    ("OVER_THRESHOLD", "合计", 66.3333), ("OVER_THRESHOLD", "人工", 55.4444),
    ("OVER_THRESHOLD", "材料", 44.5555), ("OVER_THRESHOLD", "机械", 33.6666),
    ("OVER_THRESHOLD", None, 22.7777),
    ("NORMAL", "人工", 15.1111), ("NORMAL", None, 14.2222), ("NORMAL", "材料", 13.3333),
    ("NORMAL", "机械", 12.4444), ("NORMAL", None, 11.5555), ("NORMAL", "材料、机械", 10.6666),
    ("NORMAL", None, 9.1111), ("NORMAL", "材料", 8.2222), ("NORMAL", "机械", 7.3333),
    ("NORMAL", None, 6.4444), ("NORMAL", "材料", 5.5555), ("NORMAL", "机械", 4.6666),
    ("NORMAL", None, 3.7777), ("NORMAL", None, 2.8888), ("NORMAL", "材料、机械", 1.9999),
    ("INSUFFICIENT", "人工", 99.1111), ("INSUFFICIENT", None, 98.2222),
    ("INSUFFICIENT", "材料", 97.3333),
]
_DETAIL_B = [("NORMAL", None, 121.1111), ("NORMAL", None, 122.2222), ("NORMAL", None, 123.3333)]

# —— 材料明细（t_sw_material_item）P-A 5 行 ——
# 名称含「电缆」恰 2 行（m01 MATCHED / m04 UNMATCHED）；UNMATCHED 2 行 matched_name/std_*/price_diff/
# price_diff_pct/price_ref_id 全 NULL；source_table+source_row_no 互不相同（固定排序 source_table,source_row_no,id）。
_MATERIAL_A = [
    # (seq, source_table, row_no, name, match_status, level, cand, qty, unit_price, total_price,
    #  matched_name, std_price, std_total, price_diff, pct, ref, issue)
    (1, "TABLE_3A", 1, "m06test-电缆ZR-YJV-8.7/15kV-3*95", "MATCHED", "L3", 1,
     100, 120.5, 12050.00, "m06test-库-电缆ZR-YJV-3*95", 118.0, 11800.00, 250.00, 2.07, "m06test-PR-01", None),
    (2, "TABLE_3A", 2, "m06test-终端头NLLS-3/300", "MATCHED", "L3", 1,
     10, 850.0, 8500.00, "m06test-库-终端头NLLS-3/300", 820.0, 8200.00, 300.00, 3.53, "m06test-PR-02", None),
    (3, "TABLE_3A", 3, "m06test-热镀锌角钢∠50×5", "MATCHED", "L2", 2,
     20, 60.0, 1200.00, "m06test-库-热镀锌角钢∠50×5", 62.0, 1240.00, -40.00, -3.33, "m06test-PR-03", "按二级名称匹配"),
    (4, "TABLE_3B", 1, "m06test-电缆桥架400×100", "UNMATCHED", "NONE", 0,
     30, 45.0, 1350.00, None, None, None, None, None, None, None),
    (5, "TABLE_3B", 2, "m06test-镀锌钢管DN50", "UNMATCHED", "NONE", 0,
     8, 32.0, 256.00, None, None, None, None, None, None, None),
]


def detail_id(i):
    """P-A 明细行 ID（m06test-D01..D25，稳定可寻址）。"""
    return "m06test-D%02d" % i


def detail_job_name(i):
    """P-A 明细行作业名（全局唯一，导出文件行定位用）。"""
    return "m06test-作业%02d" % i


def job_names_all():
    return [detail_job_name(i) for i in range(1, len(_DETAIL_A) + 1)]


def job_names_over():
    return [detail_job_name(i) for i, spec in enumerate(_DETAIL_A, 1) if spec[0] == "OVER_THRESHOLD"]


def job_names_not_over():
    return [detail_job_name(i) for i, spec in enumerate(_DETAIL_A, 1) if spec[0] != "OVER_THRESHOLD"]


def job_names_hit(*dims):
    """命中维度含任一给定中文维度码（人工/材料/机械/合计）的作业名集合。"""
    return [detail_job_name(i) for i, spec in enumerate(_DETAIL_A, 1)
            if spec[1] and any(d in spec[1] for d in dims)]


def material_names_all():
    return [row[3] for row in _MATERIAL_A]


def material_names_by_status(status):
    return [row[3] for row in _MATERIAL_A if row[4] == status]


def seed(db):
    """先删后插写入四个工程＋25/3 明细＋5 材料（表结构.md 附约束 2 幂等口径）。"""
    cleanup(db)
    for pid, name, folder, cost, status, progress, fail, ct in _PROJECTS:
        execute(db,
                "INSERT INTO t_sw_project (id, batch_id, batch_no, project_name, folder_path, voltage_level,"
                " cost_file_type, file_count, process_status, process_progress, fail_reason,"
                " creator, creator_user_id, create_time, update_time)"
                " VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)",
                (pid, BATCH_ID, BATCH_NO, name, folder, "110kV", cost, 2, status, progress, fail,
                 "itest-m06", "m06test-user", ct, ct),
                intent="造数：写入 m06 接口测试工程 %s（%s/%s）" % (pid, cost, status))
    for pid, spec in [(PID_A, _DETAIL_A), (PID_B, _DETAIL_B)]:
        for i, (flag, hit, diff) in enumerate(spec, 1):
            did = ("m06test-D%02d" % i) if pid == PID_A else ("m06test-BD%02d" % i)
            job = detail_job_name(i) if pid == PID_A else ("m06test-B作业%02d" % i)
            execute(db,
                    "INSERT INTO t_sw_compare_detail (id, project_id, job_match_id, job_name, device_unit,"
                    " quota_code, job_labor, job_material, job_machine, job_total,"
                    " quota_labor, quota_material, quota_machine, quota_total,"
                    " diff_labor, diff_material, diff_machine, diff_total, threshold_flag, hit_dimensions,"
                    " threshold_value, diff_reason, creator, create_time, update_time)"
                    " VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)",
                    (did, pid, did.replace("m06test-", "m06test-JM-"), job, "台", "%s-DE%02d" % (pid, i),
                     100 + i, 200 + i, 300 + i, 600 + 2 * i,
                     100, 200, 300, 600,
                     diff / 4, diff / 4, diff / 4, diff, flag, hit,
                     5.0000, None, "itest-m06", "2026-12-05 10:00:00", "2026-12-05 10:00:00"),
                    intent="造数：写入 %s 对比明细 %s（%s/%s/%s）" % (pid, did, flag, hit or "无命中", diff))
    for row in _MATERIAL_A:
        seq, st, rno, name, ms, level, cand, qty, up, tp, mn, sp, stp, pdiff, pct, ref, issue = row
        execute(db,
                "INSERT INTO t_sw_material_item (id, project_id, source_table, source_row_no, quota_code,"
                " material_name, unit, quantity, unit_price, total_price, matched_name, std_unit,"
                " std_price, std_total_price, price_diff, price_diff_pct, price_ref_id,"
                " match_status, match_level, candidate_count, data_issue, creator, create_time, update_time)"
                " VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)",
                ("m06test-M%02d" % seq, PID_A, st, rno, "m06test-DE%02d" % seq,
                 name, "米", qty, up, tp, mn, "米" if mn else None,
                 sp, stp, pdiff, pct, ref,
                 ms, level, cand, issue, "itest-m06",
                 "2026-12-05 10:00:00", "2026-12-05 10:00:00"),
                intent="造数：写入 P-A 材料明细 m06test-M%02d（%s/%s）" % (seq, st, ms))


def cleanup(db):
    """按四个 project_id 与 m06test- 前缀清理本轮造数（teardown 还原，不落残行）。"""
    execute(db, "DELETE FROM t_sw_compare_detail WHERE project_id IN (%s,%s,%s,%s)",
            (PID_A, PID_B, PID_C, PID_D), intent="还原：删除 m06 造数对比明细")
    execute(db, "DELETE FROM t_sw_material_item WHERE project_id IN (%s,%s,%s,%s)",
            (PID_A, PID_B, PID_C, PID_D), intent="还原：删除 m06 造数材料明细")
    execute(db, "DELETE FROM t_sw_project WHERE id IN (%s,%s,%s,%s)",
            (PID_A, PID_B, PID_C, PID_D), intent="还原：删除 m06 造数工程（含批次唯一键行）")


def count_compare_detail(db, pid):
    """指定工程对比明细行数（s01-c7 注入前后行数不变、s09-c2 跨接口对账基准）。"""
    rows = query(db, "SELECT COUNT(*) AS n FROM t_sw_compare_detail WHERE project_id = %s", (pid,),
                 intent="基准：统计指定工程对比明细行数")
    return int(rows[0]["n"])


def count_material(db, pid):
    """指定工程材料明细行数（s03/s09 快照基准）。"""
    rows = query(db, "SELECT COUNT(*) AS n FROM t_sw_material_item WHERE project_id = %s", (pid,),
                 intent="基准：统计指定工程材料明细行数")
    return int(rows[0]["n"])


def snapshot_compare_default(db, pid):
    """默认口径快照：t.threshold_flag ASC, t.diff_total DESC, t.id ASC（SwResult_SqlMap.xml:35-44）。"""
    rows = query(db,
                 "SELECT id, job_name, threshold_flag, diff_total FROM t_sw_compare_detail"
                 " WHERE project_id = %s ORDER BY threshold_flag ASC, diff_total DESC, id ASC",
                 (pid,), intent="基准：按接口默认排序口径取对比明细快照")
    return rows


def snapshot_material_fixed(db, pid):
    """固定排序快照：source_table, source_row_no, id（SwResult_SqlMap.xml:217，无排序入参）。"""
    rows = query(db,
                 "SELECT id, material_name, match_status FROM t_sw_material_item"
                 " WHERE project_id = %s ORDER BY source_table ASC, source_row_no ASC, id ASC",
                 (pid,), intent="基准：按接口固定排序口径取材料明细快照")
    return rows
