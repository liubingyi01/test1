# test-m03-03 API-m03-20与API-m03-09框架侧失败契约不可证_异常等价类无法设计

- 编号：test-m03-03
- 级别：建议
- 类别：可测性缺口（框架侧行为无取证来源）
- 根因归属：test
- 标题：API-m03-20与API-m03-09框架侧失败契约不可证_异常等价类无法设计
- 取证来源（文档小节 ↔ 代码位置）：`docs/itest/上游材料/字段级参数契约表.md` §m03 API-m03-20 行（err_impl＝本仓无仓内可证的 code="1" 文案）↔ `SwStdJobRefController.java:42-43`（类内无 index 覆盖，端点来自框架 `ExtendController#index`，框架 jar 不在本仓）；API-m03-09 同型（`SwJobMatchController.java:274-277` 仅 `super.index`，无 try/catch）
- 预期（文档口径）：契约表对在册端点给出可断言的成功与失败两半（等价类成对），异常半含逐字文案或明确 HTTP 语义
- 实际（实测）：两接口在本仓无自有失败分支可读，异常等价类只能落在 §〇 通用绑定层（0 字节 body → HTTP 400）；已在 `coverage.api[]` 对 API-m03-20 注因豁免异常半，API-m03-09 异常半只覆盖空 body 一条
- 复现步骤：
  1. 查 `docs/itest/itestcases/_gen/m03.json` 的 `coverage.api[]` 中 API-m03-20 行的 reason
  2. 跑 `render.py --check`，②等价类成对项对该接口＝注因豁免成立（不再计缺）
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
