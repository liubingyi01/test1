# API 调用台账

## 覆盖范围与证据强度声明

覆盖 `web/src/api/**`（15 个文件：框架/示例 9 个——`example.js`、`log.js`、`login.js`、`message.js`、`process.js`、`systemAdmin.js`、`timing.js`、`business/demo.js`、`business/techProject.js`；**LARI-4 业务 6 个（2026-12-11 补）——`submission.js`、`extract.js`、`matchjob.js`、`material.js`、`compare.js`、`result.js`**）。全部条目由检索命令机械提取，命令见「复现命令」。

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

### `web/src/api/submission.js`（送审导入，LARI-4，9 个函数全 POST）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| `batchImport` | POST | `/submission/batchImport.do` | `web/src/api/submission.js:18-20` | `views/submission/import/index.vue:95` |
| `singleImport` | POST | `/submission/singleImport.do` | `web/src/api/submission.js:31-33` | 同上 |
| `batchProgress` | POST | `/submission/batchProgress.do` | `web/src/api/submission.js:44-46` | 同上 |
| `batchDetail` | POST | `/submission/batchDetail.do` | `web/src/api/submission.js:55-57` | 同上 |
| `initSwProjectIndex` | POST | `/submission/project/index.do` | `web/src/api/submission.js:67-69` | `views/submission/project/index.vue:61` |
| `loadSwProject` | POST | `/submission/project/load.do` | `web/src/api/submission.js:78-80` | 工程表 `bw-table url=`（`views/submission/project/index.vue:15`） |
| `queryVoltageOptions` | POST | `/submission/project/voltageOptions.do` | `web/src/api/submission.js:90-92` | `views/submission/project/index.vue:61` |
| `deleteSwProject` | POST | `/submission/project/delete.do` | `web/src/api/submission.js:101-103` | 同上 |
| `reprocessSwProject` | POST | `/submission/project/reprocess.do` | `web/src/api/submission.js:112-114` | 同上 |

### `web/src/api/extract.js`（造价提取，LARI-4，7 个函数全 POST）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| `runExtract` | POST | `/extract/run.do` | `web/src/api/extract.js:20-22` | `views/extract/result/index.vue:132` |
| `extractOverview` | POST | `/extract/overview.do` | `web/src/api/extract.js:32-34` | 同上 |
| `initSwQuotaIndex` | POST | `/extract/quota/index.do` | `web/src/api/extract.js:44-46` | 同上 |
| `loadSwQuota` | POST | `/extract/quota/load.do` | `web/src/api/extract.js:55-57` | 定额表 `bw-table url=`（`views/extract/result/index.vue:51`） |
| `loadUnmatchedCode` | POST | `/extract/quota/unmatchedCode.do` | `web/src/api/extract.js:66-68` | `views/extract/result/index.vue:132` |
| `initSwProposalIndex` | POST | `/extract/proposal/index.do` | `web/src/api/extract.js:78-80` | 同上 |
| `loadSwProposal` | POST | `/extract/proposal/load.do` | `web/src/api/extract.js:89-91` | 建议书表 `bw-table url=`（`views/extract/result/index.vue:89`） |

### `web/src/api/matchjob.js`（标准作业匹配，LARI-4，8 个函数全 POST）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| `runMatch` | POST | `/matchjob/run.do` | `web/src/api/matchjob.js:17-19` | `views/matchjob/result/index.vue:154` |
| `initSwJobMatchIndex` | POST | `/matchjob/match/index.do` | `web/src/api/matchjob.js:29-31` | `views/matchjob/result/index.vue`、`views/matchjob/unmatched/index.vue:45` |
| `loadSwJobMatch` | POST | `/matchjob/match/load.do` | `web/src/api/matchjob.js:41-43` | 匹配表 `bw-table url=`（`views/matchjob/result/index.vue:42/:91`） |
| `loadUnmatched` | POST | `/matchjob/match/unmatched.do` | `web/src/api/matchjob.js:53-55` | `views/matchjob/unmatched/index.vue:45` |
| `loadCandidates` | POST | `/matchjob/match/candidates.do` | `web/src/api/matchjob.js:65-67` | `views/matchjob/result/index.vue:154` |
| `loadMatchSummary` | POST | `/matchjob/summary.do` | `web/src/api/matchjob.js:78-80` | 同上 |
| `initSwStdJobIndex` | POST | `/matchjob/stdJob/index.do` | `web/src/api/matchjob.js:91-93` | 无 JS import 调用（`views/matchjob/stdJob/index.vue` 仅引 `./custom`，`:48`） |
| `loadSwStdJob` | POST | `/matchjob/stdJob/load.do` | `web/src/api/matchjob.js:102-104` | 标准作业表 `bw-table url=`（`views/matchjob/stdJob/index.vue:17`） |

### `web/src/api/material.js`（装置性材料，LARI-4，8 个函数全 POST）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| `runMaterial` | POST | `/material/run.do` | `web/src/api/material.js:17-19` | `views/material/list/index.vue:138` |
| `initSwMaterialItemIndex` | POST | `/material/item/index.do` | `web/src/api/material.js:29-31` | 同上 |
| `loadSwMaterialItem` | POST | `/material/item/load.do` | `web/src/api/material.js:41-43` | 明细表 `bw-table url=`（`views/material/list/index.vue:46`） |
| `loadMaterialUnmatched` | POST | `/material/item/unmatched.do` | `web/src/api/material.js:53-55` | `views/material/list/index.vue:138` |
| `loadMaterialSummary` | POST | `/material/summary.do` | `web/src/api/material.js:65-67` | 同上 |
| `loadMaterialCandidates` | POST | `/material/item/candidates.do` | `web/src/api/material.js:77-79` | 同上 |
| `initSwMaterialPriceIndex` | POST | `/material/price/index.do` | `web/src/api/material.js:89-91` | `views/material/price/index.vue:37` |
| `loadSwMaterialPrice` | POST | `/material/price/load.do` | `web/src/api/material.js:100-102` | 价格库表 `bw-table url=`（`views/material/price/index.vue:24`） |

