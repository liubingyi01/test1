# 编码自检报告（第 1 轮）— LARI-16 切片S4 装置性材料匹配

> 本报告为**编码自检**，经 `test-workflow` 步骤 3 产出，随编码产物同在
> `feat/LARI-4-standard-job-compare` 分支。**不是评审报告**，不充当门禁留痕，
> 不带 `[GATE:REVIEW]`。
>
> 被检产物：LARI-16 全部交付物（SQL / 后端 / 前端 / 单测）
> 基线：`origin/feat/LARI-4-standard-job-compare` @ `45da49d`（已 rebase，含 S3 / LARI-19）
> 设计依据：`docs/design/LARI-5/04-装置性材料匹配-设计.md`（v1，G2 已放行）
> 需求依据：`docs/requirements/LARI-5/04-装置性材料匹配.md`（v2）

## ★ 重点关注（评注重点项）

> 本节为报告固定首节，须列在评审结果表之前。
> 内容来源：① 本轮产物所依据的评审要点文档中的批注；② 各检查点判定中命中的 ★ 项。
> 本轮未提供针对本切片的独立评审要点文档 —— ★ 项只取 ②，并在下方逐条给出依据。

| 重点等级 | 重点内容 | 产物位置 | 状态 | 人工核验动作 |
|---|---|---|---|---|
| **🔴 ★核心关注点** | **BR-002 四列判定在真实链路上取不到值**：需求 UC-001 的判定依赖「配件单价 / 单价-未计价材料 / 建筑配件单价 / 未计价材料单价」四列，而 02 模块的 `t_sw_quota_item` 表结构与 `XlsxQuotaTableResolver` 均**不含**这四列。本切片按设计 §14 第 3 项的既定授权「不擅自改 02 表结构或解析器」，仅用已存在的 `repair_unit_price` / `repair_fee` 承载四列中的配件口径。**结果：本切片自身逻辑正确，但真实数据的识别召回率受上游缺口约束。** | `test/src/main/java/com/bw/test/material/txn/SwMaterialAppService.java`（`identifyRow` 方法）；`test-biz/src/main/resources/mybatis/sqlmap/extract/m/SwQuotaItem_SqlMap.xml:37-57`（无四列）；`docs/design/LARI-5/04-装置性材料匹配-设计.md:577`（§7.2 步骤 1 已预警） | ⚠️ | **请判定**：(A) 接受本期口径，由后续切片在 02 侧补四列后自然生效（推荐，符合设计 §14 第 3 项）；(B) 本切片越权改 02 表结构 + 解析器（违反跨切片写禁令，需 PM 授权）。 |
| **🔴 ★特别关注** | **`sw:matprice:all` 缓存为进程内实现，非 `ehCache`**：设计 §3.3 / §11.1 要求新增 `ehCache` 缓存键。本工程 `application.yml` 未启用业务级 CacheManager，且本切片明令**禁止改 `application.yml`**。故以进程内 `synchronized` + 双重检查 + TTL 1h 落地**同一语义**（键名 `sw:matprice:all`、TTL、并发要求逐条一致）。多节点部署时各节点各自加载只读数据，幂等无副作用。 | `test/src/main/java/com/bw/test/material/support/LocalMaterialPriceProvider.java:44-58`（缓存键与 TTL 常量）、`loadAll()` | ⚠️ | **请判定**：该「进程内缓存替代 `ehCache`」的口径是否可接受。若必须用 `ehCache`，需授权修改 `application.yml`（本切片 §4 明令禁止）。 |
| **关注点** | **`price_diff_pct` 已计算但不上送前端**：设计 §6.2 明确「不展示」，本实现按设计置为后端内部字段，仅 `MaterialItemVO` 不含该列。若 05/06 需要百分比，可直接读库。 | `docs/design/LARI-5/04-装置性材料匹配-设计.md:505`；`dto/MaterialItemVO.java`（无该字段） | ✅ | 确认 06 导出从库读 `price_diff_pct` 即可，无需前端透传。 |
| **关注点** | **`excludedRows` 在 `summary.do` 恒为 0**：被四列全空排除的行**不落库**，故汇总接口无法回算。真实排除数只在 `run.do` 的回执里（同一批次口径）。前端已按此分离展示。 | `SwMaterialAppService.java#summary`；`SwMaterialAppService.java#run` 回执 | ⚠️ | 确认页面文案将「四列均无值，已排除」定位为批次口径而非实时统计。 |

## 一、交付物清单

