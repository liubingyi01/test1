# m03 标准作业条目匹配 — 模块说明页

- 接口测试设计正本：`docs/itest/itestcases/_gen/m03.json`（12 场景 78 用例）＋渲染页组 `docs/itest/itestcases/m03_标准作业条目匹配/`。
- 契约基线：`docs/itest/上游材料/接口清单.md`＋`字段级参数契约表.md`（@5e0fb57）；表结构 `docs/itest/上游材料/表结构.md`。
- 端点路径与固定文案唯一来源＝`api_m03.py`（禁在测试文件里现拼路径）；库内读数与基准唯一来源＝`db_m03.py`（全部 SELECT，写路径只有 `/matchjob/run.do`）。
- 业务实值一律运行期注入：`BWTEST_PROJECT_ID`／`BWTEST_QUOTA_CODE`／`BWTEST_JOB_CODE`／`BWTEST_JOB_ID`／`BWTEST_PROJECT_ID_OTHER`／`BWTEST_PROJECT_ID_BIG`；缺项逐条 skip 记因（缺陷 `docs/itest/bug/LARI-4-8mod/test-m03-02.md`）。
- 执行口径：`cd docs/itest/itestcode && python -X utf8 -m pytest -m m03 -q --junitxml=<归档目录>/junit_m03.xml`（归档目录不由本模块写，见交付单）。

## 场景索引（一场景一行）

| 场景 | 接口 | 用例数 | 脚本 | 函数名 | 数据数 |
| --- | --- | --- | --- | --- | --- |
| m03-s01 匹配重算主链路（mode 等价类＋projectId 三类违例） | API-m03-07 `/matchjob/run.do` | 7 | `test_m03-s01-summary_run.py` | `test_m03_s01_run` | 7 |
| m03-s02 匹配结果分页与排序白名单（pageOffset/pageSize 夹逼＋排序违例） | API-m03-08 `/matchjob/match/load.do` | 7 | `test_m03-s02-misc.py` | `test_m03_s02_match_load` | 7 |
| m03-s03 匹配结果条件过滤与码表外取值（白名单 if 拼接） | API-m03-08 `/matchjob/match/load.do` | 9 | `test_m03-s03-misc.py` | `test_m03_s03_match_load_filters` | 9 |
| m03-s04 匹配结果查询区字典初始化（两组下拉逐项） | API-m03-09 `/matchjob/match/index.do` | 3 | `test_m03-s04-misc.py` | `test_m03_s04_match_index` | 3 |
| m03-s05 未匹配条目清单（不分页全量＋sourceType 空串语义） | API-m03-10 `/matchjob/match/unmatched.do` | 7 | `test_m03-s05-misc.py` | `test_m03_s05_unmatched` | 7 |
| m03-s06 候选标准作业条目查看（两条取数路径＋selected 判定） | API-m03-11 `/matchjob/match/candidates.do` | 6 | `test_m03-s06-misc.py` | `test_m03_s06_candidates` | 6 |
| m03-s07 匹配汇总计数七项自洽与跨接口对账 | API-m03-12 `/matchjob/summary.do` | 6 | `test_m03-s07-misc.py` | `test_m03_s07_summary` | 6 |
| m03-s08 标准作业条目分页核对（只读条目库＋排序白名单） | API-m03-19 `/matchjob/stdJob/load.do` | 11 | `test_m03-s08-misc.py` | `test_m03_s08_stdjob_load` | 11 |
| m03-s09 重算幂等、工程隔离与落库守恒（BR-008） | API-m03-07 `/matchjob/run.do` | 5 | `test_m03-s09-misc.py` | `test_m03_s09_run_idempotent` | 5 |
| m03-s10 匹配结果写入口拒绝族（六个写端点固定文案） | API-m03-01…06 `/matchjob/{add,save,delete,deleteBatch,edit,update}.do` | 7 | `test_m03-s10-add.py` | `test_m03_s10_match_write_rejected` | 7 |
| m03-s11 标准作业条目写入口拒绝族（三库同步维护，业务侧无写路径） | API-m03-13…18 `/matchjob/stdJob/{add,save,delete,deleteBatch,edit,update}.do` | 7 | `test_m03-s11-add.py` | `test_m03_s11_stdjob_write_rejected` | 7 |
| m03-s12 标准作业条目查询区初始化（空字典与匹配页字典对照） | API-m03-20 `/matchjob/stdJob/index.do`（对照 API-m03-09） | 3 | `test_m03-s12-index.py` | `test_m03_s12_stdjob_index_empty_dic` | 3 |
| 合计 | 20 端点 | 78 | 12 个脚本文件 | — | 78 |

- 数据数＝脚本内 `CASES` 参数化行数＝设计件 `scenes[].cases[]` 行数（一参数化行＝一条用例，nodeid 尾缀 `cKK` 与设计用例号 `m03-sNN-cKK` 逐行对齐）。
- 写库还原：只有 s01／s09 触达 `t_sw_job_match`（`/matchjob/run.do` 先删后插且幂等），逐用例 `finally: restore_match()`＋会话收尾 `match_converge`；其余 10 个脚本声明 `READ_ONLY = True`。
