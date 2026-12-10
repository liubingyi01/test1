# 业务域：systemPage（平台管理页）

## 覆盖范围与证据强度声明

覆盖 `web/src/views/systemPage/**`（10 个子域、38 个页面目录）、`web/src/api/{login,log,message,process,systemAdmin,timing}.js`、`web/src/api/business/techProject.js`，以及 `bw_test_m.sql` 中的平台表。本域为 **bw-boot / bw-vue-admin-pro 框架自带**的平台管理界面，非本项目业务。

## 域概览

| 项 | 值 |
|---|---|
| 前端目录 | `web/src/views/systemPage/`（`Login`、`Log`、`messageManage`、`onlyOffice`、`process`、`system`、`timing`） |
| api 模块 | `login.js`、`log.js`、`message.js`、`process.js`、`systemAdmin.js`、`timing.js`、`business/techProject.js` |
| 后端模块 | `test`（controller 层，**无代码**）/ `test-biz`（service 层，**无代码**） |
| 表前缀 | `t_base_*`、`bw_*`、`t_dict_*`、`t_expand_*` |
| 分册覆盖文件数 | 38 个页面目录 / 约 43 个 `index.vue` + 13 个 `custom.js` |

## 功能 → 页面 → 接口 → 表（本域检索链）

> 逐功能的完整索引见 `10-检索/10-功能检索索引.md#一平台管理功能骨架自带可复用`。此处只给子域级汇总。

| 子域 | 页面目录 | 主要接口前缀 | 涉及表 |
|---|---|---|---|
| 登录认证 | `systemPage/Login/` | `/doLogin.do`、`/getUserInfo.do`、`/captcha.do` | `t_base_login_info`、`t_base_operator`、`t_base_mb_auth` |
| 用户/角色/部门/菜单/字典/应用系统/在线用户/弱口令/动态表头 | `systemPage/system/*/` | `/sys/{operator,role,dept,menu,menuBtn,dictinfo,dictcode,sys,operatorOnline,mbAuth,dyncTbHead}/*.do` | `t_base_operator`、`t_base_role`、`t_base_role_menu`、`t_base_oper_role`、`t_base_dept`、`t_base_menu`、`t_base_menu_button`、`t_base_sys`、`t_base_operator_online`、`bw_weakcode_info`、`bw_weakpwd`、`t_dict_info`、`t_dict_code`；**`dyncTbHead` 表未找到** |
| 操作日志 / 备份日志 | `systemPage/Log/{systemLog,taskLog}/` | `/sys/log/*.do`、`/sys/logBack/*.do` | `t_base_operate_log`、`t_base_operate_log_back` |
| 定时任务 | `systemPage/timing/{timeTask,taskLog,detailLog}/` | `/sys/quartzJob/*.do`、`/sys/quartzJobLog/*.do` | **表未找到**（quartz 组件未集成） |
| 消息管理 | `systemPage/messageManage/*/` | `/sys/msg{Template,Config,Exchange,Info}/*.do` | **表未找到**（bw-msg 组件未集成） |
| 流程管理 | `systemPage/process/*/` | `/sys/flowable/*/*.do` | **表未找到**（flowable 组件未集成） |
| 在线文档预览 | `systemPage/onlyOffice/` | `/fileView/view.do`、`/fileView/pageOfficeView.do` | `bw_attr_preview` |

## 链路样本（等价于证据化的架构图，必须逐层给 `路径:行号`）

### 样本：菜单管理（完整可追链）

