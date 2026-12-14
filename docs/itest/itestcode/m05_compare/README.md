# m05 作业对比分析 — 接口测试脚本（API-m05-01…20）

设计正本＝`docs/itest/itestcases/_gen/m05.json`（11 场景 61 用例），页组＝`docs/itest/itestcases/m05_作业对比分析/`；
脚本文件名逐一镜像设计页骨架名（`render.py --skeleton` 读出的 scene-page stem）。标记 `m05` 已注册于 `../pytest.ini`。

## 五类输入对账（如实登记，不称「五类齐备」）

| 输入 | 落点 | 状态 |
| --- | --- | --- |
| 接口清单 | `docs/itest/上游材料/接口清单.md` §m05 @5e0fb57 | 在盘（只读取证） |
| 字段级参数契约表 | `docs/itest/上游材料/字段级参数契约表.md` §m05 @5e0fb57 | 在盘（只读取证） |
| 表结构 | `docs/itest/上游材料/表结构.md` §m05 @5e0fb57 | 在盘（裸 SQL 表/列名唯一正本） |
| 需求依据 | LARI-5 需求项 05（UC-001…004、R1-2）@5e0fb57 | 在盘 |
| 测试策略页签 | 目录不可达（diag=dir-missing） | **缺**＝缺陷 `docs/itest/bug/LARI-4-8mod/test-m05-01.md`（`render.py --check` 策略对账腿 FAIL 同源，已在收口评论点名） |

## 场景清单（场景｜接口｜用例数｜脚本｜函数名｜数据行数）

数据行数＝parametrize 行数（与 `cases[]` 镜像，红线④；未参数化＝0，函数体即单例）。

| 场景 | 接口 | 用例数 | 脚本 | 函数名 | 数据数 |
| --- | --- | --- | --- | --- | --- |
| m05-s01 明细写三端点恒拒绝 | API-m05-01/02/03 | 7 | test_m05-s01-add_save_delete.py | test_detail_write_endpoints_reject / test_detail_add_empty_body_http400 | 6+1 |
| m05-s02 汇总写三端点恒拒绝 | API-m05-13/14/15 | 7 | test_m05-s02-add_save_delete.py | test_summary_write_endpoints_reject / test_summary_add_empty_body_http400 | 6+1 |
| m05-s03 重算 SUCCESS 与阈值生效 | API-m05-07 | 5 | test_m05-s03-run.py | test_run_success / test_run_business_errors / test_run_negative_threshold_fallback | 2+2+1 |
| m05-s04 无匹配作业 EMPTY 空态 | API-m05-07 | 2 | test_m05-s04-run.py | test_run_empty_status / test_run_empty_twice_no_accumulate | 0（平铺函数） |
| m05-s05 明细分页过滤/钳制/排序 | API-m05-08 | 13 | test_m05-s05-load.py | test_detail_load_paging / test_detail_load_exact_filters / test_detail_load_like_filters / test_detail_load_sort_reject | 5+4+2+2 |
| m05-s06 明细下拉两组字典 | API-m05-09 | 2 | test_m05-s06-index.py | test_index_dic_items / test_index_no_body_tolerated | 0（平铺函数） |
| m05-s07 差异原因保存九用例 | API-m05-10 | 9 | test_m05-s07-saveReason.py | test_save_reason_success / test_save_reason_version_replay / test_save_reason_rejections | 2+1+6 |
| m05-s08 阈值配置回退默认 | API-m05-11 | 1 | test_m05-s08-threshold.py | test_threshold_default_fallback | 0（平铺函数） |
| m05-s09 超阈值清单门控排序空态 | API-m05-12 | 4 | test_m05-s09-overThreshold.py | test_over_threshold | 4 |
| m05-s10 汇总过滤/钳制/NULL 语义 | API-m05-19 | 9 | test_m05-s10-load.py | test_summary_load_paging / test_summary_load_filters / test_summary_load_sort_reject | 3+4+2 |
| m05-s11 汇总下拉单组字典 | API-m05-20 | 2 | test_m05-s11-index.py | test_summary_index_dic_items / test_summary_index_no_body_tolerated | 0（平铺函数） |

## 数据与前置口径（如实披露）

- **零造数**：m05 唯一写入口＝`/compare/run.do`（契约 §m05-07 先删后插、同源幂等再生）。`conftest.py` 只做探测：
  P-run＝对候选工程真实 run.do 返回 SUCCESS 者；P-empty＝真实返回 EMPTY 者；探测为空＝相关用例 skip 记因（缺前置），
  不伪造工程、不直写业务表。
- **设计固定词替换**：s05-c7/c8/c9、s10-c3/c4/c5 的固定前置词（人工/变调/QC-IT-001/IT对比/已知键值）在库内无该值时
  以同源真实行探测词替换执行（`db_m05.pick_*_token` / `quota_candidates`，已剔除 `%_` 通配符），断言语义不变；
  探测不到＝skip 记因。
- **写场景还原**：s01/s02 恒拒绝＝哨兵前缀 `IT-m05-NOP-` 零写入自证＋模块级清理夹具；s03/s07＝模块尾对 P-run
  重跑 run.do 重建还原（设计 restore 条款）；其余场景只读（`READ_ONLY = True`）。
- **数量/集合断言基准**＝同条件 SQL（`db_m05.py` 裸 SQL 唯一落点，表/列名正本＝表结构.md §m05），禁响应自证（红线③）。

## 运行

`managed` 环境唯一入口：`python -X utf8 <skill>/scripts/itest_env_run.py --env <环境名> --out-env BWTEST_BASE_URL -- python -X utf8 -m pytest m05_compare -m m05`；
裸跑需 `BWTEST_BASE_URL/BWTEST_USERNAME/BWTEST_PASSWORD`（或 BWTEST_TOKEN）＋MySQL 变量（`../config.py` 占位符，缺实值即 RuntimeError 停跑，不伪造凭据）。
本轮执行 lane＝**blocked**（缺 `~/.config/itest/test1.env` 凭据/redis/jar，见收口评论），本目录仅交付设计+脚本+机检，执行结果以真实运行为准、不预填。