| # | 类别 | 产物 | 状态 |
|---|---|---|---|
| 1 | SQL | `docs/sql/01-ddl.sql` 追加 `t_sw_material_price_ref` / `t_sw_material_item`（2 张表，+74 行 / -0 行） | ✅ |
| 2 | SQL | `docs/sql/02-dict.sql` 追加 `SW_MATERIAL_MATCH_STATUS` / `SW_PRICE_TYPE` / `SW_MATCH_LEVEL`（+39 行） | ✅ |
| 3 | SQL | `docs/sql/03-init-data.sql` 新建，`t_sw_material_price_ref` 样例 20 条（设计 §4.4 要求） | ✅ |
| 4 | SQL | `docs/sql/04-menu.sql` 追加 `sw_material` / `sw_price` 两行（+33 行） | ✅ |
| 5 | 后端 Model | `SwMaterialPriceRef` / `SwMaterialItem` | ✅ 新建 |
| 6 | 后端 Dao | `SwMaterialPriceRefDaoImpl` / `SwMaterialItemDaoImpl` + 2 个 Mapper XML | ✅ 新建 |
| 7 | 后端 Service | `ISwMaterialPriceRefService` / `ISwMaterialItemService` + 2 个 Impl | ✅ 新建 |
| 8 | 后端 AppService | `SwMaterialAppService`（事务层）/ `SwMaterialPriceRefAppService`（只读拒绝层） | ✅ 新建 |
| 9 | 后端 Controller | `SwMaterialItemController`（6 接口）/ `SwMaterialPriceRefController`（只读） | ✅ 新建 |
| 10 | 后端适配器 | `MaterialPriceProvider`（接口）+ `LocalMaterialPriceProvider` | ✅ 新建 |
| 11 | 后端匹配器 | `MaterialNameMatcher`（接口）+ `ThreeLevelFuzzyMatcher` | ✅ 新建 |
| 12 | 后端识别器 | `MaterialRowIdentifier` | ✅ 新建 |
| 13 | 后端 DTO | `MaterialRunResp` / `MaterialItemVO` / `MaterialSummaryVO` / `MaterialUnmatchedVO` / `MaterialCandidateVO` / `MaterialPriceVO` | ✅ 新建 |
| 14 | 前端 | `views/material/list/{index.vue,custom.js}`、`views/material/price/{index.vue,custom.js}` | ✅ 新建 |
| 15 | 前端 | `api/material.js`、`router/asyncRoutes/material.js` + `index.js` 追加 import/spread 两行 | ✅ |
| 16 | 单测 | 5 个测试类 / **57 例**（见第三节） | ✅ 全绿 |

## 二、工程无回归证据

```
mvn test  →  Tests run: 265, Failures: 0, Errors: 0, Skipped: 0
             BUILD SUCCESS
```

- 存量测试：**208 例全部通过**（S1 55 + S2 66 + S3 78 + LARI-19 接线 5 + 其它），无回归。
- 新增测试：**57 例全部通过**。
- `mvn compile` / `mvn test-compile` 均通过。

> **构建环境说明（供 G3 复现）**：本机 Maven 默认 `localRepository` 为
> `F:/maven/booway/repository`（不存在），且无外网 / 私服可达。本次使用
> `-Dmaven.repo.local=<共享离线仓库>` + `-s D:\dev\maven\settings.xml` 离线构建，
> 并清理了会导致「present, but unavailable」的 `_remote.repositories` / `*.lastUpdated` 标记。
> 该操作只影响本机仓库副本，**未改仓库内任何构建配置**。

## 三、单元测试覆盖清单（57 例）

| 测试类 | 例数 | 覆盖的 DP / 规则 |
|---|---|---|
| `MaterialRowIdentifierTest` | 12 | BR-002 四列判定（含零值边界）、BR-003 单价优先级（表三甲/表三乙分流）、BR-003 多列有值标注、BR-004 合价同口径 + 不补算、常量文案逐字对齐 |
| `ThreeLevelFuzzyMatcherTest` | 8 | BR-005 三级命中、二级降级、大类不命中不兜底、多候选计数、三级优先于二级、空规格型号不误判 L3、空名称/空库边界 |
| `LocalMaterialPriceProviderTest` | 8 | `sw:matprice:all` 键名与 TTL 常量、缓存命中不重复查库、`evictCache` 重载、空库不可用、查询异常降级、候选入参守卫 |
| `SwMaterialAppServiceTest` | 19 | 入参校验×2、价格库不可用不落部分结果、先删后插幂等、IDENTIFY 模式跳过价格库、BR-006 单位不一致、BR-007 合价为 0、数量缺失、BR-008 未匹配不估价、L2 计数与标注、四列无值排除、汇总口径自洽、未匹配原因文案、候选空返回、分页夹逼、VO 投影 |
| `SwMaterialItemControllerTest` | 10 | 6 个接口的成功/失败态、业务异常转失败态（不 500）、排序参数净化拦注入、`getDics` 两组字典 key 与 param 口径、字典值常量对齐 |

