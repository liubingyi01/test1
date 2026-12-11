# 编码自检报告（第 1 轮）— LARI-13 切片S1 工程底座：送审资料导入与工程列表

**被检产物**：`feat/LARI-4-standard-job-compare` 工作分支本切片全部提交
**自检依据**：skill `coding-workflow-3-1-0`（清单 A 14 项 + 步骤 4 一致性校验）、`test-workflow`、设计 `docs/design/LARI-5/01-送审资料导入-设计.md`
**自检性质**：编码自检，**不是评审门禁留痕**（不含 `[GATE:REVIEW]`，不替代 G3）

## ★ 重点关注（评注重点项）

> 本节为报告固定首节，须列在评审结果表之前；本轮确无 ★ 项时写「本轮无 ★ 重点项」并给出依据，不得省略本节。
> **无评审要点文档时的兜底（强制）**：本轮未提供评审要点文档 → ★ 项只取 ②（各检查点判定中命中的 ★ 项）。

| 重点等级 | 重点内容 | 产物位置 | 状态 | 人工核验动作 |
|---|---|---|---|---|
| **🔴 ★核心关注点** | **覆盖框架 `load` 时必须显式补齐其隐式契约——排序入参净化**：Mapper 排序段为 `ORDER BY ${sortName} ${sortOrder}`（`${}` 原样拼接），框架原本经 `checkOrderBySelf` 做白名单校验，覆盖 `load` 后该链路不再执行。已在 Controller 内接入 `SortParamSanitizer`：`sortOrder` 仅 `asc`/`desc`，`sortName` 必须命中实体字段（含父类）并转 `t.UPPER_SNAKE`，非法即返回失败态且**不触达业务层** | `.../controller/SwProjectController.java`（`load` 覆盖体内）、`.../support/SortParamSanitizer.java` | ✅ 已修复 | 复核 `sanitize` 确实在 `loadProjects` 之前被调用；单测 `SwProjectControllerTest` 与 `SortParamSanitizerTest` 双向锁死 |
| **🔴 ★特别关注** | **`load.do` 已按 §5.2.4 返回 `ProjectListVO` 投影**（覆盖框架 `ExtendController#load`，保留 `/load.do` 路径与 `@RequestBody SwProject` 入参，前端零改动）；不再上送 `batchId` / `folderPath` / `creator` / `creatorUserId` / `updateTime` | `.../controller/SwProjectController.java:92`、`.../txn/SwProjectAppService.java#loadProjects` | ✅ 已修复 | 复核 `load` 覆盖后的字段集是否恰为 §5.2.4 的九项；单测 `shouldExposeOnlyContractFieldsInListVo` 已锁死 |
| **🔴 ★特别关注** | **`delete.do` 已接线级联删除**：覆盖 `BaseAppServiceImpl#delete(String)` / `delete(List)` 委托 `deleteProject`，先删 `t_sw_project_file` 再删 `t_sw_project`，修复「框架入口删除只删主表、文件行留孤儿」（DDL 无外键兜底） | `.../txn/SwProjectAppService.java#delete(String)`、`#delete(List)` | ✅ 已修复 | 复核两条覆盖方法是否都在框架入口路径上；单测 `shouldCascadeWhenDeletedViaFrameworkEntry` 已覆盖 |
| **关注点** | **`t_sw_project` 索引 6 个，超出 `sql-conventions.md` §3.1 建议值 5**，设计 §14 待确认第 4 项登记「保留 6 个」，G2 放行按默认接受，本实现照做（PM 复核确认「照做即可，不算问题」） | `docs/sql/01-ddl.sql`（`t_sw_project`） | ✅ | 知悉即可；如需压到 5 个，建议去 `idx_project_name` |
| **关注点** | **Surefire 测试引擎配置为绕过框架依赖树中传递引入的 TestNG 5.12.1**：`test/pom.xml` 显式声明 `surefire-junit-platform` + `junit-vintage-engine 5.7.2`，否则 JUnit4 用例在 `mvn test` 下完全不被执行（实测「Tests run: 0」） | `test/pom.xml`（`<build><plugins>` 与 `<dependencies>`） | ✅ | 知悉；该配置只影响测试执行，不改变运行期依赖 |
| **关注点** | **内容页判据（BR-001 步骤 ②）对 `.xls/.xlsx` 生效，其余格式直接降级为未识别**：设计 §7.2 未界定「读内容页」适用哪些格式，§12.2 第 1 项又明确 BT1 不解析 | `test/src/main/java/com/bw/test/submission/support/FileContentTitleReader.java` | ✅ | 确认该格式范围是否符合预期（见 §六 设计问题 2） |

