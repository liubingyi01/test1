# API 调用台账

## 覆盖范围与证据强度声明

覆盖 `web/src/api/**`（9 个文件：`example.js`、`log.js`、`login.js`、`message.js`、`process.js`、`systemAdmin.js`、`timing.js`、`business/demo.js`、`business/techProject.js`）。全部条目由检索命令机械提取，命令见「复现命令」。

## API 调用台账（逐函数一行）

> **全部函数均使用 `request({ url, method, data/params })` 形态，方法绝大多数为 `post`。** `utils/request` 为 axios 封装（`web/src/api/systemAdmin.js:1`）。下表按文件分组，URL 逐条给出。

### `web/src/api/systemAdmin.js`（平台管理，最大宗）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| 部门加载 | POST | `/sys/dept/load.do` | `web/src/api/systemAdmin.js:6-7` | `views/systemPage/system/department/index.vue` |
| 部门查询 | GET | `/sys/dept/load.do` | `web/src/api/systemAdmin.js:14-15` | 同上 |
| 字典主表加载 | POST | `/sys/dictinfo/load.do` | `web/src/api/systemAdmin.js:22-23` | `views/systemPage/system/dictManage/index.vue` |
| 字典主表新增 | POST | `/sys/dictinfo/add.do` | `web/src/api/systemAdmin.js:30-31` | 同上 |
| 字典主表保存 | POST | `/sys/dictinfo/save.do` | `web/src/api/systemAdmin.js:38-39` | 同上 |
| 字典主表删除 | POST | `/sys/dictinfo/delete.do` | `web/src/api/systemAdmin.js:46-47` | 同上 |
| 字典主表更新 | POST | `/sys/dictinfo/update.do` | `web/src/api/systemAdmin.js:54-55` | 同上 |
| 字典明细加载 | POST | `/sys/dictcode/load.do` | `web/src/api/systemAdmin.js:62-63` | `views/systemPage/system/directoryDetail/index.vue` |
| 字典明细保存/删除/更新 | POST | `/sys/dictcode/{save,delete,update}.do` | `web/src/api/systemAdmin.js:70-87` | 同上 |
| 部门树 | POST | `/sys/dept/treeData.do` | `web/src/api/systemAdmin.js:94-95` | `views/systemPage/system/department/index.vue` |
| 部门保存/更新/删除 | POST | `/sys/dept/{save,update,delete}.do` | `web/src/api/systemAdmin.js:102-119` | 同上 |
| 角色加载 | POST | `/sys/role/load.do` | `web/src/api/systemAdmin.js:126-127` | `views/systemPage/system/roleQuery/index.vue` |
| 角色导入模板下载 | POST | `/sys/operator/downRoleImpTemp.do` | `web/src/api/systemAdmin.js:134-135` | 同上 |
| 角色菜单按钮树 | POST | `/sys/role/menuBtn.do` | `web/src/api/systemAdmin.js:143-144` | 同上 |
| 角色新增/绑定/保存/编辑/删除/更新 | POST | `/sys/role/{add,bind,save,edit,delete,update}.do` | `web/src/api/systemAdmin.js:151-193` | 同上 |
| 用户加载 | POST | `/sys/operator/load.do` | `web/src/api/systemAdmin.js:200-201` | `views/systemPage/system/operQuery/index.vue` |
| 用户保存/新增/更新 | POST | `/sys/operator/{save,add,update}.do` | `web/src/api/systemAdmin.js:208-224` | 同上 |
| 用户解锁 | POST | `/sys/operator/removeLock.do` | `web/src/api/systemAdmin.js:231-232` | 同上 |
| 用户批量删除 | POST | `/sys/operator/deleteBatch.do` | `web/src/api/systemAdmin.js:239-240` | 同上 |
| 用户角色批量 | POST | `/sys/operator/operRoleBatch.do`、`/sys/operator/bindRoleBatch.do` | `web/src/api/systemAdmin.js:247-256` | 同上 |
| 重置密码 | POST | `/sys/operator/resetPwd.do` | `web/src/api/systemAdmin.js:263-264` | 同上 |
| 用户注销/冻结/启用 | POST | `/sys/operator/{destroy,frozen,normal}.do` | `web/src/api/systemAdmin.js:271-288` | 同上 |
| 用户删除/角色/绑定 | POST | `/sys/operator/{delete,operRole,bindRole}.do` | `web/src/api/systemAdmin.js:295-312` | 同上 |
| 修改密码 | POST | `/sys/operator/modifyPwd.do` | `web/src/api/systemAdmin.js:319-320` | `views/systemPage/system/editPrd/index.vue` |
| 动态表头加载 | POST | `/sys/dyncTbHead/load.do` | `web/src/api/systemAdmin.js:327-328` | `views/systemPage/system/dynamicCols/index.vue` |
| 动态表头增删改/导入/导出 | POST | `/sys/dyncTbHead/{add,save,deleteBatch,downImportTemp,exp,delete,update,saveImport}.do` | `web/src/api/systemAdmin.js:335-385`、`:568-569` | 同上 |
| 在线用户加载/强制下线 | POST | `/sys/operatorOnline/{load,forceLogout}.do` | `web/src/api/systemAdmin.js:392-401` | `views/systemPage/system/operatorOnline/index.vue` |
| 附件上传 | POST | `/sys/att/upload.do` | `web/src/api/systemAdmin.js:408-409` | 通用 |
| 应用系统加载/保存/更新/删除 | POST | `/sys/sys/{load,save,update,delete}.do` | `web/src/api/systemAdmin.js:416-441` | `views/systemPage/system/baseSys/index.vue` |
| 菜单加载/树 | POST | `/sys/menu/{load,treeData}.do` | `web/src/api/systemAdmin.js:448-457` | `views/systemPage/system/menuQuery/index.vue` |
| 菜单新增/保存/编辑/更新/删除 | POST | `/sys/menu/{add,save,edit,update,delete}.do` | `web/src/api/systemAdmin.js:464-521` | 同上 |
| 移动端授权加载/保存/批量删除 | POST | `/sys/mbAuth/{load,save,deleteBatch}.do` | `web/src/api/systemAdmin.js:488-505` | — |
| 菜单按钮加载/增删改/排序 | POST | `/sys/menuBtn/{load,add,save,edit,update,delete,sort}.do` | `web/src/api/systemAdmin.js:528-608` | `views/systemPage/system/menuQuery/index.vue` |
| 用户导入/导入模板/角色导入 | POST | `/sys/operator/{saveImport,downImportTemp,saveRoleImport}.do` | `web/src/api/systemAdmin.js:575-591` | `views/systemPage/system/operQuery/index.vue` |
| 用户编辑/部门编辑 | POST | `/sys/{operator,dept}/edit.do` | `web/src/api/systemAdmin.js:615-624` | — |