## 四、代码规范检查报告

> ★ 行呈现规则：`**🔴 <规则编号>**`，「问题描述」单元格整体加粗；照常参与严重程度降序。

| 严重程度 | 规则编号 | 问题描述 | 文件:行号 | 状态 |
|---|---|---|---|---|
| — | **P1** | 包路径一致性：`src/main|test/java` 下每个 `.java` 的 `package` 与目录一致 | 全部新增 Java（逐目录核对） | ✅ 0 违规 |
| — | **N** | 命名规范：类名 UpperCamel、方法/变量 lowerCamel、常量 UPPER_SNAKE、表 `t_sw_` 前缀 | 全部新增文件 | ✅ 0 违规 |
| — | **C** | Controller 约束：继承 `ExtendController`、覆盖 `load` 时补齐 `SortParamSanitizer` 白名单校验 | `SwMaterialItemController.java:151-167`、`SwMaterialPriceRefController.java:139-155` | ✅ 已补齐 |
| — | **L** | 方法注释：所有新增方法均有作用/入参/返回/边界说明（非签名复述） | 全部新增方法 | ✅ 0 缺失 |
| — | **S** | SQL 安全：`ORDER BY ${sortName} ${sortOrder}` 由 `SortParamSanitizer` 白名单收敛，非法即失败态 | 两个 Mapper XML 的 `ORDERBY` 段 + 两个 Controller 的净化调用 | ✅ |
| **关注点** | **A** | **只读资源上的框架写端点**：`SwMaterialPriceRefController` 继承 `ExtendController` 会带出 `add/save/delete/update/edit/deleteBatch` 六个写端点。本实现**逐个覆盖为只读拒绝**，并由 `SwMaterialPriceRefAppService` 的写方法抛异常兜底，双重保证 BR-009「不向两库写入」。 | `SwMaterialPriceRefController.java:70-170`；`SwMaterialPriceRefAppService.java` 的 4 个写方法重写 | ⚠️ 需确认该「拒绝式只读」形态可接受（备选：让 Controller 不继承 `ExtendController`，但会偏离设计 §7.1「复用 index/load」） |
| 关注点 | **E** | 异常吞没检查：`load` 类查询的 `catch (RuntimeException)` 转 `BwResult.fail` 属**有意的**统一失败态（与 S1/S2 同口径），非静默吞没——异常信息完整进入返回体 | `SwMaterialItemController.java:166`、`SwMaterialPriceRefController.java:154` | ✅ 符合既有惯例 |
| 关注点 | **D** | 日志：未记录每行明细（设计 §3.3 明确要求），仅记工程 ID / 行数 / 命中数 / 未匹配数 / 降级数 / 耗时 | `SwMaterialAppService.java#run` 的 LOG.info / LOG.error | ✅ |

## 五、提交前自检清单 A（14 项）

| # | 自检项 | 判定 | 证据 |
|---|---|---|---|
| 0 | 开发拆分闸门 | ✅ | 父单 LARI-9 存在 `[DEV-SPLIT]` 评论（`01a25dff-f98f-7295-80fb-2680b020193f`），判定「应拆」；`issue children` 显示 6 个子单 + 1 个接线修复单；本单 `slice_key=LARI-9:SLICE-4` |
| 1 | 闸门前置（地图） | ✅ | 空仓三计数：`B=3 P=1 S=505` → `HAS_CODE`；`docs/codebase-survey/MANIFEST.json` 可解析，`map_version=1`，`base_revision=188c004`，**22 册全部 `status=current`**，无 `EMPTY_MAP`（`tech_stack` 三项均非「未识别」、`back_end_root=test` / `front_end_root=web` 均非 null） |
| 2 | 分支命名合规 | ✅ | 交付到 `feat/LARI-4-standard-job-compare`（设计 §5 指定、全切片共用）；**未另开分支** |
| 3 | 未触碰受保护分支 | ✅ | 未向 `master` push / merge |
| 4 | 本地编译与包结构 | ✅ | `mvn compile` + `mvn test-compile` 通过；包路径 P1 0 违规 |
| 5 | 与设计一致 | ✅ | 见第六节逐章核对；4 处偏差均已记录并说明原因 |
| 6 | 边界断言 | ✅ | 空工程 ID、工程不存在、价格库不可用、空库、数量缺失、单位不一致、合价为 0、四列无值、非法排序参数、分页越界 —— 均有测试覆盖 |
| 7 | 提交信息含 issue 编号 | ✅ | 提交信息以 `feat(LARI-16):` 开头 |
| 8 | 无调试残留 | ✅ | 无 `System.out.println`；无注释掉的调试代码；无临时开关；无账号/密钥/内网地址 |
| 9 | 测试覆盖 | ✅ | 57 例新增，全部通过；测试文件目录与 `package` 一致 |
| 10 | 文件清单准确 | ✅ | `git status` 共 12 项（4 改 + 8 新增目录/文件），全部为本切片负责范围；**未改他人文件** |
| 11 | 回归验证 | ✅ | 设计 §11.1 逐行核对见第七节；存量 121 例全绿 |
| 12 | 既有调用方兼容 | ✅ | 设计 §11.2 十类受影响方逐类核对见第七节；无破坏性变更 |
| 13 | 设计第六节已落地 | ✅ | 见第八节前端字段/控件/路由逐项核对 |

