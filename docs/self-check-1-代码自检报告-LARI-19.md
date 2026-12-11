# 编码自检报告（LARI-19 增量 · 跨切片接线修复）

> 本件是 **编码自检报告**（`self-check-*`），经 `test-workflow` 步骤 3 产出，**不是评审报告**、
> **不充当门禁留痕**、**不带 `[GATE:REVIEW]`**。
> 性质：**增量说明**——只覆盖 LARI-19 本单的四项跨切片修复；S1 / S2 全量自检见
> `docs/self-check-1-代码自检报告.md`（LARI-13）与
> `docs/self-check-1-代码自检报告-LARI-14.md`（LARI-14），本单不重复其内容。

## ★ 重点关注（评注重点项）

> 本节为报告固定首节，须列在评审结果表之前。
> 内容来源：本单 §一「已核准的缺陷事实」四处证据 + 各检查点判定中命中的 ★ 项。
> 本轮未提供独立评审要点文档 → ★ 项只取检查点命中项；不虚构批注。

| 重点等级 | 重点内容 | 产物位置 | 状态 | 人工核验动作 |
|---|---|---|---|---|
| **🔴 ★核心关注点** | **文件持久化由临时目录改为 `bw_attr_file`（PM 方案 ①）**：导入完成后 `t_sw_project_file.att_id` 必须**非空**，否则 UC-001 整条链路实质失效。本单以 `SwAttachmentStore#persist` 在工程落库后逐文件写入附件表并回填 `att_id` | `test/src/main/java/com/bw/test/submission/txn/SwImportParseTask.java:390`（`setAttId`）；`test/src/main/java/com/bw/test/submission/support/SwAttachmentStore.java:80-118`（`persist`） | ✅ | 核验 `att_id` 落库时点：必须在 `swProjectService.add(project)` **之后**、`swProjectFileService.add(entity)` **之前**；确认 `main_id` 用的是 `project.getId()` 而非文件 ID |
| **🔴 ★核心关注点** | **`extractAll` 的生产调用点必须存在于 `SwImportParseTask`**（`git grep` 可证，非测试代码），且**在文件持久化之后**调用 | `test/src/main/java/com/bw/test/submission/txn/SwImportParseTask.java:457`（`swExtractAppService.extractAll(projectId, SwExtractAppService.MODE_ALL)`） | ✅ | `git grep -n "extractAll" -- test/src/main/java/com/bw/test/submission/` 应只命中该处；核对调用位于子步 5（文件落库，`:377-393`）之后的子步 6（`:396-400`） |
| **🔴 ★核心关注点** | **提取失败不得污染导入批次**（PM 明确要求）：02 的任何运行时异常必须被 01 内部 `try-catch` 兜住，批次仍记 `SUCCESS`/`PARTIAL` | `test/src/main/java/com/bw/test/submission/txn/SwImportParseTask.java:440-466`（`runExtractQuietly`） | ✅ | 读 `runExtractQuietly` 的 `catch (RuntimeException)`；用单测 `shouldNotFailImportWhenExtractThrows` 复核批次状态仍为 `SUCCESS` |
| **🔴 ★特别关注** | **`resolvePhysicalFile` 彻底移除「`new File(相对路径)`」**：相对路径相对 JVM 工作目录解析必然不存在，是缺陷 3 的根因。本单改为**唯一**的「按 `attId` 取流并落临时文件」路径，**不保留**相对路径兜底 | `test/src/main/java/com/bw/test/extract/txn/SwExtractAppService.java:766-797`（`resolvePhysicalFile`）、`:806-861`（`materializeFromAttachment`） | ✅ | `git grep -n "new java.io.File(path)" -- test/src/main/java` 命中应为 **0**；确认 `resolvePhysicalFile` 无路径分支 |
| **关注点** | **临时文件后缀必须保留**：解析器按扩展名分流（xlsx / xls / docx / doc），落临时文件若丢后缀会让 02 解析器误判格式 | `test/src/main/java/com/bw/test/extract/txn/SwExtractAppService.java:864-876`（`resolveSuffix`） | ✅ | 核对后缀取值顺序：`file_ext` → 附件原名 → 空串；三处都取不到时返回空串而非猜一个（猜错会让 docx 走 xlsx 分支） |
| **关注点** | **`AttachmentFileStore` 的依赖方向**：02 只定义并依赖只读抽象，实现由 01 侧 `SwAttachmentStore` 提供，避免 02 越界写 01 领地 | `test/src/main/java/com/bw/test/extract/support/AttachmentFileStore.java`（抽象）；`test/src/main/java/com/bw/test/submission/support/SwAttachmentStore.java`（实现） | ✅ | 确认 02 侧 `SwExtractAppService` 只 `@Autowired AttachmentFileStore`，不含任何 `IAttachFileInfoService` 直接引用 |

