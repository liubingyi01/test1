# -*- coding: utf-8 -*-
"""m05-s07 差异原因保存：乐观锁、长度/空白/门控校验与留痕（API-m05-10，9 用例 c1..c9）。

code 例外口径 [m05]：本接口是全表唯一 code 例外——业务失败 code＝SW_*（非 code="1"），
msg 逐字断言；仅控制器层基础校验（c7/c8）走通用码 "1"（契约 §m05-10 分支表）。
写场景还原（设计 restore）：模块尾对 P-run 重跑 run.do（先删后插整批重建，清 diff_reason/version 变化）。
零写入自证＝失败后回读 diff_reason/version/reason_edit_time 与请求前快照一致（乐观锁影响行 0 不更新）。
"""
import pytest

from common.expect import expect
from db_m05 import CONTRACT_REASON_MAX_LEN, run_api

pytestmark = pytest.mark.m05

PATH = "/compare/detail/saveReason.do"
REASON_TEXT = "主材价差"
LONG_TEXT = "长" * (CONTRACT_REASON_MAX_LEN + 1)  # 501 字（上限 500，契约 §m05-10）

MSG_TOO_LONG = "差异原因不能超过 500 字"
MSG_BLANK = "差异原因不能只包含空白字符"
MSG_NOT_FOUND = "该明细行已不存在，请刷新后重试"
MSG_CONFLICT = "该行差异原因已被他人更新，当前显示最新内容"
MSG_VERSION_BLANK = "版本号不能为空"
MSG_ID_BLANK = "明细行ID不能为空"
MSG_NOT_OVER = "仅超阈值行可填写差异原因"


def _save(api, body):
    status, resp = api.post_do(PATH, body)
    return status, resp or {}


def _pick_over(api, m05, p_run, case):
    if not p_run:
        pytest.skip("m05-s07 缺前置：P-run 探测为空（缺前置记因）")
    row = m05.pick_detail_row(p_run, "OVER_THRESHOLD")
    if not row:
        pytest.skip("m05-s07-%s 缺前置：P-run 无 OVER_THRESHOLD 行可作 D1（缺前置记因）" % case)
    return row["id"]


@pytest.fixture(scope="module", autouse=True)
def _restore_after_write(api, p_run):
    """还原夹具：用例尾 run.do 重算重建 P-run 整批（先删后插清写入，契约 §m05-07，restore 条款）。"""
    yield
    if p_run:
        run_api(api, p_run)


CASES_WRITE_OK = [
    pytest.param("c1", REASON_TEXT, id="c1"),
    pytest.param("c4", None, id="c4"),
]


@pytest.mark.parametrize("case,diff_reason", CASES_WRITE_OK)
def test_save_reason_success(api, m05, p_run, case, diff_reason):
    """m05-s07-c1/c4：保存成功 data.version=V+1；c1 落库＋留痕三列非空，c4 null 清空合法。"""
    d1 = _pick_over(api, m05, p_run, case)
    cur = m05.detail_row(d1)
    v0 = cur["version"]
    status, resp = _save(api, {"id": d1, "diffReason": diff_reason, "version": v0})
    data = resp.get("data") or {}
    expect(status == 200 and str(resp.get("code")) == "0",
           '契约 §m05-10：合法保存→HTTP200＋code="0"，实际 status=%s resp=%r' % (status, resp))
    expect(data.get("version") == v0 + 1,
           "契约 §m05-10：乐观锁保存成功 version 基准=%s（当前值+1）响应 data.version=%r" % (v0 + 1, data.get("version")))
    db = m05.detail_row(d1)
    expect(db["version"] == v0 + 1,
           "表结构 §m05 回读：库侧 version 基准=%s 实际=%r" % (v0 + 1, db["version"]))
    if case == "c1":
        expect(data.get("diffReason") == REASON_TEXT,
               "契约 §m05-10：成功响应 data 为最新行 VO，diffReason 基准=%r 实际=%r" % (REASON_TEXT, data.get("diffReason")))
        expect(db["diff_reason"] == REASON_TEXT,
               "表结构 §m05 回读：diff_reason 落库＝%r 实际=%r" % (REASON_TEXT, db["diff_reason"]))
        expect(db["reason_editor"] not in (None, ""),
               "契约 BR-011 留痕：reason_editor 记录最后修改人非空，实际=%r" % db["reason_editor"])
        expect(db["reason_edit_time"] is not None,
               "契约 BR-011 留痕：reason_edit_time 记录最后修改时间非空，实际=%r" % db["reason_edit_time"])
    else:
        expect(not data.get("diffReason"),
               "契约 §m05-10：null 视同空串清空合法→data.diffReason 置空，实际=%r" % data.get("diffReason"))
        expect(db["diff_reason"] in (None, ""),
               "表结构 §m05 回读：清空后 diff_reason 为空，实际=%r" % db["diff_reason"])