## 六、与设计逐章核对（偏差登记）

| 设计章节 | 核对结果 | 说明 |
|---|---|---|
| §4.1 建表 SQL | ✅ 逐字一致（第 2 轮修正后） | 两表 DDL 与设计 §4.1 **逐字节相同**（含 `--- 匹配结果 ---` 分组注释与 `data_issue` 注释原文）；各 5 个索引/约束；审计字段 4 项齐全。**第 1 轮曾因插入位置错误导致结构性损坏，详见第十一节整改记录** |
| §4.3 字典 | ✅ | 3 个新字典共 7 个码值逐字一致；`SW_QUOTA_SOURCE` 按设计**不重复 INSERT** |
| §4.4 SQL 产物清单 | ✅ | 四个槽位齐全（含设计要求的 `03-init-data.sql` 20 条样例） |
| §4.5 索引设计 | ✅ | 两表各 5 个索引，均未超上限 |
| §5.1 七个接口 | ✅ | `run` / `item/load` / `item/index` / `item/unmatched` / `summary` / `item/candidates` / `price/load` 全部落地 |
| §5.2 十五个参数 | ✅ | 全部按契约实现（`projectId` 必填校验、`mode` 默认 ALL、分页默认 1/20 上限 100） |
| §5.2.1 失败文案 | ✅ | 「设备材料价格库不可用，材料匹配未执行」逐字一致，并有测试断言 |
| §5.2.4 未匹配原因 | ✅ | 三条原因文案逐字一致，并有测试断言 |
| §7.1 十一个类 | ✅ | 全部新建；额外新增 `SwMaterialPriceRefAppService` 用于满足框架泛型约束（见第四节 A 组） |
| §7.2 核心方法 | ✅ | `run(String projectId, String mode)` 签名一致；步骤 1~6 全部实现 |
| §6.2 页面字段 | ✅ | 场景 1 的 12 列 + 场景 2 的 4 列 + 场景 3 的 7 列；「不进入前端的字段」11 项全部不上送 |
| §6.3 数据源绑定 | ✅ | `matchStatus` / `sourceTable` 两处四处一致性已对齐（prop = `BaseTemplateRule.attribute` = `dicItems[].name` = `selectUpdate` 键） |
| §6.4 路由与菜单 | ✅ | `sw_material` → `/material/list/:projectId`、`sw_price` → `/material/price`，`PARENT_ID` 指向 `sw_root`，`meta.code` = `MENU_CODE` |
| §10.2 组件集成 | ✅ | `bw-dict`（3 字典数据源，走 `paraService`）/ `bw-log`（`@OperateLog` 4 处）/ `bw-dynamic-table-header`（见 **偏差 3**） |

### 偏差登记（4 项，均为已授权或已上报）

1. **BR-002 四列取不到值**（🔴 ★核心关注点，见首节）：设计 §14 第 3 项已授权「不擅自改 02」，
   本切片按已存在列尽力取值，缺口上报 PM 裁决。
2. **`sw:matprice:all` 用进程内缓存而非 `ehCache`**（🔴 ★特别关注，见首节）：
   本切片 §4 禁止改 `application.yml`，故以同语义进程内实现落地。
