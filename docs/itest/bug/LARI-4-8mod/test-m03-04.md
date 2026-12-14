# test-m03-04 运行机器缺test1凭据与依赖_执行腿无法开跑（输入缺口）

- 编号：test-m03-04
- 级别：严重
- 类别：运行环境与凭据输入缺失（阻断执行腿，不阻断设计与脚本）
- 根因归属：test
- 标题：运行机器缺test1凭据与依赖_执行腿无法开跑（输入缺口）
- 取证来源（文档小节 ↔ 代码位置）：技能 `bwitest-design-and-script` 前置节（凭据只读 `~/.config/itest/test1.env`，缺文件＝输入缺口）↔ 实测 `C:\Users\wlh\.config\itest\test1.env` 不存在；`multica env list` 返回 `[]`、`multica env start test1` 返回 `local environments are not supported on this platform yet`；python 依赖探针 `ModuleNotFoundError: No module named 'requests'`（`docs/itest/itestcode/common/api.py:14`），`pymysql` 可导入，`pip install -r docs/itest/itestcode/requirements.txt` 本机无输出挂起（PyPI 不可达）
- 预期（文档口径）：执行入口 `python -X utf8 ..\.dsh\skills\bwitest-design-and-script\scripts\itest_env_run.py --env test1 --env test1-redis --out-env BWTEST_BASE_URL -- python -X utf8 -m pytest -m m03` 可起服务与 redis、注入 `BWTEST_*`，跑完打出 `ENV-CLEAN`（running=0），junit 与 stdout 留痕落 `docs/itest/result/<运行时间戳>/`
- 实际（实测）：环境载体不可用＋凭据文件缺位＋依赖包装不上 → 本轮 0 次真实执行、无 junit 归档；`pytest --collect-only` 亦在 conftest 导入处中断（先 `config.py` 占位符 fail-close，注入占位值后停在 `import requests`），脚本只完成 `script_lint` 与 `compileall` 两道静态判据（12 文件 PASS）
- 复现步骤：
  1. `Test-Path ~/.config/itest/test1.env` → False
  2. `multica env list --output json` → `[]`；`multica env start test1` → 平台报错 `local environments are not supported on this platform yet`
  3. `python -c "import requests"` → `ModuleNotFoundError: No module named 'requests'`
  4. `python -X utf8 -m pytest --collect-only -q docs/itest/itestcode/m03_standard_job_match` → `ImportError while loading conftest ... common/api.py:14 import requests`
- 状态：open
- 解决时间：—
- 回归轮次：—
- 回归归档：—
- 回归记录：—
- 关闭时间：—
- 关单证据：—
- 豁免署名：—

<!-- 级别取值＝致命/严重/一般/建议；状态取值＝open/confirmed/fixed/closed/waived。三档归属语义与 require 档处理＝技能 bwitest-design-and-script「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，字段未填处须补齐后交付。 -->
