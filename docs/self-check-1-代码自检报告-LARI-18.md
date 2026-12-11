# 编码自检报告（第 1 轮）— LARI-18 切片S6 对比成果输出

> 本报告为**编码自检**，经 `test-workflow` 步骤 3 产出，随编码产物同在
> `feat/LARI-4-standard-job-compare` 分支。**不是评审报告**，不充当门禁留痕，
> 不带 `[GATE:REVIEW]`。
>
> 被检产物：LARI-18 全部交付物（SQL / 后端 / 前端 / 单测）
> 基线：`feat/LARI-4-standard-job-compare` @ `5b6279b`（含 S1~S5 + LARI-19 + S4 DDL 修复）
> 设计依据：`docs/design/LARI-5/06-对比成果输出-设计.md`（v1，G2 已放行）
> 需求依据：`docs/requirements/LARI-5/06-对比成果输出.md`
> 本切片负责的设计章节：§3.3、§4.1~4.6、§5.1~5.3、§6.1~6.4、§7.1~7.3、§10.2、§11.1
> **不做** 05 的对比计算（只读 `t_sw_compare_detail` / `t_sw_material_item` 结果表），**不新建业务表**

## ★ 重点关注（评注重点项）

> 本节为报告固定首节，须列在评审结果表之前。
> 内容来源：① 本轮产物所依据的评审要点文档中的批注；② 各检查点判定中命中的 ★ 项。
> 本轮未提供针对本切片的独立评审要点文档 —— ★ 项只取 ②，并在下方逐条给出依据。

