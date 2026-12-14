# test-m04-02 接口执行环境不可用（缺 test1.env／pytest 装不上／无 itest_env_run.py 入口），m04 脚本腿与实跑未交付

- 编号：test-m04-02
- 级别：严重
- 类别：执行环境与套件初始化缺口
- 根因归属：test
- 标题：接口执行环境不可用（缺 test1.env／pytest 装不上／无 itest_env_run.py 入口），m04 脚本腿与实跑未交付
- 取证来源（文档小节 ↔ 代码位置）：`.multica/environments.toml`（test1 的 start 需 `${ITEST_ENV_FILE:-$HOME/.config/itest/test1.env}`，缺文件 exit 9；另需 `${ITEST_JAR_CACHE:-$HOME/.cache/itest-build}/${ITEST_BUILD_SHA}.jar`）↔ 本机实测 `$HOME/.config/itest`、`$HOME/.cache/itest-build` 均不存在；托管入口 `itest_env_run.py` 属技能 `bwitest-orchestrate`，本会话技能目录内无该脚本
- 预期（文档口径）：自跑只走 `python -X utf8 <skill>/scripts/itest_env_run.py --env test1 --env test1-redis --out-env BWTEST_BASE_URL -- pytest …`，服务自起自关并输出 `ENV-CLEAN`；pytest 依赖 `runtime-checker` 预检可装
- 实际（实测）：pip 安装 pytest 因 TLS 中断失败（原文「基础连接已经关闭: 接收时发生错误。」）；`~/.config/itest/test1.env` 缺失＝BASE_URL／账号／SM2／DB 凭据无从取得；`docs/itest/itestcode/` pytest 骨架未落盘（`config.py` 的 `{{BASE_URL}}/{{LOGIN_PATH}}/{{USER}}/{{PASSWORD}}/{{SM2_KEY}}/{{DB_*}}/{{PROBE_PATH}}/{{TABLE_PREFIX}}` 无取值来源：`docs/itest/测试文档/全局数据.md` 不在盘），故 m04 脚本腿与本轮实跑无输出可贴
- 复现步骤：
  1. `python -m pip install pytest` → TLS 中断报错，安装未完成
  2. `Test-Path $HOME/.config/itest/test1.env` → False（环境 start 会以 exit 9 退出）
  3. `Test-Path docs/itest/itestcode/conftest.py` → False（骨架未初始化）
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