### `web/src/api/compare.js`（作业对比，LARI-4，8 个函数全 POST）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| `runCompare` | POST | `/compare/run.do` | `web/src/api/compare.js:18-20` | `views/compare/detail/index.vue:143` |
| `initSwCompareDetailIndex` | POST | `/compare/detail/index.do` | `web/src/api/compare.js:30-32` | 同上 |
| `loadSwCompareDetail` | POST | `/compare/detail/load.do` | `web/src/api/compare.js:42-44` | 明细表 `bw-table url=`（`views/compare/detail/index.vue:36`） |
| `saveCompareReason` | POST | `/compare/detail/saveReason.do` | `web/src/api/compare.js:55-57` | `views/compare/detail/index.vue:143` |
| `loadCompareThreshold` | POST | `/compare/threshold.do` | `web/src/api/compare.js:65-67` | 同上 |
| `loadCompareOverThreshold` | POST | `/compare/detail/overThreshold.do` | `web/src/api/compare.js:75-77` | 同上 |
| `initSwCompareSummaryIndex` | POST | `/compare/summary/index.do` | `web/src/api/compare.js:87-89` | `views/compare/summary/index.vue:63` |
| `loadSwCompareSummary` | POST | `/compare/summary/load.do` | `web/src/api/compare.js:98-100` | 汇总表 `bw-table url=`（`views/compare/summary/index.vue:30`） |

### `web/src/api/result.js`（对比成果，LARI-4，8 个函数全 POST）

| 导出函数 | 请求方法 | 后端 URL | 定义位置 `路径:行号` | 调用方页面 |
|---|---|---|---|---|
| `initSwResultIndex` | POST | `/result/index.do` | `web/src/api/result.js:24-26` | `views/result/view/index.vue:101` |
| `loadSwResultCompare` | POST | `/result/compare/load.do` | `web/src/api/result.js:36-38` | 对比表 `bw-table url=`（`views/result/view/index.vue:19`） |
| `loadSwResultMaterial` | POST | `/result/material/load.do` | `web/src/api/result.js:48-50` | 材料表 `bw-table url=`（`views/result/view/index.vue:43`） |
| `queryExportableProjects` | POST | `/result/exportableProjects.do` | `web/src/api/result.js:61-63` | 工程选择表 `bw-table url=`（`views/result/view/index.vue:67`） |
| `exportSwResultBatch` | POST | `/result/exportBatch.do` | `web/src/api/result.js:79-81` | `views/result/view/index.vue:101` |
| `exportSwResultOne` | POST | `/result/exportOne.do` | `web/src/api/result.js:93-95` | 同上 |
| `querySwResultProgress` | POST | `/result/exportProgress.do` | `web/src/api/result.js:108-110` | 同上 |
| `downloadExportFile` | POST | `/sys/att/download.do`〔**框架附件端点复用**，非 sw 业务端点〕 | `web/src/api/result.js:123-125` | 同上 |

> **LARI-4 业务 api 台账口径说明**：① 6 文件共 48 个导出函数（47 条业务 URL + 1 条框架 `/sys/att/download.do` 复用），全部 POST，与 `10-检索/11-前后端对照总表.md` 口径一致；② 6 文件 `load*.do`/`init*.do` 双轨模式——JS 导出函数供按钮触发，表格分页数据由 `bw-table` 组件 `url=` 属性直连（定义行号来自 `git grep -n "url:"`，调用行号来自 `git grep -n "from '@/api/<域>'"` 与 `git grep -n 'url='` 双重核实）。

## 复现命令

```bash
# 逐函数提取
rg -n "url:|method:" --glob "web/src/api/**/*.js"

# 导出函数
rg -n "export (const|function)" --glob "web/src/api/**/*.js"
```

## 未覆盖 / 缺口

- ~~**本项目业务 API 全部缺失**~~ **已闭合（2026-12-11，LARI-4）**：`web/src/api/` 现有 15 个文件，其中业务 6 个（`submission/extract/matchjob/material/compare/result.js`，共 48 个导出函数）台账见上方各节；框架/示例 9 个文件不变。
- **后端侧对不上（仅适用框架/示例段）**：本台账框架段列出的 URL（如 `/sys/menu/load.do`、`/sys/quartzJob/load.do`）在本仓库**无对应 Controller**（`20-后端/21-接口台账.md#端点台账逐端点一行` 命中 0）——它们由 bw-boot runtime 包提供。**前端 URL 只证明「调用点存在」，不证明「后端实现存在」**（C 级证据）。**业务段不适用此条**：6 个业务 api 文件的 47 条业务 URL 中 42 条命中本仓库显式 Controller 端点，另 5 条（`*/index.do`、`/submission/project/delete.do`）由框架 `ExtendController` 通用路由响应（证据链见 `10-检索/11-前后端对照总表.md` 表下注）。
- `/techProject/*` 有前端封装但**无调用方页面**，为骨架预置的业务示例，实际未接入。