## 一、本单改动清单（按缺陷逐条）

| # | 缺陷（本单 §一） | 改动位置 | 修复方式 |
|---|---|---|---|
| 1 | `att_id` 恒为 `NULL`，01 从未写 `bw_attr_file` | `SwImportParseTask.java:377-393`（子步 5 内附件化）、`SwAttachmentStore.java`（新增） | 工程落库后逐文件 `persist` → 回填 `attId`；`main_id` 用工程 ID |
| 2 | S1 侧零调用 `SwExtractAppService`，自动链路断开 | `SwImportParseTask.java:396-400`（子步 6 调用）+ `:440-466`（`runExtractQuietly`，`:457` 为生产调用点） | 子步 6 顺序调用 `extractAll(projectId, MODE_ALL)`，`try-catch` 与批次状态解耦 |
| 3 | `folderPath` 写的是压缩包内相对路径，下游 `new File(path)` 必然不存在 | `SwExtractAppService.java:766-797` | 移除相对路径直读；改为按 `attId` 取流并落临时文件 |
| 4 | 上传文件是临时件，批次结束整目录删除 | `SwAttachmentStore#persist`（附件表持久化）+ `SwExtractAppService#materializeFromAttachment`（按 `attId` 取流） | 文件本体持久化到 `bw_attr_file`，`/reprocess` 重跑时仍可取回 |

## 二、清单 A（`coding-workflow-3-1-0`「提交前自检清单 A」）逐项

| # | 自检项 | 判定 | 证据 |
|---|---|---|---|
| 0 | 开发拆分闸门 | ✅ | 父单 LARI-9 有 `[DEV-SPLIT]` 评论（6 切片）；本单是 PM 裁决的跨切片修复单，**不认领新 DP、不产生新 slice_key**（本单 §性质） |
| 1 | 闸门前置（空仓判定三计数） | ✅ | 非空仓：`HAS_CODE`；代码地图 `docs/codebase-survey/` 与 `MANIFEST.json` 存在可读；本单未新建工程，故不需建图；父任务已一次性完成建图，**子任务内不重复刷新**（`codebase-survey` 触发点 ②b） |
| 2 | 分支命名合规 | ✅ | `feat/LARI-4-standard-job-compare`（全切片共用，与 S1/S2 同分支，符合本单 §四） |
| 3 | 未触碰受保护分支 | ✅ | 未向 `master` push / merge |
| 4 | 本地编译与包结构通过 | ✅ | `mvn compile` + `mvn test-compile` 均 BUILD SUCCESS；新增类 `package` 与目录一致（`com.bw.test.submission.support` / `com.bw.test.extract.support`） |
| 5 | 与设计一致 | ✅ | 设计 01 §6.3「附件补充契约」：`att_id` 关联 `bw_attr_file`、附件本体归框架表；设计 02 §3.3「提取由 01 的异步线程池在链路中顺序调用」。**两处均为设计既定口径，非新增发明** |
| 6 | 边界断言 | ✅ | 附件化失败 → 降级 `attId=null` 不抛（`persistAttachmentQuietly`）；`attId` 为空 → 返回 `null` 跳过该文件；提取异常 → 兜底不影响批次；后缀三处都取不到 → 空串不猜 |
| 7 | 提交信息含 issue 编号 | ✅ | `feat(LARI-19): ...` |
| 8 | 无调试残留 | ✅ | 无 `System.out.println`、无注释掉的调试代码、无敏感信息 |
| 9 | 测试覆盖 | ✅ | 新增 `ImportToExtractWiringTest`（5 例）；全量 **126 例**（基线 121 + 新增 5）0 失败 0 错误 |
| 10 | 文件清单准确 | ✅ | 见 §五「改动文件清单」；`docs/sql/` **无改动**（`t_sw_project_file.att_id` 列已存在，本单 §三 明确禁止改表结构） |
| 11 | 回归验证 | ✅ | 既有 121 例全绿（无回归）；`SwImportParseTaskTest` 4 例、`SwExtractAppServiceTest` 15 例原断言未被削弱 |
| 12 | 既有调用方兼容 | ✅ | `SwImportAppService` / `SwExtractController` 签名未变；`resolvePhysicalFile` 是私有方法，无外部调用方；`bw-attachment-core` 为新增依赖，未改动既有依赖版本 |
| 13 | 设计第六节已落地 | ✅（不适用变更） | 本单为后端接线修复，**未改动任何前端页面、字段或路由**；S1/S2 的前端产物由各自切片负责 |

## 三、完成判据实测（对应本单 §五）

