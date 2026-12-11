# 业务域划分依据与域清单

## 域划分依据

**强制口径**：前端 `views/` 一级域目录名 ∩ `api/` 同名目录 ∩ 后端 Maven 模块 / 控制器包名 ∩ 表名前缀。

**本工程的实际判定**：

| 判定维 | 实际结构 | 证据 |
|---|---|---|
| 前端 `views/` 一级目录 | `example/`、`systemPage/` + LARI-4 业务 6 目录 `{submission,extract,matchjob,material,compare,result}/` | `web/src/views/`（`git ls-files` 核实） |
| `api/` 模块 | 顶层 13 个 `.js`（框架 7 + LARI-4 业务 6）+ `business/` 子目录 2 个 | `web/src/api/`（`git ls-files web/src/api` 15 行） |
| 后端 Maven 模块 | 仅 `test`（应用装配/接口层）与 `test-biz`（业务实现层）；LARI-4 在其内建 6 域包 `com.bw.test.{域}` / `com.bw.biz.{域}` | `pom.xml:140-141`；`test/src/main/java/com/bw/test/compare/controller/SwCompareDetailController.java:181` |
| 表名前缀 | `t_base_*`（平台）、`bw_*`（框架）、`t_dict_*`（字典）、`t_expand_*`（权限扩展）、**`t_sw_`（业务 12 表，2026-12-11 新增）** | `bw_test_m.sql`；`docs/sql/01-ddl.sql:17-370` |

🔴 **重要结论**：本工程是**单体单模块**结构，「域」不靠 Maven 模块区分，而是靠 **Java 包名**（`com.bw.test.{域}.controller` ↔ `com.bw.biz.{域}`）与**前端目录名**区分。因此域判定以「前端 `views/` 一级目录」为主键，「`api/` 模块」按功能而非目录名对应（见 `10-检索/11-前后端对照总表.md#无法闭合的域`）。

## 域清单

| 域 | 前端目录 | api 模块 | 后端模块 | 表前缀 | 分册文件 |
|---|---|---|---|---|---|
| `example` | `web/src/views/example/` | `web/src/api/example.js`、`web/src/api/business/demo.js` | `test` + `test-biz`（当前无代码） | 无（示例不落库） | [`example.md`](./example.md) |
| `systemPage` | `web/src/views/systemPage/` | `web/src/api/{login,log,message,process,systemAdmin,timing}.js`、`web/src/api/business/techProject.js` | `test` + `test-biz`（当前无代码） | `t_base_*` / `bw_*` / `t_dict_*` / `t_expand_*` | [`systemPage.md`](./systemPage.md) |
| `sw`（标准作业对比，LARI-4 新增） | `web/src/views/{submission,extract,matchjob,material,compare,result}/`（6 目录 11 页，`git ls-files "web/src/views"` 核实） | `web/src/api/{submission,extract,matchjob,material,compare,result}.js`（6 文件 48 函数，`web/src/api/compare.js:18-20` 等） | `test` + `test-biz` 的 `com.bw.test.{6 域}` / `com.bw.biz.{6 域}`（12 Controller / 11 AppService，`git grep -ln "class Sw\w*AppService"` 11 行） | `t_sw_`（12 表，`docs/sql/01-ddl.sql:17`） | **未下钻**：域子册（`40-domain-sw-*.md`）尚未下钻，按按需原则留待后续；现状落点见 [`10-检索/11-前后端对照总表.md`](../10-检索/11-前后端对照总表.md) 与 [`10-检索/10-功能检索索引.md`](../10-检索/10-功能检索索引.md) 表「二」 |

> 域册数 = **2**（`example.md`、`systemPage.md`；`sw` 域已登记本清单但子册未下钻，不计入域册数。与 `README.md` 健康度表的「域册 <m>」一致）。
> **`sw` 域四元交集证据**（强制口径逐维闭合）：前端 views 6 目录（`git ls-files`）∩ api 6 文件（`git ls-files web/src/api`）∩ 后端 6 模块包（`test/src/main/java/com/bw/test/`、`test-biz/src/main/java/com/bw/biz/` 同名 6 包）∩ 表前缀 `t_sw_`（`docs/sql/01-ddl.sql:17-370`）。路由↔菜单编码亦闭合（`web/src/router/asyncRoutes/submission.js:15` ↔ `docs/sql/04-menu.sql:29`）。

## 未归属区

| 目录 | 四者交集情况 | 证据 | 未归属原因 |
|---|---|---|---|
| `web/src/api/business/techProject.js` | api ✅、前端页面 ❌、后端 ❌、表 ❌ | `web/src/api/business/techProject.js:5-48`（7 个 `/techProject/*` 函数，`views/` 下无 `techProject` 目录） | 骨架预置的业务示例 API，**无调用方页面**，未接入任何域。保留原样，不归入任何域册 |
| `web/src/views/systemPage/{process,timing,messageManage}/`、`system/dynamicCols/` | 前端 ✅、api ✅、后端模块 ❌、表 ❌ | 见 `10-检索/11-前后端对照总表.md#无法闭合的域` | 模板预置但组件未集成（无 `pom.xml` 依赖、无建表脚本）。**归入 `systemPage` 域册但在其中标注「未集成」**，不单列域 |
| ~~`docs/requirements/LARI-5/` 定义的本项目 6 个业务模块~~ | ~~全部 ❌~~ **四元交集已闭合（2026-12-11，LARI-4）** | `web/src/api/compare.js:19`；`docs/sql/01-ddl.sql:17`；`git grep -n "CREATE TABLE" -- docs/sql/01-ddl.sql` 12 行 | 已按 `views/<域>/` + `com.bw.test.<域>` 建成 **`sw` 域**（见上方域清单行），移出未归属区；域子册未下钻，留待后续 |

## 未覆盖 / 缺口

- ~~需求侧的 6 个业务模块尚未有任何代码，故不建档~~ **更新（2026-12-11，LARI-4）**：6 个业务模块已全部落地并登记为 `sw` 域；本清单仍只记当前代码中真实存在的事实（原则 5 不变），`sw` 域子册按按需原则暂未下钻。
- 后续新增业务域时，域册按 `views/<域>/` 目录建立，并同步更新本清单与 `MANIFEST.json` 的 `volumes`。
