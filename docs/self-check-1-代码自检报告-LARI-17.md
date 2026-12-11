# 编码自检报告（第 1 轮）— LARI-17 切片S5 作业对比分析

> 本报告为**编码自检**，经 `test-workflow` 步骤 3 产出，随编码产物同在
> `feat/LARI-4-standard-job-compare` 分支。**不是评审报告**，不充当门禁留痕，
> 不带 `[GATE:REVIEW]`。
>
> 被检产物：LARI-17 全部交付物（SQL / 后端 / 前端 / 单测）
> 基线：`feat/LARI-4-standard-job-compare` @ `1fa2a91`（含 S1~S4 + LARI-19 + S4 的 DDL 修复）
> 本切片提交：`cdb6eb7`（变基于 `1fa2a91` 之上）
> 设计依据：`docs/design/LARI-5/05-作业对比分析-设计.md`（v1，G2 已放行）
> 需求依据：`docs/requirements/LARI-5/05-作业对比分析.md`（v2）

## ★ 重点关注（评注重点项）

> 本节为报告固定首节，须列在评审结果表之前。
> 内容来源：① 本轮产物所依据的评审要点文档中的批注；② 各检查点判定中命中的 ★ 项。
> 本轮未提供针对本切片的独立评审要点文档 —— ★ 项只取 ②，并在下方逐条给出依据。

| 重点等级 | 重点内容 | 产物位置 | 状态 | 人工核验动作 |
|---|---|---|---|---|
| **🔴 ★核心关注点** | **`docs/sql/01-ddl.sql` 曾因 S4 提交（`ece5bf1`）的插入位置错误而四表串段、整份 DDL 不可执行——该缺陷已由 S4 在 `1fa2a91` 独立修复（以 `45da49d` 为基准重建，纯追加）。本切片**变基到 `1fa2a91` 之上重新追加自己的两段**，不再做任何跨切片修复，`git diff --numstat 1fa2a91` 对本切片产出为 **79/0（纯追加，未改写他人任何段落）**。**但这项跨切片缺陷本身值得记录：它说明「用 `mvn compile` 通过代替 SQL 语义检查」是无效校验**（Maven 不读 `docs/sql/`）。本切片的 SQL 校验改用语句级切分：去注释后按 `;` 切分 → 12 条语句全部括号平衡 → 12 个 `CREATE TABLE` 与 12 个 `) COMMENT='` 一一对应 → 逐条尾串核对表名与收尾。 | `docs/sql/01-ddl.sql`（S1~S4 段落逐字节取自 `1fa2a91`；S5 两表自文件尾追加）；对照 `git diff --numstat 1fa2a91`、`git show 1fa2a91:docs/sql/01-ddl.sql` | ✅ | **请确认**：(A) S5 的两段追加未触碰 S1~S4（已由 `numstat 79/0` 证明）；(B) 建议 G3 把「`docs/sql/*.sql` 必须有语句级校验结论」写入审查清单——本次 S4 的缺陷是靠人工补救的，同一模式若不进清单会复发。 |
| **🔴 ★特别关注** | **`t_sw_compare_detail` 与 `t_sw_job_match` 的关联键在重算后可能失效，导致 BR-011「重算不清空差异原因」在部分场景下无法兑现。** 设计 §7.2 步骤 2 指定用 `job_match_id` 作为原因快照的键，但 03 的 `t_sw_job_match` 本身也是「按工程先删后插」重建、主键为随机 UUID。因此**只要用户先重跑 03 匹配、再跑 05 对比**，所有 `job_match_id` 都会变化，`ReasonPreserver` 必然全部未命中。本切片已按设计实现（命中则回填、未命中则如实返回 `false` 并计入回执，**不静默**），单测覆盖了「未命中返回 false」的分支。 | `test/src/main/java/com/bw/test/compare/support/ReasonPreserver.java`（`snapshot` / `restore`）；`test/src/test/java/com/bw/test/compare/support/ReasonPreserverTest.java`（`shouldReturnFalseWhenNoSnapshot`） | ⚠️ | **请判定**：该失效场景是否可接受？**(A) 接受**（推荐：本期链路是「导入→提取→匹配→对比」顺序执行，正常流程下 03 不会在 05 之后被单独重跑）；**(B) 改为按 `(project_id, source_code, source_name)` 等业务键回填**——但需改设计 §7.2 并确认业务键在同一工程内唯一。若无人工确认，本项**不阻断交付**，但必须在 G3 报告中留痕。 |
| **关注点** | **资产成本恒为「未分类」一行**：设计 §12.2 第 2 项把「资产分类的来源与层级」列为能力边界，需求 §10 第 3 项承认是待确认项。本切片按 §7.2 步骤 9 的既定假设（`data_issue='未分类'`）落地，**未擅自新增分类字段**。 | `test/src/main/java/com/bw/test/compare/support/AssetCostStrategy.java`；`t_sw_compare_summary.data_issue` | ✅ | 确认本期口径可接受；后续补分类字段时只需改该策略实现，`CostSummaryStrategy` 契约不变。 |
| **关注点** | **项目成本按「工程自身即一级项目」降级**：`t_sw_project` 无上级项目字段，需求 §10 第 4 项的假设（由文件夹层级推定）本期不成立。本切片按 §7.2 步骤 9 产出**一行**并标注 `按工程汇总`。 | `test/src/main/java/com/bw/test/compare/support/ProjectCostStrategy.java` | ✅ | 确认降级口径可接受（已与需求 §10 第 4 项假设一致）。 |
| **关注点** | **定额侧按 `quota_code` 精确关联，重复编码取首行**：02 的 BR-003 允许同一 `quota_code` 多行并存（不同来源表），此时定额数值本就不唯一。本切片取**首行**以保证同一工程重算结果可复现，**不做模糊兜底**（错配定额比留空更危险，会给出错误的差异结论）。 | `test/src/main/java/com/bw/test/compare/txn/SwCompareAppService.java#indexQuotaByCode` | ✅ | 确认「重复编码取首行 + 不模糊兜底」的口径；若需按来源表二次过滤，请指定优先级规则。 |

