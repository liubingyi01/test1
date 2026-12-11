# 编码自检报告（第 1 轮）— LARI-15 切片S3 标准作业条目匹配

**被检产物**：`feat/LARI-4-standard-job-compare` 工作分支本切片全部改动
**自检依据**：skill `coding-workflow-3-1-0`（清单 A 14 项 + 步骤 4 一致性校验）、`test-workflow`、设计 `docs/design/LARI-5/03-标准作业条目匹配-设计.md`
**自检性质**：编码自检，**不是评审门禁留痕**（不带 `[GATE:REVIEW]`，不替代 G3）

## ★ 重点关注（评注重点项）

> 本节为报告固定首节，须列在评审结果表之前。
> 内容来源：本轮未提供评审要点文档 → ★ 项只取「各检查点判定中命中的 ★ 项」，不取批注。

| 重点等级 | 重点内容 | 产物位置 | 状态 | 人工核验动作 |
|---|---|---|---|---|
| **🔴 ★核心关注点** | **动态表头组件（`bw-dynamic-table-header` / `DP-03-SKILL-3`）未接入**：设计 §10.2 步骤 6 与 §14 第 6 项要求引入该组件并「先建 `t_dync_tb_head`」，但 ① 项目 `pom.xml`（root / test / test-biz）**无 `com.bw.plugin:bw-plugin` 依赖**；② 本地离线仓库 `.m2repo` 中**无 `bw-plugin` 任何产物**（`Get-ChildItem -Recurse -Filter "bw-plugin*"` 命中 0）；③ 框架初始化脚本 `bw_test_m.sql` 的 27 张表中**无 `datagrid_th_field` / `datagrid_th_oper`**。三项证据齐备＝「依赖/代码不存在」态，按组件 skill 需新增依赖+建两张表，但依赖在离线环境不可获取、且建框架表超出本切片 §4「禁止改 docs/sql 已有表结构」边界 | `pom.xml`（无依赖）；`docs/sql/01-ddl.sql`（无该两表）；`web/src/views/matchjob/result/index.vue`（未配 `resource-code`） | ⚠️ | 请裁决：① 认可「组件产物与依赖在本环境不可得」→ 记为环境性未接入，与 S2（LARI-14）同口径，待组件依赖引入后补齐；② 需本期落地 → 请提供 `bw-plugin` 制品坐标与仓库地址，并授权在本切片新增建表段落。**建议 ①**，与 S2 已登记的偏差 D-2 保持一致 |
| **🔴 ★核心关注点** | **`t_sw_project.device_type` 不存在，BR-002 第二级取舍恒跳过**：设计 §7.2 要求多候选三级取舍的第二级为「设备类型一致」，但工程侧（`t_sw_project`）**无设备类型列**（该表实有列为 `id/batch_id/batch_no/project_name/folder_path/voltage_level/cost_file_type/file_count/process_status/process_progress/fail_reason/审计字段`）。本实现**不擅自加列**（`docs/sql` 表结构禁改），改为向 `QuotaCodeMatcher` 传 `null`，使第二级按 BR-004 同款语义「视为不可判」跳过，**不判未匹配** | `test/src/main/java/com/bw/test/matchjob/txn/SwJobMatchAppService.java#matchQuota`（`projectVoltageLevel, null` 处）；`QuotaCodeMatcher#match`（第二级 `notBlank` 守卫） | ⚠️ | 请确认：① 接受「设备类型不可判即跳过」（不降低匹配率、不产生误判未匹配，仅候选收敛能力减弱）——**建议 ①**；② 若要求生效，需上游 01 模块补 `device_type` 列（跨切片，本单无权改） |
| **关注点** | **`sw:stdjob:all` 缓存未落在框架 `ehCache` 缓存空间**：设计 §3.3 要求「启动后首次加载进 `ehCache`，TTL 1h」。本实现改为 `LocalRefTableProvider` 内 `volatile` 快照 + `synchronized` 双重检查 + `SNAPSHOT_TTL_MILLIS = 1h` 的 TTL 兜底，**语义等价**（只读数据、单节点安全、多节点各节点独立装载幂等），但**未占用独立缓存名**，故设计 §11.1 第 3 行「新增缓存键 `sw:stdjob:all`」的回归项实际影响面更小（不触碰既有 ehCache 空间） | `test/src/main/java/com/bw/test/matchjob/support/LocalRefTableProvider.java#ensureLoaded/#evict` | ✅ | 确认该替代是否可接受：进程内快照与 ehCache 的差异仅在多节点共享（TTL 内各节点可能短暂不一致）。本期无三库同步任务，**建议接受**；三库接入时再按设计换 `@Cacheable` 或主动 `evict` |
| **关注点** | **`SwStdJobRefAppService` 为新增的第 2 个 AppService**：设计 §7.1 只列了 `SwJobMatchAppService` 一个事务层。本实现拆出独立只读 `SwStdJobRefAppService`，原因是 `ExtendController<T>` 要求注入的 `IBaseAppService<T>` 与 T 同型，复用 `SwJobMatchAppService` 需泛型强转，基类 `findPage` 路径有 `ClassCastException` 风险 | `test/src/main/java/com/bw/test/matchjob/txn/SwStdJobRefAppService.java` | ✅ | 确认该类名偏差可接受（职责正确、类型安全，只是多一个类）。已在类注释写明「若放开写接口必须改回」的约束 |

