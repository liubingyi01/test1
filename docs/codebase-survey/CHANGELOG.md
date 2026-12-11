# 代码地图变更记录

## [map v1 · 刷新 r1] 2026-12-11 合并后刷新（模式二 · LARI-4 标准作业对比）

- **触发**：G3 合并路径合并后刷新（项目经理指令评论 `01a2646a-8135-7c02-a5e3-3c0a48188659`；PR #3 sha 锁 `a050145d91914b3a98a7a83108e7881af11b8a6a` 合并，merge commit `816a7b8b636ea61c9a7f59292a3e617959004f14`，2026-12-11T09:31:48Z，源分支 `feat/LARI-4-standard-job-compare` 已删并 404 回读）
- **diff 口径**：`b4e6d54..816a7b8b`（PR #3 全量 302 文件；代码/配置/SQL 296）。语义判定：MANIFEST 旧 `scoped_revision=188c004c` 早于骨架导入（建图基线实为 `1e1ece5` 的树），按该值 diff 会把骨架整体误判为增量，故命中判定以本次真实增量为语义基准；**全部 24 册 `scoped_revision` 重锚 `816a7b8b`**，此后 diff 恢复精确
- **刷新 21 册 / 未命中 3 册**：`30-前端/33-组件库与复用资产.md`、`40-业务域/example.md`、`40-业务域/systemPage.md`——PR 文件与三册 paths glob 交集为 0（`web/src/{components,mixins,directives}`、`views/example`、`views/systemPage` 及示例 api 文件均 0 命中），复核内容无变化，仅随全图重锚 revision
- **本轮新增知识（摘要）**：
  - `21`：12 个业务 Controller / 78 个显式端点（B 级逐条行号）+ 36 个写拒绝端点（守卫测试看护）+ 6 条前端调用命中框架继承端点（C 级）+ 框架白名单公共端点 14 条（沿用）
  - `22`/`81`：业务表 `t_sw_` 前缀 12 张（A 级，`docs/sql/01-ddl.sql`，全仓建表 27→39）；12 实体 `extends BaseModel`（无 `@TableName`，表名映射走 `nameSpace_<Model>` SqlMap 约定，13 个 SqlMap）；字典 14 组 / 43 码值（02-dict.sql）；种子数据（03-init-data.sql）；两套审计字段并存（🔴 事实）
  - `31`/`32`：6 个业务路由模块、11 个业务页面、12 条 `sw_` 业务菜单（04-menu.sql，sort 900-911，无按钮权限）；6 个 api 文件 48 个 `url:` 全 POST（交叉核对：42 直接命中 / 5 走框架继承 / 框架附件 1）
  - `23`：multipart 上限 100000000→209715200 / 2147483648（`spring.servlet.multipart`，`:50-51`，LARI-13）；authConfig 未新增业务白名单条目
  - `24`/`02`/`80`：+bw-attachment-core（root/test-biz pom；实际使用在 `test` 侧，`test-biz` 零 import——事实登记）；test/pom junit-vintage 5.7.2 + surefire-junit-platform 2.22.2 provider 钉版（防框架传递 testng 5.12.1 劫持）；POI 8 文件使用而未显式声明（技术债在册）；产物 war→jar 更正、JDK 证据行号更正
  - `00`/`01`/`10`/`11`/`12`/`20`/`30`/`40-README`/`82`/`90`/`91`/`92`：样本量刷新（1397 文件 / 240 java / 102 vue / 15 api js / 39 建表）、功能索引与前后端对照按 6 业务域补条目、59 个测试类（后端首次有测试）、90 册前 5 条「不存在」闭合为「已命中」、91 册增量复扫无新增敏感信息、92 册刷新留痕与命令族
- **技术栈/架构**：不变（Java 1.8 + bw-boot 3.3.0 单体；Vue 2.6.11）；`map_version` 保持 1（增量刷新不升版）
- **失败/降级**：无 stale 册。本机无 `rg`，按 `92-检索留痕.md` v1 既载降级条款改用 `git grep -n` / `git ls-files`（命令族已留痕该册）
- **执行人**：代码审查员（G3 合并路径，codebase-survey 模式二）

## [map v1] 2026-12-10 全量建图（模式一·空仓补骨架）

- **基准 revision**：`188c004c58c4b213682593da145c0f80f95199e6`（骨架合并后 master HEAD；空仓判定基线为 `3a3c161`）
- **触发**：首次建图（issue `LARI-7`，父单 `LARI-4`）
- **空仓判定**：`EMPTY @ 3a3c161`（B=0 / P=0 / S=0）→ 按 `codebase-survey`「空仓判定」先经 `init-project-3-1-0` 补骨架（artifactId `test1` / sysName `test` / bw-ssm-archetype `3.3.0`），骨架与本图**同走载体分支 `doc/LARI-4-codebase-survey`、同一 PR 内 push + merge**
- **册数**：22 固定册 + 2 域册（`example`、`systemPage`）= 24 册；全部 `status = current`
- **技术栈**：Java 1.8 + bw-boot 3.3.0（Spring Boot 2.1.17）；Vue 2.6.11 + Element UI 2.15.6；MyBatis + Druid 1.2.24 + MySQL
- **架构模式**：单体（`bwapp.sys.type=single`，三判据一致）
- **覆盖**：1052 个受版本控制文件；27 张框架表（A 级证据 27/27）；37 条前端路由；9 个前端 API 文件
- **空地图判定**：`OK`（`tech_stack` 三项均已识别，`back_end_root=test` / `front_end_root=web` 均非 null）
- **未找到项**：11 条（见 `90-元信息/90-未找到项与知识缺口.md#一未找到项清单`），核心事实是**本项目 6 个业务模块的前后端与表均未实现**
- **失败/降级**：无。本环境无 `rg`，改用 `Select-String` + `git ls-tree`；因仓库规模小（1052 文件全部可枚举并逐一检索），**不构成覆盖不完整**，健康度不降级