## 一、交付物清单

| # | 类别 | 产物 | 状态 |
|---|---|---|---|
| 1 | SQL | `docs/sql/01-ddl.sql` 追加 `t_sw_compare_detail` / `t_sw_compare_summary`（2 张表 / 9 索引）；**纯追加 79 行、0 行删除**（S1~S4 段落逐字节取自 `1fa2a91`） | ✅ |
| 2 | SQL | `docs/sql/02-dict.sql` 追加 `SW_DIFF_FLAG` / `SW_DIFF_DIMENSION` / `SW_COST_SUMMARY_TYPE`（3 字典 / 11 码值） | ✅ |
| 3 | SQL | `docs/sql/04-menu.sql` 追加 `sw_compare` / `sw_costs` 两行（`PARENT_ID` 指向 `sw_root`） | ✅ |
| 4 | 后端 Model | `SwCompareDetail` / `SwCompareSummary` | ✅ 新建 |
| 5 | 后端 Dao | `SwCompareDetailDaoImpl` / `SwCompareSummaryDaoImpl` + 2 个 Mapper XML | ✅ 新建 |
| 6 | 后端 Service | `ISwCompareDetailService` / `ISwCompareSummaryService` + 2 个 Impl | ✅ 新建 |
| 7 | 后端 AppService | `SwCompareAppService`（事务层，`run` / `saveReason` / `overThreshold` / `threshold` / `loadDetails`）/ `SwCompareSummaryAppService`（只读 + 字典） | ✅ 新建 |
| 8 | 后端 Controller | `SwCompareDetailController`（6 接口）/ `SwCompareSummaryController`（2 接口） | ✅ 新建 |
| 9 | 后端支撑 | `DiffCalculator` / `ThresholdMarker` / `ThresholdResolver`+`ConfigThresholdResolver` / `ThresholdResult` / `ReasonPreserver` | ✅ 新建 |
| 10 | 后端扩展点 | `CostSummaryStrategy` + `AbstractCostSummaryStrategy` + `Job/Project/Device/AssetCostStrategy` + `CostSummaryContext` | ✅ 新建 |
| 11 | 后端 DTO | `CompareRunResp` / `CompareDetailVO` / `CostSummaryVO` / `ThresholdVO` | ✅ 新建 |
| 12 | 前端 | `views/compare/detail/{index.vue,custom.js}`、`views/compare/summary/{index.vue,custom.js}` | ✅ 新建 |
| 13 | 前端 | `api/compare.js`、`router/asyncRoutes/compare.js`、`asyncRoutes/index.js` 追加 import + spread 两行 | ✅ |
| 14 | 单测 | 9 个测试类 / **113 例**（见第三节） | ✅ 全绿 |