| 重点等级 | 重点内容 | 产物位置 | 状态 | 人工核验动作 |
|---|---|---|---|---|
| **🔴 ★核心关注点** | **导出第 18 列「差异原因」的正确性（BR-008 / 设计 §5.2.3 表头第 18 列）**。自检中比对交付点矩阵时发现：表头写的是「差异原因」，而实现写入的是 `hitDimensions`（命中维度的字典翻译）——页面可编辑的 `diffReason` 原文**从未进入导出文件**。已改为写 `item.getDiffReason()`，并把「不写命中维度、不走字典、空值按 `—`」三条口径用单测锁死（`verify(dictTexts, never()).dimensionTexts(any)`）。 | `test/src/main/java/com/bw/test/result/support/XlsxResultExporter.java:324`（`appendCompareRows` 第 18 列）；`test/src/test/java/com/bw/test/result/support/XlsxResultExporterCellTest.java:209-218` | ✅ | **请核验**：导出的 xlsx「作业对比汇总表」第 18 列内容是否等于页面「差异原因」列原文；命中维度只应出现在第 2 行筛选说明里，不应出现在数据列。 |
| **🔴 ★核心关注点** | **`docs/sql/` 的校验不能靠 `mvn compile`**（Maven 不读 `docs/sql/`，S4 曾因此把不可执行的 DDL 提交上去）。本切片按父单 `01a26305` 规定的**三判据**逐文件校验（状态机剥 `--` / `#` / `/* */` 注释后按 `;` 切分）：`01-ddl.sql` 390 行 / 12 语句 / 括号不平衡 **0** / 非法 `--` **0** / `CREATE TABLE` 12 == `) COMMENT=` 12；`02-dict.sql` 187 行 / 38 语句 / 0 / 0；`03-init-data.sql` 132 行 / 6 语句 / 0 / 0；**本切片产出** `04-menu.sql` 165 行 / 19 语句 / **0 / 0**，`git diff --numstat HEAD~1 HEAD -- docs/sql/` = **29/0（纯追加，未改他人段落任何一个字节，且 `docs/sql/` 下只出现 `04-menu.sql` 一个文件）**，文件末尾延续既有「无尾换行」状态不变。 | `docs/sql/04-menu.sql`（`sw_result` 一段）；对照 `git diff --numstat HEAD -- docs/sql/04-menu.sql` | ✅ | **请确认**：把「`docs/sql/*.sql` 三判据结论」正式写入 G3 审查清单（S4 的同类缺陷此前靠人工补救，不进清单会复发）。 |
| **🔴 ★特别关注** | **分页口径本切片与 S1~S5 不一致，且不一致的根因是存量缺陷**。前端 `BwTable` 只上送 `pageOffset` + `pageSize`（`web/src/components/system/BwTable/index.vue:289`），**从不送 `beginNum`**；而 S1~S5 的 7 处 AppService 用 `condition.getBeginNum()` 当页码再乘 `pageSize`（如 `SwCompareAppService.java:766-781`），入参恒为 `null` → 归一为页码 1 → 行偏移恒 0 → **这些列表翻到第 2 页仍返回第 1 页**。本切片按 `pageOffset` 优先、`pageNo` 兜底折算行偏移（与 sqlmap `LIMIT #{beginNum},#{pageSize}` 的行偏移语义一致），不受该缺陷影响。**本切片未越界修改他人切片的 7 处代码**。 | 本切片：`SwResultAppService.java:822-860`（`normalizeBeginNum` / `pickPage`）、`SwResult_SqlMap.xml:18-25`；存量：`SwCompareAppService.java:766-781`、`SwCompareSummaryAppService.java:153-168`、`SwMaterialAppService.java:756-771`、`SwJobMatchAppService.java:666-681`、`SwStdJobRefAppService.java:112-127`、`SwExtractAppService.java:523-538`、`SwProjectAppService.java:78-90`（内联在 `loadProjects` 里，非独立方法） | ⚠️ | **请 G3 / PM 裁决**：**(A) 建议**以本切片口径为准，另开修复单统一回改存量 7 处（同属一个口径，改动机械、可一次性验证）；**(B) 或**要求本切片改回与 S1~S5 相同的口径以求一致——但那是把缺陷复制一份。**本项不阻断本切片交付**，但必须在 G3 留痕。 |
| **🔴 ★特别关注** | **异步导出线程取不到 HTTP 会话用户，附件「上传人」回填业务常量 `SwResult-export`**。批量导出超阈值走后台线程，`SessionUtils`/请求上下文不可用；若不回填，`t_base_attach.UPLOADER_ID` 为空会导致下载中心查不到该附件。本切片沿用 S1 的既有处置（`SwAttachmentStore.java:92` 同样以 `ATTACH_TYPE` 常量回填），业务类型常量与 S1 形态一致，**代价是审计上无法回溯「谁发起了这次批量导出」**。 | `test/src/main/java/com/bw/test/result/support/ExportAttachmentStore.java`（`persist` 的 `setUploaderId` 分支 + javadoc）；对照 `test/src/main/java/com/bw/test/submission/support/SwAttachmentStore.java:92` | ⚠️ | **请判定**：**(A) 接受**（与 S1 一致，本期口径）；**(B)** 在提交异步任务前把 `userId` 显式带入任务体再回填——需在 `SwResultAppService` 提交处多传一个参数，改动很小但要同步改设计 §5.2.4 的附件字段口径。 |
| 关注点 | **`bw-dynamic-table-header` 未接入（DP-06-255 ❌）**：设计 §10.2 要求表格支持自定义列配置，但全仓 `t_dync_tb_head` 未建、S1~S5 五个切片**均未接入**该组件。本切片遵循「与既有实现一致」，不单独引入，避免成为唯一持有该表的切片。 | `web/src/views/result/view/index.vue`（`bw-table` 无 `head-code` 绑定）；`docs/sql/01-ddl.sql` 无 `t_dync_tb_head` | ⚠️ | 与 02~05 同批统一补齐（跨切片口径问题），或从设计中删除该项。 |
| 关注点 | **`test/pom.xml` 未显式声明 POI / `bw-excel`（DP-06-253 ⚠️）**：导出用 `SXSSFWorkbook`，靠框架传递依赖编译通过（本轮 `mvn compile` / `test-compile` 全绿可证编译可行），但**依赖版本不由本模块声明**，上游换版本时会被动。 | `test/pom.xml`；`XlsxResultExporter.java`（`org.apache.poi.xssf.streaming.SXSSFWorkbook`） | ⚠️ | 建议显式声明 `poi-ooxml` 或改走 `bw-excel`；若维持现状请在 G3 记录为已知依赖隐患。 |
| 关注点 | **门禁判定顺序与设计 §5.2.3 表格 1~3 行不同（前移）**：设计把「`MANUAL` 且 `projectIds` 为空 → 请至少选择一个工程」列在第 3 行，但按第 1 行先判时该分支**永远不可达**（空勾选会先落到「暂无可导出的已完成工程」）。本实现把「至少选一个」前移到候选收集之前，**放行结果不变、六条文案逐字不变**，只让第 3 条文案真正可达。 | `ExportGateChecker.java:20-31`（类注释写明偏离与理由）、`:92-141`；`ExportGateCheckerTest.java`（对应文案用例） | ✅ | 确认前移可接受；建议同步把设计 §5.2.3 表格行序改为「范围 → 勾选非空 → 候选非空 → 有无对比结果」。 |
| 关注点 | **未知 `exportScope` 不猜语义，落到「暂无可导出的已完成工程」而非「导出范围非法」**：设计 §5.2.3 只定义 `ALL / FILTERED / MANUAL` 三种范围，未定义第四种的文案。实现选择「不猜」→ 候选集为空 → 按无可导出拒绝，并有用例锁死「不会把未知范围静默当成 ALL」。 | `ExportGateChecker.java:186-187`；`ExportGateCheckerTest.java:301` | ⚠️ | 确认该兜底文案可接受；若要求专属文案（如「导出范围非法」），请补设计 §5.2.3 第 4 行。 |

## 一、交付物清单

