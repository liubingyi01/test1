# code-m03-01 data_issue与candidate_ids列宽偏小_长文案落库截断

- 编号：code-m03-01
- 级别：一般
- 类别：数据一致性（列宽与业务文本长度不匹配）
- 根因归属：code
- 标题：data_issue与candidate_ids列宽偏小_长文案落库截断
- 取证来源（文档小节 ↔ 代码位置）：`docs/itest/上游材料/表结构.md` §m03 `t_sw_job_match` 列定义（`data_issue VARCHAR(300)`、`candidate_ids VARCHAR(1000)`）↔ 重算写入侧 `SwJobMatchAppService.java:717-722`（batchInsert 批插）与候选回查侧 `SwJobMatchAppService.java:609-614`（按 candidate_ids 拆集合回查）
- 预期（文档口径）：`candidate_ids` 能容纳该行 `candidate_count` 个候选主键的逗号串，`data_issue` 能容纳 BR-002 多候选说明与 BR-006 工作量缺失标注的完整文案；放不下时须显式报错
- 实际（实测）：本轮未执行（运行机器缺 `~/.config/itest/test1.env` 与被测服务，见 LARI-29 收口评论）；按 DDL 口径静态核＝UUID 形式主键 36 字符＋逗号 ⇒ `candidate_ids` 上限约 21 个候选，`candidate_count>21` 时非严格模式下 MySQL 静默截断，会使 API-m03-11 回查集合少于 `candidate_count`（本表无业务唯一键，截断后无从校正）
- 复现步骤：
  1. 构造某工程使单行 `candidate_count` > 21（同 quota_code 多条目，BR-002）
  2. `itest_env_run.py --env test1 --env test1-redis --out-env BWTEST_BASE_URL -- pytest docs/itest/itestcode/modules/m03_standard_job_match -k s01 or s06`
  3. 查库比对 `candidate_ids` 元素个数与 `candidate_count`，并调 `/matchjob/match/candidates.do` 核对返回条数
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
