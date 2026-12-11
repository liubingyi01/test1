# 编码自检报告（LARI-23 增量 · G3 第 1 轮整改 R1-2 Controller 写端点治理）

> 本件是**编码自检报告**（`self-check-*`），经 `test-workflow` 步骤 3（编码自检）产出，**不是评审报告**、
> **不充当门禁留痕**、**不带 `[GATE:REVIEW]`**。
> 性质：**整改增量说明**——只覆盖 G3 代码审查第 1 轮（被评 `23611ae`，报告
> `docs/review/code/LARI-10/01-代码审查报告.md` @ `0ceb202`）阻塞项 **B-2（→R1-2）** 的整改；
> S1~S6 全量自检见 `docs/self-check-1-代码自检报告*.md`，本单不重复其内容。
> 本轮整改无 `[GATE:LEDGER]` 台账编号可落（审查报告记载 LARI-10 评论历史 `[GATE:LEDGER]` 0 条），
> 整改对应关系以评审报告 **B-2 → R1-2** 条目为准。

## ★ 重点关注（评注重点项）

> 本节为报告固定首节。内容来源：①《01-代码审查报告.md》「代码规范检查报告」中 B-2 的 🔴 ★ 批注原文；
> ② 本单整改检查点命中项。未提供其他评审要点文档，不虚构批注。

| 重点等级 | 重点内容 | 产物位置 | 状态 | 人工核验动作 |
|---|---|---|---|---|
| **🔴 ★核心关注点** | **B-2 原文要点：写端点暴露 + `/compare` 双注册**。框架 `ExtendController`（javap 实证）公开继承 `add/save/delete/deleteBatch/edit/update` 且逐一标注 `@RequestMapping(POST)`；5 个新 Controller 此前只覆写 `index/load`，30 个继承写端点裸注册；`SwCompareDetailController` 与 `SwCompareSummaryController` 共用类级前缀 `/compare` → 同一 path+POST 双 bean 重复注册 → **Spring ambiguous mapping 启动失败风险**；引擎表获得单行直写入口破坏重算语义。本单按仓内正证 `SwMaterialPriceRefController.java:81-144` 的 `readOnlyRejected` 先例，5 个 Controller **全量覆写 6 个继承写方法并拒绝**，覆写路径全部拆分/唯一化 | §二矩阵：`SwCompareDetailController.java:88-159`、`SwCompareSummaryController.java:77-147`、`SwJobMatchController.java:90-160`、`SwStdJobRefController.java:72-142`、`SwMaterialItemController.java:83-153` | ✅ | `git grep -n "@PostMapping" -- <5 个 Controller>` 每员恰中 6 条写路径；确认无任何一个仍映射到基类实现 |
| **🔴 ★核心关注点** | **B-2 整改要求硬约束：前端路径零变更**。评审要求「前端已按 `/compare/detail/*.do`、`/compare/summary/*.do` 调用，回归不得改前端路径」。本单新增 30 条拒绝路径全部落在既有读段前缀之下（`/compare/detail/`、`/compare/summary/`、`/matchjob/`、`/matchjob/stdJob/`、`/material/`），**`web/**` 一行未改** | §三前后端调用面比对表；`git diff --name-only` 不含 `web/` 任何文件 | ✅ | 比对 `web/src/api/compare.js`、`matchjob.js`、`material.js` 全部调用路径（§三）与新拒绝路径应零交集；确认既有业务端点 `run/index/load/saveReason/overThreshold/threshold` 等签名未动 |
| **🔴 ★特别关注** | **证据形态（评审要求「启动级冒烟**或**静态覆写核对」二选一）**。本单选 **② 静态覆写矩阵 + 机器守卫测试**：新增 `ControllerWriteEndpointGuardTest`（4 例，反射断言覆写关系 + 30 条有效路径全局唯一 + detail/summary 分段不相交 + 拒绝语义），比 `git grep` 更强——CI 持续守卫而非一次性核对。未选 ①（起容器冒烟）：仓内 0 个 `@SpringBootTest`，引入 context 冒烟需装配数据源/Web 环境，与仓内纯 Mockito 测试策略冲突 | `test/src/test/java/com/bw/test/controller/ControllerWriteEndpointGuardTest.java`；§二矩阵 | ✅ | 跑 `mvn test` 看 617 例全绿（基线 613 + 新增 4）；`git grep -c ambiguous` 无必要——守卫测试的 `writeEndpointEffectivePathsMustBeGloballyUnique` 即 ambiguous mapping 的静态判据 |
| **关注点** | **B-2 第三取证点：javadoc 谎言修正**。`SwCompareSummaryController.java:31` 原文宣称「写操作由 AppService 层拦截」不成立（`SwCompareSummaryAppService` 并无写拦截，仅继承通用实现）。本单改写为如实表述：AppService 无写拦截、只读边界由 Controller 覆写全部 6 个写方法落实 | `SwCompareSummaryController.java:28-32`（重写后段落） | ✅ | 读该段确认与代码事实一致；确认 `SwCompareSummaryAppService.java` 未被顺手改动（属兄弟单 LARI-22 领地） |
| **关注点** | **行为变更边界：原继承裸路径 404**。覆写后基类原注册路径（如 `POST /compare/add`，无 `.do`）不再注册，请求返回 404。遵循 `SwMaterialPriceRefController` 既有先例（覆写后同样 404），全仓与前端均无调用者 | 调用者核对：`git grep` 全仓（js/vue/java/xml/yml）对 `/(add|save|delete|deleteBatch|edit|update)\.do` 的引用，无任何一条指向 5 个 Controller 的类前缀 | ✅ | 复核 §三调用面比对：前端 api 只调 `*.do` 读路径与引擎路径，未调裸基路径 |