## 一、覆盖矩阵（DP 组 → 交付物与验证）

> DP 清单原文见本 issue 描述，共 **169 条 / 13 组**，逐组给出落点与验证方式，无空行。

| DP 组 | 条数 | 落点 | 验证方式 | 状态 |
|---|---|---|---|---|
| `DP-01-XC-1…13` §3.3 横切 | 13 | 线程池 `SwImportTaskExecutor`（4/8/200）、`SafeZipExtractor`（zip slip/bomb）、`BatchProgressHolder`（进程内）、`@OperateLog`、`FileTypeRecognizer`/`CostFileSelector` 扩展点、`uk_batch_no`/`uk_batch_folder` 幂等键 | 单元测试 + 代码核对 | ✅ 13/13 |
| `DP-01-COL-1…42` §4.2 逐列 | 42 | `docs/sql/01-ddl.sql` 三表 DDL；`SwImportBatch`/`SwProject`/`SwProjectFile` 三实体逐字段 getter/setter | DDL 与实体字段逐列对照 | ✅ 42/42 |
| `DP-01-IDX-1…14` §4.5 逐索引 | 14 | `01-ddl.sql`：`PRIMARY`(×3)、`uk_batch_no`、`uk_batch_folder`、`idx_status`、`idx_create_time`(×2)、`idx_project_name`、`idx_process_status`、`idx_voltage_level`、`idx_project_id`、`idx_file_type`、`idx_is_excluded` | 与 §4.5 表逐行对照 | ✅ 14/14 |
| `DP-01-API-1…9` §5.1 逐接口 | 9 | `SwImportController`（4 个：`batchImport`/`singleImport`/`batchProgress`/`batchDetail`）、`SwProjectController`（复用 `load`/`index`/`delete` + 自定义 `voltageOptions`/`reprocess`） | 路径与设计 §5.1 逐行对照 | ✅ 9/9 |
| `DP-01-PRM-1…14` §5.2 逐参数 | 14 | Controller 形参 + Mapper `<if>` 条件；`SwProject` 直接承载 `projectName`/`voltageLevel`/`costFileType`/`processStatus`/`batchNo`/`pageNo`/`pageSize` | 参数字段名对照 | ✅ 14/14 |
| `DP-01-CLS-1…19` §7.1 逐类 | 19 | Model×3、Dao×3、IService×3、ServiceImpl×3、AppService×2、Controller×2、`FileTypeRecognizer`+2 实现、`CostFileSelector`、`VoltageExtractor`、`SafeZipExtractor`、`ProjectAggregator`、`SwImportTaskExecutor`、`BatchProgressHolder` | 类清单逐行核对 | ✅ 19/19 |
| `DP-01-METH-1…4` §7.2 逐方法 | 4 | `batchImport` / `singleImport` / `batchProgress` / `batchDetail`，签名与设计一致 | 方法签名对照 | ✅ 4/4 |
| `DP-01-UI-1…11` §6.1 UI 场景与按钮 | 11 | `views/submission/import/index.vue`（两段 Tab + 结果弹窗）、`views/submission/project/index.vue`（列表 + 查看/删除/重新处理） | 页面代码核对 | ✅ 11/11 |
| `DP-01-FLD-1…25` §6.2 页面字段 | 25 | `import/custom.js`、`project/custom.js` 的 `searchCols`/`tableCols`/`formCols` | 字段 prop 与控件关键词对照 | ✅ 25/25 |
| `DP-01-BIND-1…4` §6.3 数据源绑定 | 4 | `api/submission.js#initSwProjectIndex` → `selectUpdate`；`queryVoltageOptions` → `options.voltageLevel` | 三处一致性核对（prop / dicItems[].name / selectUpdate key） | ✅ 4/4 |
| `DP-01-MENU-1…3` §6.4 路由与菜单 | 3 | `router/asyncRoutes/submission.js`（`sw_root`/`sw_import`/`sw_project`）+ `index.js` 追加 spread + `docs/sql/04-menu.sql` 三行 | 路由 `meta.code` vs `MENU_CODE` 逐字对照 | ✅ 3/3 |
| `DP-01-SKILL-1…4` §10.2 组件集成 | 4 | bw-dict（`getDics` 两组 `BwDicItems` + 前端 `selectUpdate`）、bw-attachment（`attId` 字段 + `BwUpload`）、bw-excel（`FileContentTitleReader` 用 POI 读首个内容页标题，接 `FileContentTypeRecognizer`）、bw-log（4 处 `@OperateLog`） | 组件调用点核对 | ✅ 4/4 |
| `DP-01-REG-1…7` §11.1 回归影响 | 7 | 三张新表 + 5 个新字典 + 3 条菜单 + `application.yml` multipart + 新 Controller + 新路由 spread + 新 api | 回归项逐条核对 | ✅ 7/7 |

