# m04 装置性材料匹配 — 脚本说明页（一场景一行）

- 设计正本＝`docs/itest/itestcases/_gen/m04.json`（场景 20／用例 76），设计页组＝`docs/itest/itestcases/m04_装置性材料匹配/`（25 页，`render.py --check` 九闸读数见交付评论）。
- 接口测试设计基线（契约取证基线 commit）＝`5e0fb579a1bece1d1638d5705c8ff75cc159e681`；交付分支＝`itest/LARI-4-8mod`。
- 接口范围＝`API-m04-01…20`（20 个端点，全部 `POST`，参数按契约分「JSON 体」与「query 通道」两类，query 通道场景发空体＋路径带 query）。
- marker＝`m04`（已登记 `docs/itest/itestcode/pytest.ini`），模块可单跑：`python -X utf8 -m pytest -m m04 -q`。
- 「数据数」列＝该场景参数化数据条数＝脚本内 `CASES` 行数＝`_gen/m04.json#<sid>.cases[]` 条数（逐行镜像，取值照抄设计原值，禁扫目录凑用例）。

| 场景 | 接口 | 用例数 | 脚本 | 函数名 | 数据数 |
| --- | --- | --- | --- | --- | --- |
| m04-s01 工程全量重算识别与匹配（mode=ALL） | API-m04-07（POST `/material/run.do`） | 3 | `test_m04-s01-run.py` | `test_m04_s01_run` | 3 |
| m04-s02 重算模式分支与非法值归一 | API-m04-07（POST `/material/run.do`） | 3 | `test_m04-s02-run.py` | `test_m04_s02_run_modes` | 3 |
| m04-s03 重复重算幂等与无明细时 MATCH | API-m04-07（POST `/material/run.do`）＋API-m04-08 | 2 | `test_m04-s03-run_load.py` | `test_m04_s03_run_then_load` | 2 |
| m04-s04 价格库无可用数据时整体回滚 | API-m04-07（POST `/material/run.do`） | 2 | `test_m04-s04-run.py` | `test_m04_s04_price_unavailable_rollback` | 2 |
| m04-s05 材料明细单行写入口只读拒绝 | API-m04-01／02／03（POST `/material/add.do`、`/material/save.do`、`/material/delete.do`） | 3 | `test_m04-s05-add_save_delete.py` | `test_m04_s05_write_entries_readonly_rejected` | 3 |
| m04-s06 材料明细批量与编辑写入口只读拒绝 | API-m04-04／05／06（POST `/material/deleteBatch.do`、`/material/edit.do`、`/material/update.do`） | 3 | `test_m04-s06-deleteBatch_edit_update.py` | `test_m04_s06_batch_edit_update_readonly_rejected` | 3 |
| m04-s07 价格库写入口只读拒绝 | API-m04-13／14／15（POST `/material/price/add.do`、`/material/price/save.do`、`/material/price/delete.do`） | 3 | `test_m04-s07-add_save_delete.py` | `test_m04_s07_price_write_entries_readonly_rejected` | 3 |
| m04-s08 价格库批量与编辑写入口只读拒绝 | API-m04-16／17／18（POST `/material/price/deleteBatch.do`、`/material/price/edit.do`、`/material/price/update.do`） | 3 | `test_m04-s08-deleteBatch_edit_update.py` | `test_m04_s08_price_batch_edit_update_readonly_rejected` | 3 |
| m04-s09 明细分页折算与 pageSize 钳制 | API-m04-08（POST `/material/item/load.do`） | 4 | `test_m04-s09-load.py` | `test_m04_s09_load_page` | 4 |
| m04-s10 排序字段白名单与方向校验 | API-m04-08（POST `/material/item/load.do`） | 4 | `test_m04-s10-load.py` | `test_m04_s10_load_sort` | 4 |
| m04-s11 明细条件筛选与 VO 投影字段面 | API-m04-08（POST `/material/item/load.do`） | 6 | `test_m04-s11-load.py` | `test_m04_s11_load_filter` | 6 |
| m04-s12 来源表与匹配级别筛选及主键定位 | API-m04-08（POST `/material/item/load.do`） | 5 | `test_m04-s12-load.py` | `test_m04_s12_load_exact` | 5 |
| m04-s13 明细页字典初始化与可空入参 | API-m04-09（POST `/material/item/index.do`） | 4 | `test_m04-s13-index.py` | `test_m04_s13_index_dic_items` | 4 |
| m04-s14 未匹配清单三值理由与不估价口径 | API-m04-10（POST `/material/item/unmatched.do`） | 4 | `test_m04-s14-unmatched.py` | `test_m04_s14_unmatched_list` | 4 |
| m04-s15 匹配汇总统计与金额对账 | API-m04-11（POST `/material/summary.do`） | 4 | `test_m04-s15-summary.py` | `test_m04_s15_summary` | 4 |
| m04-s16 候选价格集合与 selected 标记 | API-m04-12（POST `/material/item/candidates.do`，query 通道） | 4 | `test_m04-s16-candidates.py` | `test_m04_s16_candidates` | 4 |
| m04-s17 价格库分页缺省、上限与页码归一 | API-m04-19（POST `/material/price/load.do`） | 6 | `test_m04-s17-load.py` | `test_m04_s17_load_paging` | 6 |
| m04-s18 价格库排序白名单与方向校验 | API-m04-19（POST `/material/price/load.do`） | 5 | `test_m04-s18-load.py` | `test_m04_s18_sort` | 5 |
| m04-s19 价格库条件筛选与响应字段面 | API-m04-19（POST `/material/price/load.do`） | 6 | `test_m04-s19-load.py` | `test_m04_s19_filters` | 6 |
| m04-s20 价格库页初始化的空字典装配 | API-m04-20（POST `/material/price/index.do`） | 2 | `test_m04-s20-index.py` | `test_m04_s20_price_index_dics` | 2 |

