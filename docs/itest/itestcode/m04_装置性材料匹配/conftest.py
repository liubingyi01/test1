# -*- coding: utf-8 -*-
"""m04 装置性材料匹配 · 模块私夹具：IT04- 前缀数据面造数与还原。

口径正本＝接口测试设计 m04 s01–s20（`docs/itest/itestcases/_gen/m04.json` 各场景 data/precondition/restore），
列清单取证＝`docs/itest/上游材料/表结构.md`：§m04 t_sw_material_price_ref:412-433、
§m04 t_sw_material_item:460-491、§m02 t_sw_quota_item:188-212、§m01 t_sw_project:86-108。

落库通道（与各场景「前置」一一对应）：
- 写侧场景（s01–s04）：只造 t_sw_project ＋ t_sw_quota_item，明细由被测系统 `/material/run.do` 自己落，
  脚本不代写明细（避免自证）；
- 读侧场景（s09–s16）：明细表 t_sw_material_item 直插设计数据面（行数、来源分布、匹配分布、
  单价取值逐项对齐设计 数据面），前置原文写的「造 t_sw_quota_item 后重算」在此退化＝直插结果表，
  记因＝docs/itest/bug/LARI-4-8mod/test-m04-01.md（造数口径正本 测试数据构建.md 不在盘）；
- 价格库场景（s07–s08、s17–s20）：t_sw_material_price_ref 直插（该表业务侧只读，BR-009）。

前缀纪律：本夹具写入的每一行 id／project_id 都以 `IT04-` 开头，模块用例结束按前缀清理（yield 后
teardown＝还原），绝不 DELETE 非本前缀业务行。

记号→真值：设计里 projectId 写作 P01/P02/P03/P04/P05/P04NOTEXIST，脚本用 `ds.pid("P01")` 取真实 ID；
`<明细id>` `<未匹配明细id>` `<已匹配明细id>` `<价格库id>` `<200 个 a 组成的串>` 经 `ds.sym()` 取真值，
或直接 `ds.resolve(参数值)` 一次替换。
"""
import pytest

from common.db import execute, query

PREFIX = "IT04-"
CREATOR = "itest-m04"

# 设计记号 → 库内真实 ID（P04NOTEXIST 必须不存在，用于「工程不存在」分支）
PID = {
    "P01": "IT04-P01",
    "P02": "IT04-P02",
    "P03": "IT04-P03",
    "P04": "IT04-P04",
    "P05": "IT04-P05",
    "P04NOTEXIST": "IT04-P04-NOTEXIST",
}

# 四候选组：价格库 4 行同名（uk_material_code 保证编码各不相同），明细行经 price_ref_id 选中其中 1 行。
# 候选口径取证＝契约表 API-m04-12 行：按选中价格库记录的 categoryL1／categoryL2 回查同口径记录
# （SwMaterialAppService.java:498-499），故这 4 行必须独占一个 (大类E, E9) 组合＝回查恰 4 行。
CAND_NAME = "大类E E9 IT04-接续盒_12芯"

# 明细主键（IT04-P01-0NN）与设计占位符的对应
def _iid(project_sym, seq):
    return "%s-%03d" % (PID[project_sym], seq)


SYM_NAME = {
    "<明细id>": ("item", _iid("P01", 1)),          # 已匹配、matched_name=CAND_NAME、价格库同名 4 行
    "<已匹配明细id>": ("item", _iid("P01", 2)),
    "<未匹配明细id>": ("item", _iid("P01", 13)),   # price_ref_id IS NULL
    "<价格库id>": ("price", "IT04-PR-005"),
    "<200 个 a 组成的串>": ("raw", "a" * 200),
}

ITEM_COLS = ("id, project_id, source_table, source_row_no, quota_code, material_name, unit, "
             "quantity, unit_price, total_price, matched_name, std_unit, std_price, "
             "std_total_price, price_diff, price_diff_pct, price_ref_id, match_status, "
             "match_level, candidate_count, data_issue, creator, create_time")
