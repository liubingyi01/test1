# -*- coding: utf-8 -*-
"""m05-s11 成本汇总下拉初始化·summaryType 单组字典（API-m05-20，2 用例 c1..c2）。

只读接口（restore＝无写库）。码值独立基准＝docs/sql/02-dict.sql SW_COST_SUMMARY_TYPE
{JOB,PROJECT,DEVICE,ASSET}；与明细版 index.do 的两组装配不同＝本接口仅一组、无泄漏 [m05]。
"""
import pytest

from common.expect import expect

pytestmark = pytest.mark.m05
READ_ONLY = True

PATH = "/compare/summary/index.do"
DICT_TYPE = {"JOB", "PROJECT", "DEVICE", "ASSET"}
NO_LEAK = {"thresholdFlag", "hitDimension"}


def _groups(resp):
    out = {}
    for entry in ((resp.get("data") or {}).get("dicItems") or []):
        vals = set()
        for v in entry.get("values") or []:
            vals.add(v.get("code") or v.get("value") if isinstance(v, dict) else str(v))
        out[entry.get("name")] = vals
    return out


def test_summary_index_dic_items(api):
    """m05-s11-c1：恰 1 组 name=summaryType、四码值双向相等、无明细版两组泄漏。"""
    status, resp = api.post_do(PATH, {})
    expect(status == 200, "契约 §〇：HTTP 恒 200，实际 status=%s" % status)
    expect(str((resp or {}).get("code")) == "0",
           '契约 §m05-20：字典装配 code="0"，实际 resp=%r' % (resp,))
    groups = _groups(resp or {})
    expect(set(groups.keys()) == {"summaryType"},
           "契约 §m05-20：dicItems 恰 1 组且 name 逐字＝summaryType（基准=['summaryType']）实际=%r"
           % (sorted(groups.keys()),))
    expect(groups.get("summaryType") == DICT_TYPE,
           "02-dict.sql 独立基准：SW_COST_SUMMARY_TYPE 值集={JOB,PROJECT,DEVICE,ASSET} 数量 4 双向相等 实际=%r"
           % (groups.get("summaryType"),))
    leaked = NO_LEAK & set(groups.keys())
    expect(not leaked, "契约 §m05-20：与明细版装配差异即契约点，不得含 thresholdFlag/hitDimension 组，泄漏=%r" % (leaked,))


def test_summary_index_no_body_tolerated(api):
    """m05-s11-c2：required=false 无 body 亦装配，组内容与 c1 完全一致。"""
    st1, r1 = api.post_do(PATH, {})
    status, resp = api.post_raw(PATH, "")
    expect(status == 200 and str((resp or {}).get("code")) == "0",
           '契约 §m05-20：无 JSON body→HTTP200＋code="0"，实际 status=%s resp=%r' % (status, resp))
    expect(_groups(resp or {}) == _groups(r1 or {}),
           "契约 §m05-20：入参不参与装配→无 body 与 {} 组内容一致（{} 实际=%r）"
           % (_groups(r1 or {}), _groups(resp or {})))