## 二、工程无回归证据

```
mvn test  →  Tests run: 378, Failures: 0, Errors: 0, Skipped: 0
             BUILD SUCCESS
```

- 存量测试：**265 例全部通过**（S1 55 + S2 66 + S3 78 + S4 57 + LARI-19 接线 5 + 其它），无回归。
- 新增测试：**113 例全部通过**。
- `mvn compile` / `mvn test-compile` 均通过；`code-checker` P1 包路径 0 违规（脚本逐文件核对 `package` 与目录）。

> **构建环境说明（供 G3 复现）**：本机 Maven 默认 `localRepository` 指向不存在的
> `D:/repository`，且外网 / 私服均不可达。本次以 `-Dmaven.repo.local=<工作区内镜像仓库>`
> 离线构建；该镜像由本机既有多个 Maven 仓库合并而成，并移除了会导致
> 「present, but unavailable」的 `_remote.repositories` / `*.lastUpdated` 标记。
> **该操作只影响本机仓库副本，未改仓库内任何构建配置**（`pom.xml` / `settings.xml` 均未改动）。

## 三、单元测试覆盖清单（113 例）

| 测试类 | 例数 | 覆盖的 DP / 规则 |
|---|---|---|
| `DiffCalculatorTest` | 13 | BR-003 分母是作业、负差异符号保留、4 位小数；BR-004 三类不可计算（作业 0 / 作业缺失 / 定额缺失）均返回 `null` 不用 0 代替；合法的 0 差异；合计容差 0.01 边界、不一致按分项重算、合计缺失补出 |
| `ThresholdMarkerTest` | 10 | BR-005 取绝对值判定、`≥` 边界（恰好等于阈值即超阈值）、阈值 0 特例；BR-006 多维度全部记录（不只记第一个）；四维全不可计算 → 数据不足且不进超阈值筛选；部分可计算且未超 → 正常（区别于数据不足） |
| `ConfigThresholdResolverTest` | 9 | 覆盖值优先；配置正常值生效；缺失 / 空串 / 非数值 / 负数四类回退均置 `fallback=true` 且文案逐字对齐；阈值 0 合法；覆盖值为负同样回退；配置键名与设计 REG-3 一致 |
| `ReasonPreserverTest` | 8 | BR-011 重算前后原因不丢（含修改人 / 时间）；未命中返回 `false` 不假装成功；空白原因跳过；`null` 入参安全；跨工程快照替换不累加；`clear()` 后不再回填；缺 `jobMatchId` 跳过 |
| `CostSummaryStrategyTest` | 12 | BR-010 四类 `summaryType` 互不相同且全部产出；BR-008 作业成本按条目汇总、两侧都缺失时金额为 `null`；差额占比在工程侧 0 时留空；项目成本一行 + 「按工程汇总」标注；设备成本按匹配名分组、未匹配整行置空 + 「材料匹配未完成」、无材料仍产标注行；BR-009 资产成本归「未分类」；工程缺失时各策略安全返回 |
| `SwCompareAppServiceTest` | 28 | UC-001 入参校验×2、无已匹配作业 → `EMPTY` 不落明细、四维差异与阈值标记落库、作业 0 值 → 差异 `null` + 标注、合计不一致重算、定额缺失标注；UC-002 阈值非法回退 + 标记照常产生、覆盖阈值优先；幂等先删后插；BR-011 原因保留、BR-012 仅留档标注；UC-003 四类汇总并列 + 回执行数自洽；UC-004 保存成功 / 行不存在 / 非超阈值拒绝 / 超长 501 字拒绝 / 纯空白拒绝 / 清空放行 / 乐观锁冲突；超阈值清单空列表与投影；阈值 VO 正常与回退态；分页夹逼与非正页码归一 |
| `SwCompareSummaryAppServiceTest` | 11 | 分页夹逼（上限 100 / 默认 20 / 非正值兜底）、页码折算、`null` 查询安全；VO 投影不做金额兜底（`null` 原样透出）；计数与取数同条件；差额占比原样透出；空结果返回空列表 |
| `SwCompareDetailControllerTest` | 15 | 6 接口成功 / 失败态；`EMPTY` 属成功态；业务异常转失败态不 500；`saveReason` 错误码与文案拆分（版本冲突 / 非超阈值两条分支）；`request=null` 拒绝；排序参数净化拦注入；`getDics` 两组 key 与前端 prop 逐字一致（含 `hitDimension` 单数口径）；五个错误码与六条文案逐字对齐 |
| `SwCompareSummaryControllerTest` | 7 | `load` 委托与排序净化（非法字段 / 非法方向）；VO 金额 `null` 不透传兜底；`getDics` **只**注册 `summaryType` 一项（不混入明细字典）；分页参数原样透传（夹逼归 AppService） |

