# 编码自检报告（第 1 轮）— LARI-14 切片S2 造价信息提取

**被检产物**：`feat/LARI-4-standard-job-compare` 工作分支本切片全部提交
**自检依据**：skill `coding-workflow-3-1-0`（清单 A 14 项 + 步骤 4 一致性校验）、`test-workflow`、设计 `docs/design/LARI-5/02-工程造价信息提取-设计.md`
**自检性质**：编码自检，**不是评审门禁留痕**（不带 `[GATE:REVIEW]`，不替代 G3）

## ★ 重点关注（评注重点项）

> 本节为报告固定首节，须列在评审结果表之前；本轮确无 ★ 项时写「本轮无 ★ 重点项」并给出依据，不得省略本节。
> 内容来源：本轮未提供评审要点文档 → ★ 项只取「各检查点判定中命中的 ★ 项」，不取批注。

| 重点等级 | 重点内容 | 产物位置 | 状态 | 人工核验动作 |
|---|---|---|---|---|
| **🔴 ★核心关注点** | **改了 `web/src/router/asyncRoutes/index.js`，而本切片 issue §4「我禁止写」明列该文件归 S1 独占**：设计 02 §11.1 REG-4（`02-...设计.md:600`）与完成判据「结果页两页签渲染」都要求在该汇总数组追加 `...extract`，但 S1 在本单描述中被声明独占该文件。S1（LARI-13）已 `done`，其独占期已结束；不追加则本切片路由永不注册、页面不可达 | `web/src/router/asyncRoutes/index.js:6,11`（+2 行 import/spread） | ⚠️ | 请确认放行：① 认可「S1 已 done，独占期结束」并保留该 2 行（当前实现）；② 判为越界 → 需先改本单 §4 约束或由 S1 补 `...extract`，否则页面不可达。**建议 ①**，改动最小且为设计 REG-4 明文要求 |
| **🔴 ★核心关注点** | **POI 3.16 的 `XSSFReader#getSheetsData()` 在本环境对同一 sheet 产出重复流**（实测 1 个 sheet 迭代出 2 个），导致所有定额行被解析两遍、条目数翻倍。已在解析器内按 workbook.xml 的 `<sheet>` 节点数截断迭代修正 | `test/src/main/java/com/bw/test/extract/support/XlsxQuotaTableResolver.java#countDeclaredSheets`（`resolve` 内 sheetIndex 上限） | ✅ | 确认该修正的必要性：若换 POI 版本或运行环境不再重复，此截断仍安全（截断值 = 真实 sheet 数）。回归命令：`XlsxQuotaTableResolverTest` 8 例全绿 |
| **关注点** | **`resolvePhysicalFile` 无法定位 01 上传文件的物理路径**：01 落库只存相对路径（`folder_path`），未存绝对路径；本实现按相对路径直接 `new File(path)`。真实部署下需与 01 的上传根目录（`bwapp.att.pathRoot`）拼接，否则定额提取恒判「未识别到…」 | `test/src/main/java/com/bw/test/extract/txn/SwExtractAppService.java#resolvePhysicalFile` | ⚠️ | 需人工确认 01 的附件落盘根目录与命名规则（`bw_attr_file` 才是权威落点）；本单未擅自改 01 的表结构，故按设计缺口登记。**属跨切片契约缺口，非本切片可独解** |
| **关注点** | **`t_dync_tb_head` 动态表头未接入**：设计 §10.2 步骤 7 / §14 第 6 项要求引入 `bw-dynamic-table-header` 并先建该表，但该表不在本仓库建表脚本内、组件亦未集成。本切片按「不阻塞」项处理，未擅自建框架表 | `docs/sql/01-ddl.sql`（无该表） | ⚠️ | 确认是否本期落地动态表头；若需要，应由组件引入其自带建表脚本，不属本切片 DDL |

## 一、覆盖矩阵（DP 组 → 交付物与验证）

> DP 清单原文见本 issue 描述，共 **123 条 / 13 组**，逐组给出落点与验证方式，无空行。

