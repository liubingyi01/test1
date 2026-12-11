# 编码自检报告（G3 第 1 轮打回整改）— LARI-24 R1-3 前端参数通道整改

**所属整改**：父单 LARI-10 代码审查第 1 轮不通过，阻塞项 **B-3**（整改编号 R1-3）
**被评基线**：`docs/review/code/LARI-10/01-代码审查报告.md`（commit `0ceb202`，被评 commit `23611ae`）
**落点分支**：`feat/LARI-4-standard-job-compare`（扇出方指令：原分支整改，不新建分支、不动 master、不建 MR）
**自检性质**：编码自检报告（`self-check-*`），**不是评审报告**、不带 `[GATE:REVIEW]`、不充当门禁留痕；不重复
`docs/self-check-1-代码自检报告.md`（LARI-13）与 `docs/self-check-1-代码自检报告-LARI-14.md`（LARI-14）的内容。

## ★ 重点关注（评注重点项）

> 本轮未提供评审要点文档 → ★ 项只取 ②（各检查点判定中命中的 ★ 项）。

**本轮无 ★ 重点项**——依据：本轮未提供评审要点文档，且各检查点无 ★ 项命中：6 处改动均为前端 API 封装层的
传输通道切换（`data` → `params`），不改函数签名、不改后端路径与参数名、不改调用方，逐项证据见下表。

## 一、缺陷事实与整改对照（6 端点）

缺陷：前端以 JSON body（axios `data`）POST，后端 Controller 用 `@RequestParam` 形参接收 → 参数绑定失败，
运行期调用必断。整改：前端改为 `params:`（query 通道），与后端 `@RequestParam` 对齐；后端签名不动。

| # | 前端函数 | 整改前 → 整改后 | 后端端点与 `@RequestParam` 实证 | 调用点（键名已核对一致） |
|---|---|---|---|---|
| 1 | `runExtract` | `web/src/api/extract.js:20-24`：`data` → `params: data` | `SwExtractController.java:58` `run(@RequestParam("projectId"), @RequestParam(value="mode",required=false))` | `views/extract/result/index.vue:249`（`projectId`/`mode`） |
| 2 | `extractOverview` | `web/src/api/extract.js:32-36`：`data` → `params: data` | `SwExtractController.java:81` `overview(@RequestParam("projectId"))` | `views/extract/result/index.vue:230`（`projectId`） |
| 3 | `loadUnmatchedCode` | `web/src/api/extract.js:66-70`：`data` → `params: data` | `SwQuotaController.java:123` `unmatchedCode(@RequestParam("projectId"))` | `views/extract/result/index.vue:278`（`projectId`） |
| 4 | `batchProgress` | `web/src/api/submission.js:44-48`：`data` → `params: data` | `SwImportController.java:103` `batchProgress(@RequestParam("batchId"))` | `views/submission/import/index.vue:258`（`batchId`） |
| 5 | `batchDetail` | `web/src/api/submission.js:55-59`：`data` → `params: data` | `SwImportController.java:118` `batchDetail(@RequestParam("batchId"))` | `views/submission/import/index.vue:289`（`batchId`） |
| 6 | `reprocessSwProject` | `web/src/api/submission.js:112-116`：`data` → `params: data` | `SwProjectController.java:145` `reprocess(@RequestParam("projectId"))` | `views/submission/project/index.vue:170`（`projectId`） |

**等价替代路径（保持现状 + 提供框架 body→param 映射证据）未采用**：框架源码不在仓内，`@DecryptRequest`
处理链无可核验证据，按整改要求走改动面最小的 query 通道。

## 二、改动边界（未动项）

- 后端**零改动**：路径（`/extract/run.do` 等）、HTTP 方法（POST）、`@RequestParam` 参数名全部保持；未引入新依赖。
- 前端函数签名与导出名不变（仍收一个对象参数），**6 个页面调用点零改动**；键名与后端形参名逐一对齐（见上表）。
- 同文件其余调用**不属于缺陷范围，通道保持原样**：`batchImport` / `singleImport` 为 multipart 上传（`FormData`）；
  `index.do` / `load.do` 走框架 `ExtendController` 继承契约（JSON body `@RequestBody`，G3 审查未判违规）；
  `delete.do` 为框架继承端点；`voltageOptions.do` 后端无形参，body 送空对象无绑定问题。
- 两文件头注释与各整改函数 JSDoc 已同步写明通道口径（后端 `@RequestParam` → query 通道），消除「全部 JSON 提交」的误导表述。

## 三、判据核验证据