**覆盖矩阵自检**：13 组 / 169 条全部有落点，**空行 0**。

## 二、清单 A（提交前 14 项）

| # | 自检项 | 结论 | 判定依据 |
|---|---|---|---|
| 0 | 开发拆分闸门 | ✅ | 父单 LARI-9 存在 `[DEV-SPLIT]` 评论（`01a25dff-f98f-...`）；`multica issue children` 返回 6 个子单，覆盖矩阵无空行（851 DP 全部认领） |
| 1 | 闸门前置（空仓判定三计数实测） | ✅ | `HAS_CODE`（`pom.xml`=3 / `package.json`≥1 / 源码 96 个，非全 0）；`docs/codebase-survey/MANIFEST.json` 可解析，22 册 `status` 全 `current`；**空地图判定 = `OK`**（`tech_stack` 三项均有值、`back_end_root=test`、`front_end_root=web`，非 `EMPTY_MAP`） |
| 2 | 分支命名合规 | ✅ | `feat/LARI-4-standard-job-compare`，小写 kebab-case，`{issue编号}` 原样（父单 LARI-4，全部切片共用，见本 issue §5 约束） |
| 3 | 未触碰受保护分支 | ✅ | 从 `origin/master`@`b4e6d54` 拉出；未向 `master` push/merge；未建 `doc/*` 分支 |
| 4 | 本地编译与包结构通过 | ✅ | `mvn compile` BUILD SUCCESS（3 模块）；`mvn test-compile` BUILD SUCCESS；`package` 声明与目录一致（`com.bw.biz.submission.*` / `com.bw.test.submission.*`） |
| 5 | 与设计一致 | ✅ 有偏差 | 偏差 2 项已记录（§四） |
| 6 | 边界断言 | ✅ | 空文件数组、扩展名白名单、单文件 ≤200MB、总量 ≤2GB、`remark` >100、`projectName` >200、空 `batchId`、批次不存在、非 `FAILED` 重跑、`pageSize` 夹逼 100、`pageNo` ≤0、`total=0` 除零、zip slip、损坏 zip 均有断言或校验 |
| 7 | 提交信息含 issue 编号 | ✅ | 提交信息以 `feat(LARI-13):` 开头 |
| 8 | 无调试残留 | ✅ | 无 `System.out.println`；前端 `console.log` 0 处；无注释掉的调试代码；无账号/密钥/内网地址 |
| 9 | 测试覆盖 | ✅ | **69 个用例全部通过**（11 个测试类，含 4 个端到端解析用例、4 个删除级联接线用例、14 个排序净化与 Controller 接线用例）；测试目录与 `package` 一致 |
| 10 | 文件清单准确 | ✅ | 11 项变更（3 改 8 增），无遗漏无多余；`docs/sql/` 三文件路径为项目级平铺槽位，无 issue 子目录 |
| 11 | 回归验证 | ⚠️ 部分 | 设计 §11.1 七项已逐条核对落点；**实际运行期回归（既有 16 条菜单可点、既有 `/sys/att/upload.do` >100MB 上传、既有 37 条路由可打开）未在本环境执行**——本环境无数据库与运行期容器，属环境限制，需在具备环境的环节补验 |
| 12 | 既有调用方兼容 | ✅ | 既有调用方识别：`/sys/att/upload.do`（受 multipart 上限调整影响，调高属兼容性放宽）、`asyncRoutes/index.js` 既有 `...system`/`...el` 保留仅追加 `...submission`、`application.yml` 仅改两行数值。无破坏性变更 |
| 13 | 设计第六节已落地 | ✅ | §6.2 字段与控件逐条落 `custom.js`；控件全部为 `BwSearch`/`BwTable`/`BwForm`/`BwUpload`，**无 `el-input`/`el-select`/`el-table`/`el-form`/`el-dialog` 原生组件绕过**（`el-button`/`el-tabs`/`el-progress` 属展示型，设计未限定） |

