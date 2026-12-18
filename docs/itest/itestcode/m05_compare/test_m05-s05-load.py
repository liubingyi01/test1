# -*- coding: utf-8 -*-
"""m05-s05 对比明细分页查询：过滤、分页钳制与排序白名单（API-m05-08，13 用例 c1..c13）。

只读接口（设计 restore＝查询无副作用）。计数/集合断言基准＝同条件 SQL（db_m05，红线③禁响应自证）。
前置取数口径（README 同步披露）：设计固定词（hitDimension=人工、jobName=变调、quotaCode=QC-IT-001）
以库内同源真实行探测替换（pick_*_token / quota_candidates 已剔除 % _ 通配符）；探测为空＝缺前置记因 skip。
"""
import pytest

from common.expect import expect
from db_m05 import CONTRACT_PAGE_DEFAULT, CONTRACT_PAGE_MAX

pytestmark = pytest.mark.m05
READ_ONLY = True

PATH = "/compare/detail/load.do"


def _load(api, body):
    status, resp = api.post_do(PATH, body)
    return status, resp or {}


def _data(resp):
    return resp.get("data") or {}


def _items(resp):
    return _data(resp).get("items") or []


def _ok(resp):
    return str(resp.get("code")) == "0"


CASES_PAGE = [
    pytest.param("c1", {"pageSize": 20, "pageOffset": 1}, id="c1"),
    pytest.param("c2", {"pageSize": 10, "pageOffset": 2}, id="c2"),
    pytest.param("c3", {"pageSize": 500, "pageOffset": 1}, id="c3"),
    pytest.param("c4", {"pageSize": 10, "pageOffset": 0}, id="c4"),
    pytest.param("c5", {"pageSize": 0, "pageOffset": 1}, id="c5"),
]


@pytest.mark.parametrize("case,extra", CASES_PAGE)
def test_detail_load_paging(api, m05, p_run, case, extra):
    """m05-s05-c1..c5：count 对 SQL 基准；pageOffset 页码折算；pageSize 钳制 100 与归一 20。"""
    if not p_run:
        pytest.skip("m05-s05 缺前置：P-run 探测为空（缺前置记因）")
    if case == "c2" and m05.detail_count(p_run) < 21:
        pytest.skip("m05-s05-c2 缺前置：明细行数<21，第 2 页断言不可成立（设计前置未满足，记因）")
    cnt = m05.detail_count(p_run)
    body = {"projectId": p_run}
    body.update(extra)
    status, resp = _load(api, body)
    data = _data(resp)
    items = _items(resp)
    expect(status == 200 and _ok(resp),
           "契约 §m05-08：合法查询→HTTP200＋code=\"0\"，实际 status=%s resp=%r" % (status, resp))
    expect(data.get("count") == cnt,
           "表结构 §m05 SQL 独立基准：data.count＝COUNT(*) WHERE project_id（基准=%r 实际=%r）"
           % (cnt, data.get("count")))
    if case == "c1":
        base = min(extra["pageSize"], cnt)
        expect(len(items) == base,
               "契约 §m05-08：pageSize=%d → items 长度＝min(pageSize,count)（SQL 基准行数=%d）实际=%d"
               % (extra["pageSize"], cnt, len(items)))
        bad = [r.get("id") for r in items if r.get("projectId") != p_run]
        expect(not bad, "契约 §m05-08：过滤后每行 projectId＝入参，违例行 id=%r" % (bad,))
        if items:
            r0 = items[0]
            expect("diffTotal" in r0 and "thresholdFlag" in r0,
                   "契约 §〇 snake→camel：VO 须含 diffTotal/thresholdFlag 字段名，实际键=%r" % sorted(r0.keys()))
    if case == "c2":
        _st, r1 = _load(api, {"projectId": p_run, "pageSize": extra["pageSize"], "pageOffset": 1})
        page_size = extra["pageSize"]
        expect(len(items) == page_size,
               "契约 §m05-08：pageOffset=2（1 起页码折算偏移 (2-1)×%d）第 2 页满页 实际=%d" % (page_size, len(items)))
        ids1 = [r.get("id") for r in _items(r1)]
        ids2 = [r.get("id") for r in items]
        expect(not (set(ids1) & set(ids2)),
               "契约 §m05-08：pageOffset 为页码非偏移量→首页与第 2 页 id 交集为空，交集=%r"
               % sorted(set(ids1) & set(ids2)))
    if case == "c3":
        base = min(cnt, CONTRACT_PAGE_MAX)
        expect(len(items) == base and len(items) <= CONTRACT_PAGE_MAX,
               "契约 §m05-08：pageSize=500→钳制 %d 不报错（count=%d）实际=%d" % (CONTRACT_PAGE_MAX, cnt, len(items)))
    if case == "c4":
        _st, r1 = _load(api, {"projectId": p_run, "pageSize": extra["pageSize"], "pageOffset": 1})
        expect([r.get("id") for r in items] == [r.get("id") for r in _items(r1)],
               "契约 §m05-08：pageOffset=0 <1 归一为第 1 页→items 与首页逐行一致（首页行数=%d 实际=%d）"
               % (len(_items(r1)), len(items)))
    if case == "c5":
        base = min(cnt, CONTRACT_PAGE_DEFAULT)
        expect(len(items) == base,
               "契约 §m05-08：pageSize=0 <1 归一 %d（count=%d）实际=%d" % (CONTRACT_PAGE_DEFAULT, cnt, len(items)))


