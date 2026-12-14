# test-m05-01 m05作业对比分析无可用测试策略页签（测试策略md目录不在盘＝上游未转换，闸③页签命中0）

- 编号：test-m05-01
- 级别：一般
- 类别：测试资料缺口（上游测试策略未转换落盘）
- 根因归属：test
- 标题：m05作业对比分析无可用测试策略页签（测试策略md目录不在盘＝上游未转换，闸③页签命中0）
- 取证来源（文档小节 ↔ 代码位置）：docs/itest/上游材料/接口清单.md §3.3 第7条（L180，上游自记「m01~m06 六模块＝测试策略md 目录不在盘（上游未转换）」）；盘面核验＝docs/itest/测试文档/ 仅根文件 测试策略.md（三条人件口径）无 md/测试策略/ 目录；契约闸开工读数（LARI-31 run1）`页签命中=0 输入缺口=1`（--modules m05 收敛）
- 预期（文档口径）：测试策略族经 bwitest-doc-md 转换后，docs/itest/测试文档/md/测试策略/ 下有 m05 对应页签 md（页签名↔模块名全等），契约闸③页签命中与 render.py 策略对账（S/M/C）可 PASS
- 实际（实测）：md/测试策略/ 目录不在盘，闸③对 m05 报「测试策略md 目录不在盘（上游未转换）」；render.py --check 策略对账腿恒 FAIL＝A 类·上游缺口（diag=dir-missing），本模块按契约表 §〇＋三条人件口径「无策略页签」照常推进（禁臆造、禁改名），m05 设计已按此口径交付
- 复现步骤：
  1. 仓库根跑 `python -X utf8 <SKILL_DIR>/scripts/close_gate.py --kickoff --repo . --modules m05 --pin 5e0fb57 --dev-root .` → ITEST-GATE 行 `页签命中=0 输入缺口=1`
  2. 对 docs/itest/itestcases/_gen/m05.json 跑 `render.py --check` → `CHECK FAIL 策略对账：S=缺（源不可达）…＝A 类·上游缺口（diag=dir-missing）`
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