## 三、清单 B（commit + push 后 3 项）

| # | 确认项 | 结论 |
|---|---|---|
| 1 | 提交成功 | ✅ 见交接评论 commit SHA |
| 2 | 已推送工作分支 | ✅ `feat/LARI-4-standard-job-compare` |
| 3 | 交付回执已发 | ✅ 交接评论含分支、commit、diff 链接 |

## 四、与设计的偏差说明（0 项，复核后已闭环）

| # | 偏差项 | 处理结果 |
|---|---|---|
| 1 | 工程列表接口曾按 §5.2.4 字面「复用」而返回实体，未投影为 `ProjectListVO` | **已修复**：PM 复核裁决「复用接口形态 + 返回 §5.2.4 的 VO 投影」，两条并不互斥——`ExtendController#load` 为 `public` 非 `final`，已覆盖为返回 `ProjectListVO`，`/load.do` 路径与入参不变、前端零改动 |

> 另三处同类「实现了但没接线 / 覆盖后丢契约」的缺口在复核中一并指出并已修复：
> ① `delete.do` 未接级联（框架 `delete` 只删主表，`t_sw_project_file` 留孤儿行）——
> 已覆盖 `BaseAppServiceImpl#delete(String)` / `delete(List)` 委托 `deleteProject`；
> ② **覆盖 `load` 后丢失框架 `checkOrderBySelf` 的排序白名单校验**，`sortName` 可经
> `${}` 拼接进入 `ORDER BY`——已新增 `SortParamSanitizer` 并在 `load` 内接入；
> ③ 自检阶段先前发现并修复的：异步任务体未接线程池、内容页识别未接 POI
> （新增 `SwImportParseTask` + `FileContentTitleReader`）。

### 4.1 覆盖框架方法时必须显式补齐的隐式契约（本轮教训）

覆盖 `ExtendController#load` 带来两处契约丢失，均已补齐：

| 丢失的契约 | 后果 | 补齐方式 |
|---|---|---|
| 方法上的 Spring 映射与日志注解（Java 不继承方法注解） | 覆盖后因缺 `@PostMapping` 直接 404 | 覆盖体内重新声明 `@PostMapping("/load.do")` + `@OperateLog` |
| `buildQueryInfo` → `checkOrderBySelf` 的入参白名单校验 | `sortName` 经 `${}` 拼接进入 `ORDER BY`，形成 SQL 注入面 | 新增 `SortParamSanitizer`，在 `loadProjects` 之前调用，非法即拒绝 |