CASES_EXACT = [
    pytest.param("c6", "flag", id="c6"),
    pytest.param("c9", "quota", id="c9"),
    pytest.param("c10", "match", id="c10"),
    pytest.param("c11", "id", id="c11"),
]


@pytest.mark.parametrize("case,kind", CASES_EXACT)
def test_detail_load_exact_filters(api, m05, p_run, case, kind):
    """m05-s05-c6/c9/c10/c11：thresholdFlag/quotaCode/jobMatchId/id 全等命中，计数对 SQL 基准。"""
    if not p_run:
        pytest.skip("m05-s05 缺前置：P-run 探测为空（缺前置记因）")
    if kind == "flag":
        status, resp = _load(api, {"projectId": p_run, "thresholdFlag": "OVER_THRESHOLD"})
        rows, data = _items(resp), _data(resp)
        expect(status == 200 and _ok(resp),
               "契约 §m05-08：合法枚举过滤 code=\"0\"，实际 status=%s resp=%r" % (status, resp))
        bad = [r.get("id") for r in rows if r.get("thresholdFlag") != "OVER_THRESHOLD"]
        expect(not bad, "契约 §m05-08：thresholdFlag 精确匹配码值→每行等值，违例行 id=%r" % (bad,))
        n_sql = m05.detail_count_flag(p_run, "OVER_THRESHOLD")
        expect(data.get("count") == n_sql,
               "表结构 §m05 字典列 SQL 基准：WHERE threshold_flag='OVER_THRESHOLD' 行数（基准=%r 实际=%r）"
               % (n_sql, data.get("count")))
        return
    if kind == "quota":
        cand = m05.quota_candidates(p_run)
        if not cand:
            pytest.skip("m05-s05-c9 缺前置：库内无「前缀不再命中」的 quotaCode 候选（反向半不可构造，记因）")
        code, prefix = cand[0]
        status, resp = _load(api, {"projectId": p_run, "quotaCode": code})
        rows, data = _items(resp), _data(resp)
        expect(status == 200 and _ok(resp), "契约 §m05-08：quotaCode 精确过滤 code=\"0\"，resp=%r" % (resp,))
        bad = [r.get("id") for r in rows if r.get("quotaCode") != code]
        expect(not bad, "口径③定额编码精确一致 [m05]：每行 quotaCode 全等 %r，违例行 id=%r" % (code, bad))
        n_sql = m05.detail_count_quota_exact(p_run, code)
        expect(data.get("count") == n_sql,
               "表结构 §m05 SQL 基准：WHERE quota_code 全等命中行数（基准=%r 实际=%r）" % (n_sql, data.get("count")))
        _st, resp2 = _load(api, {"projectId": p_run, "quotaCode": prefix})
        n_pre = m05.detail_count_quota_exact(p_run, prefix)
        expect(_data(resp2).get("count") == n_pre == 0,
               "契约 §m05-08：精确匹配非 like→传前缀 %r 查不到行（SQL 基准=%d）实际=%r"
               % (prefix, n_pre, _data(resp2).get("count")))
        return
    if kind == "match":
        jm = m05.pick_job_match_id(p_run)
        if not jm:
            pytest.skip("m05-s05-c10 缺前置：该工程明细无已知 job_match_id（缺前置记因）")
        status, resp = _load(api, {"projectId": p_run, "jobMatchId": jm})
        rows, data = _items(resp), _data(resp)
        expect(status == 200 and _ok(resp), "契约 §m05-08：jobMatchId 精确过滤 code=\"0\"，resp=%r" % (resp,))
        bad = [r.get("id") for r in rows if r.get("jobMatchId") != jm]
        expect(not bad, "契约 §m05-08：jobMatchId 精确匹配→每行等值 %r，违例行 id=%r" % (jm, bad))
        n_sql = m05.detail_count_jobmatch(p_run, jm)
        expect(data.get("count") == n_sql,
               "表结构 §m05 SQL 基准：WHERE job_match_id 命中行数（基准=%r 实际=%r）" % (n_sql, data.get("count")))
        return
    # kind == "id"（c11）
    row = m05.pick_detail_row(p_run, "OVER_THRESHOLD") or m05.pick_detail_row(p_run, "NORMAL")
    if not row:
        pytest.skip("m05-s05-c11 缺前置：无可定位的真实明细行 id（缺前置记因）")
    status, resp = _load(api, {"projectId": p_run, "id": row["id"], "pageSize": 20, "pageOffset": 1})
    rows = _items(resp)
    expect(status == 200 and _ok(resp), "契约 §m05-08：id 过滤 code=\"0\"，resp=%r" % (resp,))
    expect(len(rows) == 1 and rows[0].get("id") == row["id"],
           "契约 §m05-08：id 精确匹配可与 projectId 叠加→单行回显（基准 id=%r）实际行数=%d"
           % (row["id"], len(rows)))