### `web/src/api/login.js`（登录认证）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| 登录 | POST | `/doLogin.do` | `web/src/api/login.js:5-6`、`:19-20` | `views/systemPage/Login/index.vue` |
| 当前用户信息 | POST | `/getUserInfo.do` | `web/src/api/login.js:12-13` | 布局 `components/layouts/` |
| 新版登录 | POST | `/doLoginNew.do` | `web/src/api/login.js:26-27` | `views/systemPage/Login/index.vue` |
| 角色登录 | POST | `/roleDoLoginNew.do` | `web/src/api/login.js:33-34` | 同上 |
| 验证码 | POST | `/captcha.do` | `web/src/api/login.js:40-41` | 同上 |

### `web/src/api/log.js`（操作日志）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| 日志加载 | POST | `/sys/log/load.do` | `web/src/api/log.js:6-7` | `views/systemPage/Log/systemLog/index.vue` |
| 日志备份 | POST | `/sys/log/backup.do` | `web/src/api/log.js:15-16` | 同上 |
| 日志导出 Excel | POST | `/sys/log/excel.do` | `web/src/api/log.js:24-25` | 同上 |
| 备份清理/加载 | POST | `/sys/logBack/{clean,load}.do` | `web/src/api/log.js:34-44` | `views/systemPage/Log/taskLog/index.vue` |
| 查询列表/容量/图表 | POST | `/sys/log/{queryListInfo,updateCap,checkCap,queryChartInfo}.do` | `web/src/api/log.js:52-80` | `views/systemPage/Log/systemLog/index.vue` |

### `web/src/api/message.js`（消息组件，25 个函数）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| 消息模板 CRUD | POST | `/sys/msgTemplate/{load,edit,update,save,delete,deleteBatch}.do` | `web/src/api/message.js:3-34` | `views/systemPage/messageManage/messageTemplate/index.vue` |
| 消息配置 CRUD | POST | `/sys/msgConfig/{load,save,update,delete,deleteBatch,edit}.do` | `web/src/api/message.js:39-70` | `views/systemPage/messageManage/messageConfig/index.vue` |
| 业务编码 CRUD | POST | `/sys/msgExchange/{load,save,update,delete,deleteBatch,edit}.do` | `web/src/api/message.js:75-106` | `views/systemPage/messageManage/bussinessCode/index.vue` |
| 消息明细 | POST | `/sys/msgInfo/{load,deleteBatch,delete,getBusinessCode,checkChannel}.do` | `web/src/api/message.js:111-136` | `views/systemPage/messageManage/messageDetail/index.vue` |

