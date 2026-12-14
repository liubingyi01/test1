# -*- coding: utf-8 -*-
"""m05-s10 成本汇总分页查询：过滤、分页排序钳制与零分母 NULL 语义（API-m05-19，9 用例 c1..c9）。

只读接口（restore＝无写库，数据由 s03 重算场景提供）。计数/集合基准＝同条件 SQL（db_m05，红线③）。
前置取数口径（README 同步披露）：projectName 子串以 P-run 真实工程名同源探测替换设计固定词「IT对比」；
objectKey/汇总行 id 从库内真实行探测；探测为空＝缺前置记因 skip。
"""
import pytest

from common.expect import expect
from db_m05 import CONTRACT_PAGE_DEFAULT, CONTRACT_PAGE_MAX

pytestmark = pytest.mark.m05
READ_ONLY = True

PATH = "/compare/summary/load.do"
VO_KEYS = {"id", "summaryType", "objectKey", "objectName", "engineerTotal",
           "standardTotal", "costDiff", "diffPct", "itemCount", "dataIssue"}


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
    pytest.param("c6", {"pageSize": 200, "pageOffset": 1}, id="c6"),
    pytest.param("c7", {"pageSize": 10, "pageOffset": 0}, id="c7"),
]


@pytest.mark.parametrize("case,extra", CASES_PAGE)
def test_summary_load_paging(api, m05, p_run, case, extra):
    """m05-s10-c1/c6/c7：count 对 SQL 基准、VO 十字段；pageSize 钳制 100；pageOffset 页码归一与翻页无交集。"""
    if not p_run:
        pytest.skip("m05-s10 缺前置：P-run 探测为空（缺前置记因）")
    cnt = m05.summary_count(p_run)
    if case == "c7" and cnt < 21:
        pytest.skip("m05-s10-c7 缺前置：汇总行数<21，翻页无交集断言不可成立（设计前置未满足，记因）")
    body = {"projectId": p_run}
    body.update(extra)
    status, resp = _load(api, body)
    data = _data(resp)
    items = _items(resp)
    expect(status == 200 and _ok(resp),
           "契约 §m05-19：合法查询→HTTP200＋code=\"0\"，实际 status=%s resp=%r" % (status, resp))
    expect(data.get("count") == cnt,
           "表结构 §m05 SQL 独立基准：data.count＝COUNT(*) WHERE project_id（基准=%r 实际=%r）"
           % (cnt, data.get("count")))
    if case == "c1":
        base = min(extra["pageSize"], cnt)
        expect(len(items) == base,
               "契约 §m05-19：pageSize=%d → items 长度＝min(pageSize,count)（SQL 基准行数=%d）实际=%d"
               % (extra["pageSize"], cnt, len(items)))
        bad = [r.get("id") for r in items if r.get("projectId") != p_run]
        expect(not bad, "契约 §m05-19：过滤后每行 projectId＝入参，违例行 id=%r" % (bad,))
        if items:
            missing = VO_KEYS - set(items[0].keys())
            expect(not missing,
                   "契约 §m05-19：CostSummaryVO 十字段名齐（snake→camel），缺键=%r 实际键=%r"
                   % (sorted(missing), sorted(items[0].keys())))
        bad_n = m05.null_diff_pct_bad(p_run)
        expect(bad_n == 0,
               "表结构 §m05 零分母口径：engineer_total=0 行 diff_pct 存 NULL 非 0，违例行数实际=%r" % bad_n)
    if case == "c6":
        base = min(cnt, CONTRACT_PAGE_MAX)
        expect(len(items) == base and len(items) <= CONTRACT_PAGE_MAX,
               "契约 §m05-19：pageSize=200→钳制 %d 不报错（count=%d）实际=%d" % (CONTRACT_PAGE_MAX, cnt, len(items)))
    if case == "c7":
        _st, r1 = _load(api, {"projectId": p_run, "pageSize": extra["pageSize"], "pageOffset": 1})
        expect([r.get("id") for r in items] == [r.get("id") for r in _items(r1)],
               "契约 §m05-19：pageOffset=0 <1 归一为第 1 页→与首页逐行一致（首页行数=%d 实际=%d）"
               % (len(_items(r1)), len(items)))
        _st, r2 = _load(api, {"projectId": p_run, "pageSize": extra["pageSize"], "pageOffset": 2})
        inter = {r.get("id") for r in _items(r1)} & {r.get("id") for r in _items(r2)}
        expect(not inter, "契约 §m05-19：页码语义同明细接口→pageOffset=2 与首页 id 无交集，交集=%r" % (sorted(inter),))


CASES_FILTER = [
    pytest.param("c2", "type", id="c2"),
    pytest.param("c3", "name", id="c3"),
    pytest.param("c4", "key", id="c4"),
    pytest.param("c5", "id", id="c5"),
]