## 四、代码规范检查报告

> ★ 行呈现规则：`**🔴 <规则编号>**`，「问题描述」单元格整体加粗；照常参与严重程度降序。

| 严重程度 | 规则编号 | 问题描述 | 文件:行号 | 状态 |
|---|---|---|---|---|
| — | **P1** | 包路径一致性：`src/main|test/java` 下每个 `.java` 的 `package` 与目录一致 | 全部新增 Java（脚本逐目录核对） | ✅ 0 违规 |
| — | **N** | 命名规范：类名 UpperCamel、方法/变量 lowerCamel、常量 UPPER_SNAKE、表 `t_sw_` 前缀、字典 `SW_` 前缀 | 全部新增文件 | ✅ 0 违规 |
| — | **C** | Controller 约束：继承 `ExtendController`、覆盖 `load` 时补齐 `SortParamSanitizer` 白名单校验、Controller 不含业务规则 | `SwCompareDetailController.java:180-196`、`SwCompareSummaryController.java:79-100` | ✅ 已补齐 |
| — | **L** | 方法注释：所有新增方法均有作用 / 入参 / 返回 / 边界说明（非签名复述）；前端 `methods` 每个成员均有 JSDoc | 全部新增方法 | ✅ 0 缺失 |
| — | **S** | SQL 安全：`ORDER BY ${sortName} ${sortOrder}` 由 `SortParamSanitizer` 白名单收敛，非法即失败态；Java 中无字符串拼接 SQL | 两个 Mapper XML 的 `ORDERBY` 段 + 两个 Controller 的净化调用 | ✅ |
| — | **A** | 架构边界：Controller → AppService → Service → Dao 单向；AppService 不直接访问 DAO | `SwCompareAppService`（全部经 Service）、`SwCompareSummaryAppService` | ✅ |
| **关注点** | **A** | **汇总 Controller 的写端点**：`SwCompareSummaryController` 继承 `ExtendController` 会带出 `add/save/delete/update/edit/deleteBatch` 六个写端点。设计 §3.3 ① 的唯一写入口是「按工程先删后插」的整批重建，逐行增删改会造出跨批次混合数据。本切片不改框架，采用**独立 AppService（泛型闭合在 `SwCompareSummary`）**避免 S4 那种未检查转换的类型漏洞；但**端点仍可被调用**，只是走到单行 CRUD。 | `SwCompareSummaryController.java`（`getBaseAppService`）、`SwCompareSummaryAppService.java` | ⚠️ 需确认该形态可接受（备选：不继承 `ExtendController`，但会偏离设计 §7.1「复用 index/load」）；**建议 G3 与 S4 的同型问题合并处置** |
| 关注点 | **E** | 异常处理：`load` 类查询的 `catch (RuntimeException)` 转 `BwResult.fail` 属**有意的**统一失败态（与 S1~S4 同口径），异常信息完整进入返回体，非静默吞没 | `SwCompareDetailController.java:190`、`SwCompareSummaryController.java:95` | ✅ 符合既有惯例 |
| 关注点 | **E** | 汇总策略逐类 try-catch：单类汇总失败不拖垮另外三类（设计 §12.1 风险 3 要求四类互不引用），但**记录 `LOG.error` 不静默** | `SwCompareAppService.java#summarizeCosts` | ✅ |
| 关注点 | **D** | 日志：未记录每行明细（设计 §3.3 明确要求），仅记工程 ID / 明细行数 / 超阈值行数 / 数据不足行数 / 四类汇总行数 / 回填原因数 / 阈值 / 耗时；阈值回退走 `LOG.warn` | `SwCompareAppService.java#run`、`ConfigThresholdResolver.java#resolve` | ✅ |