### `web/src/api/process.js`（流程组件，34 个函数）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| 可发起表单加载 | POST | `/sys/flowable/bwActModule/loadLaunchForm.do` | `web/src/api/process.js:3-4` | `views/systemPage/process/bwActLaunchForm/index.vue` |
| 表单流程权限 CRUD | POST | `/sys/flowable/bwActFormUser/{index,loadBwActFormUserDto,edit,update,save,deleteBatch,delete}.do` | `web/src/api/process.js:9-46` | `views/systemPage/process/bwActFormUser/index.vue` |
| 流程动作 CRUD | POST | `/sys/flowable/bwActAction/{load,index,edit,add,save,update,delete,deleteBatch}.do` | `web/src/api/process.js:51-94` | `views/systemPage/process/bwActAction/index.vue` |
| 动作进程 CRUD | POST | `/sys/flowable/bwActActionProcess/{load,update,save,edit,delete,deleteBatch}.do` | `web/src/api/process.js:99-132` | `views/systemPage/process/bwActActionProcess/index.vue` |
| 业务数据流程加载 | POST | `/sys/flowable/bwActBusiness/load.do` | `web/src/api/process.js:138-139` | `views/systemPage/process/bwActBusiness/index.vue` |
| 业务模块流程 CRUD/部署 | POST | `/sys/flowable/bwActModule/{loadRef,add,save,edit,update,suspend,deploy,activate,delete}.do` | `web/src/api/process.js:145-201` | `views/systemPage/process/bwActModule/index.vue` |
| 流程实例图 | POST | `/sys/flowable/reProcDef/processInstanceImageByKey.do` | `web/src/api/process.js:188-189` | 同上 |

### `web/src/api/timing.js`（定时任务）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| 任务加载 | POST | `/sys/quartzJob/load.do` | `web/src/api/timing.js:6-7` | `views/systemPage/timing/timeTask/index.vue` |
| 任务重载 | POST | `/sys/quartzJob/reInit.do` | `web/src/api/timing.js:15-16` | 同上 |
| 任务日志加载/清理 | POST | `/sys/quartzJobLog/{load,clean}.do` | `web/src/api/timing.js:24-34`、`:114-115` | `views/systemPage/timing/taskLog/index.vue` |
| 任务增删改/恢复/运行/暂停 | POST | `/sys/quartzJob/{add,save,edit,update,resume,run,pause,delete}.do` | `web/src/api/timing.js:42-106` | `views/systemPage/timing/timeTask/index.vue` |

### `web/src/api/business/`（业务示例）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| 示例查询/删除/新增/更新/详情/批量删除 | POST | `/xxx/{queryList,delete,add,update,detail,batchDelete}.do` | `web/src/api/business/demo.js:5-41` | `views/example/demo_*` |
| 科技项目删除/新增/更新/详情/校验编码/导入/导出 | POST | `/techProject/{delete,add,update,detail,checkCode,import,export}.do` | `web/src/api/business/techProject.js:5-48` | **无调用方页面**（`views/` 下无 `techProject` 目录） |

### `web/src/api/example.js`

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| 登录示例 | POST | `/doLogin.do` | `web/src/api/example.js:5-6` | `views/example/demo_*` |
| 用户信息示例 | POST | `/getUserInfo.do` | `web/src/api/example.js:11-12` | 同上 |

## 复现命令

```bash
# 逐函数提取
rg -n "url:|method:" --glob "web/src/api/**/*.js"

# 导出函数
rg -n "export (const|function)" --glob "web/src/api/**/*.js"
```

## 未覆盖 / 缺口

- **本项目业务 API 全部缺失**：`web/src/api/` 现有 9 个文件全部服务于框架平台管理或示例（`/xxx/*`、`/techProject/*`），**无任何服务于「标准作业对比」需求的接口封装**。下游设计的新 API 文件与函数均为「新建」。
- **后端侧对不上**：本台账列出的 URL（如 `/sys/menu/load.do`、`/sys/quartzJob/load.do`）在本仓库**无对应 Controller**（`20-后端/21-接口台账.md#端点台账逐端点一行` 命中 0）——它们由 bw-boot runtime 包提供。**前端 URL 只证明「调用点存在」，不证明「后端实现存在」**（C 级证据）。
- `/techProject/*` 有前端封装但**无调用方页面**，为骨架预置的业务示例，实际未接入。
