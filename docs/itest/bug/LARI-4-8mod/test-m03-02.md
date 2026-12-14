# test-m03-02 缺测试数据构建与全局数据_业务实值与config实值无登记真源

- 编号：test-m03-02
- 级别：一般
- 类别：测试数据输入缺失（无登记真源）
- 根因归属：test
- 标题：缺测试数据构建与全局数据_业务实值与config实值无登记真源
- 取证来源（文档小节 ↔ 代码位置）：`docs/itest/测试文档/`（在册仅 `测试策略.md`，无 `测试数据构建.md`、无 `全局数据.md`）↔ 骨架配置 `docs/itest/itestcode/config.py` 仍为 `{{BASE_URL}}/{{USER}}/{{PASSWORD}}/{{DB_*}}/{{SM2_KEY}}/{{PROBE_PATH}}/{{TABLE_PREFIX}}` 占位符（bwitest-suite-init 模板原样，禁现搓实值）
- 预期（文档口径）：`测试数据构建.md` 登记真实业务值（工程 ID、定额编码、条目编码、用户名下工程）与 `全局数据.md` 的环境实值，用例参数与 `config.py` 均可写实值
- 实际（实测）：m03 全部 12 个场景的业务实值以 `${BWTEST_PROJECT_ID}`／`${BWTEST_QUOTA_CODE}`／`${BWTEST_JOB_CODE}`／`${BWTEST_MATCH_ID}` 运行期环境变量注入；长度与取值域边界一律指回 `docs/itest/上游材料/字段级参数契约表.md` §m03 与 `docs/itest/上游材料/表结构.md` §m03，未凭业务常识猜补任何实值
- 复现步骤：
  1. 列目录：`docs/itest/测试文档/` → 无 `测试数据构建.md`、无 `全局数据.md`
  2. 查骨架：`docs/itest/itestcode/config.py` → 仍为占位符，无实值可跑
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
