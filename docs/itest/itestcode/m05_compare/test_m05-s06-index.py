# -*- coding: utf-8 -*-
"""m05-s06 对比明细下拉初始化·两组字典装配（API-m05-09，2 用例 c1..c2）。

只读接口（restore＝无写库）。码值清单独立基准＝docs/sql/02-dict.sql（NORMAL/OVER_THRESHOLD/
INSUFFICIENT；LABOR/MATERIAL/MACHINE/TOTAL），非响应自证 [m05]。values 形态宽容解析（dict 取 code/value 键）。
"""
import pytest

from common.expect import expect

pytestmark = pytest.mark.m05
READ_ONLY = True

PATH = "/compare/detail/index.do"

DICT_GROUPS = {"thresholdFlag", "hitDimension"}
DICT_FLAG = {"NORMAL", "OVER_THRESHOLD", "INSUFFICIENT"}
DICT_DIM = {"LABOR", "MATERIAL", "MACHINE", "TOTAL"}


def _groups(resp):
    """→ {组名: 码值集合}；values 项为 dict 时取 code/value 键（宽容解析）。"""
    out = {}
    for entry in ((resp.get("data") or {}).get("dicItems") or []):
        name = entry.get("name")
        vals = set()
        for v in entry.get("values") or []:
            vals.add(v.get("code") or v.get("value") if isinstance(v, dict) else str(v))
        out[name] = vals
    return out


def _require_ok(resp):
    expect(str(resp.get("code")) == "0",
           '契约 §m05-09：字典装配接口 code="0"，实际 resp=%r' % (resp,))


def test_index_dic_items(api):
    """m05-s06-c1：两组 dicItems 齐、码值集合与 02-dict.sql 双向相等（数量与取值）。"""
    status, resp = api.post_do(PATH, {})
    expect(status == 200, "契约 §〇：HTTP 恒 200（业务码走 code 字段），实际 status=%s" % status)
    _require_ok(resp)
    groups = _groups(resp or {})
    expect(set(groups.keys()) == DICT_GROUPS,
           "契约 §m05-09：dicItems 恰含 thresholdFlag/hitDimension 两组（组名逐字，基准=%r）实际=%r"
           % (sorted(DICT_GROUPS), sorted(groups.keys())))
    expect(groups.get("thresholdFlag") == DICT_FLAG,
           "02-dict.sql 独立基准：SW_DIFF_FLAG 码值集合＝{NORMAL,OVER_THRESHOLD,INSUFFICIENT} 实际=%r"
           % (groups.get("thresholdFlag"),))
    expect(groups.get("hitDimension") == DICT_DIM,
           "02-dict.sql 独立基准：SW_DIFF_DIMENSION 码值集合＝{LABOR,MATERIAL,MACHINE,TOTAL} 实际=%r"
           % (groups.get("hitDimension"),))


def test_index_no_body_tolerated(api):
    """m05-s06-c2：@RequestBody(required=false) 无 body 亦装配，两组与 c1 完全一致。"""
    st1, r1 = api.post_do(PATH, {})
    status, resp = api.post_raw(PATH, "")
    expect(status == 200 and str((resp or {}).get("code")) == "0",
           '契约 §m05-09：无 JSON body→HTTP200＋code="0"，实际 status=%s resp=%r' % (status, resp))
    _require_ok(resp or {})
    expect(_groups(resp or {}) == _groups(r1 or {}),
           "契约 §m05-09：入参不参与字典装配→无 body 与 {} 装配结果一致（{} 实际=%r）"
           % (_groups(r1 or {}), _groups(resp or {})))
