# -*- coding: utf-8 -*-
"""m05-s09 超阈值明细清单：门控过滤、排序与空态（API-m05-12，4 用例 c1..c4）。

只读接口（restore＝无写库，数据由 s03 重算场景提供）。排序/行数基准＝同条件 SQL
ORDER BY diff_total DESC,id ASC（db_m05.over_rows_ordered，独立基准 [m05]）。
本接口不校验工程存在性＝不存在回 data=[]，与 run.do 报错口径不同源（契约 §m05-12）。
"""
from urllib.parse import quote

import pytest

from common.expect import expect

pytestmark = pytest.mark.m05
READ_ONLY = True

PATH = "/compare/detail/overThreshold.do"
MSG_BLANK = "工程ID不能为空"


def _over(api, project_id):
    status, resp = api.post_do(PATH + "?projectId=" + quote(str(project_id), safe=""), {})
    return status, resp or {}


CASES = [
    pytest.param("run", id="c1"),
    pytest.param("none", id="c2"),
    pytest.param("ghost", id="c3"),
    pytest.param("blank", id="c4"),
]


@pytest.mark.parametrize("mode", CASES)
def test_over_threshold(api, m05, p_run, mode):
    """m05-s09-c1..c4：超阈值行门控＋SQL 序对账；无行/不存在工程回空数组；空串报错。"""
    if mode == "run":
        if not p_run:
            pytest.skip("m05-s09 缺前置：P-run 探测为空（缺前置记因）")
        base = m05.over_rows_ordered(p_run)
        if len(base) < 2:
            pytest.skip("m05-s09-c1 缺前置：OVER_THRESHOLD 行<2，排序断言不可成立（设计前置未满足，记因）")
        status, resp = _over(api, p_run)
        data = resp.get("data")
        expect(status == 200 and str(resp.get("code")) == "0" and isinstance(data, list),
               '契约 §m05-12：合法工程→HTTP200＋code="0"＋data 为数组非 null，实际 status=%s code=%r data类型=%r'
               % (status, resp.get("code"), type(data).__name__))
        expect(len(data) == len(base),
               "表结构 §m05 SQL 基准：data 长度＝WHERE threshold_flag='OVER_THRESHOLD' 行数（基准=%d）实际=%d"
               % (len(base), len(data)))
        expect([r.get("id") for r in data] == [r["id"] for r in base],
               "契约 §m05-12：id 序列与 SQL 序 diff_total DESC,id ASC 逐位相等（基准=%r）" % ([r["id"] for r in base],))
        bad = [r.get("id") for r in data if r.get("thresholdFlag") != "OVER_THRESHOLD"]
        expect(not bad, "契约 §m05-12：门控只回 OVER_THRESHOLD 行，违例行 id=%r" % (bad,))
        seq = [r.get("diffTotal") if r.get("diffTotal") is not None else float("-inf") for r in data]
        expect(all(a >= b for a, b in zip(seq, seq[1:])),
               "契约 §m05-12：相邻两行 diffTotal 非升序（NULL 在 SQL DESC 序置尾，同值按 id 升序），实际序列=%r" % (seq,))
        return
    if mode == "none":
        pid = m05.project_with_rows_no_over()
        if not pid:
            pytest.skip("m05-s09-c2 缺前置：库内无「有明细但零超阈值行」工程（P-none 探测为空，记因）")
        status, resp = _over(api, pid)
        expect(status == 200 and str(resp.get("code")) == "0" and resp.get("data") == [],
               '契约 §m05-12：无超阈值行→code="0"＋data=[]（空数组成功态非报错），实际 resp=%r' % (resp,))
        expect(m05.detail_count_flag(pid, "OVER_THRESHOLD") == 0,
               "表结构 §m05 SQL 基准：P-none=%r 的 OVER_THRESHOLD 行数确为 0（空态前提独立核对）" % pid)
        return
    if mode == "ghost":
        status, resp = _over(api, "IT-m05-NOT-EXIST")
        expect(status == 200 and str(resp.get("code")) == "0" and resp.get("data") == [],
               '契约 §m05-12：不存在工程不校验存在性→code="0"＋data=[]（与 run.do 报错口径不同源），实际 resp=%r'
               % (resp,))
        return
    status, resp = _over(api, "")
    expect(status == 200 and str(resp.get("code")) == "1",
           '契约 §m05-12：空串必填违例走业务失败腿→HTTP200＋code="1"，实际 status=%s resp=%r' % (status, resp))
    expect(resp.get("msg") == MSG_BLANK,
           "契约 §m05-12：msg 逐字（判空只判非空串）基准=%r 实际=%r" % (MSG_BLANK, resp.get("msg")))