| # | 类别 | 产物 | 状态 |
|---|---|---|---|
| 1 | SQL | `docs/sql/04-menu.sql` 追加 `sw_result` 一条二级菜单（`PARENT_ID` 指向 S1 的 `sw_root`，`MENU_ORDER=911`）+ 2 条幂等 DELETE；**纯追加 29 行 / 0 行删除** | ✅ |
| 2 | SQL | `01-ddl.sql` / `02-dict.sql` / `03-init-data.sql` **未改动**：设计 §4.4 判定本模块不建表、不新增字典（状态与差异标记字典由 05 已建） | ✅ 符合设计 |
| 3 | 后端 查询层 | `com.bw.biz.result`：`SwResultQueryDaoImpl`、`ISwResultQueryService` + `SwResultQueryServiceImpl`、4 个查询载体 DTO（`ProjectQueryParam` / `CompareQueryParam` / `MaterialQueryParam` / `ExportableProjectRow`）+ `mybatis/sqlmap/result/m/SwResult_SqlMap.xml` | ✅ 新建 |
| 4 | 后端 AppService | `SwResultAppService`（988 行，事务层：`loadCompare` / `loadMaterial` / `initIndex` / `exportableProjects` / `exportBatch` / `exportOne` / `exportProgress`） | ✅ 新建 |
| 5 | 后端 Controller | `SwResultController`（`/result` 下 7 个 `@PostMapping`；5 个 JSON 接口 + 2 个文件流接口） | ✅ 新建 |
| 6 | 后端 支撑 | `ExportGateChecker` / `ExportGateOutcome` / `XlsxResultExporter` / `ResultExporter`(接口) / `ExportFilters` / `ExportDedup` / `ExportProgressHolder` / `ExportTaskExecutor` / `ExportFileStore` / `ExportAttachmentStore` / `ExportDictTexts` / `ExportSheetNotes` / `ExportSubmitOutcome` / `ExportSummary` / `ExportProgressListener` | ✅ 新建（15 个） |
| 7 | 后端 DTO | `ResultCompareQuery/VO`、`ResultMaterialQuery/VO`、`ResultIndexQuery/VO`、`ExportBatchRequest`、`ExportOneRequest`、`ExportProgressQuery/VO`、`ExportableProjectQuery/VO`、`MultiValueTextDeserializer` | ✅ 新建（13 个） |
| 8 | 前端 | `views/result/view/{index.vue(500 行), custom.js(190 行)}`、`api/result.js(128 行)`、`router/asyncRoutes/result.js(26 行)`；`asyncRoutes/index.js` 仅 +3/-1（追加 `import result` 与 `...result`，给前一行补逗号） | ✅ |
| 9 | 单测 | **19 个测试类 / 229 例**（见第三节），变基后全量 `mvn test` 613 例全绿 | ✅ 全绿 |

> 交付物合计 42 个文件 / 7 351 行（不含单测与 SQL）。SQL 只动 `04-menu.sql` 一个槽位，
> 未新建 issue 子目录，未改写他人段落。

## 二、工程无回归证据

```
mvn -s .mvn-settings.xml -pl test -am test -o
  → Tests run: 613, Failures: 0, Errors: 0, Skipped: 0
  → BUILD SUCCESS
```

- 上面这轮是在**变基到 `5b6279b`（LARI-16 打回整改）之后**跑的，因此存量基线已由 378 抬到 384。
- 存量测试：**384 例全部通过**（S1 55 + S2 + S3 + S4 + S5 113 + LARI-19 接线 + LARI-16 整改新增 + 其它），**无回归**。
- 新增测试：**229 例全部通过**（384 + 229 = 613，与逐类计数完全吻合）。
- 回归基线轨迹：S3 199 → S4 265 → S5 378 → LARI-16 整改 384 → **S6 613**。
- `code-checker` P1 包路径 **0 违规**（脚本逐文件核对 `package` 与目录，含 19 个测试类）。
- 调试残留扫描（`System.out` / `printStackTrace` / `console.log` / `debugger`）：**0 命中**
  （7 条命中全部是 javadoc 里的 `XXX` 占位字样，非代码）。

> **构建环境说明（供 G3 复现）**：本机 Maven 默认 `localRepository` 指向不存在的 `D:/repository`，
> 外网与私服均不可达。本次以工作区内镜像仓库离线构建（`-s .mvn-settings.xml` + `-o`）；
> **该文件是本机构建用的临时件，已随提交前的清单 A 删除，不进入提交**。
> 仓库内 `pom.xml` / `application.yml` 均未改动。

## 三、单元测试覆盖清单（19 类 / 229 例）