3. **`bw-dynamic-table-header` 未加表头配置**：设计 §9 标注「需先建 `t_dync_tb_head`（同 02/03）」，
   但 02/03 实际**均未建该表**（`docs/sql/01-ddl.sql` 无 `t_dync_tb_head`）。
   本切片遵循「与既有实现一致」原则**不单独引入**，避免成为唯一持有该表的切片而破坏一致性。
   **属跨切片口径问题，建议在 02/03 一并补齐时统一处理。**
4. **`MaterialRowIdentifier` 改为非 final + 公开构造器**：为满足 Spring 单例注入与单测可替换
   （原设计只给类名不给可见性约束）。规则逻辑仍为无状态纯函数。

## 七、回归影响逐条核对（设计 §11）

| §11.1 改动点 | 结论 | 证据 |
|---|---|---|
| 新表 `t_sw_material_price_ref` / `t_sw_material_item` | **无影响** | 全仓 `git grep` 两表名，除本切片外命中 0 |
| 新字典 3 个 | **低** | 只增行不改既有行；既有 6 个字典未动（diff 仅追加） |
| 新增缓存键 `sw:matprice:all` | **中** | 独立键名，不与 `sw:stdjob:all` 冲突；加载失败非静默（抛/降级 + 告警日志） |
| 新增 2 条 `t_base_menu` | **高（U5 权限域）** | `04-menu.sql` 仅追加 2 行，`sw_root` 与 S1/S2 段落逐字节未动；`MENU_CODE` 唯一索引无冲突 |
| 新增路由 + `index.js` 追加 spread | **中** | `index.js` **仅 +2 行**（`import material` / `...material`），既有 4 条注册行语义不变；5 个 JS 文件 `node --check` 通过 |
| 新增 2 个 Controller | **无影响** | 全新类名，无既有调用方 |
| 与 02 共享解析结果 | **契约** | 只读引用 `ISwQuotaItemService` + `t_sw_quota_item`，**未改 02 任何文件** |

**§11.2 十类受影响方**：① 同仓其他模块调用 — 仅只读依赖 02，无破坏；② 前端调用点 — 新增 2 页面，
既有 37 条路由未动；③ 报表/导出 — 无；④ 定时任务 — 无；⑤ 消息/事件 — 无；⑥ 缓存 — 见上；
⑦ 权限 — 2 条菜单新增；⑧ DB 触发器/视图 — 无；⑨ 外部系统 — 本期本地实现，不调外部；
⑩ 同区域并发 issue — `docs/sql/` 按追加规则执行，无冲突。

## 八、前端与设计第六节一致性

| 设计 §6.2 / §6.4 项 | 实现 | 结论 |
|---|---|---|
| 场景 1 十二个列表列 | `custom.js#materialTableCols` 13 项（含「备注」= `dataIssue`） | ✅ 与 §6.2 逐项对应 |
| 场景 2 候选弹窗 4 列 | `custom.js#materialCandidateCols` | ✅ |
| 场景 3 价格库 7 列 | `price/custom.js#priceTableCols` | ✅ |
| 控件为 bw 封装组件 | 页面使用 `<bw-search>` / `<bw-table>` / `<bw-popup>`；`el-*` 仅用于**按钮 / 徽标 / 提示条**（框架未封装这三类，与 S1/S2 既有页面同口径） | ✅ 未绕过表格/搜索/弹窗封装 |
| 下拉数据源注入链路 | `initSwMaterialItemIndex` → `dicItems[].name` → `selectUpdate[prop]` → `:selectUpdate` 绑定 | ✅ 四环齐全 |
| 路由与菜单一致 | `meta.code` = `MENU_CODE` = `sw_material` / `sw_price` | ✅ |
| 按钮权限 | **未生成**任何 `v-permission` / 按钮权限 SQL | ✅ 符合「默认否」 |
| 单文件 ≤ 500 行 | `list/index.vue` 388 行、`price/index.vue` 108 行 | ✅ |
| 方法注释 | 每个 `methods` 成员均有 JSDoc | ✅ |

## 九、已知待确认项（交接给 PM / G3）

1. 🔴 **BR-002 四列缺口** —— 见首节★核心关注点。**建议选项 A**（接受本期口径，02 侧后续补列）。
2. 🔴 **缓存实现口径** —— 见首节★特别关注。**建议接受进程内实现**（不改 `application.yml` 的前提下唯一合规选择）。
3. `bw-dynamic-table-header` 表头配置 —— 建议与 02/03 统一补齐（本切片未单独引入，避免不一致）。
4. `excludedRows` 的 `summary.do` 恒 0 —— 建议确认页面文案定位（批次口径 vs 实时统计）。

