# require-m04-01 表结构.md:481 注释的 data_issue 写法「数量缺失无法计算」与 unmatched.do reason 反推判定串「数量缺失，无法计算」（带全角逗号）不一致，按注释写法造数会掉进兜底分支

- 编号：require-m04-01
- 级别：一般
- 类别：上游资料口径不一致（文档注释 ↔ 代码判定串）
- 根因归属：require
- 标题：表结构.md:481 注释的 data_issue 写法「数量缺失无法计算」与 unmatched.do reason 反推判定串「数量缺失，无法计算」（带全角逗号）不一致，按注释写法造数会掉进兜底分支
- 取证来源（文档小节 ↔ 代码位置）：`docs/itest/上游材料/表结构.md:481`（`data_issue VARCHAR(300) COMMENT '数据标注：… / 数量缺失无法计算'`，无逗号）↔ `docs/itest/上游材料/字段级参数契约表.md:839`（`reason` 三值由 `data_issue` **反推**：含「数量缺失，无法计算」→ 同文案，否则兜底「三级名称在价格库中无命中」；判定在 `SwMaterialAppService.java:712-723`、常量 `:130`）
- 预期（文档口径）：`表结构.md` 的列注释举例与代码里的判定串是同一条文案，按列注释造出的 `data_issue` 能反推出 `reason=数量缺失，无法计算`
- 实际（实测／静态取证）：`data_issue` 为 `VARCHAR(300)` 自由文本（非 ENUM，无取值约束），列注释写「数量缺失无法计算」（无逗号），代码用 `contains("数量缺失，无法计算")`（带全角逗号）判定 → 按列注释造的数反推后 `reason` 落到兜底值「三级名称在价格库中无命中」，`reason` 三值枚举中的第 2 值在真实数据上不可达；导入链路若也按无逗号写法落库，前端未匹配清单的原因列会整体错标。本轮脚本造数已按代码串（带逗号）落库，见 `docs/itest/itestcode/m04_装置性材料匹配/conftest.py:127-132` 取证注释
- 复现步骤：
  1. 取 `t_sw_material_item` 一行置 `match_status='UNMATCHED'`、`data_issue='数量缺失无法计算'`（照 `表结构.md:481` 注释原文，无逗号）
  2. `POST /material/item/unmatched.do?projectId=<该行 project_id>`（query 通道，契约表.md:837）
  3. 观察 `data[].reason` → 期望「数量缺失，无法计算」，按代码 `contains` 判定实际回「三级名称在价格库中无命中」（本轮无执行环境与凭据，此步为静态取证，实跑待 LARI-12 第 6 项执行机到位后补）
- 待裁决（须开发确认，任改一侧即可闭合）：以代码判定串为准 → 修正 `表结构.md:481` 列注释加逗号；或以列注释为准 → 修正 `SwMaterialAppService.java:130` 常量与 `:712-723` 判定
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
