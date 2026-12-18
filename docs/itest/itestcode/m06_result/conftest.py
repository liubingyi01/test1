# -*- coding: utf-8 -*-
"""m06 模块 conftest：模块目录 sys.path 注入（importlib 导入模式下兄弟模块可达）＋种子会话夹具。

写入还原红线：本模块所有脚本对被测接口只读（m06 无写接口，接口清单 m06 七端点全为查询/导出），
唯一写库动作＝本轮造数（m06test- 前缀，db_m06.seed），夹具 yield 后立即 cleanup 还原
（表结构.md 附约束 2：按 project_id 先删后插口径）。
"""
import os
import sys

import pytest

MOD_ROOT = os.path.dirname(os.path.abspath(__file__))
if MOD_ROOT not in sys.path:
    sys.path.insert(0, MOD_ROOT)

import db_m06  # noqa: E402


@pytest.fixture(scope="session", autouse=True)
def m06_seed(db):
    """会话级种子：先清残留→写入 P-A/B/C/D＋25/3 明细＋5 材料→用例跑完整体删除还原。"""
    db_m06.seed(db)
    yield
    db_m06.cleanup(db)