> **同类覆盖点自查**：本模块只有 `SwProjectController` 继承 `ExtendController`；
> `SwImportController` 继承 `BaseController`，4 个接口均为自定义、不走 `${}` 排序拼接。
> `SwImportBatch_SqlMap.xml` / `SwProjectFile_SqlMap.xml` 虽含同款 `${}` 排序段，但其
> DAO 仅被解析任务与内部服务调用，**无 HTTP 列表入口**，当前不构成可达注入面；
> 若后续为这两张表新增继承 `ExtendController` 的 Controller，必须同样接入
> `SortParamSanitizer`。三个 Mapper 的 `${}` 写法按要求**未改动**。

## 五、单元测试明细（69 例，全通过）

| 测试类 | 用例数 | 覆盖点 |
|---|---|---|
| `FileNameTypeRecognizerTest` | 6 | BR-001 字数优先、同字数「结算>概算>估算」、多类型命中备注、无命中返回 null、空文件名不抛异常、判据来源 NAME |
| `CostFileSelectorTest` | 5 | BR-004 三档择一、同类型只留一份、无造价文件返回空、null 入参、排除原因文案 |
| `VoltageExtractorTest` | 5 | BR-006 标准等级、大小写与空格、非白名单忽略、空值、跳过非法命中后续 |
| `ProjectAggregatorTest` | 5 | BR-003 按最小层级聚合、反斜杠归一、散装文件归根组、null 入参、父目录与末段解析 |
| `SafeZipExtractorTest` | 3 | 正常解压、zip slip 拒绝并记忽略、损坏 zip 返回中止而非抛异常 |
| `BatchProgressHolderTest` | 5 | 百分比线性、除零保护、封顶 100、移除、未初始化返回 null |
| `SwImportAppServiceTest` | 8 | 空文件拒绝、扩展名白名单、remark 超长、批次不存在、空 batchId、完成态 100%、运行态比例、errorMsg 透出 |
| `SwProjectAppServiceTest` | 14 | 列表装配、pageSize 夹逼 100、pageNo 重置、级联删除、空 ID 幂等、FAILED 重跑、非 FAILED 拒绝、不存在拒绝、电压选项空兜底、字典两项、**框架入口 `delete(String)` 级联**、**批量 `delete(List)` 逐条级联**、**批量空列表不触库**、**列表 VO 字段集断言（九项齐全 / 五内部字段不得出现）** |
| `SortParamSanitizerTest` | 8 | **ORDER BY 注入防护**：`sortName` 注入串拒绝（含 5 种变体）、非白名单字段拒绝、合法字段转 `t.UPPER_SNAKE`、父类字段放行、非法 `sortOrder` 拒绝、方向大小写归一、无排序参数放行、null 模型容忍 |
| `SwProjectControllerTest` | 6 | **接线验证（防「实现了但没接线」）**：注入串在到达业务层前被拒且业务层从未被调用、非法方向同前、合法参数放行且下游收到转换后列名、无排序参数放行、null 请求体容忍、业务层异常转失败态 |
| `SwImportParseTaskTest` | 4 | **端到端**：一个 zip 两工程 → 建 2 条工程 + 批次 SUCCESS；结算/概算并存 → 概算标排除但保留记录；空输入 → 批次 FAILED 且不抛异常；损坏 zip 不中断整批 |

**执行命令与结果**：`mvn -o test` → `Tests run: 69, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`

## 六、设计文档问题与建议（提交评审关注）

