# -*- coding: utf-8 -*-
"""m05-s03 触发对比重算 SUCCESS 与阈值参数生效（API-m05-07，5 用例 c1..c5）。

写场景还原口径（设计页 restore）：run.do 按 project_id 先删后插（契约 §m05-07，同源幂等再生），
模块尾以默认阈值再重算一次还原 P-run 基线快照；无哨兵行需清扫。
数量断言独立基准＝同条件 SQL COUNT（db_m05 裸 SQL 唯一落点），禁拿被测响应自证 [m05]。
"""
import pytest

from common.expect import expect
from db_m05 import CONTRACT_DEFAULT_THRESHOLD, run_api

pytestmark = pytest.mark.m05

MSG_GHOST = "工程不存在：IT-m05-NOT-EXIST"
MSG_BLANK = "工程ID不能为空"


@pytest.fixture(scope="module", autouse=True)
def _restore_p_run_baseline(api, p_run):
    """还原夹具：用例后统一用默认阈值重算，恢复 P-run 默认阈值快照（先删后插幂等，契约 §m05-07）。"""
    yield
    if p_run:
        run_api(api, p_run)


CASES_OK = [
    pytest.param("c1", None, CONTRACT_DEFAULT_THRESHOLD, True, id="c1"),
    pytest.param("c5", 0, 0, False, id="c5"),
]


@pytest.mark.parametrize("case,threshold,expect_used,expect_fallback", CASES_OK)
def test_run_success(api, m05, p_run, case, threshold, expect_used, expect_fallback):
    """m05-s03-c1/c5：重算 SUCCESS，计数字段对 SQL 基准逐一相等；thresholdUsed/回退标志随入参生效。"""
    if not p_run:
        pytest.skip("m05-s03 缺前置：库内无已匹配作业可重算工程（P-run 探测为空，缺前置记因）")
    status, resp = run_api(api, p_run, threshold)
    data = (resp or {}).get("data") or {}
    expect(status == 200 and str((resp or {}).get("code")) == "0",
           '契约 §m05-07：合法工程重算→HTTP200＋code="0"，实际 status=%s resp=%r' % (status, resp))
    expect(data.get("status") == "SUCCESS",
           '契约 §m05-07：有已匹配作业工程须走 SUCCESS 分支，实际 data.status=%r' % data.get("status"))
    expect(data.get("thresholdUsed") == expect_used,
           "契约 §m05-07：threshold=%r → data.thresholdUsed 基准=%s 实际=%r"
           % (threshold, expect_used, data.get("thresholdUsed")))
    expect(bool(data.get("thresholdFallback")) is expect_fallback,
           "契约 §m05-07：threshold=%r → thresholdFallback 基准=%s 实际=%r"
           % (threshold, expect_fallback, data.get("thresholdFallback")))
    expect(data.get("detailCount") == m05.detail_count(p_run),
           "表结构 §m05 SQL 基准：该工程明细行数（独立基准 [m05]）须＝data.detailCount，实际=%r"
           % data.get("detailCount"))
    expect(data.get("summaryRows") == m05.summary_count(p_run),
           "表结构 §m05 SQL 基准：该工程汇总行数（独立基准 [m05]）须＝data.summaryRows，实际=%r"
           % data.get("summaryRows"))
    expect(data.get("overThresholdCount") == m05.detail_count_flag(p_run, "OVER_THRESHOLD"),
           "表结构 §m05 SQL 基准：threshold_flag=OVER_THRESHOLD 行数须＝data.overThresholdCount，实际=%r"
           % data.get("overThresholdCount"))
    if case == "c1":
        expect(m05.detail_count_flag(p_run, "OVER_THRESHOLD") >= 1,
               "契约 BR-005：默认阈值下存在 |差异百分比|>10 行→OVER_THRESHOLD 基准≥1，实际=%r"
               % data.get("overThresholdCount"))
    if case == "c5":
        bad = m05.threshold_value_bad(p_run, 0)
        expect(bad == 0,
               "表结构 §m05 快照列：显式 threshold=0 生效后该工程 threshold_value 全＝0，违例行数实际=%r" % bad)


CASES_ERR = [
    pytest.param("c2", "IT-m05-NOT-EXIST", MSG_GHOST, id="c2"),
    pytest.param("c3", "", MSG_BLANK, id="c3"),
]


@pytest.mark.parametrize("case,project_id,msg", CASES_ERR)
def test_run_business_errors(api, m05, case, project_id, msg):
    """m05-s03-c2/c3：不存在工程与空 projectId 业务失败＝HTTP200＋code="1"，msg 逐字（契约 §〇）。"""
    status, resp = run_api(api, project_id)
    expect(status == 200 and str((resp or {}).get("code")) == "1",
           '契约 §〇：业务失败不借 HTTP 码→HTTP200＋code="1"，实际 status=%s resp=%r' % (status, resp))
    expect((resp or {}).get("msg") == msg,
           "契约 §m05-07：msg 逐字断言（含回显原值）基准=%r 实际=%r" % (msg, (resp or {}).get("msg")))
    if case == "c2":
        expect(m05.detail_count(project_id) == 0 and m05.summary_count(project_id) == 0,
               "表结构 §m05 SQL 基准：不存在工程在两表零写入（detail=%r summary=%r）"
               % (m05.detail_count(project_id), m05.summary_count(project_id)))


@pytest.mark.parametrize("case", [pytest.param("c4", id="c4")])
def test_run_negative_threshold_fallback(api, p_run, case):
    """m05-s03-c4：threshold=-1 非法边界→回退默认 10 并置 fallback（契约 §m05-07 边界口径）。"""
    if not p_run:
        pytest.skip("m05-s03 缺前置：P-run 探测为空（缺前置记因）")
    status, resp = run_api(api, p_run, -1)
    data = (resp or {}).get("data") or {}
    expect(status == 200 and str((resp or {}).get("code")) == "0",
           '契约 §m05-07：负数 threshold 不报错仍走成功腿 code="0"，实际 status=%s resp=%r' % (status, resp))
    expect(data.get("thresholdUsed") == CONTRACT_DEFAULT_THRESHOLD,
           "契约 §m05-07：threshold=-1→thresholdUsed 回退默认基准=%s 实际=%r"
           % (CONTRACT_DEFAULT_THRESHOLD, data.get("thresholdUsed")))
    expect(bool(data.get("thresholdFallback")) is True,
           "契约 §m05-07：回退时 thresholdFallback 基准=True 实际=%r" % data.get("thresholdFallback"))