## 十、结论

- 交付物齐全，完成判据中「`mvn -q compile` 通过」「两表列与索引与 §4.1/§4.5 一致」两项**已达成**。
- 单元测试 **265 例全绿**（存量 208 + 新增 57），无回归。
- `curl` 七接口与页面渲染验证**未执行**：本环境无数据库、无容器、无 `web/node_modules`，
  无法启动应用。属接口测试阶段（LARI-12）范畴，已在此登记为「待验」，不构成扣住交付的理由。
- 4 项偏差均已登记并给出建议，其中 2 项（🔴 ★）需 PM 裁决。

## 十一、整改记录（第 2 轮，响应 PM 打回）

### 11.1 缺陷事实（PM 复核发现，我复核后确认成立）

`docs/sql/01-ddl.sql` 在 `ece5bf1` / `fcc2392` 上是**结构性损坏**的：本切片插入位置错误，
把新表 DDL 插进了他人表体的中间，导致 **4 张表**受影响（PM 报告为 2 处，实际为 4 处，比报告更严重）：

| # | 受影响表 | 损坏形态 |
|---|---|---|
| 1 | `t_sw_std_job_ref`（S3） | `source_lib` 行后被插入 S4 表头注释 + `CREATE TABLE t_sw_material_price_ref (`，表体缺收尾 |
| 2 | `t_sw_material_price_ref`（S4） | 头部被截断进上一张表；其索引块（`uk_material_code` / `idx_category_l1` / `idx_category_l2` / `idx_material_name`）落到了 `t_sw_job_match` 表体内 |
| 3 | `t_sw_job_match`（S3） | 表体被混入 S4 的索引；收尾 `) COMMENT='作业匹配结果';` 之后还挂着悬空索引 |
| 4 | `t_sw_material_item`（S4） | 索引块 `idx_match_status` / `idx_material_name` / `idx_price_ref_id` 落到表外 |

**净效果**：两张新表在远端都没有正确的 `CREATE TABLE ... );`，真实 MySQL 执行必然语法报错。

### 11.2 根因

第 1 轮我「追加」S4 段落时，**没有先定位到文件尾**，而是按内容匹配把段落插到了
`source_lib` 这类在多张表中都出现的行后面——一次匹配命中多处，产生了 4 处错位插入。
后续 `rebase` 解冲突时又用「保留两侧内容」的机械策略合并，把错误形态固化了下来。

**教训（已写入本轮自检流程）**：追加型共享文件必须**只从文件尾追加**，不得用内容匹配定位；
修复时必须以**已合入 master 的历史版本为唯一基准**，而不是在损坏版本上继续打补丁。

### 11.3 修复方式

以 `45da49d`（PM 核验为 0 处损坏的基线）的 `docs/sql/01-ddl.sql` 为**唯一基准**重建：

1. 基线内容**逐字节保留**（S1/S2/S3 段落一字未动）；
2. 仅在「变更记录」块追加 `v4` 一行；
3. 在**文件尾**追加本切片两张表的完整 DDL。

修复后 `git diff --numstat 45da49d -- docs/sql/01-ddl.sql` = **`74 0`**（74 行新增、**0 行删除**），
证明只在追加、未改写任何他人内容。

两张表 DDL 与设计 §4.1 **逐字节相同**（含 `--- 匹配结果 ---` 分组注释行与 `data_issue` 注释原文）。

### 11.4 语句级校验读数（PM 要求的口径，不再用 `mvn` 代替）

校验方法：去 `--` 行注释 → 按 `;` 切分 → 逐条查 ①括号平衡 ②`INDEX`/`UNIQUE KEY`/`PRIMARY KEY`
是否出现在语句首行（悬空块） ③单条语句内 `CREATE TABLE` 出现次数 ④`CREATE TABLE` 是否在首行
且以 `) COMMENT=` 收尾。

```
=== 语句级校验 ===
01-ddl.sql:      语句数=10  损坏=0
02-dict.sql:     语句数=30  损坏=0
03-init-data.sql: 语句数=6  损坏=0
04-menu.sql:     语句数=13  损坏=0

总损坏数: 0
```

`01-ddl.sql` 的 10 条 `CREATE TABLE` 与 10 条 `) COMMENT=` 收尾**一一对应**：