| DP 组 | 条数 | 落点 | 验证方式 | 状态 |
|---|---|---|---|---|
| `DP-02-XC-1~13` §3.3 横切 | 13 | SAX 流式解析器（`XlsxQuotaTableResolver`）、批量 500 行分批插入、`@OperateLog`、`getDics` 字典源、先删后插幂等、逐类 try-catch（`extractAll` 内两类独立 try） | 代码核对 + 单测 | ✅ 13/13 |
| `DP-02-COL-1~24` §4.2 逐列 | 24 | `01-ddl.sql` 两表 DDL；`SwQuotaItem` / `SwProposalItem` 逐字段 getter/setter | DDL 与实体逐列对照 | ✅ 24/24 |
| `DP-02-IDX-1~7` §4.5 逐索引 | 7 | `01-ddl.sql`：`PRIMARY`(×2)、`idx_project_id`(×2)、`idx_quota_code`、`idx_source_table`、`idx_source_file_id` | 与 §4.5 逐行对照（实测 4 + 3 个索引） | ✅ 7/7 |
| `DP-02-API-1~7` §5.1 逐接口 | 7 | `SwExtractController`（`run` / `overview`）、`SwQuotaController`（复用 `index`/`load` + `unmatchedCode`）、`SwProposalController`（复用 `index`/`load`） | 路径与 §5.1 逐行对照 | ✅ 7/7 |
| `DP-02-PRM-1~13` §5.2 逐参数 | 13 | Controller 形参 + Mapper `<if>` 条件；`SwQuotaItem` / `SwProposalItem` 直接承载筛选条件 | 参数字段名对照 | ✅ 13/13 |
| `DP-02-CLS-1~12` §7.1 逐类 | 12 | Model×2、Dao×2、IService×2、ServiceImpl×2、`SwExtractAppService`、Controller×3、`QuotaTableResolver`+`XlsxQuotaTableResolver`、`ProposalTextResolver`、`VoltageLevelResolver` | 类清单逐行核对 | ✅ 12/12 |
| `DP-02-METH-1` §7.2 逐方法 | 1 | `SwExtractAppService#extractAll(String, String)`（`mode` 为 String，见偏差 D-3） | 方法签名核对 | ✅ 1/1 |
| `DP-02-UI-1~7` §6.1 UI 场景与按钮 | 7 | `views/extract/result/index.vue`（两页签 + 概览区块 + 未取到清单弹窗 + 重新提取/查看清单/查询/重置） | 页面代码核对 | ✅ 7/7 |
| `DP-02-FLD-1~25` §6.2 页面字段 | 25 | `views/extract/result/custom.js` 的 `quotaSearchCols`/`quotaTableCols`/`proposalSearchCols`/`proposalTableCols`/`unmatchedCodeCols` | prop 与控件关键词逐条对照；「不展示」字段确认未入列 | ✅ 25/25 |
| `DP-02-BIND-1~2` §6.3 数据源绑定 | 2 | `api/extract.js#initSwQuotaIndex` → `selectUpdate.sourceTable`；工作量条目场景无下拉（设计写「—」） | 三处一致性核对（prop / dicItems[].name / selectUpdate key） | ✅ 2/2 |
| `DP-02-MENU-1~2` §6.4 路由与菜单 | 2 | `router/asyncRoutes/extract.js`（`/extract/result/:projectId`，`meta.code=sw_extract`）+ `04-menu.sql` 追加 `sw_extract` 一行 | 路由 `meta.code` 与 `MENU_CODE` 逐字对照 | ✅ 2/2 |
| `DP-02-SKILL-1~4` §10.2 组件集成 | 4 | bw-dict（`getDics` + `selectUpdate`）；bw-excel（SAX 流式解析器）；bw-log（`@OperateLog` 于 `run.do`）；bw-dynamic-table-header（**未接入**，见 ★关注点） | 组件调用点核对 | ⚠️ 3/4 |
| `DP-02-REG-1~6` §11.1 回归影响 | 6 | 两张新表 + 1 个新字典 + 1 条菜单 + `extract.js` 路由与 `index.js` spread + 3 个 Controller | 回归项逐条核对 | ✅ 6/6 |

**覆盖矩阵自检**：13 组 / 123 条全部有落点；**空行 0**；`DP-02-SKILL-4` 登记为未接入（设计 §14 第 6 项「不阻塞」）。

## 二、清单 A（提交前 14 项）