| 层 | 位置 `路径:行号` | 说明 | 可仿照 / 复用点 |
|---|---|---|---|
| 菜单/权限 | `bw_test_m.sql:308`（`MENU_CODE='menu_query'`） | 菜单记录，URL `/security/menuManage/menuQuery/?org=10` | 新菜单的 `MENU_CODE` 即前端 `meta.code` |
| 前端页面 | `web/src/views/systemPage/system/menuQuery/index.vue` | 页面主体 | 页面骨架 |
| 前端字段配置 | `web/src/views/systemPage/system/menuQuery/custom.js` | 表格列 / 表单字段 | 🔴 **字段配置形态** |
| 前端路由 | `web/src/router/asyncRoutes/system.js:12-19` | `path` / `meta.code='menu_query'` / `component` | 新路由写法 |
| 前端 API | `web/src/api/systemAdmin.js:448-521` | `/sys/menu/{load,treeData,add,save,edit,update,delete}.do` | API 封装写法 |
| 鉴权拦截器 | `bwdevopt/booway/test/authConfig.xml:4-37` | URL 白名单 | — |
| Controller | **框架 runtime 提供**（本仓库无源码） | `/sys/menu/*.do` 由 bw-boot runtime 实现 | 本仓库新增业务域可仿照 URL 命名 `.do` 后缀 |
| Service / Dao / Mapper | 同上（框架 runtime） | — | — |
| 数据库表 | `bw_test_m.sql:270-289`（`t_base_menu`）+ `:294-312`（16 条 INSERT） | — | 表结构 + 初始数据写法 |
| 返回渲染 | `web/src/components/system/BwTable/index.vue` | 表格组件 | — |

### 样本：字典管理（**下拉/单选数据源的完整链路，设计必读**）

| 层 | 位置 `路径:行号` | 说明 | 可仿照 / 复用点 |
|---|---|---|---|
| 菜单/权限 | `bw_test_m.sql:300`（`MENU_CODE='dict_manager'`） | — | — |
| 前端页面 | `web/src/views/systemPage/system/dictManage/index.vue` | 字典主表管理 | — |
| 前端字段配置 | `web/src/views/systemPage/system/dictManage/custom.js` | 字段配置 | — |
| 前端详情页 | `web/src/views/systemPage/system/directoryDetail/index.vue` | 字典明细管理（路由 `/security/dictManage/:id`，`system.js:95-100`） | 主从页面写法 |
| 前端路由 | `web/src/router/asyncRoutes/system.js:84-100` | 主 + 详情两条路由 | — |
| 前端 API | `web/src/api/systemAdmin.js:22-87` | `/sys/dictinfo/*` + `/sys/dictcode/*` | — |
| 公共字典接口 | `bwdevopt/booway/test/authConfig.xml:35`（`/common/queryDict.do`） | **任何页面的下拉/单选都可直接调它** | 🔴 **下拉/单选数据源首选** |
| 数据库表 | `bw_test_m.sql:642-649`（`t_dict_info`）、`:621-631`（`t_dict_code`） | 字典主表 + 明细 | 新增字典的落点 |

## 该域特有陷阱

| 陷阱 | 表现 | 证据 |
|---|---|---|
| **有前端无后端** | `message.js` / `process.js` / `timing.js` 封装的 URL 在本仓库无 Controller；`pom.xml` 也无对应组件依赖 | `web/src/api/message.js:3` 等；`pom.xml:140-141`；`20-后端/24-外部集成与中间件.md#未集成但可引入的组件` |
| **有前端无表** | `msg*` / `flowable` / `quartzJob` / `dyncTbHead` 的表不在 `bw_test_m.sql` | `bw_test_m.sql` 检索上述关键词零命中 |
| 菜单 URL 带查询串 | `t_base_menu.URL` 含 `?org=10`（同一页面按 `org` 区分两套菜单） | `bw_test_m.sql:308`（`/security/menuManage/menuQuery/?org=10`）、`:299`（`?org=20`） |
| 菜单父级为 `'0'` 字符串 | 根菜单 `PARENT_ID='0'`，不是 NULL | `bw_test_m.sql:295` |
| `CREATE_TIME`/`UPDATE_TIME` 是 `date` 不是 `datetime` | 时间精度只到日 | `bw_test_m.sql:279`、`:282` |
| 静态路由与动态路由分离 | 登录、404、密码修改在 `constantRoutes`；其余在 `asyncRoutes` 且需 `meta.code` 权限 | `web/src/router/constantRoutes/index.js:7-44` vs `web/src/router/asyncRoutes/system.js` |

## 未覆盖 / 缺口

- `systemPage/process/` 的 flowable 组件表结构、`messageManage/` 的 msg 表结构、`timing/` 的 quartz 表结构**均未在本仓库出现**（只有前端页面与 API 封装）。若本项目需要这些能力，须在设计/编码阶段显式引入对应组件并装入其建表脚本。
- `custom.js` 的 `type` 取值集合未在本册固化，下游按 `30-前端/30-前端工程与目录约定.md#页面字段配置文件` 的复现命令现读。