| # | 问题 | 建议 |
|---|---|---|
| 1 | §5.2.4 写「复用 `ExtendController.load`」，但 §6.2 又要求 `folder_path` 不上送前端——框架 `load` 直出实体，两者冲突 | 在 §5.2.4 补一句「若需字段裁剪，改走 `SwProjectAppService#loadProjects` 投影接口」，或在 §6.2 对 `folder_path` 标注「框架 load 会返回，前端不渲染」 |
| 2 | §7.2「BR-001 两步判据」把「内容页识别」写成必然执行，但 §12.2 第 1 项又说 BT1 不解析——两处对「读内容页」的适用文件范围未界定 | 建议明确「内容页识别仅对 xls/xlsx 生效，其余格式直接落 `NONE`」 |
| 3 | §5.2.1 校验第 4 条「批内工程数 ≤ 500」，但工程数要到聚合后才能确定，请求阶段无法预判 | 建议改为「上传文件数 ≤ 500×N」的代理判据，或把该校验移到异步任务体内并在超限时置 `FAILED` |

## 七、结论

- 后端 3 模块 `mvn compile` + `mvn test-compile` 通过；前端静态语法自检通过（无 `el-table`/`el-form`/`el-dialog` 绕过封装）。
- 单元测试 69/69 通过，其中 4 个为「压缩包 → 工程」端到端用例、18 个为接口接线与注入防护回归用例。
- 169 条 DP 全部有落点，覆盖矩阵无空行。
- 异步链路已完整接通（`batchImport` → 线程池 → `SwImportParseTask` → 落库 → 回写批次）。
- **接口接线已闭环**：`load.do` 返回 §5.2.4 的 `ProjectListVO` 投影（内部字段不出接口）、`delete.do` 级联删除文件行（无孤儿行）、`load.do` 排序参数经白名单净化（堵住 `${}` 注入面），三处均有回归用例锁死。
- 与设计偏差 **0 项**（原 1 项设计矛盾经复核裁决后已闭环）；另附 3 处设计文档改进建议。
- 本报告为编码自检，不构成评审门禁留痕；G3 由代码审查员执行。

---

## 附：R1-1 分页口径整改补记（LARI-22 · 第 2 轮）

> 本节为父单 LARI-10 G3 第 1 轮阻塞项 **B-1（分页口径错误，S1~S5 共 7 处）** 的整改子单 **R1-1（LARI-22）** 追加记录；只追加本单段落，上文原内容未改动。本切片（S1）涉及其中 1 处。

- **根因**：`loadProjects` 把 `beginNum` 当「页码」再乘 `pageSize`；前端 `BwTable urlFetch` 只送 `pageOffset`（1-based 页码）+ `pageSize`，且 `BaseModel.beginNum` 为 `@JsonIgnore` 永不绑定 → 行偏移恒 0，工程列表翻到第 2 页仍返回第 1 页。
- **整改口径（PM 裁决）**：与 S6 `SwResultAppService#normalizeBeginNum`/`#pickPage` 正确实现语义对齐，**不反向修改 S6**；抽取共享工具 `com.bw.test.submission.support.PageParamSupport#resolveRowOffset(pageOffset, beginNum, pageSize)`——`pageOffset > 1` 优先折算 `(pageOffset − 1) × pageSize`，页码停在第 1 页时 `beginNum` 仅作行偏移兜底（负值归零）；`pageSize` 夹逼逻辑不变。
- **本切片落点**：`test/src/main/java/com/bw/test/submission/txn/SwProjectAppService.java:93`（`loadProjects` 内联折算改用工具方法）；`SwProjectController#load` javadoc 同步为 `pageOffset` 口径。
- **单测回改与锁死**：`SwProjectAppServiceTest#shouldResetInvalidPageNo` 改以 `setPageOffset(-5)` 喂页码；新增契约用例 `#shouldConvertPageOffsetToRowOffset`（`pageOffset=2、pageSize=10` → `beginNum=10`）。
- **回归**：`mvn test`（离线）**Tests run: 619, Failures: 0, Errors: 0, Skipped: 0 / BUILD SUCCESS**（基线 613 + 本轮新增 6 条契约用例，S1~S5 联合验证）。