## 五、提交前自检清单 A（14 项）

| # | 自检项 | 判定 | 证据 |
|---|---|---|---|
| 0 | 开发拆分闸门 | ✅ | 父单 LARI-9 存在 `[DEV-SPLIT]` 评论（`01a25dff-f98f-7295-80fb-2680b020193f`），判定「应拆」；`issue children` 显示 6 个子单 + 1 个接线修复单；本单 `slice_key=LARI-9:SLICE-5`，stage 4，`blocked_by` LARI-13~16 全部 `done` |
| 1 | 闸门前置（地图） | ✅ | 空仓三计数：`B=3 P=1 S=505` → `HAS_CODE`；`docs/codebase-survey/MANIFEST.json` 可解析，`map_version=1`，`base_revision=188c004`，22 册全部 `status=current`，无 `EMPTY_MAP`。**父任务开工时已建图，本切片按规程未重复刷新** |
| 2 | 分支命名合规 | ✅ | 交付到 `feat/LARI-4-standard-job-compare`（设计 §5 指定、全切片共用）；**未另开分支** |
| 3 | 未触碰受保护分支 | ✅ | 未向 `master` push / merge |
| 4 | 本地编译与包结构 | ✅ | `mvn compile` + `mvn test-compile` 通过；`code-checker` P1 0 违规 |
| 5 | 与设计一致 | ✅ | 见第六节逐章核对；5 处偏差均已登记并说明原因 |
| 6 | 边界断言 | ✅ | 空工程 ID / 工程不存在 / 无已匹配作业 / 作业 0 值 / 定额缺失 / 合计不一致 / 阈值非法回退 / 阈值 0 / 差异恰等阈值 / 全维度不可计算 / 超长 501 字 / 纯空白 / 清空 / 乐观锁冲突 / 非法排序参数 / 分页越界 —— 均有测试覆盖 |
| 7 | 提交信息含 issue 编号 | ✅ | 提交信息以 `feat(LARI-17):` 开头 |
| 8 | 无调试残留 | ✅ | 无 `System.out.println` / `printStackTrace` / `console.log` / `debugger` / 注释掉的调试代码 / 临时开关 / 账号密钥内网地址（脚本扫描 0 命中） |
| 9 | 测试覆盖 | ✅ | 新增 113 例全绿；测试文件目录与 `package` 一致 |
| 10 | 文件清单准确 | ✅ | 见第一节；`docs/sql/` 四个槽位齐全且路径正确（项目级平铺，无 issue 子目录） |
| 11 | 回归验证 | ✅ | 设计 §11.1 逐行核对见第七节；存量 265 例全绿 |
| 12 | 既有调用方兼容 | ✅ | 设计 §11.2 十类受影响方逐类核对见第七节；无破坏性变更；只读引用 02/03/04 的 Service 与表，未改其任何文件 |
| 13 | 设计第六节已落地 | ✅ | 见第八节前端字段 / 控件 / 路由逐项核对；控件为 `BwSearch` / `BwTable` / `BwPopup` / `BwForm`，`el-*` 仅用于按钮 / 标签 / 提示 / tooltip（框架未封装这三类，与 S1~S4 同口径） |

## 六、与设计逐章核对（偏差登记）

