# test-m01-02 批量导入的单文件200MB、总量2GB、500工程三项上限无法在测试环境构造上传，超限拦截提示当前测不到

- 编号：test-m01-02
- 级别：建议
- 类别：可测性缺口（超限造数在测试环境不可构造）
- 根因归属：test
- 标题：批量导入的单文件200MB、总量2GB、500工程三项上限无法在测试环境构造上传，超限拦截提示当前测不到
- 取证来源（文档小节 ↔ 代码位置）：docs/itest/上游材料/字段级参数契约表.md §m01 API-m01-01 files 行（单文件 ≤200MB＝`bwapp.sw.import.max-file-size` 默认 209715200 → 「单个文件不能超过 200MB: {文件名}」；总量 ≤2GB → 「单次总量不能超过 2GB」；文件数 >500×100 → 「单次最多 500 个工程」；`SwImportAppService.java:452-483`）↔ `bwdevopt/booway/test/application.yml:50-51` 容器级 spring multipart max-file-size=209715200/max-request-size=2147483648 **与应用级校验同值**
- 预期（文档口径）：契约表枚举的三条上限业务文案，接口测试应以超限上传用例逐条断言 `code="1"`＋msg 逐字
- 实际（实测）：未构造——①单文件超 200MB 时容器上限与应用上限同值（209715200），请求在进业务校验前即被容器拒绝，业务文案是否可达本仓不可预判，按实测口径不得预设友好文案；②2GB 整批与 50000 文件造数在测试环境不可行。三条文案本轮无接口断言，已在 `docs/itest/itestcases/_gen/m01.json` coverage.param 以本缺陷号注因豁免
- 复现步骤：
  1. 构造 201MB 文件上传 `POST /submission/batchImport.do` ——预期需先到容器上限，业务文案断言不可达（未实测：本轮测试环境凭据缺失未执行，口径按两 md 取证）
  2. 整批 2GB／500×100 文件上传——造数体量不可行
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
