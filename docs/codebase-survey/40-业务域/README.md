# 业务域划分依据与域清单

## 域划分依据

**强制口径**：前端 `views/` 一级域目录名 ∩ `api/` 同名目录 ∩ 后端 Maven 模块 / 控制器包名 ∩ 表名前缀。

**本工程的实际判定**：

| 判定维 | 实际结构 | 证据 |
|---|---|---|
| 前端 `views/` 一级目录 | `example/`、`systemPage/` | `web/src/views/` |
| `api/` 模块 | 顶层 7 个 `.js` + `business/` 子目录 | `web/src/api/` |
| 后端 Maven 模块 | 仅 `test`（应用装配/接口层）与 `test-biz`（业务实现层） | `pom.xml:140-141` |
| 表名前缀 | `t_base_*`（平台）、`bw_*`（框架）、`t_dict_*`（字典）、`t_expand_*`（权限扩展） | `bw_test_m.sql` |

🔴 **重要结论**：本工程是**单体单模块**结构，「域」不靠 Maven 模块区分，而是靠 **Java 包名**（`com.bw.test.{域}.controller` ↔ `com.bw.biz.{域}`）与**前端目录名**区分。因此域判定以「前端 `views/` 一级目录」为主键，「`api/` 模块」按功能而非目录名对应（见 `10-检索/11-前后端对照总表.md#无法闭合的域`）。

## 域清单

| 域 | 前端目录 | api 模块 | 后端模块 | 表前缀 | 分册文件 |
|---|---|---|---|---|---|
| `example` | `web/src/views/example/` | `web/src/api/example.js`、`web/src/api/business/demo.js` | `test` + `test-biz`（当前无代码） | 无（示例不落库） | [`example.md`](./example.md) |
| `systemPage` | `web/src/views/systemPage/` | `web/src/api/{login,log,message,process,systemAdmin,timing}.js`、`web/src/api/business/techProject.js` | `test` + `test-biz`（当前无代码） | `t_base_*` / `bw_*` / `t_dict_*` / `t_expand_*` | [`systemPage.md`](./systemPage.md) |

> 域册数 = **2**（与 `README.md` 健康度表的「域册 <m>」一致）。

## 未归属区

| 目录 | 四者交集情况 | 证据 | 未归属原因 |
|---|---|---|---|
| `web/src/api/business/techProject.js` | api ✅、前端页面 ❌、后端 ❌、表 ❌ | `web/src/api/business/techProject.js:5-48`（7 个 `/techProject/*` 函数，`views/` 下无 `techProject` 目录） | 骨架预置的业务示例 API，**无调用方页面**，未接入任何域。保留原样，不归入任何域册 |
| `web/src/views/systemPage/{process,timing,messageManage}/`、`system/dynamicCols/` | 前端 ✅、api ✅、后端模块 ❌、表 ❌ | 见 `10-检索/11-前后端对照总表.md#无法闭合的域` | 模板预置但组件未集成（无 `pom.xml` 依赖、无建表脚本）。**归入 `systemPage` 域册但在其中标注「未集成」**，不单列域 |
| `docs/requirements/LARI-5/` 定义的本项目 6 个业务模块 | 全部 ❌ | 全仓检索零命中（见 `10-检索/10-功能检索索引.md#二需求功能--代码docsrequirementslari-5全部未找到`） | **尚未建设**，非「未归属」。待实现后按 `views/<新域>/` + `com.bw.test.<新域>` 建立新域册 |

## 未覆盖 / 缺口

- 本清单只列**当前代码中真实存在**的域。需求侧的 6 个业务模块尚未有任何代码，故不建档——这符合 `codebase-survey` 原则 5（地图只记事实与现状，不记设计决策）。
- 后续新增业务域时，域册按 `views/<域>/` 目录建立，并同步更新本清单与 `MANIFEST.json` 的 `volumes`。
