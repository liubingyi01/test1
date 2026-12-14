# test-m02-01 m02本轮脚本零真实执行读数_接口回归结论与缺陷判定不可用

- 编号：test-m02-01
- 级别：严重
- 类别：执行通道缺口（本轮零真实执行＝回归结论与缺陷判定缺读数）
- 根因归属：test
- 标题：m02本轮脚本零真实执行读数_接口回归结论与缺陷判定不可用
- 取证来源（文档小节 ↔ 代码位置）：单内交付要求「本轮须真实执行（脚本产出≠完成；无真实执行读数＝未完成）」（LARI-28 描述）↔ 执行入口 `docs/itest/itestcode/_tools/itest_env_run.py`（`managed` 模式唯一自跑入口，环境名取自仓库根 `.multica/environments.toml`）；本轮机器读数＝`multica env start test1` → `local environments are not supported on this platform yet`（Windows 平台托管环境通道不可用）、`multica env list` → `[]`、`ENV-CLEAN PASS running=0 stopped=0`
- 预期（文档口径）：本轮对 `docs/itest/itestcode/m02_cost_extract/` 的 8 个脚本 62 条用例真实跑一轮，产出 junit 与留痕日志，据此给出通过/失败读数并把失败项映射到缺陷
- 实际（实测）：真实执行次数＝0、无 junit 取证。三条腿同时缺：① 托管起环境通道在本机不可用（`local environments are not supported on this platform yet`，wrapper 回退需 `/bin/sh`）；② 被测环境凭据文件 `~/.config/itest/test1.env` 不在盘、构建产物目录 `~/.cache/itest-build` 不在盘、本机无 `redis-server`，`BWTEST_BASE_URL`/`BWTEST_DB_*` 无取值来源（禁凭业务常识猜补，禁私改 jar 绕行）；③ 无可达的 multica 环境 profile（`last_error: host_shell`）。脚本侧可达的最远读数＝静态红线机检（`script_lint`）＋收集期读数（`pytest --collect-only`，无网络请求）
- 本轮补跑读数（2026-12-14，本机 venv Py3.12.13／pytest 9.2.0，node v14.5.0 在盘）：
  - 依赖缺项曾致收集腿也不可得：`ModuleNotFoundError: No module named 'execjs'`（`skills/ssm/ssm_login.py:11` 导入链）＝已在本机 venv 补装 `pyexecjs==1.5.1`＋`six`（仅本地环境，未改仓库依赖清单）后收集腿方通。
  - 收集期读数（注入哑值 `BWTEST_*` 绕开 fail-closed 总闸）：`62/140 tests collected (78 deselected) in 0.15s`、exit=0，收集错误＝0，62 条 nodeid 与设计用例号逐行对齐＝脚本层结构与命名可用。
  - 真实执行读数（同哑值）：`! _pytest.outcomes.Exit: 闸门1失败：SSM 登录不可用：ReferenceError: navigator is not defined !`、`78 deselected in 1.42s`、exit=2 —— 会话在闸门1（SSM 登录）即终止，0 条用例进入请求阶段；本机 node 为 v14.5.0 且登录脚本需浏览器全局（`navigator`），加上 `BWTEST_BASE_URL` 无真值＝执行腿与凭据腿同时缺。
  - 收口闸 collect 腿读数（不注入任何 `BWTEST_*`）：`ITEST-CLOSE-GATE-FAIL collect：pytest --collect-only FAIL：RuntimeError: config.py 仍有未填占位符 BASE_URL,DB_HOST,DB_NAME,DB_PASSWORD,DB_USER,PASSWORD,PROBE_PATH,TABLE_PREFIX,USER`＝`docs/itest/测试文档/全局数据.md` 未登记（与 test-m03-02 同源），执行入口 `itest_env_run.py` 无注入来源。
- 复现步骤：
  1. `cd docs/itest/itestcode && python -X utf8 _tools/itest_env_run.py --env test1 --out-env BWTEST_BASE_URL -- python -X utf8 -m pytest -m m02 -q` → 环境名 `test1` 起不来（`multica env start test1` 报平台不支持），按红线禁裸起被测服务
  2. 去掉托管入口直接 `pytest -m m02` → 套件根 `conftest.py` 闸门1 因 `config.py` 未填占位符（缺 `BWTEST_*` 凭据）直接终止会话，符合 fail-closed 设计
  3. 跑 `render.py --check` 与 `script_lint.py`，读数＝设计与脚本层全绿（除⑥策略对账＝上游缺口 test-m03-01 同源），证明缺口只在执行腿
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