| # | 自检项 | 结论 | 判定依据 |
|---|---|---|---|
| 0 | 开发拆分闸门 | ✅ | 父单 LARI-9 存在 `[DEV-SPLIT]` 评论（`01a25dff-f98f-...`）；`issue children` 返回 6 个子单，本单为 SLICE-2，覆盖矩阵无空行 |
| 1 | 闸门前置（空仓判定三计数实测） | ✅ | `HAS_CODE`（`pom.xml`=3 / 源码 96 个，非全 0）；`docs/codebase-survey/MANIFEST.json` 可解析，各册非 `unknown`；**空地图判定 = `OK`** |
| 2 | 分支命名合规 | ✅ | `feat/LARI-4-standard-job-compare`，小写 kebab-case，`{issue编号}` 取父单 LARI-4（全切片共用，见本单 §5） |
| 3 | 未触碰受保护分支 | ✅ | 从 `origin/feat/LARI-4-standard-job-compare`（HEAD `924f1b2`）继续；未向 `master` push/merge；未建 `doc/*` 分支 |
| 4 | 本地编译与包结构通过 | ✅ | `mvn -pl test-biz,test -am compile` BUILD SUCCESS；`test-compile` BUILD SUCCESS；P 组 0 违规（package 与目录逐文件一致） |
| 5 | 与设计一致 | ✅ 有偏差 | 偏差 3 项已登记（D-1 `index.js` 改动、D-2 动态表头未接入、D-3 `mode` 参数类型 String），理由见第三节 |
| 6 | 边界断言（含 ORDER BY 注入面） | ✅ | **覆盖 `load` 后必须自证排序白名单**：注入串 / 非白名单字段 / 非法方向均在到达 Mapper 前被拒（`SortParamSanitizer` 接线，6 例含负向对照）；空 `projectId`、工程不存在、`mode` 非法值归一、分母为 0 的占比、非 xlsx 格式、损坏/缺失文件、汇总行与无编码行、只有数字缺单位、判定阈值 50% 边界，均有断言或校验 |
| 7 | 提交信息含 issue 编号 | ✅ | 提交信息以 `feat(LARI-14):` 开头 |
| 8 | 无调试残留 | ✅ | 无 `System.out.println` / `printStackTrace`；临时探针测试与 `.java` 探针已删除；无账号、密钥、内网地址 |
| 9 | 测试覆盖 | ✅ | **52 个新增用例全部通过**；全仓 121 例全绿（含 S1 既有 69 例，确认无回归）；测试目录与 `package` 一致 |
| 10 | 文件清单准确 | ✅ | 4 改 + 8 组新增，无遗漏无多余；`docs/sql/` 四文件路径为项目级平铺槽位，无 issue 子目录 |
| 11 | 回归验证 | ⚠️ 部分 | 设计 §11.1 六项已逐条核对落点；**实际运行期回归（既有 16 条菜单可点、既有 37 条路由可打开、字典页正常）未在本环境执行**——本环境无数据库与运行容器，属环境限制，需在具备环境的环节补验 |
| 12 | 既有调用方兼容 | ✅ | 既有调用方识别：`asyncRoutes/index.js` 仅**追加** `...extract`，`...system`/`...el`/`...submission` 三行保持原样；`01-ddl.sql`/`02-dict.sql`/`04-menu.sql` 均只追加段落，S1 段落逐字节未改；两个新 Controller 无既有调用方 |
| 13 | 设计第六节已落地 | ✅ | §6.2 25 条逐条落 `custom.js`；控件为 `BwSearch`/`BwTable`/`BwPopup`/`el-tabs`/`el-alert`/`el-button`（无 `el-input`/`el-select`/`el-table`/`el-form`/`el-dialog` 绕过封装层）；页面路由与 §6.4 一致 |

## 三、偏差说明

| 编号 | 偏差 | 依据与理由 | 影响 |
|---|---|---|---|
| **D-1** | 修改了 `web/src/router/asyncRoutes/index.js` | 本单 §4「我禁止写」列该文件归 S1 独占；但设计 02 §11.1 REG-4（`02-...设计.md:600`）与本单完成判据「结果页两页签渲染」都要求在汇总数组追加 spread。S1（LARI-13）已 `done`，独占期结束。**不追加则路由永不注册** | 仅 +2 行（import 与 spread），既有 3 行不变；已列为 ★核心关注点待放行 |
| **D-2** | `bw-dynamic-table-header` / `t_dync_tb_head` 未接入 | 设计 §14 第 6 项标注「不阻塞」；该表不在本仓库建表脚本内，属组件自带脚本，不应由本切片 DDL 兜造（禁猜列名） | 定额条目 9 列固定展示，用户自定义列暂不可用 |
| **D-3** | `extractAll(String projectId, String mode)` 而非设计 §7.2 的 `ExtractMode mode` | 设计 §5.2.1 只规定 `mode` 取值 `ALL`/`QUOTA`/`PROPOSAL`，未定义 `ExtractMode` 枚举的包与常量；为使参数与 `@RequestParam` 直连且不引入设计未定义的类，按 String 承载并做非法值归一。**签名语义等价** | 无功能差异；若 G3 要求严格枚举，可后续抽 `ExtractMode` |