@pytest.mark.parametrize("case,kind", CASES_FILTER)
def test_summary_load_filters(api, m05, p_run, case, kind):
    """m05-s10-c2..c5：summaryType/projectName(exists)/objectKey/id 过滤语义，集合对 SQL join 基准。"""
    if not p_run:
        pytest.skip("m05-s10 缺前置：P-run 探测为空（缺前置记因）")
    if kind == "type":
        status, resp = _load(api, {"projectId": p_run, "summaryType": "JOB"})
        rows, data = _items(resp), _data(resp)
        expect(status == 200 and _ok(resp), "契约 §m05-19：summaryType 过滤 code=\"0\"，resp=%r" % (resp,))
        bad = [r.get("id") for r in rows if r.get("summaryType") != "JOB"]
        expect(not bad, "契约 §m05-19：summaryType 精确匹配码表 SW_COST_SUMMARY_TYPE→每行等值 JOB，违例 id=%r" % (bad,))
        n_sql = m05.summary_count_type(p_run, "JOB")
        expect(data.get("count") == n_sql,
               "表结构 §m05 SQL 基准：WHERE summary_type='JOB' 行数（基准=%r 实际=%r）" % (n_sql, data.get("count")))
        return
    if kind == "name":
        name = m05.project_name(p_run)
        tok = (name or "")[:2].replace("%", "").replace("_", "")
        if len(tok) < 2:
            pytest.skip("m05-s10-c3 缺前置：P-run 工程名不可用作 like 探测词（缺前置记因）")
        sql_set = m05.summary_ids_like_name(tok)
        if len(sql_set) > CONTRACT_PAGE_MAX:
            pytest.skip("m05-s10-c3 缺前置：projectName 命中集合超单页基准面（记因）")
        status, resp = _load(api, {"projectName": tok, "pageSize": CONTRACT_PAGE_MAX, "pageOffset": 1})
        rows, data = _items(resp), _data(resp)
        expect(status == 200 and _ok(resp), "契约 §m05-19：projectName 过滤 code=\"0\"，resp=%r" % (resp,))
        expect({r.get("id") for r in rows} == sql_set,
               "表结构 §m05 SQL join 独立基准：exists 子查询命中集合（本表不存工程名 [m05]）基准=%r 实际=%r"
               % (sorted(sql_set), sorted(r.get("id") for r in rows)))
        expect(data.get("count") == len(sql_set),
               "表结构 §m05 SQL 基准：count＝join 命中行数（基准=%d 实际=%r）" % (len(sql_set), data.get("count")))
        tok2 = tok + "必无此子串"
        _st, resp2 = _load(api, {"projectName": tok2, "pageSize": 20, "pageOffset": 1})
        expect(_data(resp2).get("count") == 0 and _items(resp2) == [] and _ok(resp2),
               '契约 §m05-19：未命中子串→code="0"＋items=[]＋count=0，实际 resp=%r' % (resp2,))
        return
    if kind == "key":
        row = m05.summary_row_type(p_run, "JOB")
        if not row:
            pytest.skip("m05-s10-c4 缺前置：P-run 无 JOB 类汇总行（objectKey 两键定位缺前置记因）")
        status, resp = _load(api, {"summaryType": "JOB", "objectKey": row["object_key"],
                                   "pageSize": CONTRACT_PAGE_MAX, "pageOffset": 1})
        rows = _items(resp)
        expect(status == 200 and _ok(resp), "契约 §m05-19：objectKey 过滤 code=\"0\"，resp=%r" % (resp,))
        expect(len(rows) >= 1,
               "契约 §m05-19：探测键取自同源真实行→命中≥1，实际=%d" % len(rows))
        bad = [r.get("id") for r in rows if r.get("objectKey") != row["object_key"]]
        expect(not bad, "契约 §m05-19：object_key 跨类共用一列＝唯一定位须 summaryType＋objectKey 两键并带，违例 id=%r"
               % (bad,))
        return
    srow = m05.summary_row(p_run)
    if not srow:
        pytest.skip("m05-s10-c5 缺前置：P-run 无汇总行可定位 id（缺前置记因）")
    status, resp = _load(api, {"id": srow["id"], "pageSize": 20, "pageOffset": 1})
    rows = _items(resp)
    expect(status == 200 and _ok(resp), "契约 §m05-19：id 过滤 code=\"0\"，resp=%r" % (resp,))
    expect(len(rows) == 1 and rows[0].get("id") == srow["id"],
           "契约 §m05-19：id 精确匹配单行回显（基准 id=%r）实际行数=%d" % (srow["id"], len(rows)))


CASES_SORT = [
    pytest.param("c8", {"sortName": "secret"}, "不支持的排序字段: secret", id="c8"),
    pytest.param("c9", {"sortName": "costDiff", "sortOrder": "up"}, "排序方向仅支持 asc / desc: up", id="c9"),
]


@pytest.mark.parametrize("case,extra,msg", CASES_SORT)
def test_summary_load_sort_reject(api, p_run, case, extra, msg):
    """m05-s10-c8/c9：排序白名单拒绝并回显原值（业务失败腿，口径同明细接口）。"""
    if not p_run:
        pytest.skip("m05-s10 缺前置：P-run 探测为空（缺前置记因）")
    body = {"projectId": p_run}
    body.update(extra)
    status, resp = _load(api, body)
    expect(status == 200 and str(resp.get("code")) == "1",
           "契约 §m05-19：白名单拒绝走业务失败腿→HTTP200＋code=\"1\"，实际 status=%s resp=%r" % (status, resp))
    expect(resp.get("msg") == msg,
           "契约 §m05-19：拒绝文案逐字（asc/desc 忽略大小写，其余全拒）基准=%r 实际=%r" % (msg, resp.get("msg")))
