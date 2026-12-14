# -*- coding: utf-8 -*-
"""m05-s04 无匹配作业工程重算返回 EMPTY 空态（API-m05-07，2 用例 c1..c2）。

设计 restore 条款的兜底 DELETE 以「两表该项目 SQL 行数＝0」自证断言替代并强于其：
EMPTY 分支按契约不写入任何行（契约 §m05-07），脚本对真实库不做删除动作。
"""
import pytest

from common.expect import expect
from db_m05 import run_api

pytestmark = pytest.mark.m05

MSG_EMPTY = "本工程无已匹配作业，无法生成对比"  # 逐字文案，契约 §m05-07 status=EMPTY 分支


def _require_empty(p_empty):
    if not p_empty:
        pytest.skip("m05-s04 缺前置：库内无 t_sw_project 有行且已匹配作业为 0 的工程（P-empty 探测为空，缺前置记因）")


def test_run_empty_status(api, m05, p_empty):
    """m05-s04-c1：EMPTY 走成功腿，message 逐字，计数与两表 SQL 行数均 0。"""
    _require_empty(p_empty)
    status, resp = run_api(api, p_empty)
    data = (resp or {}).get("data") or {}
    expect(status == 200 and str((resp or {}).get("code")) == "0",
           '契约 §m05-07：EMPTY 是成功态（code="0"）非业务失败，实际 status=%s resp=%r' % (status, resp))
    expect(data.get("status") == "EMPTY",
           "契约 §m05-07：无已匹配作业工程须走 EMPTY 分支，实际 data.status=%r" % data.get("status"))
    expect(data.get("message") == MSG_EMPTY,
           "契约 §m05-07：EMPTY message 逐字断言 基准=%r 实际=%r" % (MSG_EMPTY, data.get("message")))
    expect(data.get("detailCount") == 0 and data.get("summaryRows") == 0,
           "契约 §m05-07：空态计数基准 0，实际 detailCount=%r summaryRows=%r"
           % (data.get("detailCount"), data.get("summaryRows")))
    expect(m05.detail_count(p_empty) == 0,
           "表结构 §m05 SQL 独立基准：t_sw_compare_detail 该项目行数＝0（EMPTY 不写入），实际=%r"
           % m05.detail_count(p_empty))
    expect(m05.summary_count(p_empty) == 0,
           "表结构 §m05 SQL 独立基准：t_sw_compare_summary 该项目行数＝0（EMPTY 不写入），实际=%r"
           % m05.summary_count(p_empty))


def test_run_empty_twice_no_accumulate(api, m05, p_empty):
    """m05-s04-c2：同参连发 2 次响应一致，第二次后两表行数仍 0（重复触发不累积不报错）。"""
    _require_empty(p_empty)
    st1, r1 = run_api(api, p_empty)
    st2, r2 = run_api(api, p_empty)
    expect(st1 == st2 and r1 == r2,
           "契约 §m05-07：重复触发返回一致（不报错不漂移），r1=%r r2=%r" % (r1, r2))
    d = m05.detail_count(p_empty)
    s = m05.summary_count(p_empty)
    expect(d == 0 and s == 0,
           "表结构 §m05 SQL 独立基准：连发 2 次后两表该项目行数仍＝0 不累积，实际 detail=%r summary=%r" % (d, s))