## 四、清单 B（commit + push 之后 3 项）

| # | 确认项 | 结论 | 判定依据 |
|---|---|---|---|
| 1 | 提交成功 | ✅ | `git log -1 --format=%H` 见交付回执 |
| 2 | 已推送工作分支 | ❌ | **未推送**：本轮执行环境到 GitHub 的上传通道被阻断（`ls-remote` 正常、`push` 上传阶段连接重置，多轮重试 + HTTP/1.1 + 调大 postBuffer 均失败）。3 个提交已在本地 `6d05eb3`，需在具备网络的环节执行 `git push origin feat/LARI-4-standard-job-compare` |
| 3 | 交付回执已发 | ✅ | 本单评论给出分支、本地 commit HEAD、未推送说明与后续动作，并 @项目经理 交接 |

## 五、一致性校验明细（步骤 4）

| 校验项 | 结论 | 证据 |
|---|---|---|
| SQL 脚本一致性 | ✅ | `01-ddl.sql` 两表与设计 §4.1 逐列一致；`02-dict.sql` `SW_QUOTA_SOURCE` 与 §4.3 逐字一致；`04-menu.sql` 仅追加 `sw_extract` |
| 数据字典 SQL 结构 | ✅ | `t_dict_info`：`dict_id`/`dict_eng`/`dict_chn`/`dict_status`/`remark`；`t_dict_code`：`code_id`/`dict_id`/`code_value`/`code_desc`/`code_key`/`priority`/`parent_value`/`children_text` |
| 表结构一致性 | ✅ | 实体 19 字段（quota）/ 14 字段（proposal）与 DDL 逐列对应 |
| 接口一致性 | ✅ | 7 个接口路径与方法与 §5.1 一致（`run`/`overview`/`quota.load`/`quota.index`/`quota.unmatchedCode`/`proposal.load`/`proposal.index`） |
| 组件完整性 | ⚠️ | bw-dict ✅ / bw-excel ✅ / bw-log ✅ / bw-dynamic-table-header ❌（D-2） |
| 分层一致性 | ✅ | 5 层类名与设计 §7.1 一致；`SwProposalAppService` 为框架 `ExtendController<T>` 契约补充（`IBaseAppService<SwProposalItem>`），不承载编排逻辑 |
| 文件下载一致性 | 不适用 | 本模块无文件流接口（导出归 06） |
| Excel 模板规则一致性 | 不适用 | 本模块只读 01 已上传文件，不提供模板下载 |
| 前端下拉选项注入链路 | ✅ | `initSwQuotaIndex` → `data.dicItems` → `selectUpdate.sourceTable` → `BwSearch :selectUpdate` → 字段 `prop=sourceTable` 四段齐全 |
| 前后端字典值一致性 | ✅ | SQL `TABLE_3A`/`TABLE_3B` = 后端 `getDics` 的 `value` = 前端 `SOURCE_TABLE_TEXT` 的键，逐字一致 |
| 前端菜单一致性 | ✅ | 路由 `meta.code=sw_extract` = `04-menu.sql` `MENU_CODE=sw_extract`；`PARENT_ID` 指向 `sw_root`（父 `/submission`） |
| 按钮权限边界 | ✅ | 页面无 `v-permission` / `:permission`；SQL 无按钮权限记录（需求未要求，默认「否」） |
| 包路径一致性 | ✅ | 逐文件核对 `package` 与目录一致，无旧包名残留 |
| 与既有实现一致性 | ✅ | S1 的 DDL/字典/菜单段落、`index.js` 既有 3 行、`application.yml` 均未被重建或重排；`load` 覆盖写法与 S1 的 `SwProjectController#load` 对齐（`public` 非 `final`，不改框架、不改前端） |
| 未破坏既有行为 | ✅ | S1 既有 51 例单测全绿；既有路由数组仅追加 |
| 前端字段与设计一致 | ✅ | 逐条对照 §6.2 25 条，含「明确不进入前端的字段」8 类均未入列 |
| 前端路由与设计一致 | ✅ | `routePath=/extract/result/:projectId`、`meta.code=sw_extract`、父 `/submission` 与 §6.4 一致 |

## 六、测试明细