| 测试类 | 例数 | 覆盖的 DP / 规则 |
|---|---|---|
| `SwResultAppServiceQueryTest` | 24 | §5.2.1/§5.2.2 必填校验与分页口径（`pageOffset` 优先 `pageNo`、页码折算行偏移、页大小夹逼）、筛选值去空白；🔴 未匹配材料行 `matchedName/stdPrice/stdTotalPrice/priceDiff` 四列留空不做 0 兜底；§5.2.6 `index.do` 在 `DONE` 时两个开关同时为真、状态名取字典翻译、五个字典的字段名与前端 prop 逐字一致；字典服务抛异常降级为空清单不 500；§5.2.7 未知任务兜底失败态、有附件才给下载地址 |
| `SwResultAppServiceExportTest` | 26 | 批量/单工程导出全链：门禁六条文案逐字（含 `MANUAL` 空选、全空白 ID 归入「无可导出工程」的源码分支）；异步阈值分流（超阈值出 taskId + 占位进度、未超阈值同步出文件）；参数指纹按 `userId + 排序后工程 ID` 可独立复算；异步任务体异常 → 进度置失败且占位必然释放；进度快照仅完成态给下载地址；附件落库与临时文件 `finally` 删除；空批次仍产出仅含表头的文件 |
| `SwResultControllerTest` | 30 | 7 接口响应形态：5 个 JSON 接口成功态 `code=="0"` + 数据同一对象引用、`IllegalArgumentException` → `code=="1"` 且文案逐字；`request=null` 不 NPE（拆参接口透传 null、不拆参接口出失败态）；2 个文件流接口三态（拒绝→JSON / 任务→JSON / 文件→字节 + `Content-Disposition` + `Content-Length`）；`finally deleteTempFile` 必达（拒绝态与异常态也一样）；`RuntimeException` → 500 + `EXPORT_ERROR` 且不外泄内部原因；响应已提交时只记日志不改写（用计数器探针锁死，删守卫即红）；7 个 `@PostMapping` 全路径与私有常量逐字、文件流接口 `void` 签名 |
| `XlsxResultExporterCellTest` | 5 | 🔴 BR-002 数值列写 `NUMERIC`（不重算、不改判、不格式化）；未匹配材料四列写 `—`；差异标记列取字典中文不写原始编码；**第 18 列写 `diffReason` 原文、不写命中维度翻译、不走字典、空值按 `—`** |
| `XlsxResultExporterTest` | 7 | 两 Sheet 必存在（全工程无数据时仍存在）；18 / 11 列数口径；分节标题 `【工程：XXX】`；`ExportSummary.projectCount` 等于传入工程数；两表全空时置 `emptyContent`（不拒绝、仍生成空表） |
| `XlsxResultExporterOneTest` | 7 | BR-007 两项都勾时 Sheet 顺序固定「作业对比汇总表 → 装置性材料明细」；勾选编码容错（小写、首尾空格仍算已勾选，不静默少出一张表）；只勾一项时只出一张表 |
| `XlsxResultExporterChunkTest` | 6 | 任一筛选项生效即两表都改走分页分块取数（锁死「不允许按表各自选取数路径」）；对比查询返回 `null` / 材料返回空清单时只查一次、不写行；分块读不重复计数 |
| `ExportGateCheckerTest` | 14 | BR-003 双条件（`DONE` **且** 已匹配作业数 > 0）；六条拒绝文案逐字；`null` 勾选清单与空清单同口径；🔴 未知 `exportScope` 不静默当 `ALL`；「系统里没有已完成工程」与「完成了但没算出对比结果」两种全军覆没给不同文案 |
| `ExportFiltersTest` | 15 | 请求 → 查询载体映射；页面默认态映射为空筛选（走全量）；分块行数 5000 的取数上限；四项筛选齐全时中文说明行逐字（固定前缀 + 全角分号 + `=` 连接）；命中维度多值拆分 |
| `ExportDedupTest` | 17 | 同用户 + 同参数指纹的重复提交只放行一个；`rebind` 在用户/哈希缺失时是空操作；顺序敏感口径（排序责任在调用方）；并发下占位不丢；任务结束必然释放 |
| `ExportProgressHolderTest` | 13 | §5.2.4 轮询进度口径：`RUNNING/DONE/FAILED` 状态机、百分比 `done*100/total` 线性、未知 taskId 返回失败态不 NPE、终态才给下载地址、缓存键按 taskId 隔离 |
| `ExportFileStoreTest` | 16 | 落盘目录选择口径（`bwapp.sw.export.temp-dir`，不改 `application.yml`）；文件名口径（单工程含 `_对比成果表_`、无数据带 `_无对比数据`、批量带时间戳）；`quietDelete` 对 null / 不存在 / 目录安全 |
| `ExportAttachmentStoreTest` | 7 | 真实磁盘（`TemporaryFolder`）下 `exists/isFile/length` 分支；附件类型常量 `SwResult-export`；异步取不到用户时回填业务类型常量；写库失败不影响文件已产出的事实 |
| `ExportDictTextsTest` | 6 | BR-008 五个翻译方法的编码→中文（导出单元格里是中文不是编码）；命中维度多值按「、」逐码翻译后拼回；未命中字典返回原文不抛异常；入口是变长参数的 `getString(BaseTemplateRuleEnum, String)` |
| `ExportSubmitOutcomeTest` | 6 | `REJECT / TASK / FILE` 三工厂方法与三个 `isXxx()` 一一对应且互斥；工厂方法不丢文件名与消息 |
| `ExportSummaryTest` | 5 | §3.3 日志口径：明细行数 = 汇总表行数 + 材料表行数；工程数按工程累计不重复计 |
| `ExportTaskExecutorTest` | 6 | 提交/完成/异常三种任务结局都被执行（`CountDownLatch` 等待，不靠 sleep）；空闲时排队数与活跃线程数为 0（监控口径可信） |
| `ExportSheetNotesTest` | 6 | 第 2 行筛选说明单元格：筛选条件中文说明 + 被排除工程清单合并进同一单元格（UC-002 扩展流程） |
| `MultiValueTextDeserializerTest` | 13 | 前端数组 / 逗号串 / 单值 / `null` / 空串 → 后端 `String` → `splitDimensions` 列表，全链路只有一条口径；字段缺省时保持 `null`（导出走全量口径） |