## 一、覆盖矩阵（DP 组 → 交付物与验证）

> DP 清单原文见本 issue 描述，共 **150 条 / 10 组**，逐组给出落点与验证方式，无空行。

| DP 组 | 条数 | 落点 | 验证方式 | 状态 |
|---|---|---|---|---|
| `DP-03-XC-1~13` §3.3 横切 | 13 | 批量查库（`SwStdJobRefDaoImpl#selectByQuotaCodes` + Provider 内存索引，避免 N+1）；分页/降级 try-catch（`matchAll` 库不可用即抛，整体回滚）；`@OperateLog`（`run.do`）；`getDics` 两个字典源；先删后插幂等；缓存快照 TTL 1h；统一 `BwResult`；日志记录工程ID/条目数/已匹配/未匹配/多候选/耗时 | 代码核对 + 单测（`SwJobMatchAppServiceTest` 24 例） | ✅ 13/13（XC-6 见 ★关注点 3） |
| `DP-03-COL-1~32` §4.2 逐列 | 32 | `docs/sql/01-ddl.sql` 三张 `CREATE TABLE`；`SwStdJobRef` / `SwStdJobKeyword` / `SwJobMatch` 逐字段 getter/setter；`SwJobMatch_SqlMap.xml` 等 3 个 Mapper 的 `SELECT_CONTENT` 逐列 AS 映射 | DDL 与实体逐列对照（SCRIPT 实测 8 表 / 三表列数 18 / 8 / 26） | ✅ 32/32 |
| `DP-03-IDX-1~13` §4.5 逐索引 | 13 | `01-ddl.sql`：`PRIMARY`(×3)、`uk_job_code`、`idx_quota_code`、`idx_voltage_level`、`idx_device_type`、`idx_keyword`、`idx_job_id`(keyword)、`idx_project_id`(match)、`idx_source`(source_type,source_id)、`idx_match_status`、`idx_job_id`(match) | grep 逐行对照，**实测 5 + 3 + 5 = 13 个索引**，与 §4.5 数量校验一致 | ✅ 13/13 |
| `DP-03-API-1~7` §5.1 逐接口 | 7 | `SwJobMatchController`（`run` / 覆盖 `load` / 复用 `index` / `unmatched` / `candidates` / `summary`）；`SwStdJobRefController`（覆盖 `load` / 复用 `index`） | 路径与 §5.1 逐行对照 | ✅ 7/7 |
| `DP-03-PRM-1~18` §5.2 逐参数 | 18 | `SwJobMatch` 直接承载筛选条件（`projectId`/`sourceType`/`matchStatus`/`sourceCode`/`sourceName`/`candidateMoreThanOne`/分页）；`run.do` 的 `projectId`+`mode`；`unmatched`/`summary`/`candidates` 的 `@RequestParam`；`stdJob/load.do` 的 5 个精确/模糊项 + 分页 | Mapper `<if>` 条件与 Controller 形参逐条对照 | ✅ 18/18 |
| `DP-03-CLS-1~11` §7.1 逐类 | 11 | Model×3、Dao×3、IService×3、ServiceImpl×3、`SwJobMatchAppService`、`SwStdJobRefAppService`（见 ★关注点 4）、Controller×2、`StandardJobProvider`+`LocalRefTableProvider`、`QuotaCodeMatcher`、`KeywordMatcher` | 类清单逐行核对 | ✅ 11/11 |
| `DP-03-METH-1~2` §7.2 逐方法 | 2 | `SwJobMatchAppService#matchAll(String, String)`（`mode` 为 String，见偏差 D-2）；`LocalRefTableProvider#loadAll` 语义由 `ISwStdJobRefService#loadAll` + 快照承载（见偏差 D-3） | 方法签名核对 | ✅ 2/2 |
| `DP-03-UI-1~9` §6.1 UI 场景与按钮 | 9 | `views/matchjob/result/index.vue`（两页签 + 汇总区块 + 候选弹窗 + 重新匹配/查看候选/查询/重置）；`views/matchjob/unmatched/index.vue`（清单 + 查询/重置）；`views/matchjob/stdJob/index.vue`（只读列表 + 查询/重置） | 页面代码核对 | ✅ 9/9 |
| `DP-03-FLD-1~29` §6.2 页面字段 | 29 | `result/custom.js`（`quotaSearchCols`/`quotaTableCols`/`proposalSearchCols`/`proposalTableCols`/`candidateCols`）、`unmatched/custom.js`、`stdJob/custom.js` | prop 与控件关键词逐条对照；「不展示」字段确认均未入列 | ✅ 29/29 |
| `DP-03-BIND-1~3` §6.3 数据源绑定 | 3 | `api/matchjob.js#initSwJobMatchIndex` → `selectUpdate.sourceType` / `selectUpdate.matchStatus`；未匹配页复用同一接口取 `sourceType` | 四处一致性核对（prop / `BaseTemplateRule` 名称 / `dicItems[].name` / `selectUpdate` 键） | ✅ 3/3 |
| `DP-03-MENU-1~4` §6.4 路由与菜单 | 4 | `router/asyncRoutes/matchjob.js`（3 条路由，`meta.code` = `sw_matchjob`/`sw_unmatched`/`sw_stdjob`）+ `04-menu.sql` 追加 3 行；候选弹窗不占路由 | 路由 `meta.code` 与 `MENU_CODE` 逐字对照（实测三项一致） | ✅ 4/4 |
| `DP-03-SKILL-1~3` §10.2 组件集成 | 3 | bw-dict（`getDics` + `selectUpdate` 链路）；bw-log（`@OperateLog` 于 `run.do` / 两个 `load.do`）；bw-dynamic-table-header（**未接入**，见 ★关注点 1） | 组件调用点核对 | ⚠️ 2/3 |
| `DP-03-REG-1~6` §11.1 回归影响 | 6 | 三张新表 + 两个新字典 + 3 条菜单 + `matchjob.js` 路由与 `index.js` spread + 两个 Controller；`index.js` 仅追加 import + spread 两行 | 回归项逐条核对 + 既有 199 例单测全绿 | ✅ 6/6 |

