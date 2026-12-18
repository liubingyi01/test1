# docs/itest/itestcode — 接口测试脚本套件

> 骨架由 `bwtest-suite-init` 落盘（登记类，缺则建、不覆盖已演进内容）。本文件的模块索引与统计由**脚本批次单收口时刷新**，数字必须与 junit 汇总一致。

## 布局

- 套件根直接挂模块目录 `m<编号>_<模块名>/`（无 `docs/itest/` 或系统名等中间层）；模块目录只放五类文件：接口测试文件、跨接口场景文件、模块私 helper、模块私夹具（`conftest.py`）、模块说明页（`README.md`，一场景一行＝场景｜接口｜用例数｜脚本｜函数名｜数据数）。
- 跨模块共享内容留套件根公共层：`conftest.py`（登录票据／HTTP／DB 夹具）、`common/`（HTTP 与 DB 封装）、`skills/`（登录等公共技能）、`config.py`（环境取值唯一来源，同名环境变量优先覆盖；与根 `全局数据.md` 冲突以后者为唯一事实源）。
- `pytest.ini` 登记各模块 marker（＝模块目录短号），按 marker 选模块执行。

## 运行

```bash
cd docs/itest/itestcode
pip install -r requirements.txt
python -X utf8 -m pytest -m m00 -q --junitxml=../.scratch/junit_m00.xml   # 模块可独立单跑，禁顺序依赖
```

- 统一执行口径＝先 `--collect-only` 闸门再真实执行，junit 必须落盘归档 `docs/itest/result/`；会话只回汇总行＋≤10 条 unique 错误指纹。
- 执行前预检＝登录取票据（只在内存，绝不落盘）＋只读探针确认服务就绪；票据不入仓库、不进评论。
- 缺陷候选登记＝`docs/itest/itestcode/bug.md`（按模块分节）；环境缺口自助修复留痕＝`docs/itest/itestcode/db.md`。
- skip 逐条记因；整批 skip 不算执行结果，禁止为凑绿弱化断言。

## 造数与隔离

- 写库用例构造行 ID 一律带工作区专属前缀，模块夹具前后清扫；「零残留／行数／全局状态」类断言只查自建数据或先取快照再对账，禁止依赖共享表全局值。

## 模块索引

| 模块 | 说明页 | 场景/用例 | 真实执行（P/S/F） | 状态（接口测试设计基线＋交付分支） |
| --- | --- | --- | --- | --- |
| m03 标准作业条目匹配 | `m03_standard_job_match/README.md` | 12/78 | 未执行（缺 test1 运行环境与凭据，见 LARI-29 收口评论） | 契约基线 5e0fb57；脚本 12 文件 `script_lint` FAIL=0；分支 `itest/LARI-4-8mod` |

- 合计：12 场景 78 用例＝0 passed＋0 skipped＋0 failed（本轮无执行留痕：`~/.config/itest/test1.env` 与 test1 服务在本机不可得，未跑即不填数；skip 逐条记因见各模块说明页与 `docs/itest/itestcode/bug.md`）。