CASES_LIKE = [
    pytest.param("c7", "hit", id="c7"),
    pytest.param("c8", "job", id="c8"),
]


@pytest.mark.parametrize("case,kind", CASES_LIKE)
def test_detail_load_like_filters(api, m05, p_run, case, kind):
    """m05-s05-c7/c8：hitDimension/jobName 包含命中（like concat，多值顿号整串断言）。"""
    if not p_run:
        pytest.skip("m05-s05 缺前置：P-run 探测为空（缺前置记因）")
    if kind == "hit":
        tok = m05.pick_hit_dim_token(p_run)
        if not tok:
            pytest.skip("m05-s05-c7 缺前置：库内 hit_dimensions 无可用词（缺前置记因）")
        status, resp = _load(api, {"projectId": p_run, "hitDimension": tok})
        rows = _items(resp)
        expect(status == 200 and _ok(resp), "契约 §m05-08：hitDimension 过滤 code=\"0\"，resp=%r" % (resp,))
        expect(len(rows) >= 1, "契约 §m05-08：探测词取自同源真实行→包含命中≥1，实际=%d" % len(rows))
        bad = [r.get("id") for r in rows if tok not in str(r.get("hitDimensions") or "")]
        expect(not bad, "契约 §m05-08：单数键 hitDimension→like 包含，每行 hitDimensions 含 %r，违例 id=%r"
               % (tok, bad))
        return
    tok = m05.pick_job_name_token(p_run)
    if not tok:
        pytest.skip("m05-s05-c8 缺前置：库内 job_name 无可用词（缺前置记因）")
    status, resp = _load(api, {"projectId": p_run, "jobName": tok})
    rows, data = _items(resp), _data(resp)
    expect(status == 200 and _ok(resp), "契约 §m05-08：jobName 过滤 code=\"0\"，resp=%r" % (resp,))
    expect(data.get("count") >= 1,
           "契约 §m05-08：like '%%%s%%' 无转义模糊命中≥1（探测词同源真实行）实际 count=%r" % (tok, data.get("count")))
    bad = [r.get("id") for r in rows if tok not in str(r.get("jobName") or "")]
    expect(not bad, "契约 §m05-08：每行 jobName 含 %r，违例 id=%r" % (tok, bad))


CASES_SORT = [
    pytest.param("c12", {"sortName": "password"}, "不支持的排序字段: password", id="c12"),
    pytest.param("c13", {"sortName": "diffTotal", "sortOrder": "down"}, "排序方向仅支持 asc / desc: down", id="c13"),
]


@pytest.mark.parametrize("case,extra,msg", CASES_SORT)
def test_detail_load_sort_reject(api, p_run, case, extra, msg):
    """m05-s05-c12/c13：SortParamSanitizer 白名单拒绝并回显原值（业务失败腿）。"""
    if not p_run:
        pytest.skip("m05-s05 缺前置：P-run 探测为空（缺前置记因）")
    body = {"projectId": p_run}
    body.update(extra)
    status, resp = _load(api, body)
    expect(status == 200 and str(resp.get("code")) == "1",
           "契约 §m05-08：排序白名单拒绝走业务失败腿→HTTP200＋code=\"1\"，实际 status=%s resp=%r" % (status, resp))
    expect(resp.get("msg") == msg,
           "契约 §m05-08：拒绝文案逐字（回显原值）基准=%r 实际=%r" % (msg, resp.get("msg")))