## 四、代码规范检查报告

> ★ 行呈现规则：`**🔴 <规则编号>**`，「问题描述」单元格整体加粗；照常参与严重程度降序。

| 严重程度 | 规则编号 | 问题描述 | 文件:行号 | 状态 |
|---|---|---|---|---|
| — | **P1** | 包路径一致性：`src/main\|test/java` 下每个 `.java` 的 `package` 与目录逐一对应（脚本逐目录核对 42 + 19 个文件） | 全部新增 Java | ✅ 0 违规 |
| — | **N** | 命名规范：类名 UpperCamel、方法/变量 lowerCamel、常量 UPPER_SNAKE、菜单 `sw_result`、附件业务类型 `SwResult-export`；本切片不建表故无 `t_sw_` 新增 | 全部新增文件 | ✅ 0 违规 |
| — | **C** | Controller 约束：继承框架 `BaseController`；7 个接口全部带 `@OperateLog`（5 query + 2 export），方法体只做「参数接收 + 三态结局写出 + 结果包装」，无业务规则；排序净化下沉在事务层 `SwResultAppService.java:228`（`SortParamSanitizer.sanitize` 后才进 `${}`） | `SwResultController.java:79-409` | ✅ |
| — | **L** | 方法注释：所有新增方法（含 19 个测试类的每个 `@Test`）均写业务意图 / 入参出参语义 / 关键边界，非签名复述；前端 `methods` 每个成员均有 JSDoc | 全部新增方法 | ✅ 0 缺失 |
| — | **S** | SQL 安全：`ORDER BY ${sortName} ${sortOrder}` 由白名单净化，非法即失败态；`LIMIT #{beginNum},#{pageSize}` 与全部条件均为 `#{}` 预编译；Java 内无字符串拼接 SQL | `SwResult_SqlMap.xml`（`ORDERBY` / `PAGING_END` 段） | ✅ |
| — | **A** | 架构边界：Controller → AppService → Service → Dao 单向；AppService 不直接触 DAO；导出器/门禁/存储等纯支撑类不依赖 Web 上下文，便于单测 | `SwResultAppService`、`com.bw.biz.result` | ✅ |
| — | **T** | 不重复实现 05：本模块只读 `t_sw_compare_detail` / `t_sw_compare_summary` / `t_sw_material_item` / `t_sw_job_match`，**无差异计算、无写结果表**；对 05/04 的 Service 与表零改动 | `SwResultQueryDaoImpl.java`、`SwResult_SqlMap.xml` | ✅ 符合设计边界 |
| **🔴 ★特别关注** | **A** | **分页口径与 S1~S5 不一致（存量 7 处把 `beginNum` 当页码）**：详见首节第 3 行。本切片按 `pageOffset` 折算行偏移是**正确侧**，存量缺陷另单处置，未越界改他人文件。 | `SwResultAppService.java:822-860`；存量 `SwCompareAppService.java:766-781` 等 7 处 | ⚠️ 需 G3 裁决 |
| 关注点 | **E** | 异常处理：`catch (RuntimeException)` 转 `BwResult.fail`、文件流接口转 500 + `EXPORT_ERROR`，属**有意的**统一失败态（与 S1~S5 同口径）；异常原文进日志、不进响应体（避免外泄内部原因），失败非静默 | `SwResultController.java`（`writeExportError`）、`SwResultAppService`（异步任务体 `catch`） | ✅ 符合既有惯例 |
| 关注点 | **D** | 日志：导出与门禁只记工程 ID / 行数 / 排除清单 / taskId / 耗时，不逐行打印明细（设计 §3.3 明确要求）；异步提交失败、写文件失败走 `LOG.error` 且半成品文件必删 | `SwResultAppService.java`、`XlsxResultExporter.java` | ✅ |
| 关注点 | **G** | 配置：模块自有键 `bwapp.sw.export.temp-dir`（默认 `${java.io.tmpdir}`），与 S1 的 `bwapp.sw.import.temp-dir` 同形态；**未改 `application.yml`**（设计 §4 明令禁止）。类注释已更正一处错误事实：`bwapp.att.pathTemp` 其实在 `bwdevopt/booway/test/application.yml:152` 是有定义的，本模块**有意不复用**该通用临时目录，以免与附件临时件混目录 | `ExportFileStore.java`（类注释 + `@Value`） | ✅ |
| 关注点 | **F** | 资源：`ExportAttachmentStore.persist` 的 `FileInputStream` 原未在 `finally` 关闭 → Windows 下临时文件被句柄占住删不掉；已补 `finally { closeQuietly(in); }` 并新增私有方法（带注释）。`SXSSFWorkbook` 在 `finally` 中 `dispose()` 清理行缓存临时文件 | `ExportAttachmentStore.java`、`XlsxResultExporter.java:135-138` | ✅ 已修 |

## 五、提交前自检清单 A（14 项）