## 一、整改对象与处置对照（B-2 → R1-2）

| # | 评审阻塞点（B-2） | 处置 | 落点 |
|---|---|---|---|
| 1 | 5 个 Controller 的 6 个继承写端点未覆写未拦截（30 端点裸注册） | 仿 `SwMaterialPriceRefController.java:81-144` 先例，逐一覆写为 `readOnlyRejected`，方法签名与基类对齐（`deleteBatch` 参数 `com.bw.core.dto.IdsReq`，其余为实体） | §二矩阵，5 个 Controller |
| 2 | `/compare` 双 Controller 同前缀 → `add/save/delete/deleteBatch/edit/update` 同 path+POST 双注册（ambiguous mapping 启动风险） | 两个 compare Controller 的覆写路径分别钉死在 `/compare/detail/*.do` 与 `/compare/summary/*.do`（与前端既有读路径同段），基类裸路径随覆写消失 → 双注册源消除；另 3 个 Controller 各自前缀互不相同，覆写路径天然唯一 | §二 + §四 |
| 3 | `SwCompareSummaryController.java:31` javadoc 谎称 AppService 拦截写 | 重写「只读边界」段（`:28-32`）：如实写明 AppService 无写拦截、只读由 Controller 覆写实现 | `SwCompareSummaryController.java:28-32` |
| 4 | 要求附「启动级冒烟 **或** 静态覆写核对」证据 | 选静态覆写矩阵（§二）+ 机器守卫测试 4 例（§五），不引入 `@SpringBootTest` | `ControllerWriteEndpointGuardTest.java` |

## 二、5×6 覆写矩阵（证据 ② · 静态覆写核对）

覆写机制：覆写方法自带 `@PostMapping` 后，Spring `MethodIntrospector` 只认最近覆写方法上的注解，
基类 `ExtendController` 同名方法的原 `@RequestMapping` **不再注册**——基类裸路径（无 `.do`）随之消失。