| 设计章节 | 核对结果 | 说明 |
|---|---|---|
| §4.1 建表 SQL | ✅ 逐字一致 | 2 张表 23 列（detail 21 + summary 15，含审计字段 4 项）、9 个索引全部落地；`DECIMAL` 精度与设计一一对应 |
| §4.3 字典 | ✅ 逐字一致 | 3 个字典 11 个码值；`dict_id` / `code_id` 与设计原文完全相同 |
| §4.4 SQL 产物清单 | ✅ | `01-ddl` / `02-dict` / `04-menu` 三者落地；`03-init-data` 设计明确「否」，未生成 |
| §4.5 索引设计 | ✅ | detail 5 个（PK + 4 IDX）、summary 4 个（PK + 3 IDX），均未超上限 |
| §5.1 八个接口 | ✅ | `run` / `detail/load` / `detail/index` / `summary/load` / `summary/index` / `detail/saveReason` / `threshold` / `detail/overThreshold` 全部落地，路径逐字一致 |
| §5.2 十九个参数 | ✅ | `run` 的 `projectId`/`threshold`、明细 6 项、汇总 4 项、`saveReason` 3 项、阈值 VO 3 项、超阈值 1 项全部实现 |
| §5.2.6 五步校验与错误码 | ✅ | 5 个错误码 + 5 条文案逐字一致，并有测试断言；错误码经 `BwResult.code` 透出，前端可按码分支 |
| §5.2.7 阈值回退 | ✅ | 配置键 `bwapp.sw.compare.threshold`、默认 10%、文案「阈值配置异常，已按默认 10% 标记」逐字一致 |
| §7.1 十二个类 | ✅ | 全部新建；`ThresholdResolver` / `CostSummaryStrategy` 按设计作为扩展点接口 |
| §7.2 核心方法 `run` | ✅ 签名一致 | `public CompareRunResp run(String projectId, BigDecimal overrideThreshold)`；10 个步骤全部实现 |
| §6.2 页面字段 | ✅ | 场景 1 的 19 列表头（含备注）+ 4 个搜索项；场景 3 的 7 列表头 + 2 个搜索项；「不进入前端的字段」11 项全部不上送 |
| §6.3 数据源绑定 | ✅ | `thresholdFlag` / `hitDimension` / `summaryType` 三处四处一致性已对齐（prop = `BaseTemplateRule.attribute` = `dicItems[].name` = `selectUpdate` 键） |
| §6.4 路由与菜单 | ✅ | `sw_compare` → `/compare/detail/:projectId`、`sw_costs` → `/compare/summary`，`PARENT_ID` 指向 `sw_root`，`meta.code` = `MENU_CODE` |
| §10.2 组件集成 | ✅ | `bw-dict`（3 字典数据源，走 `paraService`）/ `bw-log`（`@OperateLog` 4 处）/ `bw-dynamic-table-header`（见**偏差 3**） |

### 偏差登记（5 项，均为已授权 / 已上报 / 已按设计假设落地）

1. **不再越界修复 S3/S4 的 DDL**（🔴 ★核心关注点，见首节）：S4 已在 `1fa2a91` 独立修复该缺陷，
   本切片变基其上并只追加自己的两段（`numstat 79/0`）。**本切片对他人段落零改动。**
2. **BR-011 在「先重跑 03 再跑 05」时无法兑现**（🔴 ★特别关注，见首节）：按设计用
   `job_match_id` 作快照键，未命中时如实返回失败并计入回执，**不静默**。
3. **`bw-dynamic-table-header` 未加表头配置**：设计 §9 标注「需先建 `t_dync_tb_head`（同 02/03/04）」，
   但 02/03/04 实际**均未建该表**（`docs/sql/01-ddl.sql` 无 `t_dync_tb_head`）。
   本切片遵循「与既有实现一致」原则**不单独引入**，避免成为唯一持有该表的切片而破坏一致性。
   **属跨切片口径问题，建议在 02/03/04 一并补齐时统一处理。**
4. **明细列表实际 19 列（设计 17 列 + 差异原因 + 备注）**：设计 §6.2 的「17 列」统计未计入
   `diffReason`（行内可编辑）与 `dataIssue`（备注）两列，但二者在设计 §6.2 表格中均有独立行且
   明确要求展示。本实现按「字段表为准」全部落地，**列数口径差异属设计文档统计笔误**，不改实现。
5. **`ConfigThresholdResolver#setConfiguredThreshold` 由包级改为 `public`**：为让「配置非法回退」
   这一需求硬要求在单测中可覆盖（`ThresholdResolverTest` 与 `SwCompareAppServiceTest` 均需注入
   非法配置值）。方法同时为设计 §12.2 第 5 项「按工程差异化配置」的后续扩展留出程序化入口。

## 七、回归影响逐条核对（设计 §11）