| # | 自检项 | 判定 | 证据 |
|---|---|---|---|
| 0 | 开发拆分闸门 | ✅ | 父单 LARI-9 的 `[DEV-SPLIT]` 评论判定「应拆」；本单 `slice_key=LARI-9:SLICE-6`、stage 5，`blocked_by` LARI-13~17 全部 `done` |
| 1 | 闸门前置（地图） | ✅ | 空仓三计数非全 0 → `HAS_CODE`；`docs/codebase-survey` 由父任务开工时建图，本切片按规程**未重复刷新** |
| 2 | 分支命名合规 | ✅ | 交付到 `feat/LARI-4-standard-job-compare`（设计 §5 指定、全切片共用）；**未另开分支**、未建 `doc/*` |
| 3 | 未触碰受保护分支 | ✅ | 未向 `master` push / merge |
| 4 | 本地编译与包结构 | ✅ | `mvn test-compile` + `mvn test` 通过（变基后 613 例全绿）；`code-checker` P1 0 违规 |
| 5 | 与设计一致 | ✅ | 交付点覆盖矩阵 263 条（✅ 245 / 93.2%，⚠️ 17 / 6.5%，❌ 1 / 0.4%），全量矩阵随交付评论附件交付；8 项偏差登记见第六节 |
| 6 | 边界断言 | ✅ | 空工程 ID / 工程不存在 / 未完成 / 未选工程 / 全空白 ID / 未选内容 / 未知范围 / 无对比结果 / 两表全空 / 字典服务异常 / 异步异常 / 重复提交 / 未知 taskId / 响应已提交 / 非法排序 —— 均有测试 |
| 7 | 提交信息含 issue 编号 | ✅ | 提交信息以 `feat(LARI-18):` 开头 |
| 8 | 无调试残留 | ✅ | `System.out` / `printStackTrace` / `console.log` / `debugger` / 临时开关 / 内网地址：脚本扫描 **0 命中** |
| 9 | 测试覆盖 | ✅ | 新增 229 例全绿；19 个测试文件目录与 `package` 一致 |
| 10 | 文件清单准确 | ✅ | 见第一节；`docs/sql/` 四槽位路径正确（项目级平铺，无 issue 子目录），本切片只追加 `04-menu.sql` 一段 |
| 11 | 回归验证 | ✅ | 存量 384 例全绿（变基后基线）；设计 §11.1 逐行核对见第七节 |
| 12 | 既有调用方兼容 | ✅ | 全部为新增类/新增文件；`asyncRoutes/index.js` 仅 +3/-1；对 01~05 的 Service、表、字典零改动 |
| 13 | 设计第六节已落地 | ✅ | 见第八节字段 / 控件 / 路由逐项核对；表格 / 搜索 / 弹窗 / 表单用 `<bw-table>` / `<bw-search>` / `<bw-popup>` / `<bw-form>`；`el-*` 仅用于页签、按钮、复选框组、进度条、提示与 tooltip（框架未封装这几类，与 S1~S5 同口径）；**未生成任何 `v-permission` 与按钮权限 SQL**（设计「默认否」） |

## 六、与设计逐章核对（偏差登记）

| 设计章节 | 核对结果 | 说明 |
|---|---|---|
| §3.3 技术要点 | ✅ | 分块取数（5000 行/批）、进度缓存键、异步阈值分流、日志口径、两 Sheet 必存在，全部落地并有断言 |
| §4.1~4.3 表与字典 | ✅ 未改动 | 设计判定本模块不建表、不新增字典；实现只读 05/04 结果表，字典复用 05 的 `SW_DIFF_FLAG` / `SW_DIFF_DIMENSION` 与 01 的 `SW_PROCESS_STATUS` |
| §4.4 SQL 产物清单 | ✅ | 只 `04-menu.sql` 一个槽位需要产出，已落地；其余三个槽位未动（不为凑数而改） |
| §4.5~4.6 索引 / 数据量 | ✅ | 无新表故无新索引；导出侧用分块读避免整工程读入内存 |
| §5.1 七个接口 | ✅ | `compare/load.do`、`material/load.do`、`exportBatch.do`、`exportProgress.do`、`exportOne.do`、`index.do`、`exportableProjects.do` 路径逐字一致（用例按反射锁死） |
| §5.2.1~5.2.2 两个查询接口 | ✅ | 入参、筛选、分页、VO 字段逐条实现；未匹配行四列留空不兜底 |
| §5.2.3 门禁六条文案 | ✅ | 逐字一致（「暂无可导出的已完成工程，请先完成处理」「所选工程无对比结果可导出」「请至少选择一个工程」「工程尚未处理完成，暂不可导出」「请至少选择一项导出内容」「工程不存在：」）；顺序前移见**偏差 3** |
| §5.2.4 轮询与异步 | ✅ | 状态机 + 百分比 + 仅完成态给下载地址；`ExportTaskExecutor` 见**偏差 5** |
| §5.2.5 批量/单工程导出 | ✅ | 超阈值异步 / 未超阈值同步；两表全空出空表不拒绝并回文案「本工程无对比数据，已导出空表」 |
| §5.2.6 `index.do` | ✅ | `canExport` / `canViewReport` 门禁开关 + 五个字典；`dicItems` 见**偏差 6** |
| §5.2.7 可导出工程清单 | ✅ | `selectable` 即 BR-003 口径，分页同查询接口 |
| §5.2.3 表头第 18 列 | ✅（自检中修复） | 见首节★第 1 行，DP-06-100 |
| §6.1~6.4 页面 / 路由 / 菜单 | ✅ | 见第八节 |
| §7.1~7.3 类与方法 | ✅ | 37 个后端 Java 类全部新建（`com.bw.test.result` 30 + `com.bw.biz.result` 7）+ 1 个 sqlmap；`SwResultAppService` 7 个公开方法签名与设计一致 |
| §10.2 组件集成 | ⚠️ | `bw-dict`（5 字典，走 `SourceTemplateProvider`）✅、`bw-log`（`@OperateLog`）✅、`bw-excel` 未用（见**偏差 4**）、`bw-dynamic-table-header` 未接（见**偏差 7**） |
| §11.1 回归影响 | ✅ | 见第七节 |