PRICE_COLS = ("id, material_code, category_l1, category_l2, spec_model, material_name, unit, "
              "std_price, price_type, source_lib, creator, create_time")
QUOTA_COLS = ("id, project_id, source_table, quota_code, item_name, unit, quantity, repair_fee, "
              "labor_fee, material_fee, machine_fee, total_fee, row_no, creator, create_time")
PROJECT_COLS = ("id, batch_id, batch_no, project_name, folder_path, voltage_level, cost_file_type, "
                "file_count, process_status, process_progress, creator, create_time")


def _money(x):
    return None if x is None else round(x + 0.0, 2)


def _pct(total, std_total):
    """price_diff_pct＝(工程合价−标准合价)/工程合价×100，保留两位小数（表结构.md:476、:505）。"""
    if not total:
        return None
    return round((total - (std_total or 0.0)) / total * 100, 2)


def _item(seq, source_table, quota_code, material_name, quantity, unit_price, matched_name,
          std_price, match_status, match_level, data_issue, price_ref_id, candidate_count,
          unit="个", std_unit="个", project="P01"):
    """造数行 → t_sw_material_item 元组；派生列按 DDL 注释口径算（表结构.md:505）。"""
    total = None if quantity is None else _money(unit_price * quantity)
    std_total = None if (quantity is None or std_price is None) else _money(std_price * quantity)
    return (_iid(project, seq), PID[project], source_table, seq, quota_code, material_name, unit,
            quantity, unit_price, total, matched_name, std_unit, std_price, std_total,
            None if None in (total, std_total) else _money(total - std_total),
            _pct(total, std_total), price_ref_id, match_status, match_level, candidate_count,
            data_issue, CREATOR)