| 判据 | 命令 / 核对方式 | 结果 |
|---|---|---|
| 1. `data:` 无残留 | `git grep -n "data:" -- web/src/api/extract.js web/src/api/submission.js` | **0 命中**（两文件其余上送均为 `data,` 简写属 multipart/JSON body 端点，非本单范围） |
| 2. `params:` 恰 6 处 | `git grep -n "params" -- web/src/api/extract.js web/src/api/submission.js` | `extract.js:23,35,69`、`submission.js:47,58,115` 共 6 处（另 2 处为头注释） |
| 3. query 通道可达 | `web/src/utils/request.js:41-47`：请求拦截器仅对 GET 追加 `t`，POST 的 `config.params` 原样透传由 axios 序列化为查询串；与同仓 `matchjob.js:17-21` 既有正确写法同一通道 | ✅ |
| 4. 后端不回归 | `mvn test`（仓库根，离线，命令见下） | 本单基线（`0ceb202`）上 **`Tests run: 613, Failures: 0, Errors: 0, Skipped: 0` / BUILD SUCCESS**，与 G3 审查报告 E1 基线（613 例 @ `23611ae`）持平；rebase 到含 R1-4（LARI-25）的远端基线后复验 **`Tests run: 621, Failures: 0, Errors: 0, Skipped: 0` / BUILD SUCCESS**（+8 例为 LARI-25 新增）——本单后端零 diff，零回归 |

> `mvn test` 读数补记：整改 commit 上离线执行 `mvn test -s <工作区 settings> -o "-Daether.enhancedLocalRepository.trackingFilename=multica-offline-none"`
> （私服/外网不可达，localRepository 指向 LARI-10 评审单留存的只读 m2 副本——评审员 613 例复跑即用该副本；settings 与 tracking 覆盖仅为本机工作副本文件，不入库；口径同 LARI-16/17/18 先例）。

## 四、清单 A 适用项核对（本单为 2 文件前端整改，逐项给出适用性）

| # | 自检项 | 结论 |
|---|---|---|
| 0 | 开发拆分闸门 | 适用（父单已判拆并扇出本单，本单为 G3 打回整改子单） |
| 1 | 闸门前置（代码地图） | 不适用改动（父任务开工时已完成地图自检；本单无后端/表结构改动，不重复刷新） |
| 2 | 分支命名合规 | ✅ 按扇出指令在既有 `feat/LARI-4-standard-job-compare` 整改，未新建分支 |
| 3 | 未触碰受保护分支 | ✅ 未动 `master` |
| 4 | 本地编译与测试编译 | ✅ `mvn test` 全绿（含 test-compile；前端改动不参与编译，见判据 4） |
| 5 | 与设计一致 | ✅ 接口路径/方法/参数名与设计 §5.1 不变；仅传输通道对齐后端既有 `@RequestParam` 签名 |
| 6 | 边界断言 | ✅ `mode` 可选参数经 query 上送时缺省即不送，后端 `required=false` 兜底；无新增边界 |
| 7 | 提交信息含 issue 编号 | ✅ 含 `LARI-24` 与 `LARI-10`/`R1-3` |
| 8 | 无调试残留 | ✅ 无新增输出/开关/敏感信息 |
| 9 | 测试覆盖 | 本单不改后端逻辑，无新增可测单元；`web` 工程无单测设施（`package.json` 仅有构建类 `test` 脚本 = `vue-cli-service build`），以后端全量回归 + 判据 1~3 静态契约核验替代，符合本单完成判据 2 口径 |
| 10 | 文件清单准确 | ✅ 仅 `web/src/api/extract.js`、`web/src/api/submission.js` + 本自检报告；无 SQL 改动 |
| 11 | 回归验证 | ✅ 见第五节 |
| 12 | 既有调用方兼容 | ✅ 6 个调用点即全部调用方（G3 报告确认「除前端外无其他调用方」），函数签名不变、键名对齐，零调用方改动 |
| 13 | 设计第六节已落地 | ✅ 页面与控件零改动，仅 API 通道修正 |

## 五、回归影响判定

- 后端 jar/SQL/配置零 diff → 后端行为逐字节不变（`git diff --stat` 仅 `web/src/api/` 两文件）。
- 前端 6 个端点的请求从 `Content-Type: application/json` body 改为 URL query 上送；服务端绑定路径
  （`@RequestParam` 读 query/form 参数）由 Spring MVC 标准语义保证；POST 方法、URL 路径、鉴权头、
  防重放签名头（`request.js:32-34` 对 headers 的处理）均不受影响。
- 国密加密拦截器（`request.js:50-58`）仅加密 `config.data`；本单 6 端点 `config.data` 为 `undefined`，
  与同仓既有 `params:` 正确用法（`matchjob.js` 4 处）行为一致，无额外差异。

## 六、清单 B（commit + push 之后）

清单 B 3 项（提交成功 / 已推送工作分支 / 交付回执）在 push 后于本单交付评论逐项回报，
不在此提前勾选。