| §11.1 改动点 | 结论 | 证据 |
|---|---|---|
| 新表 `t_sw_compare_detail` / `t_sw_compare_summary` | **无影响** | 全仓 `git grep` 两表名，除本切片外命中 0；`SHOW TABLES LIKE 't_sw_%'` 应为 12 行（01:3 + 02:2 + 03:3 + 04:2 + 05:2） |
| 新字典 3 个 | **低** | 只增行不改既有行；既有 9 个字典未动（diff 仅追加）；`/common/queryDict.do` 查不到只显示空选项 |
| **读取新增配置键 `bwapp.sw.compare.threshold`** | **低** | 纯新增键，未改 `application.yml`（本切片 §4 明令禁止）；读取失败有默认值回退且页面有提示（失败非静默） |
| 新增 2 条 `t_base_menu` | **高（U5 权限域）** | `04-menu.sql` 仅追加 2 行，S1~S4 段落逐字节未动；`MENU_CODE` 唯一索引无冲突；既有 18 条菜单未动 |
| 新增路由 + `index.js` 追加 spread | **中** | `index.js` **仅 +2 行**（`import compare` / `...compare`），既有 6 条注册行语义不变 |
| 新增 2 个 Controller | **无影响** | 全新类名，无既有调用方 |
| **依赖 03 的 `t_sw_job_match` 与 02 的 `t_sw_quota_item`** | **契约** | 只读引用 `ISwJobMatchService` / `ISwQuotaItemService` / `ISwMaterialItemService`，**未改 02/03/04 任何文件** |

**§11.2 十类受影响方**：① 同仓其他模块调用 — 只读依赖 02/03/04，无破坏；② 前端调用点 — 新增 2 页面，
既有 37 条路由未动；③ 报表/导出 — 无（归 06）；④ 定时任务 — 无；⑤ 消息/事件 — 无；
⑥ 缓存与失效点 — 本切片**不新增缓存键**（`ReasonPreserver` 是请求内内存，非跨请求缓存）；
⑦ 权限 — 2 条菜单新增；⑧ DB 触发器/视图 — 无；⑨ 外部系统 — 无（ISC 仅认证）；
⑩ 同区域并发 issue — `docs/sql/` 按追加规则执行。

## 八、前端与设计第六节一致性

| 设计 §6.2 / §6.4 项 | 实现 | 结论 |
|---|---|---|
| 场景 1 列表列 | `detail/custom.js#compareTableCols` 19 项（17 原始 + `diffReason` + `dataIssue`） | ✅ 与 §6.2 字段表逐项对应 |
| 场景 1 搜索项 | `compareSearchCols`：`jobName` / `quotaCode` / `thresholdFlag` / `hitDimension` | ✅ |
| 场景 2 行内编辑 | `diffReason` 列内联展开 `BwForm`（`textarea`），非弹窗 | ✅ 严格按需求「行内展开」 |
| 场景 3 列表列 / 搜索项 | `summary/custom.js`：7 列 + `summaryType`(必填) / `projectName` | ✅ |
| 控件为 bw 封装组件 | 表格 / 搜索 / 弹窗 / 表单分别用 `<bw-table>` / `<bw-search>` / `<bw-popup>` / `<bw-form>`；`el-*` 仅用于按钮 / 标签 / 提示 / tooltip（框架未封装，与 S1~S4 同口径） | ✅ 未绕过封装 |
| 下拉数据源注入链路 | `initSwCompareDetailIndex` / `initSwCompareSummaryIndex` → `dicItems[].name` → `selectUpdate[prop]` → `:selectUpdate` 绑定 | ✅ 四环齐全 |
| `reasonEditable` 由 `thresholdFlag` 驱动 | 后端 `toDetailVO` 计算并下发；前端非可编辑时按钮 `disabled` + tooltip「仅超阈值行可填写差异原因」 | ✅ 判定源唯一（后端），前端不自判 |
| 路由与菜单一致 | `meta.code` = `MENU_CODE` = `sw_compare` / `sw_costs` | ✅ |
| 按钮权限 | **未生成**任何 `v-permission` / 按钮权限 SQL | ✅ 符合「默认否」 |
| 单文件 ≤ 500 行 | `detail/index.vue` 384 行、`summary/index.vue` 168 行、两个 `custom.js` 58 / 29 行 | ✅ |
| 方法注释 | 每个 `methods` 成员均有 JSDoc | ✅ |

## 九、已知待确认项（交接给 PM / G3）