def p01_items():
    """P01 明细 17 行＝表三甲 12＋表三乙 5；已匹配 12（三级 10／二级 2）＋未匹配 5。

    逐项对齐设计：s09 17 行分页、s10 单价最低 0.5／最高 99.5、s11 光缆 3 行＋matchedName 接续盒 4 行、
    s12 TABLE_3A=12 与 quotaCode=IT04-DE-001 唯一、s14 未匹配 5 行（2×单位不一致＋1×数量缺失＋2×三级无命中）、
    s15 totalRows=17/level2Rows=2/excludedRows=0、s16 四候选行与未匹配行。
    """
    rows = []
    add = rows.append
    m, u = "MATCHED", "UNMATCHED"
    add(_item(1, "TABLE_3A", "IT04-DE-001", "IT04-光缆_接续盒_12芯", 2, 12.5, CAND_NAME, 10.0,
              m, "L3", None, "IT04-PR-001", 4))
    add(_item(2, "TABLE_3A", "IT04-DE-002", "IT04-光缆_终端盒_24芯", 2, 12.5,
              "大类A A1 IT04-终端盒_24芯", 10.0, m, "L3", None, "IT04-PR-005", 1))
    add(_item(3, "TABLE_3A", "IT04-DE-003", "IT04-光缆_引入架", 2, 12.5,
              "大类A A1 IT04-引入架", 10.0, m, "L3", None, "IT04-PR-006", 1))
    for seq, name in ((4, "接续盒_24芯"), (5, "接续盒_48芯"), (6, "接续盒_72芯")):
        add(_item(seq, "TABLE_3A", "IT04-DE-%03d" % seq, "IT04-铁附件_%s" % name, 2, 12.5,
                  "大类B B1 IT04-%s" % name, 10.0, m, "L3", None, "IT04-PR-%03d" % (seq + 10), 1))
    add(_item(7, "TABLE_3A", "IT04-DE-007", "IT04-单价最低行", 2, 0.5,
              "大类B B1 IT04-螺栓_M12", 4.0, m, "L3", None, "IT04-PR-020", 1))
    add(_item(8, "TABLE_3A", "IT04-DE-008", "IT04-单价最高行", 2, 99.5,
              "大类B B1 IT04-角钢_L50", 100.0, m, "L3", None, "IT04-PR-021", 1))
    for seq in (9, 10):
        add(_item(seq, "TABLE_3A", "IT04-DE-%03d" % seq, "IT04-通用材料_%03d" % seq, 2, 12.5,
                  "大类C C1 IT04-通用规格_%03d" % seq, 10.0, m, "L3", None,
                  "IT04-PR-%03d" % (seq + 20), 1))
    for seq in (11, 12):          # 二级降级 2 行（matched_name＝大类+小类，无规格段）
        add(_item(seq, "TABLE_3A", "IT04-DE-%03d" % seq, "IT04-二级匹配_%03d" % seq, 2, 12.5,
                  "大类D D1", 10.0, m, "L2", "按二级名称匹配", "IT04-PR-%03d" % (seq + 30), 1))
    add(_item(13, "TABLE_3B", "IT04-DE-013", "IT04-未匹配_单位不一致_A", 2, 12.5, None, None,
              u, "NONE", "单位不一致", None, 0, unit="米", std_unit=None))
    add(_item(14, "TABLE_3B", "IT04-DE-014", "IT04-未匹配_单位不一致_B", 2, 12.5, None, None,
              u, "NONE", "单位不一致", None, 0, unit="套", std_unit=None))
    # 15 行 data_issue 用带全角逗号的「数量缺失，无法计算」：unmatched.do 的 reason 由 data_issue 反推，
    # 判定串带逗号（契约表.md:839、SwMaterialAppService.java:712-723、常量 :130），用表结构.md:481
    # 注释里的无逗号写法会掉进兜底分支；data_issue 为 VARCHAR(300) 自由文本（非 ENUM），注释与代码不一致已登缺陷。
    add(_item(15, "TABLE_3B", "IT04-DE-015", "IT04-未匹配_数量缺失", None, 12.5, None, None,
              u, "NONE", "数量缺失，无法计算", None, 0, std_unit=None))
    add(_item(16, "TABLE_3B", "IT04-DE-016", "IT04-未匹配_三级无命中_A", 2, 12.5, None, None,
              u, "NONE", None, None, 0, std_unit=None))
    add(_item(17, "TABLE_3B", "IT04-DE-017", "IT04-未匹配_三级无命中_B", 2, 12.5, None, None,
              u, "NONE", None, None, 0, std_unit=None))
    return rows


def p05_items():
    """P05 明细 130 行（跨过 pageSize 上限 100，用于分页与总数口径）。"""
    rows = []
    for i in range(1, 131):
        rows.append(_item(i, "TABLE_3A" if i % 2 else "TABLE_3B", "IT04-DE5-%03d" % i,
                          "IT04-P05-材料-%03d" % i, 1, 1.0,
                          "大类C C1 IT04-P05-规格-%03d" % i if i % 2 else None,
                          1.0 if i % 2 else None,
                          "MATCHED" if i % 2 else "UNMATCHED",
                          "L3" if i % 2 else "NONE",
                          None if i % 2 else "三级名称在价格库中无命中",
                          "IT04-PR-%03d" % i if i % 2 else None, 1,
                          project="P05"))
    return rows