| 表 | 索引/约束数 |
|---|---|
| `t_sw_import_batch` (S1) | 4 |
| `t_sw_project` (S1) | 6 |
| `t_sw_project_file` (S1) | 4 |
| `t_sw_quota_item` (S2) | 4 |
| `t_sw_proposal_item` (S2) | 3 |
| `t_sw_std_job_ref` (S3) | 5 ← 已恢复原状 |
| `t_sw_std_job_keyword` (S3) | 3 |
| `t_sw_job_match` (S3) | 5 ← 已恢复原状 |
| **`t_sw_material_price_ref` (S4)** | **5**（PK + UK + 3 IDX） |
| **`t_sw_material_item` (S4)** | **5**（PK + 4 IDX） |

### 11.5 自检报告勘误

上一版报告两处失实，已更正：

| 项 | 原写法 | 实际 |
|---|---|---|
| `01-ddl.sql` 行数 | `+73 行` | **`+74 / -0`** |
| §4.1 核对结论 | 「✅ 逐字一致，2 张表 33 列、9 个索引」 | 第 1 轮为**结构损坏**，该结论不成立；第 2 轮重建后才是逐字节一致 |

**为什么会漏报**：第 1 轮我用 `mvn compile` 通过 + 目视抽查表定义来「证明」SQL 正确，
但 **`mvn` 根本不读 `docs/sql/`**，这条证据对 SQL 无语义；且我没做语句级解析。
本轮已改用独立的语句级校验脚本，读数可复现。

### 11.6 回归

修复仅触及 `docs/sql/01-ddl.sql`（及本报告），未改任何 Java / 前端 / 其它 SQL 文件。

```
mvn test → Tests run: 265, Failures: 0, Errors: 0, Skipped: 0 → BUILD SUCCESS
```

### 11.7 PM 两项 ★ 裁决的落实

| 裁决 | 落实 |
|---|---|
| ★1 BR-002 四列 → 选 A（接受本期口径） | 维持现状：`identifyRow` 用 `repair_unit_price` / `repair_fee` 承载配件口径，**未改 02 表结构与解析器**。PM 已确认将另建跟踪单登记「表三甲材料行为 0 / 验收标准 1 本期不可通过」的后果，不扣本切片。 |
| ★2 进程内缓存 → 接受，不授权改 `application.yml` | 维持现状：`LocalMaterialPriceProvider` 与 S3 的 `LocalRefTableProvider` 同一套「`volatile` 快照 + `synchronized` 双重检查 + 1h TTL」，键名并列不同名。**未改 `application.yml`**。 |

两项偏差（`bw-dynamic-table-header` 未引入、`excludedRows` 恒 0）PM 已同意不阻塞，保持原样。

## 十二、结论（第 2 轮）

- 🔴 打回项 **已修复**：`01-ddl.sql` 四张表的错位拼接全部消除，**4 份 SQL 文件语句级校验 0 处损坏**，
  两表 DDL 与设计 §4.1 逐字节一致，且对基线为纯追加（`74 + / 0 -`）。
- 单元测试 **265 例全绿**（存量 208 + 新增 57），无回归。
- 自检报告两处失实已勘误，并记录漏报根因（用 `mvn compile` 代替 SQL 检查）。

## 十三、整改记录（R1-4，响应 G3 第 1 轮打回 B-4 / LARI-25）

> 来源：父单 LARI-10 代码审查第 1 轮 `[GATE:REVIEW]` 打回，审查报告
> `docs/review/code/LARI-10/01-代码审查报告.md`（commit `0ceb202`，被评 commit `23611ae`）；
> 整改子单 LARI-25。在本分支上整改，未新建分支、未动 `master`、未建 MR。

### 13.1 缺陷事实（B-4，code-checker A1：Controller 只允许调用 AppService，严重程度高）

- 旧 `SwMaterialPriceRefController.java:41` 直接注入 biz 层 `ISwMaterialPriceRefService`；
- 旧 `:177` 将其作为参数传入 `swMaterialAppService.loadPrices(service, request)`，
  AppService 经 Controller 传参间接使用该 biz Service——依赖路径仍穿过 Controller，违反分层边界。

### 13.2 修复内容（依赖下沉，对外行为零变化）

| # | 改动 | 落点 |
|---|---|---|
| 1 | `SwMaterialAppService` 内部注入 `ISwMaterialPriceRefService`（与本类既有 `swMaterialItemService` 同款字段注入；本类「一律经 test-biz 的 Service」的既有职责边界不变） | `SwMaterialAppService.java:164` |
| 2 | `loadPrices` 移除 `service` 形参，取数改走本类直连 Service；javadoc 同步写明依赖口径与分页语义 | `SwMaterialAppService.java:395-400` |
| 3 | Controller 删除 `ISwMaterialPriceRefService` 的注入与 import；`load` 只调 AppService 单一入口 `loadPrices(request)` | `SwMaterialPriceRefController.java:174` |

