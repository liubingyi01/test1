# m02 工程造价信息提取 — 模块说明页

- 接口测试设计正本：`docs/itest/itestcases/_gen/m02.json`（8 场景 62 用例）＋渲染页组 `docs/itest/itestcases/m02_工程造价信息提取/`。
- 契约基线：`docs/itest/上游材料/接口清单.md`＋`字段级参数契约表.md`（@5e0fb57）；表结构 `docs/itest/上游材料/表结构.md` §m02（`t_sw_quota_item`／`t_sw_proposal_item`，两表均无唯一键）。
- 端点路径与固定文案唯一来源＝`api_m02.py`（禁在测试文件里现拼路径）；库内读数与基准唯一来源＝`db_m02.py`（全部 SELECT，写路径只有 `/extract/run.do`）。
- 包络错误文案字段名＝`msg`（正本 `docs/itest/上游材料/接口清单.md:147`、`:179`；契约表 §m02 各章写作 `message`＝同指该字段）＝断言一律走 `api_m02.msg_of()`。
- 业务实值一律运行期注入：`BWTEST_PROJECT_ID`／`BWTEST_PROJECT_ID_2`／`BWTEST_QUOTA_CODE`／`BWTEST_ITEM_KEYWORD`／`BWTEST_WORK_ITEM`／`BWTEST_SOURCE_FILE_ID`；缺项先取库内真值、库内也无＝逐条 skip 记因（缺陷 `docs/itest/bug/LARI-4-8mod/test-m03-02.md`）。
- 执行口径：`cd docs/itest/itestcode && python -X utf8 -m pytest -m m02 -q --junitxml=<归档目录>/junit_m02.xml`（归档目录不由本模块写，见执行单）；本轮真实执行读数缺口＝缺陷 `docs/itest/bug/LARI-4-8mod/test-m02-01.md`。

## 场景索引（一场景一行）

| 场景 | 接口 | 用例数 | 脚本 | 函数名 | 数据数 |
| --- | --- | --- | --- | --- | --- |
| m02-s01 提取重算主链路（mode 等价类＋projectId 三类违例＋未登录） | API-m02-01 `/extract/run.do` | 9 | `test_m02-s01-run.py` | `test_m02_s01_run` | 9 |
| m02-s02 结果概览三计数与比值复算（不存在工程全 0 概览＋工程隔离） | API-m02-02 `/extract/overview.do` | 7 | `test_m02-s02-overview.py` | `test_m02_s02_overview` | 7 |
| m02-s03 定额页初始化（dicItems 仅 sourceTable 一组） | API-m02-05 `/extract/quota/index.do` | 3 | `test_m02-s03-index.py` | `test_m02_s03_quota_index` | 3 |
| m02-s04 定额分页与筛选（pageSize 夹逼＋排序白名单＋四个筛选项对库） | API-m02-06 `/extract/quota/load.do` | 15 | `test_m02-s04-load.py` | `test_m02_s04_quota_load` | 15 |
| m02-s05 工作量分页与筛选（空串跨工程并集＋通配符语义＋keyword 键面） | API-m02-04 `/extract/proposal/load.do` | 12 | `test_m02-s05-load.py` | `test_m02_s05_proposal_load` | 12 |
| m02-s06 工作量页初始化（getDics 恒空列表与定额页对照） | API-m02-03 `/extract/proposal/index.do` | 3 | `test_m02-s06-index.py` | `test_m02_s06_proposal_index` | 3 |
| m02-s07 未取到定额编码清单（不分页全量＋reason 两枚举＋与概览同口径） | API-m02-07 `/extract/quota/unmatchedCode.do`（对照 API-m02-02） | 8 | `test_m02-s07-unmatchedCode_overview.py` | `test_m02_s07_unmatched_code` | 8 |
| m02-s08 提取落库与四个读接口的计数一致性（跨接口对账＋工程隔离＋BR-002 响应面） | API-m02-01／02／06／07 | 5 | `test_m02-s08-run_overview_load.py` | `test_m02_s08_cross_endpoint_counts` | 5 |
| 合计 | 7 端点 | 62 | 8 个脚本文件 | — | 62 |

- 数据数＝脚本内 `CASES` 参数化行数＝设计件 `scenes[].cases[]` 行数（一参数化行＝一条用例，nodeid 尾缀 `cKK` 与设计用例号 `m02-sNN-cKK` 逐行对齐）。
- 写库还原：只有 s01／s08 触达 `t_sw_quota_item`／`t_sw_proposal_item`（`/extract/run.do` 按 project_id 先删后插且幂等），逐用例 `finally: restore_extract()`＋会话收尾 `run_converge`（`conftest.py`）；其余 6 个脚本声明 `READ_ONLY = True`。
- 写接口串行：s01／s08 都对同一工程重算，执行时禁并行分片（同工程并发重算会互踩计数），保持单进程串行。
- 403／500 全模块禁断：7 个端点全部「仅登录态、无接口级权限注解、代码无 403 分支」（契约表 §m02 各接口 auth/err_impl 行）；HTTP 层只允许 401 未登录与 400 Spring 绑定失败两条预期。
- 未覆盖项留痕：API-m02-04／06 的 `id` 入参（`coverage.param[]` 带 reason）与需求 BR-005／BR-006（无对应端点）＝已记因，见设计件 `coverage` 与 `overview.notes` ⑥。
