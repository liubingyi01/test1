# 代码地图变更记录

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
