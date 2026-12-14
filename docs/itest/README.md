# test1 · 接口测试库

> 套件初始化生成骨架，随阶段推进更新（维护分工由项目自定）。
> 测试环境信息唯一事实源＝`docs/itest/测试文档/全局数据.md`；执行/报告口径＝各绑定技能与套件内落盘件（不再设仓库根口径文件，2026-11-17 脱钩口径）。

## 被测环境
- 系统地址 / 账号 / 密码 / 登录端点、DB 四要素：见 `docs/itest/测试文档/全局数据.md`（唯一事实源）。
- 套件参数：`docs/itest/itestcode/config.py`（初始化时按 `全局数据.md` 登记值填充；SM2 公钥/探针路径/表前缀需实测补填）。

## 目录结构
| 目录 / 文件 | 内容 | 产出角色 |
| --- | --- | --- |
| `docs/itest/itestcases/` | 接口测试设计（模块目录 `m<编号>_<模块中文名>/` 只留 `html/` 页组；场景数据源＝共享 `_gen/` 下每模块唯一一份 `mNN.json`） | 接口测试专家 |
| `docs/itest/itestcode/` | pytest 接口测试脚本套件（模块目录 `m<编号>_<模块英文名>/`，目录名须为合法 ASCII 标识符＋`skills/` 登录/造数） | 接口测试专家 |
| `docs/itest/result/` | 执行报告归档（HTML＋`.summary.json`） | 接口测试专家 |

## 导航
- 接口测试设计总览：`docs/itest/itestcases/index.html`（接口测试设计/审计渲染产出）
- 执行报告归档：`docs/itest/result/`

## 阶段进度
- [x] 套件初始化（本次）
- [ ] stage1 模块接口测试设计（`docs/itest/itestcases/`）
- [ ] stage2 脚本＋真实执行（`docs/itest/itestcode/`）
- [ ] stage3 审计合入 master
- [ ] stage4 执行报告（`docs/itest/result/`，按需）