@pytest.mark.parametrize("case", [pytest.param("c6", id="c6")])
def test_save_reason_version_replay(api, m05, p_run, case):
    """m05-s07-c6：先以当前 version 保存成功，再重放旧 version→SW_REASON_VERSION_CONFLICT。"""
    d1 = _pick_over(api, m05, p_run, case)
    v0 = m05.detail_row(d1)["version"]
    st0, r0 = _save(api, {"id": d1, "diffReason": REASON_TEXT, "version": v0})
    expect(st0 == 200 and str(r0.get("code")) == "0",
           "契约 §m05-10：冲突前置写入须成功（构造过期 version），resp=%r" % (r0,))
    status, resp = _save(api, {"id": d1, "diffReason": "重放旧版本号", "version": v0})
    expect(status == 200 and str(resp.get("code")) == "SW_REASON_VERSION_CONFLICT",
           '契约 §m05-10 冲突码：code 例外口径（SW_* 进 code 本身）基准="SW_REASON_VERSION_CONFLICT" '
           '实际 status=%s code=%r' % (status, resp.get("code")))
    expect(resp.get("msg") == MSG_CONFLICT,
           "契约 §m05-10：冲突 msg 逐字（响应回最新行不报错）基准=%r 实际=%r" % (MSG_CONFLICT, resp.get("msg")))
    db = m05.detail_row(d1)
    expect(db["version"] == v0 + 1,
           "表结构 §m05 回读：重放被拒零写入，version 停留基准=%s 实际=%r" % (v0 + 1, db["version"]))


CASES_REJECT = [
    pytest.param("c2", "d1", LONG_TEXT, "current", "SW_REASON_TOO_LONG", MSG_TOO_LONG, id="c2"),
    pytest.param("c3", "d1", "    ", "current", "SW_REASON_BLANK", MSG_BLANK, id="c3"),
    pytest.param("c5", "ghost", "任意", "one", "SW_DETAIL_NOT_FOUND", MSG_NOT_FOUND, id="c5"),
    pytest.param("c7", "d1", "x", "none", "1", MSG_VERSION_BLANK, id="c7"),
    pytest.param("c8", "blank", "x", "one", "1", MSG_ID_BLANK, id="c8"),
    pytest.param("c9", "d2", "越界填写", "current", "SW_NOT_OVER_THRESHOLD", MSG_NOT_OVER, id="c9"),
]


@pytest.mark.parametrize("case,id_mode,reason,version_mode,code,msg", CASES_REJECT)
def test_save_reason_rejections(api, m05, p_run, case, id_mode, reason, version_mode, code, msg):
    """m05-s07-c2/c3/c5/c7/c8/c9：拒绝分支 code/msg 逐字；失败零写入（请求前后回读一致）。"""
    snap = None
    if id_mode == "d1":
        rid = _pick_over(api, m05, p_run, case)
        snap = m05.detail_row(rid)
    elif id_mode == "d2":
        if not p_run:
            pytest.skip("m05-s07 缺前置：P-run 探测为空（缺前置记因）")
        row = m05.pick_detail_row(p_run, "NORMAL")
        if not row:
            pytest.skip("m05-s07-c9 缺前置：P-run 无 NORMAL 行可作 D2（缺前置记因）")
        rid = row["id"]
        snap = m05.detail_row(rid)
    elif id_mode == "ghost":
        rid = "IT-m05-NO-ROW-ID"
    else:
        rid = ""
    body = {"id": rid, "diffReason": reason}
    if version_mode == "current":
        body["version"] = snap["version"]
    elif version_mode == "one":
        body["version"] = 1
    status, resp = _save(api, body)
    expect(status == 200 and str(resp.get("code")) == code,
           "契约 §m05-10：拒绝分支基准 code=%r（c7/c8 控制器层走通用码 1、其余 SW_* 例外码）"
           "实际 status=%s code=%r" % (code, status, resp.get("code")))
    expect(resp.get("msg") == msg,
           "契约 §m05-10：拒绝 msg 逐字 基准=%r 实际=%r" % (msg, resp.get("msg")))
    if snap is not None:
        after = m05.detail_row(snap["id"])
        expect((after["diff_reason"], after["version"], after["reason_edit_time"])
               == (snap["diff_reason"], snap["version"], snap["reason_edit_time"]),
               "表结构 §m05 SQL 回读：失败请求零写入（diff_reason/version/reason_edit_time 与请求前快照一致）"
               "前=%r 后=%r"
               % ((snap["diff_reason"], snap["version"], snap["reason_edit_time"]),
                  (after["diff_reason"], after["version"], after["reason_edit_time"])))
    if id_mode == "ghost":
        expect(m05.detail_row(rid) is None,
               "表结构 §m05 SQL 回读：不存在的明细行 id 未被违规建行，实际=%r" % (m05.detail_row(rid),))