| Controller | 类级前缀（行号） | 6 写方法 `@PostMapping` 行号 | 覆写后有效路径（全部 POST，`{…}` = `add,save,delete,deleteBatch,edit,update`） | 拒绝出口 |
|---|---|---|---|---|
| `SwCompareDetailController` | `/compare`（:56） | :88 / :100 / :112 / :124 / :136 / :149 | `/compare/detail/{…}.do` | `:159 readOnlyRejected()` |
| `SwCompareSummaryController` | `/compare`（:45） | :77 / :89 / :101 / :113 / :125 / :137 | `/compare/summary/{…}.do` | `:147 readOnlyRejected()` |
| `SwJobMatchController` | `/matchjob`（:59） | :90 / :102 / :114 / :126 / :138 / :150 | `/matchjob/{…}.do` | `:160 readOnlyRejected()` |
| `SwStdJobRefController` | `/matchjob/stdJob`（:42） | :72 / :84 / :96 / :108 / :120 / :132 | `/matchjob/stdJob/{…}.do` | `:142 readOnlyRejected()` |
| `SwMaterialItemController` | `/material`（:52） | :83 / :95 / :107 / :119 / :131 / :143 | `/material/{…}.do` | `:153 readOnlyRejected()` |

- 合计 30 条覆写路径；每个覆写方法均有方法注释（写端点治理强制口径），统一返回
  `BwResult.fail("<该表仅由重算入口写入，不支持单行新增/修改/删除>")`（友好失败，非 500）。
- 参数语义：`add/save/delete/edit/update` 收 `@RequestBody <实体>`、`deleteBatch` 收 `@RequestBody IdsReq`，
  与基类签名逐一对齐（编译通过本身即签名一致的证明，任何不匹配会编译失败）。
- 唯一性：30 条路径两两不相等——detail 组与 summary 组在 `/compare` 同前缀下分段不相交（消除 B-2 双注册源）；
  `/matchjob/*` 与 `/matchjob/stdJob/*`、`/material/*` 与既有正证 `/material/price/*` 均为精确路径不等。
  守卫测试 `writeEndpointEffectivePathsMustBeGloballyUnique` 将 30 条路径收进 Set 断言 size=30，回归即红。

## 三、前后端调用面比对（清单 A #12：既有调用方兼容）

前端全部相关调用路径（`git grep url:` 实测枚举）：

| 前端文件 | 调用路径 | 与 30 条新拒绝路径 |
|---|---|---|
| `web/src/api/compare.js` | `/compare/run.do`、`/compare/detail/{index,load,saveReason,overThreshold}.do`、`/compare/threshold.do`、`/compare/summary/{index,load}.do` | **零交集**（全部为读/引擎端点，未动） |
| `web/src/api/matchjob.js` | `/matchjob/run.do`、`/matchjob/match/{index,load,unmatched,candidates}.do`、`/matchjob/summary.do`、`/matchjob/stdJob/{index,load}.do` | **零交集** |
| `web/src/api/material.js` | `/material/run.do`、`/material/item/{index,load,unmatched,summary,candidates}.do`、`/material/price/{index,load}.do` | **零交集**（`/material/price/*` 属未触碰的正证 Controller） |

- 全仓（js/vue/java/xml/yml）检索 `/(add|save|delete|deleteBatch|edit|update)\.do`：命中均为 `/sys/*` 框架系统页、
  `/techProject`、`/xxx` 模板与 `/submission/project/delete.do`，**无一条指向本单 5 个 Controller**；
  原基类裸路径（无 `.do`）亦无任何调用者 → 覆写导致的 404 无既有调用方受影响。
- `web/**`、`docs/sql/**`、`SwMaterialPriceRefController.java`、`SwCompareSummaryAppService.java` 本单**零改动**。

## 四、清单 A（`coding-workflow-3-1-0` 提交前自检 14 项）逐项