### 偏差登记（8 项，均已给出理由与建议）

1. **导出第 18 列写 `diffReason`（原实现写命中维度翻译）—— 自检中修复**（🔴 ★核心关注点，见首节）。
2. **分页口径取 `pageOffset`，与 S1~S5 的 `beginNum`-当页码 不同**（🔴 ★特别关注）：S6 在正确侧，
   存量缺陷另单处置；**本切片未修改他人切片任何文件**。
3. **门禁顺序前移「至少选择一个工程」**：设计 §5.2.3 原行序会让第 3 条文案不可达；
   前移后放行结果与六条文案均不变。建议同步修订设计行序。
4. **未走 `bw-excel` / `pom.xml` 未显式声明 POI（DP-06-253）**：本模块是「双 Sheet + 按工程分节 +
   筛选说明行」的定制排版，`bw-excel` 的 `rowRule` 模板模型无法表达分节标题与合并说明单元格，
   故直接用 POI `SXSSFWorkbook` 流式写；`pom.xml` 未显式声明依赖属已知隐患（编译与运行均可用）。
   **建议**：要么同步设计 §10.2 把「用 bw-excel」改为「用 POI 流式写」，要么由框架侧确认 `bw-excel`
   可支持分节模板后再切换。
5. **`ExportTaskExecutor` 用 JDK `ThreadPoolExecutor` 而非 Spring `TaskExecutor`（DP ⚠️）**：
   设计 §7.2 未指定实现载体。选 JDK 原生是为让线程池参数、排队数、活跃数可被单测直接观测
   （`ExportTaskExecutorTest` 6 例锁死），且不引入 `@Async` 自调用失效的坑。**建议同步设计措辞**。
6. **`index.do` 的 `dicItems` 是 `List`（非设计 §5.2.6 暗示的 Map），且多第 5 项 `processStatus`（DP ⚠️）**：
   与 S1~S5 的下发形态一致（前端 `selectUpdate[prop]` 只吃数组），且成果页需要状态名翻译，
   故保留 5 项。**建议同步设计入参/出参表**。
7. **`bw-dynamic-table-header` 未接入（DP-06-255 ❌）**：全仓 S1~S5 同样未接、`t_dync_tb_head` 未建，
   本切片不单独引入。属跨切片口径问题。
8. **文件流接口 Content-Type 为 `application/octet-stream`（DP ⚠️）**：由框架
   `ControllerUtil.downFile` 统一设置，非本模块可控；xlsx 本身靠扩展名与二进制体识别，
   浏览器下载行为不受影响。**建议同步设计 §5.2.4 的响应头描述**。

## 七、回归影响逐条核对（设计 §11.1）

| §11.1 改动点 | 结论 | 证据 |
|---|---|---|
| 新表 | **无** | 本切片不建表（设计 §4.1 判定），`docs/sql/01-ddl.sql` 未改动 |
| 新字典 | **无** | `docs/sql/02-dict.sql` 未改动 |
| 新增 1 条 `t_base_menu` | **高（U5 权限域）** | `04-menu.sql` 纯追加 29/0；`MENU_CODE=sw_result` 唯一无冲突；既有 6 条菜单及其幂等 DELETE 段逐字节未动 |
| 新增路由 + `index.js` spread | **中** | `index.js` +3/-1（追加 `import result`、`...result`，给前一行 `...compare` 补逗号），既有注册行语义不变 |
| 新增 1 个 Controller、30 个后端类 | **无影响** | 全新类名，无既有调用方；`/result/*` 路径此前不存在 |
| 读取 05 的 `t_sw_compare_detail` / `t_sw_compare_summary` | **契约（只读）** | 只读引用，**未改 05 任何文件**；无差异计算、不写结果表 |
| 读取 04 的 `t_sw_material_item` / 03 的 `t_sw_job_match` 计数 | **契约（只读）** | 门禁所需状态与计数在一条 SQL 内取全（`SwResult_SqlMap.xml`），不改上游写路径 |
| 读取 01 的 `t_sw_project` | **契约（只读）** | 复用 `ISwProjectService` 判工程存在性，未改 01 |
| 新增配置键 `bwapp.sw.export.temp-dir` | **低** | 纯新增键、带 `${java.io.tmpdir}` 默认值；**未改 `application.yml`**；未配置时行为可用 |
| 附件表 `t_base_attach` 新增业务类型 `SwResult-export` | **低** | 只新增业务类型取值，不改表、不改 S1 写入逻辑；下载中心按既有类型过滤 |
| 定时任务 / 消息 / 缓存 / 外部系统 | **无** | 无 quartz、无消息、进度缓存为进程内 `ConcurrentHashMap`（非跨请求中间件） |