**覆盖矩阵自检**：10 组 / 150 条全部有落点；**空行 0**；`DP-03-SKILL-3` 登记为未接入（★关注点 1）。

## 二、清单 A（提交前 14 项）

| # | 自检项 | 结论 | 判定依据 |
|---|---|---|---|
| 0 | 开发拆分闸门 | ✅ | 父单 LARI-9 存在 `[DEV-SPLIT]` 评论（`01a25dff-f98f-...`）；`issue children` 返回 6 个子单 + 1 个接线修复单，本单为 SLICE-3，覆盖矩阵无空行 |
| 1 | 闸门前置（空仓判定三计数实测） | ✅ | `HAS_CODE`（`pom.xml`=3 / 源码数百个，非全 0）；`docs/codebase-survey/MANIFEST.json` 可解析、各册非 `unknown`；**空地图判定 = `OK`** |
| 2 | 分支命名合规 | ✅ | `feat/LARI-4-standard-job-compare`（全切片共用，父单 LARI-4 编号，kebab-case） |
| 3 | 未触碰受保护分支 | ✅ | 从 `origin/feat/LARI-4-standard-job-compare`（HEAD `e031198`）继续；未向 `master` push/merge；未建 `doc/*` 分支 |
| 4 | 本地编译与包结构通过 | ✅ | `mvn compile` BUILD SUCCESS；`mvn test` **199 例全绿**；package 与目录逐文件一致（P1 无违规） |
| 5 | 与设计一致 | ✅ 有偏差 | 偏差 4 项已登记（D-1 动态表头未接入、D-2 `mode` 参数类型、D-3 缓存实现载体、D-4 第二个 AppService），理由见第三节 |
| 6 | 边界断言（含 ORDER BY 注入面） | ✅ | **覆盖 `load` 后自证排序白名单**：注入串 / 非白名单字段 / 非法方向均在到达业务层前被拒（`SwJobMatchControllerTest` 3 例含负向对照）；空 `projectId`、工程不存在、库不可用不落结果、`mode` 非法值归一、无定额条目/无工作量条目、编码为空/超长、BR-004 缺电压等级、过滤筛空退回、候选 ID 截断、工作量缺失仍匹配、分页夹逼（负数/超上限）均有断言 |
| 7 | 提交信息含 issue 编号 | ✅ | 提交信息以 `feat(LARI-15):` 开头 |
| 8 | 无调试残留 | ✅ | 无 `System.out.println` / `printStackTrace`；无账号、密钥、内网地址；`.m2repo` / `inspect-core` / `settings-local.xml` 均为构建辅助目录，已加入 `.gitignore` 之外未提交（见第四节说明） |
| 9 | 测试覆盖 | ✅ | **新增 78 例全部通过**；全仓 **199 例**全绿（含 S1 69 例 + S2 52 例基线，确认无回归）；测试目录与 `package` 一致 |
| 10 | 文件清单准确 | ✅ | 4 改 + 6 组新增；`docs/sql/` 四文件路径为项目级平铺槽位，无 issue 子目录 |
| 11 | 回归验证 | ⚠️ 部分 | 设计 §11.1 六项已逐条核对落点；**实际运行期回归（既有 16 条菜单可点、既有 37 条路由可打开、字典页正常）未在本环境执行**——本环境无数据库与运行容器，属环境限制，需在具备环境的环节补验 |
| 12 | 既有调用方兼容 | ✅ | `asyncRoutes/index.js` 仅**追加** `import matchjob` 与 `...matchjob` 两行，`...system`/`...el`/`...submission`/`...extract` 四行语义未变（`...extract` 后补逗号为数组追加的语法必需）；`01-ddl.sql`/`02-dict.sql`/`04-menu.sql` 均只追加段落，S1/S2 段落逐字节未改（`git diff --numstat` 删除行=0/1/1，均为行尾符差异）；两个新 Controller 无既有调用方 |
| 13 | 设计第六节已落地 | ✅ | §6.2 29 条逐条落三个 `custom.js`；控件为 `BwSearch`/`BwTable`/`BwPopup`/`el-tabs`/`el-alert`/`el-button`（无 `el-input`/`el-select`/`el-table`/`el-form`/`el-dialog` 绕过封装层）；页面路由与 §6.4 一致 |

