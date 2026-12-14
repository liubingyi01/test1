# -*- coding: utf-8 -*-
"""m01 模块局部 conftest：仅路径引导，无夹具无断言逻辑。

pytest.ini 规定 --import-mode=importlib（不向 sys.path 插入测试目录），
本文件把模块目录插入 sys.path，使脚本内 `import m01_common` 在任意导入模式下成立。
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