| 判据 | 实测命令 / 方式 | 结果 |
|---|---|---|
| `mvn -q compile` 通过 | `mvn -o -pl test -am test-compile` | ✅ BUILD SUCCESS |
| 既有 121 例单测无回归 | `mvn -o -pl test -am test` | ✅ **126 例 / 0 失败 / 0 错误**（121 基线 + 5 新增） |
| `att_id` 在导入完成后**非空** | 单测 `ImportToExtractWiringTest#shouldPersistAttIdThenExtractByAttachment` 断言 `saved.getAttId() == "ATT-001"` | ✅ |
| `SwImportParseTask` 中存在对 `extractAll` 的生产调用点（`git grep` 可证，非测试代码） | `git grep -n "extractAll" -- test/src/main/java/com/bw/test/submission/` | ✅ `SwImportParseTask.java:457` |
| `resolvePhysicalFile` 不再依赖 `new File(相对路径)` | `git grep -n "new java.io.File(path)\|new File(path)" -- test/src/main/java` | ✅ **命中 0** |
| 提交推送成功，回执给出远端 SHA | 见 issue 交接评论 | ✅ |

## 四、新增测试清单（`ImportToExtractWiringTest`，5 例）

| 用例 | 验证目标 |
|---|---|
| `shouldPersistAttIdThenExtractByAttachment` | **主线**：导入 → 落 `att_id` → 提取按 `attId` 取到流 → 批次仍 `SUCCESS` |
| `shouldNotFailImportWhenExtractThrows` | **解耦**：02 抛异常时导入批次仍 `SUCCESS`，工程仍落库，且提取**确实被调用过** |
| `shouldStillImportWhenAttachmentPersistFails` | **降级**：附件化返回 `null` 时以无附件落库，不伪造 ID、导入不失败 |
| `shouldFailWithDesignMessageWhenNoAttachment` | **反向**：无 `att_id` 时不再走相对路径，且不误问附件存储、不误删旧数据 |
| `shouldMaterializeAttachmentWithOriginalSuffix` | **后缀保真**：附件流落临时文件保留 `.xlsx` 后缀，且内容非空 |

## 五、改动文件清单

| 类型 | 文件 |
|---|---|
| 新增 | `test/src/main/java/com/bw/test/submission/support/SwAttachmentStore.java` |
| 新增 | `test/src/main/java/com/bw/test/extract/support/AttachmentFileStore.java` |
| 新增 | `test/src/test/java/com/bw/test/wiring/ImportToExtractWiringTest.java` |
| 修改 | `test/src/main/java/com/bw/test/submission/txn/SwImportParseTask.java` |
| 修改 | `test/src/main/java/com/bw/test/extract/txn/SwExtractAppService.java` |
| 修改 | `test-biz/pom.xml`（新增 `bw-attachment-core` 依赖） |
| 修改 | `pom.xml`（`dependencyManagement` 补 `bw-attachment-core` 版本） |

> **未改动**：`docs/sql/**`（本单 §三 禁止）、`web/src/router/asyncRoutes/index.js`（禁止）、
> `bwdevopt/booway/test/application.yml`（禁止）、他人已注册菜单行 / 路由行。

## 六、偏差与待确认

| # | 偏差 / 缺口 | 说明 | 处置 |
|---|---|---|---|
| D-1 | `SwAttachmentStore` 放在 `com.bw.test.submission.support`（01 领地），却实现了 `com.bw.test.extract.support.AttachmentFileStore`（02 定义） | 依赖方向为「02 定义抽象、01 提供实现」，符合本单 §三 的写授权边界（未改 02 的 `SwExtractAppService#resolvePhysicalFile` 以外的 02 领地） | 已按此落地；若 G3 认为接口应移到中立包，属结构调整，不影响行为 |
| D-2 | 单测中 `swExtractAppService` / `swAttachmentStore` 均为 `@Autowired(required = false)` 允许为空 | 为让 01 既有 4 例单测（`SwImportParseTaskTest`）不需装配 02 全套依赖即可通过 | 生产环境由 Spring 必然注入；为空时降级为「跳过」，已在注释中写明 |
| D-3 | 附件临时文件用 `File.createTempFile` + `deleteOnExit` | 解析器契约只吃 `File`，为最小改动不改解析器签名 | `deleteOnExit` 随 JVM 退出清理，单次提取内不重复删除（避免多解析器复读时文件消失） |
| D-4 | 未做真实 `bw_attr_file` 落库的集成实测（无 DB 环境） | 本单 §五 允许「单测断言**或**实测 SQL 读数」二选一 | 已用单测断言覆盖；真实库验证留待 G3 / 接口测试环节 |

## 七、结论

本单四项缺陷（`att_id` 未落、链路无调用点、相对路径失效、临时件被删）**均已修复**，
完成判据 6/6 通过。全量单测 126 例 0 失败，较基线 121 例**无回归**。
