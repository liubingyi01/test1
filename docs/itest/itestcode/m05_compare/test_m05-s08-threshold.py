# -*- coding: utf-8 -*-
"""m05-s08 读取差异阈值配置·配置零命中回退默认（API-m05-11，1 用例 c1）。

只读接口（restore＝无写库）。回退基线取自契约行（非猜测）：配置键 bwapp.sw.compare.threshold
在本仓零命中→运行期走代码默认 threshold=10、fallback=true [m05]。
"""
import pytest

from common.expect import expect
from db_m05 import CONTRACT_DEFAULT_THRESHOLD

pytestmark = pytest.mark.m05
READ_ONLY = True

PATH = "/compare/threshold.do"
MSG_FALLBACK = "阈值配置异常，已按默认 10% 标记"  # 逐字，契约 §m05-11 回退分支


def test_threshold_default_fallback(api):
    """m05-s08-c1：无入参→code="0"＋threshold=10＋fallback=true＋回退文案逐字（三值同立）。"""
    status, resp = api.post_do(PATH, {})
    data = (resp or {}).get("data") or {}
    expect(status == 200 and str((resp or {}).get("code")) == "0",
           '契约 §m05-11：配置缺失不构成错误仍走成功腿 code="0"，实际 status=%s resp=%r' % (status, resp))
    expect(data.get("threshold") == CONTRACT_DEFAULT_THRESHOLD,
           "契约 §m05-11：ConfigThresholdResolver 回退默认基准=%s 实际 data.threshold=%r"
           % (CONTRACT_DEFAULT_THRESHOLD, data.get("threshold")))
    expect(bool(data.get("fallback")) is True,
           "契约 §m05-11：配置零命中→data.fallback 基准=True 实际=%r" % data.get("fallback"))
    expect(data.get("message") == MSG_FALLBACK,
           "契约 §m05-11：回退文案逐字 基准=%r 实际=%r" % (MSG_FALLBACK, data.get("message")))
