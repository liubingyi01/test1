# m06 对比成果输出（m06_result）

模块＝m06 对比成果输出（后端包 `com.bw.test.result`，7 端点全只读/导出，无自有业务表——表结构.md §m06）。
设计正本＝`docs/itest/itestcases/_gen/m06.json`（场景页组 `docs/itest/itestcases/m06_对比成果输出/`，禁手改）；
脚本＝`--skeleton` 镜像逐条生成，一场景一文件、一 case 一函数，函数 docstring＝cases[] 镜像行。

| 脚本 | 场景 | 一句话 |
| --- | --- | --- |
| `test_m06-s01-load.py` | m06-s01 | compare/load 默认分页/筛选/排序白名单/注入守卫/必填与未知工程收敛（9 case） |
| `test_m06-s02-misc.py` | m06-s02 | 分页双键 pageOffset 胜出、pageSize 夹紧、负页码回落第 1 页（5 case） |
| `test_m06-s03-load.py` | m06-s03 | material/load 固定排序、UNMATCHED 空值不填占位、模糊筛选与表外字典值收敛（6 case） |
| `test_m06-s04-index.py` | m06-s04 | index 门禁 DONE 开/非 DONE 关、dicItems 五组、空体必填与未知工程文案（4 case） |
| `test_m06-s05-exportableProjects.py` | m06-s05 | BR-003 入选集合、create_time DESC 固定排序、零明细剔除、空体成功、匿名 401 契约口径（5 case） |
| `test_m06-s06-exportBatch.py` | m06-s06 | 批量导出同步流三态：ALL 流+文件名+双工程分节、筛选行+第 2 行说明、三个门禁文案、ALL 忽略勾选（6 case） |
| `test_m06-s07-exportProgress.py` | m06-s07 | 未知任务 FAILED 兜底、空串/null 同判空出口（3 case） |
| `test_m06-s08-exportOne.py` | m06-s08 | 单工程导出：表名固定 BR-007、空表放行仅表头、勾选组 Sheet、四门禁文案、筛选行+注明（9 case） |
| `test_m06-s09-load_index_exportableProjects.py` | m06-s09 | 跨接口联动：重放幂等、compare.count=matchedJobCount 同源对账、material 快照+index 稳定（3 case） |

- **造数**：`db_m06.py`（裸 SQL 仅此文件）由模块 `conftest.py::m06_seed` 会话夹具先删后插写入 `m06test-` 前缀
  四工程（P-A DONE/BUDGET 25 明细+5 材料、P-B DONE/SETTLEMENT 3 明细晚于 A、P-C RUNNING/40、P-D DONE 空表），
  yield 后整体删除还原；行 ID/作业名唯一，导出文件行定位靠作业名文本，不依赖列序。
- **断言止于响应/文件流层**：导出产物落 `bw_attr_file`（框架 jar 无 DDL），按表结构.md §m06 缺口声明不做落库断言。
- **s05-c5 鉴权**：按接口清单 §3.3-2 登记口径断 HTTP 401；实测若为 HTTP 200＋包络 code=401 属偏离，登 code 档缺陷后如实红。
- **跑法**：`python -m pytest -m m06 m06_result`（需 BWTEST_* 环境注入齐备，见套件 README/config.py 占位符闸；
  登录/探针/DB 三闸门 fail-fast）。marker：`m06`（pytest.ini 已登记）。
- **执行状态**：本档为设计＋脚本交付轮，未执行（缺测试环境凭据），无任何通过与否的结论。