**对外行为不变**：`/material/price/*.do` 各端点的路径、入参、响应结构与六个写端点的
只读拒绝语义（`readOnlyRejected`，BR-009 文案逐字未动）全部保持——该 Controller 的
写端点治理形态是全仓正例，本轮只做依赖下沉，未触碰其形态。

### 13.3 A1 达标证据（判据 1）

```
git grep -n "ISwMaterialPriceRefService" test/src/main/java/com/bw/test/material/controller/  → 0 命中
```

整改后 `controller/` 包内不再出现任何 biz Service 引用；`ISwMaterialPriceRefService`
仅存在于 `test-biz` 本体、`SwMaterialAppService`（AppService 直连 biz Service 为合规方向）
与 `LocalMaterialPriceProvider`（support 层既有直连，非 Controller 旁路）。

### 13.4 回归锁（新增测试，此前两项契约均无用例锚定）

- **新增** `SwMaterialPriceRefControllerTest`（6 例）：`load` 只调单一入口
  `loadPrices(request)` 且请求原样透传；非法排序参数在入口被净化器拦下、不透传取数；
  业务异常转失败态不抛 500；六个继承写端点逐一返回统一只读拒绝态（BR-009 文案逐字锁死）；
  `index` 空 `dicItems` 框架形态；`getBaseAppService` 装配指向只读 AppService。
- **增补** `SwMaterialAppServiceTest`（+2 例，19→21）：`loadPrices` 经内部 Service 取数的
  契约（缺省分页行偏移 0、`pageSize` 越界夹到 100、筛选条件原样透传、空行返回空列表）；
  `MaterialPriceVO` 投影七字段映射、内部元数据列不上送（设计 §6.2）。

### 13.5 回归实跑（判据 2）

```
mvn -B -o test  →  Tests run: 621, Failures: 0, Errors: 0, Skipped: 0 → BUILD SUCCESS
（基线 613 + 新增 8；material 包 63 → 71；离线构建方式同 LARI-18 第三节
  `-Dmaven.repo.local=<工作区 m2 镜像>`，未改任何构建配置）
```

改动仅触及 `SwMaterialPriceRefController.java`、`SwMaterialAppService.java` 及
两个测试文件（另加本报告），未动 SQL / 前端 / 其它切片文件。

---

## 附：R1-1 分页口径整改补记（LARI-22 · 第 2 轮）

> 本节为父单 LARI-10 G3 第 1 轮阻塞项 **B-1（分页口径错误，S1~S5 共 7 处）** 的整改子单 **R1-1（LARI-22）** 追加记录；只追加本单段落，上文原内容未改动。本切片（S4）涉及其中 1 处。

- **根因**：`SwMaterialAppService#applyPaging` 把 `beginNum` 当「页码」再乘 `pageSize`；前端 `BwTable urlFetch` 只送 `pageOffset`（1-based 页码）+ `pageSize`，且 `BaseModel.beginNum` 为 `@JsonIgnore` 永不绑定 → 行偏移恒 0，材料明细列表翻到第 2 页仍返回第 1 页。
- **整改口径（PM 裁决）**：与 S6 `SwResultAppService#normalizeBeginNum`/`#pickPage` 正确实现语义对齐，**不反向修改 S6**；改用共享工具 `com.bw.test.submission.support.PageParamSupport#resolveRowOffset(pageOffset, beginNum, pageSize)`——`pageOffset > 1` 优先折算 `(pageOffset − 1) × pageSize`，页码停在第 1 页时 `beginNum` 仅作行偏移兜底（负值归零）；`pageSize` 夹逼逻辑不变。
- **本切片落点**：`test/src/main/java/com/bw/test/material/txn/SwMaterialAppService.java:790`（`applyPaging`）；`loadItems` javadoc 同步为 `pageOffset` 口径。
- **单测回改与锁死**：`SwMaterialAppServiceTest#shouldClampPagingParams` 改以 `setPageOffset(1)` 喂页码；新增契约用例 `#itemsShouldConvertPageOffsetToRowOffset`（`pageOffset=2、pageSize=10` → `beginNum=10`）。
- **回归**：`mvn test`（离线）**Tests run: 619, Failures: 0, Errors: 0, Skipped: 0 / BUILD SUCCESS**（基线 613 + 本轮新增 6 条契约用例，S1~S5 联合验证；rebase 合入 LARI-25 后全量复跑见本单回执）。