1. 🔴 **SQL 产物需要语句级校验** —— 见首节★核心关注点。S4 的 DDL 断裂已在 `1fa2a91` 修复，
   本切片变基其上只做纯追加。**建议把「`docs/sql/*.sql` 语句级校验结论」写入 G3 审查清单**，
   否则「用 `mvn compile` 代替 SQL 检查」这一漏报模式会复发。
2. 🔴 **BR-011 在先重跑 03 后失效** —— 见首节★特别关注。**建议选项 A**（接受本期口径）。
3. `bw-dynamic-table-header` 表头配置 —— 建议与 02/03/04 统一补齐（本切片未单独引入，避免不一致）。
4. 资产成本「未分类」/ 项目成本「按工程汇总」的降级口径 —— 建议确认与需求 §10 第 3、4 项假设一致。
5. 定额侧重复 `quota_code` 取首行 —— 若需按来源表二次过滤，请指定优先级规则。
6. **接口级验证未执行**：本环境无数据库、无容器、无 `web/node_modules`，无法启动应用，
   `curl` 八接口与页面渲染验证**未执行**，属接口测试阶段（LARI-12）范畴，已在此登记为「待验」，
   不构成扣住交付的理由。

## 十、结论

- 交付物齐全，完成判据中「`mvn -q compile` 通过」「两表列与索引与 §4.1/§4.5 一致」两项**已达成**。
- 单元测试 **378 例全绿**（存量 265 + 新增 113），无回归；`code-checker` P1 包路径 0 违规。
- 5 项偏差均已登记并给出建议，其中 2 项（🔴 ★）需人工裁决。
- 未建 MR、未合并 `master`（按切片约束，MR 由代码审查员在 G3 评审通过后建）。

---

## 附：R1-1 分页口径整改补记（LARI-22 · 第 2 轮）

> 本节为父单 LARI-10 G3 第 1 轮阻塞项 **B-1（分页口径错误，S1~S5 共 7 处）** 的整改子单 **R1-1（LARI-22）** 追加记录；只追加本单段落，上文原内容未改动。本切片（S5）涉及其中 2 处。

- **根因**：`SwCompareSummaryAppService#applyPaging` 与 `SwCompareAppService#applyPaging` 把 `beginNum` 当「页码」再乘 `pageSize`；前端 `BwTable urlFetch` 只送 `pageOffset`（1-based 页码）+ `pageSize`，且 `BaseModel.beginNum` 为 `@JsonIgnore` 永不绑定 → 行偏移恒 0，成本汇总/对比明细列表翻到第 2 页仍返回第 1 页。
- **整改口径（PM 裁决）**：与 S6 `SwResultAppService#normalizeBeginNum`/`#pickPage` 正确实现语义对齐，**不反向修改 S6**；改用共享工具 `com.bw.test.submission.support.PageParamSupport#resolveRowOffset(pageOffset, beginNum, pageSize)`——`pageOffset > 1` 优先折算 `(pageOffset − 1) × pageSize`，页码停在第 1 页时 `beginNum` 仅作行偏移兜底（负值归零）；`pageSize` 夹逼逻辑不变。
- **本切片落点**：`test/src/main/java/com/bw/test/compare/txn/SwCompareSummaryAppService.java:171`、`test/src/main/java/com/bw/test/compare/txn/SwCompareAppService.java:784`（两处 `applyPaging`）；`loadSummaries`/`loadDetails` javadoc 同步为 `pageOffset` 口径。
- **单测回改与锁死**：`SwCompareSummaryAppServiceTest` 的 `shouldConvertPageNoToBeginNum` 更名为 `#shouldConvertPageOffsetToBeginNum`（`pageOffset=3、pageSize=20` → `beginNum=40`），`#shouldTreatNonPositivePageAsFirst`、`#shouldExposeNonNegativeBeginNum` 改以 `setPageOffset` 喂页码，新增契约用例 `#shouldConvertSecondPageOffsetToRowOffset`；`SwCompareAppServiceTest#shouldTreatNonPositivePageAsFirstPage` 改为 `setPageOffset(-3)`，新增 `#shouldConvertDetailPageOffsetToRowOffset`（`pageOffset=2、pageSize=20` → `beginNum=20`）。
- **回归**：`mvn test`（离线）**Tests run: 619, Failures: 0, Errors: 0, Skipped: 0 / BUILD SUCCESS**（基线 613 + 本轮新增 6 条契约用例，S1~S5 联合验证）。