| # | 自检项 | 判定 | 证据 |
|---|---|---|---|
| 0 | 开发拆分闸门 | ✅ | 本单是父单 LARI-10（G3 代码审查）第 1 轮整改扇出单（B-2→R1-2），只整改存量代码、不认领新 DP、不产生新 slice_key；原开发拆分的 `[DEV-SPLIT]` 闸门已在切片阶段过闸 |
| 1 | 闸门前置（空仓判定） | ✅ | 非空仓（`HAS_CODE`）；代码地图 `docs/codebase-survey/` 与 `MANIFEST.json` 存在可读；地图自检由父任务开工时一次完成，整改子单内不重复刷图；本单 5 个 Controller 均可在 `20-后端/21-接口台账` 回查 |
| 2 | 分支命名合规 | ✅ | 落点分支 `feat/LARI-4-standard-job-compare`（本 issue 工作分支，全切片共用）；本 worktree 因该分支被并行 worktree 占用而检出专用分支 `agent/agent/12126d647052`，以 `git push origin HEAD:feat/LARI-4-standard-job-compare` 推至同名 feat 分支 |
| 3 | 未触碰受保护分支 | ✅ | 未向 `master` push/merge |
| 4 | 本地编译与包结构通过 | ✅ | `mvn compile` + `mvn test-compile` BUILD SUCCESS（Maven 3.8.2）；P1：守卫测试 `package com.bw.test.controller` 与 `test/src/test/java/com/bw/test/controller/` 目录一致 |
| 5 | 与设计一致 | ✅ | 设计接口清单本就不含单行写接口——本单是对「设计未定义却因继承裸注册」的 30 个写端点加只读拒绝，未改任何设计定义的路径/方法/参数；重算写入口 `run.do` 语义不变 |
| 6 | 边界断言 | ✅ | 拒绝返回 `BwResult.fail`（友好失败）；`deleteBatch` 按基类签名收 `IdsReq`；守卫测试断言拒绝方法无依赖注入（无参可构造）、`null` 入参亦返回非成功码，不抛 NPE |
| 7 | 提交信息含 issue 编号 | ✅ | 提交信息含 `LARI-23` 与 `[LARI-10 R1-2]` |
| 8 | 无调试残留 | ✅ | 无 `System.out.println`、无注释掉的调试代码、无临时开关、无敏感信息 |
| 9 | 测试覆盖 | ✅ | `test-workflow` 已执行：新增守卫测试 4 例、编译通过、目录与包一致（§五） |
| 10 | 文件清单准确 | ✅ | 5 修改 + 1 新增测试 + 本报告（§六）；`docs/sql/` **不适用**（无表结构/字典/菜单变更，评审整改不涉及 SQL 槽位） |
| 11 | 回归验证 | ✅ | 全量 `mvn test`：**617 例 / 0 失败 / 0 错误 / 0 跳过**（surefire 58 份报告聚合实测）；既有 613 例全绿即既有套件逐项回归通过；既有业务端点（`run/index/load` 等）签名与实现未动 |
| 12 | 既有调用方兼容 | ✅ | §三：前端 3 个 api 文件逐条比对零交集；全仓检索无调用者受 404 影响；未改任何既有方法签名 |
| 13 | 设计第六节落地 | ✅（不适用） | 纯后端治理，前端页面/字段/路由/菜单零变更，无第六节增量 |

## 五、新增测试清单（`ControllerWriteEndpointGuardTest`，4 例）与完成判据实测

| 用例 | 验证目标 |
|---|---|
| `allInheritedWriteMethodsMustBeOverriddenByController` | 反射取 5 Controller × 6 写方法，断言 `getDeclaringClass()` 恰为该 Controller——任何一个退回继承基类实现即红（防「整改后又被改回去」） |
| `writeEndpointEffectivePathsMustBeGloballyUnique` | 类级 `@RequestMapping` + 方法级 `@PostMapping` 拼出 30 条有效路径收进 Set，断言 size=30——**ambiguous mapping 的静态判据**，路径重注册即红 |
| `compareWritePathsMustBeSplitIntoDisjointSegments` | detail 组 6 条全部以 `/compare/detail/` 开头、summary 组全部以 `/compare/summary/` 开头——B-2 双注册消除的分段守卫 |
| `rejectionMethodsMustReturnFailStateWithoutAnyDependency` | 无参构造 Controller 后以 `null` 入参反射调用 30 个覆写方法，断言返回码 ≠ `BwResult.SUCCESS` 且不抛依赖异常——拒绝路径不触库、不依赖注入 |

