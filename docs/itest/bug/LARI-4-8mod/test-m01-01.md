# test-m01-01 m01送审资料导入无可用测试策略页签，接口测试用例未对照测试策略设计

- 编号：test-m01-01
- 级别：一般
- 类别：测试输入缺口（测试策略页签缺失）
- 根因归属：test
- 标题：m01送审资料导入无可用测试策略页签，接口测试用例未对照测试策略设计
- 取证来源（文档小节 ↔ 代码位置）：docs/itest/测试文档/ 下仅有《测试策略.md》（147 字节，人件口径：导入范围 PDF/Excel/Word/BT1、100MB、对不上的都报错不影响对得上的、结算优先、定额编码精确一致其他跳过）；测试策略页签目录 `docs/itest/测试文档/md/测试策略/` 不在盘（LARI-27 开工读数 `ITEST-GATE FAIL … 页签命中=0 范围内缺口=1`，范围内缺口即 m01）
- 预期（文档口径）：m01 在 `docs/itest/测试文档/md/测试策略/` 下有可匹配的非空测试策略页签 md，策略行可逐条被接口用例消费并对账（策略检查表逐行有对应场景）
- 实际（实测）：页签目录不在盘，闸③开工读数 m01「页签命中=0 输入缺口=1」；m01 设计只能按「无策略页签」照常推进，策略账 S/M/C＝缺/—/—（未对账），用例未对照测试策略设计
- 复现步骤：
  1. 在仓库根列出 `docs/itest/测试文档/md/测试策略/` ——目录不存在
  2. 跑 `python -X utf8 <skill>/scripts/itest_docs_gate.py --repo <仓库根> --ref origin/master` 与 `close_gate.py --kickoff --modules m01` ——`ITEST-DOCS-GATE DETAIL 测试策略.md size=147`、`ITEST-GATE … 页签命中=0 范围内缺口=1（m01）`
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