def price_rows(total=130):
    """价格库 130 行：大类A/A1 恰 25 行（i=5..29，s19-c1＝25）；materialName 含「接续盒」6 行（i=1..6，s19-c2＝6）；
    i=1..4 独占 (大类E, E9) 组合＝candidates.do 按 categoryL1/L2 回查恰 4 行（契约表 API-m04-12＝
    SwMaterialAppService.java:498-499，s16-c1 四候选）；materialCode＝IT04-0001…（s19-c3 唯一键单行）。"""
    rows = []
    for i in range(1, total + 1):
        if i <= 4:
            l1, l2, spec = "大类E", "E9", "IT04-接续盒_12芯"
        elif i <= 6:
            l1, l2, spec = "大类A", "A1", "IT04-接续盒_%d芯" % (24 * (i - 4))
        elif i <= 29:
            l1, l2, spec = "大类A", "A1", "IT04-通用规格_%03d" % i
        else:
            l1 = "大类" + "BCD"[(i // 4) % 3]
            l2 = "%s%d" % (l1[2], (i % 4) + 1)
            spec = "IT04-规格_%03d" % i
        rows.append(("IT04-PR-%03d" % i, "IT04-%04d" % i, l1, l2, spec,
                     "%s %s %s" % (l1, l2, spec), ("个", "套", "米", "条")[(i - 1) % 4],
                     round(5.0 + i * 0.5, 4), "TAX_IN", "DEVICE_PRICE", CREATOR))
    return rows


def quota_items(project, n):
    """定额条目 n 行（表三甲 12／表三乙 5 之类分布由 n 决定），四列金额有值＝不被 run.do 过滤掉。"""
    rows = []
    for i in range(1, n + 1):
        rows.append(("IT04-QT-%s-%03d" % (project, i), PID[project],
                     "TABLE_3A" if i <= 12 else "TABLE_3B", "IT04-DE-%03d" % i,
                     "IT04-定额条目_%s_%03d" % (project, i), "个", 2, 25.0, 5.0, 10.0, 10.0, 25.0,
                     i, CREATOR))
    return rows


class M04Data:
    """数据面构造＋还原（teardown 由 ds 夹具的 yield 之后执行）。"""

    def __init__(self, db):
        self.db = db

    # ---------- 记号解析 ----------
    def pid(self, sym):
        return PID.get(sym, sym)

    def sym(self, name):
        kind, val = SYM_NAME[name]
        return val

    def resolve(self, value):
        """设计参数值 → 环境真值（只替换记号，不改业务取值）。"""
        if not isinstance(value, str):
            return value
        if value in SYM_NAME:
            return self.sym(value)
        return PID.get(value, value)

    def resolve_body(self, body):
        return {k: self.resolve(v) for k, v in (body or {}).items()}

    # ---------- 读数（独立基准用）----------
    def count_items(self, project_sym):
        rows = query(self.db, "SELECT COUNT(*) AS n FROM t_sw_material_item WHERE project_id=%s",
                     (self.pid(project_sym),), intent="m04 库侧明细行数（独立基准）")
        return rows[0]["n"]

    def count_price(self, where=None, params=()):
        sql = "SELECT COUNT(*) AS n FROM t_sw_material_price_ref"
        if where:
            sql += " WHERE " + where
        rows = query(self.db, sql, params, intent="m04 库侧价格库行数（独立基准）")
        return rows[0]["n"]

    def price_row(self, price_id):
        rows = query(self.db, "SELECT * FROM t_sw_material_price_ref WHERE id=%s", (price_id,),
                     intent="m04 库侧价格库行（独立基准）")
        return rows[0] if rows else None

    def price_group_count(self, price_id):
        """候选组独立基准：库侧现取与 price_id 同 categoryL1／categoryL2 的价格库行数。

        接口测试设计 m04-s16/s19 的候选口径＝按选中价格库记录的 categoryL1／categoryL2 回查
        （SwMaterialAppService.java:498-499、LocalMaterialPriceProvider.java:129-138），
        所以候选数、分页第 1 组行数一律库侧现取，不写死设计推演出来的 4／25。
        """
        row = self.price_row(price_id)
        if row is None:
            pytest.fail(f"价格库种子行 {price_id} 不在库（前置需 ds.setup_price(130)）")
        return self.count_price("category_l1=%s AND category_l2=%s",
                                (row["category_l1"], row["category_l2"]))

    def item_row(self, item_id):
        rows = query(self.db, "SELECT * FROM t_sw_material_item WHERE id=%s", (item_id,),
                     intent="m04 库侧明细行（独立基准）")
        return rows[0] if rows else None

    # ---------- 造数 ----------
    def _reset_items(self, project_sym):
        execute(self.db, "DELETE FROM t_sw_material_item WHERE project_id=%s",
                (self.pid(project_sym),), intent="m04 前置清扫（仅本工程 IT04- 明细）")

    def setup_detail(self, project_sym, rows=None):
        """直插明细数据面（读侧场景前置）。"""
        rows = p01_items() if rows is None and project_sym == "P01" else (
            p05_items() if rows is None and project_sym == "P05" else rows)
        self._reset_items(project_sym)
        sql = "INSERT INTO t_sw_material_item (%s) VALUES (%s)" % (
            ITEM_COLS, ", ".join(["%s"] * len(ITEM_COLS.split(","))))
        for r in rows:
            execute(self.db, sql, r, intent="m04 造数：落 t_sw_material_item 数据面")

    def setup_price(self, total=130):
        execute(self.db, "DELETE FROM t_sw_material_price_ref WHERE id LIKE 'IT04-%%'", (),
                intent="m04 前置清扫（仅 IT04- 价格库行）")
        sql = "INSERT INTO t_sw_material_price_ref (%s) VALUES (%s)" % (
            PRICE_COLS, ", ".join(["%s"] * len(PRICE_COLS.split(","))))
        for r in price_rows(total):
            execute(self.db, sql, r, intent="m04 造数：落 t_sw_material_price_ref 数据面")

    def setup_project(self, project_sym):
        execute(self.db, "DELETE FROM t_sw_project WHERE id=%s", (self.pid(project_sym),),
                intent="m04 前置清扫（仅本 IT04- 工程）")
        sql = "INSERT INTO t_sw_project (%s) VALUES (%s)" % (
            PROJECT_COLS, ", ".join(["%s"] * len(PROJECT_COLS.split(","))))
        execute(self.db, sql, (self.pid(project_sym), "IT04-BATCH-001", "IT04-BATCH-001",
                               "IT04-接口测试工程-" + project_sym, "IT04/fixture/" + project_sym,
                               "110kV", "BUDGET", 1, "DONE", 100, CREATOR),
                intent="m04 造数：落 t_sw_project（run.do 需工程存在）")

    def setup_quota(self, project_sym, n):
        execute(self.db, "DELETE FROM t_sw_quota_item WHERE project_id=%s",
                (self.pid(project_sym),), intent="m04 前置清扫（仅本工程 IT04- 定额行）")
        sql = "INSERT INTO t_sw_quota_item (%s) VALUES (%s)" % (
            QUOTA_COLS, ", ".join(["%s"] * len(QUOTA_COLS.split(","))))
        for r in quota_items(project_sym, n):
            execute(self.db, sql, r, intent="m04 造数：落 t_sw_quota_item（run.do 识别输入）")

    def setup_run(self, project_sym, n):
        """写侧场景前置：工程＋定额条目，明细交给被测 run.do 自己落。"""
        self.setup_project(project_sym)
        self._reset_items(project_sym)
        self.setup_quota(project_sym, n)

    # ---------- 还原 ----------
    def cleanup(self):
        """按 IT04- 前缀还原本模块造出的全部行（不碰非本前缀业务数据）。"""
        execute(self.db, "DELETE FROM t_sw_material_item WHERE project_id LIKE 'IT04-%%'", (),
                intent="m04 还原：清理本模块造的明细")
        execute(self.db, "DELETE FROM t_sw_quota_item WHERE project_id LIKE 'IT04-%%'", (),
                intent="m04 还原：清理本模块造的定额条目")
        execute(self.db, "DELETE FROM t_sw_material_price_ref WHERE id LIKE 'IT04-%%'", (),
                intent="m04 还原：清理本模块造的价格库行")
        execute(self.db, "DELETE FROM t_sw_project WHERE id LIKE 'IT04-%%'", (),
                intent="m04 还原：清理本模块造的工程")


@pytest.fixture(scope="module")
def ds(db):
    """模块级数据面入口：用例自行 setup_*，模块结束统一 cleanup（写库必还原）。"""
    data = M04Data(db)
    yield data
    data.cleanup()