| 完成判据（issue 验收） | 实测 | 结果 |
|---|---|---|
| `mvn test` 全绿（基线 613，允许新增） | surefire XML 聚合：58 份报告，`tests=617 failures=0 errors=0 skipped=0` | ✅ 613 基线 + 4 新增 |
| 证据：① context 冒烟 **或** ② 静态覆写矩阵 + 路径唯一性 | 选 ②：§二矩阵 + 守卫测试（机器化的 ②，强于 `git grep`）；① 不适用理由见 ★特别关注行 | ✅ |
| 提交含 `LARI-10`/`R1-2`、push feat、交付回执 | 见本 issue 交付回执评论（分支 / HEAD SHA / diff 链接 / 「已 push，未建 MR」） | ✅ |

## 六、改动文件清单

| 类型 | 文件 |
|---|---|
| 修改 | `test/src/main/java/com/bw/test/compare/controller/SwCompareDetailController.java` |
| 修改 | `test/src/main/java/com/bw/test/compare/controller/SwCompareSummaryController.java` |
| 修改 | `test/src/main/java/com/bw/test/matchjob/controller/SwJobMatchController.java` |
| 修改 | `test/src/main/java/com/bw/test/matchjob/controller/SwStdJobRefController.java` |
| 修改 | `test/src/main/java/com/bw/test/material/controller/SwMaterialItemController.java` |
| 新增 | `test/src/test/java/com/bw/test/controller/ControllerWriteEndpointGuardTest.java` |
| 新增 | `docs/self-check-2-代码自检报告-LARI-23.md`（本件） |

> **未改动**：`SwMaterialPriceRefController.java`（评审明示的正证先例，禁改）、
> `SwCompareSummaryAppService.java`（兄弟单 LARI-22 领地）、`web/**`（前端零变更，B-2 硬约束）、
> `docs/sql/**`（无 schema 变更）。既有 `@SafeVerify` 等注解语义未触碰（本仓 0 处显式使用，
> 基类注解语义随覆写路径变化已在 §二说明，拒绝方法本身不做写操作、无需校验注解）。

## 七、偏差与待确认

| # | 偏差 / 缺口 | 说明 | 处置 |
|---|---|---|---|
| D-1 | 证据选择 ②（静态矩阵 + 守卫测试）而非 ①（起容器冒烟） | 仓内 0 个 `@SpringBootTest`、无 DB/Web 装配环境；引冒烟测试需新建测试 profile，成本与风险高于其收益，且守卫测试把「30 路径唯一 + 全量覆写」变成 CI 持续断言 | 已按 ② 落地；G3 复评可直接跑守卫测试复核 |
| D-2 | 原基类裸路径（`POST /compare/add` 等无 `.do`）覆写后 404 | 与 `SwMaterialPriceRefController` 先例一致；全仓无调用者（§三） | 接受；若 G3 要求显式 405/友好提示再补 |
| D-3 | 拒绝返回 `BwResult.fail` 而非抛异常 | 对齐仓内先例（正证同款），前端弹友好错误而非 500 | 已按先例落地 |

## 八、结论

B-2 四个子问题（30 写端点裸注册、`/compare` 双注册启动风险、javadoc 谎言、证据缺位）**全部整改完毕**：
5 个 Controller × 6 写方法覆写为只读拒绝、覆写路径 30 条全局唯一且前端调用面零交集、
类注释如实化、机器守卫测试落地。完成判据 3/3 达成；全量单测 **617 例 0 失败 0 错误**，较基线 613 例无回归。