合计：20 场景／76 用例／76 条参数化数据＝20 个接口测试文件＋1 个模块私夹具 `conftest.py`。脚本静态自检＝`script_lint` 五红线：`LINT 文件数=20 PASS=20 FAIL=0 WARN=0`；`py_compile` 21 个文件 exit=0。

## 造数与还原（`conftest.py`）

- 数据面唯一入口＝模块私夹具 `ds`（`M04Data`）：`setup_run`（写侧＝工程＋定额条目，明细由被测 `run.do` 自己落）、`setup_detail`（读侧＝直插 `t_sw_material_item`）、`setup_price`（价格库 130 行种子）、`setup_project`／`setup_quota`。
- 前缀纪律＝本模块写入的每一行 `id`／`project_id`／`material_code` 均以 `IT04-` 开头；`ds` 夹具 yield 之后 `cleanup()` 只按 `IT04-%` 前缀删除，绝不碰非本前缀业务行。写库用例（s01–s04、s04 的价格库清空/恢复）在 `finally` 里恢复种子＝写库必还原。
- 数值断言一律配独立基准：设计常量（`EXPECT_*`）与库侧现取读数（`common.db.query(..., intent="…（独立基准）")`、`ds.count_items`／`ds.count_price`／`ds.price_group_count`）双侧比对，禁拿被测响应自算期望。
- 设计记号→真值（`PID`／`SYM_NAME`，`ds.resolve_body` 一次替换）：`P01…P05`→`IT04-P0N`；`<明细id>`＝`IT04-P01-001`（MATCHED、`price_ref_id=IT04-PR-001`）；`<未匹配明细id>`＝`IT04-P01-013`（`price_ref_id IS NULL`）；`<价格库id>`＝`IT04-PR-005`；`<200 个 a 组成的串>`＝200 个 `a`。
- 数据面对齐要点：P01 明细 17 行＝表三甲 12＋表三乙 5、MATCHED 12（三级 10／二级 2）＋UNMATCHED 5；P05 明细 130 行（跨 `pageSize` 上限）；价格库 130 行中 `大类E/E9` 独占 4 行＝candidates 的候选组（口径＝按选中价格库记录的 `categoryL1`/`categoryL2` 回查，`SwMaterialAppService.java:498-499`），`大类A/A1` 恰 25 行，`material_name` 含「接续盒」6 行。

## 已知偏差与记因（均已登缺陷，状态行由接口测试管家改写）

- 读侧场景（s09–s16）「前置」原文写「造 `t_sw_quota_item` 后重算落库」，本轮改为**直插结果表**：造数口径正本 `docs/itest/测试文档/测试数据构建.md` 不在盘，无法按正本构造输入 → 记因＝`docs/itest/bug/LARI-4-8mod/test-m04-01.md`。派生列（`total_price`/`std_total_price`/`price_diff`/`price_diff_pct`）按 `表结构.md:476`、`:505` 口径算，不手填。
- m04-s04 需把价格库整表清空才能触发「设备材料价格库不可用」：用例先探 `SELECT COUNT(*) FROM t_sw_material_price_ref WHERE id NOT LIKE 'IT04-%'`，库内存在非 `IT04-` 业务行＝清空必越界碰业务数据 → 逐条 `pytest.skip` 记因（同一缺陷件），不删业务行、不弱化断言。
- `unmatched.do` 的 `reason` 由 `data_issue` 反推，代码判定串带全角逗号「数量缺失，无法计算」（`契约表.md:839`、`SwMaterialAppService.java:712-723`/`:130`），而 `表结构.md:481` 列注释写无逗号写法 → 种子按代码串落库（`conftest.py` 内有取证注释），口径歧义已登 `docs/itest/bug/LARI-4-8mod/require-m04-01.md` 待裁决。
- 已知执行期风险（非脚本缺陷，实跑时先复核）：① `candidates.do` 取数经缓存 `sw:matprice:all`（TTL 1h），直插价格库后可能读到旧快照；② 本模块无一条用例做整批 skip，skip 只允许逐条出现并带记因。

## 执行状态（本轮）

- 本轮＝脚本腿交付＋静态机检，**无真实执行输出**：`docs/itest/itestcode/config.py` 仍有未填占位符（`BASE_URL`/`DB_*`/`USER`/`PASSWORD`/`PROBE_PATH`/`TABLE_PREFIX` 等 9 项），取值正本 `docs/itest/测试文档/全局数据.md` 不在盘；托管环境入口 `itest_env_run.py --env test1 --env test1-redis` 起不来（`~/.config/itest/test1.env` 缺失＝exit 9），故从未起过服务、无 `ENV-CLEAN` 读数。缺项与实测原文＝`docs/itest/bug/LARI-4-8mod/test-m04-02.md`，等 LARI-12 第 1–6 项人工回执。
- 有凭据后的唯一执行口径（禁裸 `java -jar`、禁裸 `pytest` 起服务）：
  `python -X utf8 <skill>/scripts/itest_env_run.py --env test1 --env test1-redis --out-env BWTEST_BASE_URL -- python -X utf8 -m pytest -m m04 -q --collect-only` → 再换真实执行并落 junit。
- junit 汇总（P/S/F）与套件根 `docs/itest/itestcode/README.md` 模块索引由脚本批次单收口时按真实读数刷新，本说明页不代填。
