# 业务域：example（示例页）

## 覆盖范围与证据强度声明

覆盖 `web/src/views/example/**`（5 个示例页 + 3 个 `custom.js`）、`web/src/api/example.js`、`web/src/api/business/demo.js`。本域是**骨架自带的控件与页面写法示例**，不落库、不接路由。

## 域概览

| 项 | 值 |
|---|---|
| 前端目录 | `web/src/views/example/`（`demo_1` ~ `demo_5`） |
| api 模块 | `web/src/api/example.js`、`web/src/api/business/demo.js` |
| 后端模块 | `test`（controller 层，**无代码**）/ `test-biz`（service 层，**无代码**） |
| 表前缀 | 无（示例 URL 为 `/xxx/*` 占位） |
| 分册覆盖文件数 | 8（5 个 `index.vue` + 3 个 `custom.js`） |

## 功能 → 页面 → 接口 → 表（本域检索链）

| 功能 | 页面 `路径:行号` | 接口 URL | 表 |
|---|---|---|---|
| 控件写法示例 1 | `web/src/views/example/demo_1/index.vue` | `/xxx/queryList.do`、`/xxx/add.do`、`/xxx/update.do`、`/xxx/delete.do`、`/xxx/detail.do`、`/xxx/batchDelete.do` | 无（占位） |
| 控件写法示例 2 | `web/src/views/example/demo_2/index.vue` | 同上 | 无 |
| 控件写法示例 3 | `web/src/views/example/demo_3/index.vue` | 同上 | 无 |
| 控件写法示例 4 | `web/src/views/example/demo_4/index.vue` | 同上 | 无 |
| 控件写法示例 5 | `web/src/views/example/demo_5/index.vue` | 同上 | 无 |
| 登录示例 | `web/src/api/example.js:5-6` | `/doLogin.do` | `t_base_login_info`（`bw_test_m.sql:183`） |
| 用户信息示例 | `web/src/api/example.js:11-12` | `/getUserInfo.do` | `t_base_operator`（`bw_test_m.sql:480`） |

> **示例页未接入路由**：`web/src/router/**` 检索 `example` 零命中，说明 `demo_1~demo_5` 当前**不可达**（仅供开发者复制写法）。

## 链路样本（等价于证据化的架构图，必须逐层给 `路径:行号`）

| 层 | 位置 `路径:行号` | 说明 | 可仿照 / 复用点 |
|---|---|---|---|
| 菜单/权限 | 无 | 示例页不注册菜单 | — |
| 前端页面 | `web/src/views/example/demo_1/index.vue` | 页面主体 | **页面骨架写法** |
| 前端字段配置 | `web/src/views/example/demo_1/custom.js` | 表格列 / 表单字段配置 | 🔴 **`custom.js` 是本项目页面字段配置的唯一形态，新页面必照此写** |
| 前端 API | `web/src/api/business/demo.js:5-41` | 6 个 `/xxx/*` 占位函数 | API 封装写法（`request({url,method,data})`） |
| 反向代理/网关 | 未找到 | 开发环境 proxy 见 `web/vue.config.js`（本册未展开） | — |
| 鉴权拦截器 | `bwdevopt/booway/test/authConfig.xml:4-37` | URL 级白名单 | — |
| Controller | **待建** | `/xxx/*` 在后端无实现 | — |
| Service | **待建** | — | — |
| Dao / Mapper | **待建** | — | — |
| 数据库表 | 无 | 示例不落库 | — |

## 该域特有陷阱

| 陷阱 | 表现 | 证据 |
|---|---|---|
| 示例页不可达 | 有 `index.vue` 但路由表中无条目，改完刷新浏览器看不到 | `web/src/router/**` 检索 `example` 零命中 |
| `custom.js` 与 `index.vue` 强耦合 | 页面列的渲染依赖 `custom.js` 的字段配置；只改 `index.vue` 不生效 | `web/src/views/example/demo_1/custom.js` 与 `web/src/views/example/demo_1/index.vue` 同目录配对 |
| `/xxx/*` 是占位 | 后端无对应接口，直接调用会 404 | `web/src/api/business/demo.js:5`（`/xxx/queryList.do`），后端 `@RestController` 命中 0 |

## 未覆盖 / 缺口

- `demo_4` / `demo_5` **无 `custom.js`**（仅 `demo_1`~`demo_3` 有），说明这两个示例走的是另一套写法；下游若仿照需注意差异。
