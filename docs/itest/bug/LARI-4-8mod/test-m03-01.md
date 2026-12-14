# test-m03-01 无可用测试策略页签_用例未按策略设计

- 编号：test-m03-01
- 级别：一般
- 类别：测试设计输入缺失（上游办公资料未转换）
- 根因归属：test
- 标题：无可用测试策略页签_用例未按策略设计
- 取证来源（文档小节 ↔ 代码位置）：`docs/itest/测试文档/测试策略.md`（在册原件 147 字节，仅三条人工规则，无 m03 页签）＋`docs/itest/测试文档/md/测试策略/`（转换产物目录不在盘）↔ 技能 bwitest-design-and-script 的 `scripts/render.py`「策略对账」分支（S==0 → diag=dir-missing）
- 预期（文档口径）：测试策略原件已转 md 且含 m03 页签，m03 用例可按策略逐条点名设计，`render.py --check` 策略对账读数＝S>0 且 M==S、C==S
- 实际（实测）：闸口③与 `render.py --check` 的策略对账均 FAIL＝`diag=dir-missing`（有测试文档但无可用策略页签，用例未按策略设计）；本轮 m03 的 12 个场景全部按 `docs/itest/上游材料/字段级参数契约表.md` §m03 ＋ `docs/itest/测试文档/测试策略.md` 三条人工规则设计
- 复现步骤：
  1. 技能 bwitest-design-and-script 的 `scripts/close_gate.py --final --repo . --m m03 --base <基线短id>`
  2. 同技能 `scripts/render.py docs/itest/itestcases/_gen/m03.json -o <空目录> --repo . --check`
  3. 读数行：`CHECK FAIL 策略对账 … diag=dir-missing`
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