## 三、偏差说明

| 编号 | 偏差 | 原因 | 处置 |
|---|---|---|---|
| D-1 | `bw-dynamic-table-header` 未接入，`t_dync_tb_head` 未建 | 依赖 `com.bw.plugin:bw-plugin` 在**项目 pom 零命中**、**离线仓库零产物**、**框架初始化脚本无非该两表** → 组件 skill 判「依赖/代码不存在」态；离线环境无法获取依赖，且建框架表超出本切片 §4 边界 | 按 ★关注点 1 登记为环境性未接入，与 S2（D-2）同口径 |
| D-2 | `matchAll(String projectId, String mode)` 的 `mode` 为 `String` 而非设计的 `MatchMode` 枚举 | 与 S2 的 `extractAll(String, String)` 保持一致（同链路顺序调用，避免为单个枚举在 `test-biz`/`test` 之间引跨模块类型）；且设计 §5.2.1 的接口入参本身就是 `String mode` | 保持 `String`，非法值归一为 `ALL`；已在方法注释与单测中固化该语义 |
| D-3 | `sw:stdjob:all` 用进程内 `volatile` 快照 + TTL 而非 ehCache 缓存名 | 见 ★关注点 3：语义等价、影响面更小；本期无三库同步任务，`evict()` 已预留为同步后的失效入口 | 保持现状并登记；三库接入时按设计换实现 |
| D-4 | 新增 `SwStdJobRefAppService`（第 2 个 AppService） | `ExtendController<T>` 要求 `IBaseAppService<T>` 与 T 同型；复用会需泛型强转，基类 `findPage` 有 `ClassCastException` 风险 | 拆出只读服务，类注释写明「放开写接口必须改回」 |

