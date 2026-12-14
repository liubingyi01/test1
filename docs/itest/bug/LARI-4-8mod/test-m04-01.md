# test-m04-01 测试策略 md 页签不在盘，m04 用例未按策略设计

- 编号：test-m04-01
- 级别：一般
- 类别：测试资料缺口（策略页签未转换/未登记）
- 根因归属：test
- 标题：测试策略 md 页签不在盘，m04 用例未按策略设计
- 取证来源（文档小节 ↔ 代码位置）：`docs/itest/测试文档/测试策略.md`（147 B，仅 3 行人工摘要，无页签结构）↔ 页签正本应落 `docs/itest/测试文档/md/测试策略/测试数据构建.md`（不在盘，diag=dir-missing）；机检读数＝`render.py --check` 闸口⑥ 策略S=缺（源不可达） M=— C=—
- 预期（文档口径）：测试策略族办公资料经 `bwitest-doc-md` 转 md 后落 `docs/itest/测试文档/md/测试策略/`，模块场景的 `coverage.strategy` 逐条点名消费策略项（S/M/C 三读数 S>0 且 M==S 且 C==S）
- 实际（实测）：`docs/itest/测试文档/` 下仅有 147 B 的 `测试策略.md`，无 `md/测试策略/` 目录，m04 无策略项可消费 → 闸口⑥ 恒 FAIL，m04 场景仅按接口契约表＋表结构＋需求 BR-001…BR-009 设计，未按策略设计
- 复现步骤：
  1. `python -X utf8 <skill>/scripts/render.py docs/itest/itestcases/_gen/m04.json -o <out> --branch itest/LARI-4-8mod --repo <仓库根> --check`
  2. 读数行 `策略未消费=未登记（未对账） 策略S=缺（源不可达） 策略M=— 策略C=—`，另有 WARN 行点名 `docs/itest/测试文档/md/测试策略／测试数据构建.md 不在盘`
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