## 八、前端与设计第六节一致性

| 设计 §6 项 | 实现 | 结论 |
|---|---|---|
| 两 Sheet 页签 | `bw-table` 两个页签：「作业对比汇总表」/「装置性材料明细」，与 xlsx Sheet 名逐字一致 | ✅ |
| 汇总表列 | `custom.js#compareCols` 18 列（含只读「差异原因」），与 §5.2.3 表头逐字一致；数值列不格式化 | ✅ |
| 材料表列 | `custom.js#materialCols` 11 列；未匹配行四列显示 `—` | ✅ |
| 搜索项 | 工程名模糊（可导出清单）/ 差异标记 / 命中维度（多选）/ 成本文件类型 / 匹配状态 / 材料名 | ✅ |
| 命中维度多选 | 前端数组 → `MultiValueTextDeserializer` → 后端 `String` → `ExportFilters.splitDimensions`，全链一条口径 | ✅ 有单测锁定 |
| 导出弹窗 | `bw-popup` + 复选「导出内容」（两张表）+ 范围（全部 / 按筛选 / 手工勾选），未选内容前端拦截 | ✅ |
| 导出进度 | 提交后轮询 `exportProgress.do`，`RUNNING/DONE/FAILED` 三态 + 百分比 + 完成后可下载 | ✅ |
| 导出门禁 | 按钮可用性由后端 `canExport` 驱动，前端不自判状态（判定源唯一） | ✅ |
| 失败态「重新处理」 | `indexInfo.projectStatus === 'FAILED'` 时出现「重新处理」按钮，跳转 `/submission/project?projectId=`（设计 §7.3 按钮 8 → 01 的 reprocess） | ✅ DP-06-173 |
| 字典数据源注入链路 | `initResultViewIndex` → `dicItems[].name` → `selectUpdate[prop]` → `:selectUpdate` 绑定 | ✅ 四环齐全 |
| 空标记口径 | 「本工程无对比数据，已导出空表」与文件名 `_无对比数据` 常量集中在 `custom.js` / `ExportFileStore`，不散落 | ✅ |
| 单文件 ≤ 500 行 | `index.vue` **500 行**（已按规程把 `EMPTY_MARK` 等常量移入 `custom.js`）、`custom.js` 190 行、`api/result.js` 128 行、路由 26 行 | ✅ |
| 方法注释 | 每个 `methods` 成员均有 JSDoc（业务意图 + 边界），`<script>` 段 `node --check` 通过 | ✅ |

## 九、已知待确认项（交接给 PM / G3）

1. 🔴 **存量 7 处分页口径缺陷**（`beginNum` 被当页码）—— 建议另开修复单，以 S6 口径统一回改；
   本切片不改他人切片文件。见首节★第 3 行。
2. 🔴 **异步导出附件「上传人」回填业务常量**（与 S1 同口径）—— 若要求可审计到发起人，
   需按首节★第 4 行选项 B 传 `userId` 进任务体。
3. `bw-dynamic-table-header`（DP-06-255 ❌）—— 建议与 02~05 统一处置。
4. `pom.xml` 未显式声明 POI / `bw-excel`（DP-06-253 ⚠️）—— 建议显式声明或改走 `bw-excel`。
5. 设计需同步的 4 处实现口径：门禁行序（偏差 3）、`ExportTaskExecutor` 载体（偏差 5）、
   `dicItems` 形态与 5 项字典（偏差 6）、`Content-Type`（偏差 8）。
6. **接口级验证未执行**：本环境无数据库、无容器、`web/node_modules` 未安装，无法启动应用，
   7 个接口的 `curl` 与页面渲染、xlsx 真实打开**未执行**，属接口测试阶段（LARI-12）范畴，
   已登记为「待验」，不构成扣住交付的理由。

## 十、结论

- 交付物齐全：7 接口 + 42 文件 / 7 351 行 + 1 条菜单 SQL（纯追加 29/0）；完成判据中
  「`mvn -q compile` 通过」「接口与路径与 §5.1 逐字一致」「不新建业务表」三项**已达成**。
- 单元测试 **613 例全绿**（变基后存量 384 + 新增 229），无回归；`code-checker` P1 包路径 0 违规；
  调试残留 0 命中；`docs/sql/*.sql` 四文件三判据全部 0 违规。
- 8 项偏差已登记并给出建议，其中 2 项（🔴 ★）需人工裁决；交付点覆盖矩阵 263 条随交付评论交付。
- 未建 MR、未合并 `master`（按切片约束，MR 由代码审查员在 G3 评审通过后建）。