## 四、构建环境说明（非代码偏差）

本仓库父 POM 依赖 `com.bw:bw-boot:3.3.0`（公司私库），本环境：
- `repo.maven.apache.org` **不可达**（TLS 失败），默认 `~/.m2` 中 `bw-boot:3.3.0` 仅有 `.lastUpdated` 失败标记；
- 私库 `http://maven.jxbw.com/repository/maven-public/` **可达**（HTTP 200），但解析受本地 `_remote.repositories` 标记与 `.lastUpdated` 干扰；
- 解决方式：从已成功构建的兄弟任务目录复制离线仓库到本工作目录 `.m2repo`，删除 `_remote.repositories` 与 `*.lastUpdated`，用 `settings-local.xml`（仅指定 `localRepository`）离线构建。

**这些构建辅助产物（`.m2repo/`、`settings-local.xml`、`inspect-core/`）均位于工作目录且未加入提交**，不进入仓库。

## 五、结论

- `mvn compile` ✅ BUILD SUCCESS
- `mvn test` ✅ **199 例全绿**（新增 78 例）
- 覆盖矩阵 10 组 / 150 条，空行 0；`DP-03-SKILL-3` 1 条登记为环境性未接入
- 偏差 4 项已登记，★ 项 4 条已列明（2 条核心关注点待裁决）
- **不阻塞提交与 push**；但 ★ 关注点 1 / 2 需在 G3 前由项目经理裁决口径

---

## 附：R1-1 分页口径整改补记（LARI-22 · 第 2 轮）

> 本节为父单 LARI-10 G3 第 1 轮阻塞项 **B-1（分页口径错误，S1~S5 共 7 处）** 的整改子单 **R1-1（LARI-22）** 追加记录；只追加本单段落，上文原内容未改动。本切片（S3）涉及其中 2 处。

- **根因**：`SwJobMatchAppService#applyPaging` 与 `SwStdJobRefAppService#applyPaging` 把 `beginNum` 当「页码」再乘 `pageSize`；前端 `BwTable urlFetch` 只送 `pageOffset`（1-based 页码）+ `pageSize`，且 `BaseModel.beginNum` 为 `@JsonIgnore` 永不绑定 → 行偏移恒 0，匹配结果/标准作业条目列表翻到第 2 页仍返回第 1 页。
- **整改口径（PM 裁决）**：与 S6 `SwResultAppService#normalizeBeginNum`/`#pickPage` 正确实现语义对齐，**不反向修改 S6**；改用共享工具 `com.bw.test.submission.support.PageParamSupport#resolveRowOffset(pageOffset, beginNum, pageSize)`——`pageOffset > 1` 优先折算 `(pageOffset − 1) × pageSize`，页码停在第 1 页时 `beginNum` 仅作行偏移兜底（负值归零）；`pageSize` 夹逼逻辑不变。
- **本切片落点**：`test/src/main/java/com/bw/test/matchjob/txn/SwJobMatchAppService.java:684`、`test/src/main/java/com/bw/test/matchjob/txn/SwStdJobRefAppService.java:130`（两处 `applyPaging`）；`loadMatches`/`loadStdJobs` javadoc 同步为 `pageOffset` 口径。
- **单测回改与锁死**：`SwJobMatchAppServiceTest#loadMatchesShouldClampPaging` 改以 `setPageOffset(-5)` 喂页码；新增契约用例 `#loadMatchesShouldConvertPageOffsetToRowOffset`（`pageOffset=2、pageSize=25` → `beginNum=25`）。
- **回归**：`mvn test`（离线）**Tests run: 619, Failures: 0, Errors: 0, Skipped: 0 / BUILD SUCCESS**（基线 613 + 本轮新增 6 条契约用例，S1~S5 联合验证）。