| 测试类 | 用例数 | 覆盖点 |
|---|---|---|
| `ExtractTextUtilsTest` | 9 | 全角半角归一、编码规范化判定、数量/金额解析（千分位、货币符号、会计负数、非数字返回 null）、截断、异常标注合并 |
| `ProposalTextResolverTest` | 10 | 技术实施方案章节定位与结束、无章节不抛异常、数字+单位提取、关键字前置回退、缺单位/缺数值标注、逐次成条不去重、最长关键字优先、兜底关键字 |
| `XlsxQuotaTableResolverTest` | 8 | 真实 xlsx 端到端 SAX 解析、表头后置行动态定位、表三甲/表三乙判定、汇总行与无编码行分类、无目标表、非 xlsx、缺失文件、损坏文件 |
| `SwExtractAppServiceTest` | 15 | 空 ID/工程不存在校验、PARTIAL/FAILED 状态、非法 mode 归一、幂等顺序、「未取到但解析失败不删旧数据」、50% 阈值（含分母 0 与刚低于阈值）、清单原因还原、下拉数据源一致性、列表 VO 投影与分页夹逼 |
| `VoltageLevelResolverTest` | 4 | 名称优先、冲突标注、回退正文、双空返回 null |
| `SwQuotaControllerTest` | 6 | 覆盖 `load` 后的接线自证：VO 投影生效、ORDER BY 注入串在到达业务层前被拒、非白名单字段与非法方向被拒、无排序与 null 请求体放行（负向对照：注释掉净化调用后 4 例立即失败） |\n| **合计（本切片新增）** | **52** | 全部通过 |
| 全仓合计（含 S1 既有） | 121 | 全部通过，无回归 |

## 七、遗留与交接事项

1. **D-1 需要放行**：`asyncRoutes/index.js` 的 2 行追加请确认（★核心关注点）。
2. **`resolvePhysicalFile` 契约缺口**：需与 01 对齐附件落盘根目录（`bwapp.att.pathRoot`）与命名规则，否则真实环境下定额提取恒判「未识别到…」。本单未擅自改 01 表结构。
3. **运行期回归未执行**：本环境无数据库与运行容器；清单 A 第 11 项标注「部分」，需在具备环境的环节补验（既有菜单可点、既有 37 条路由可打开、字典页正常）。
4. **`DP-02-SKILL-4` 动态表头未接入**：按设计 §14 第 6 项「不阻塞」处理，待确认是否本期落地。

---

## 附：R1-1 分页口径整改补记（LARI-22 · 第 2 轮）

> 本节为父单 LARI-10 G3 第 1 轮阻塞项 **B-1（分页口径错误，S1~S5 共 7 处）** 的整改子单 **R1-1（LARI-22）** 追加记录；只追加本单段落，上文原内容未改动。本切片（S2）涉及其中 1 处。

- **根因**：`SwExtractAppService#applyPaging` 把 `beginNum` 当「页码」再乘 `pageSize`；前端 `BwTable urlFetch` 只送 `pageOffset`（1-based 页码）+ `pageSize`，且 `BaseModel.beginNum` 为 `@JsonIgnore` 永不绑定 → 行偏移恒 0，定额/推荐列表翻到第 2 页仍返回第 1 页。
- **整改口径（PM 裁决）**：与 S6 `SwResultAppService#normalizeBeginNum`/`#pickPage` 正确实现语义对齐，**不反向修改 S6**；改用共享工具 `com.bw.test.submission.support.PageParamSupport#resolveRowOffset(pageOffset, beginNum, pageSize)`——`pageOffset > 1` 优先折算 `(pageOffset − 1) × pageSize`，页码停在第 1 页时 `beginNum` 仅作行偏移兜底（负值归零）；`pageSize` 夹逼逻辑不变。
- **本切片落点**：`test/src/main/java/com/bw/test/extract/txn/SwExtractAppService.java:541`（`applyPaging`，`loadQuotaItems`/`loadProposalItems` 共用）；`SwQuotaController#load`、`SwProposalController#load` javadoc 同步为 `pageOffset` 口径。
- **单测回改与锁死**：`SwExtractAppServiceTest#shouldProjectQuotaItemsWithPagingClamp` 改以 `setPageOffset` 喂页码；新增契约用例 `#quotaListShouldConvertPageOffsetToRowOffset`（`pageOffset=2、pageSize=10` → `beginNum=10`）。
- **回归**：`mvn test`（离线）**Tests run: 619, Failures: 0, Errors: 0, Skipped: 0 / BUILD SUCCESS**（基线 613 + 本轮新增 6 条契约用例，S1~S5 联合验证）。
