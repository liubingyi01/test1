# -*- coding: utf-8 -*-
"""m05-s01 对比明细写端点只读拒绝回归（API-m05-01…06，R1-2 治理）。

镜像设计：docs/itest/itestcases/_gen/m05.json m05-s01（7 用例）；设计页 m05-s01-add_save_delete.html。
口径：合法 body 一律 code="1"＋固定文案（拒绝与入参无关）；不发 body＝HTTP 400（契约 §m05-01…06）。
业务失败不借 HTTP 码＝恒 200（契约 §〇）。
"""
import pytest

from common.expect import expect

pytestmark = pytest.mark.m05

MSG_REJECT = "对比明细仅由 /compare/run.do 重算写入，不支持单行新增/修改/删除"

DETAIL_REJECT_ENDPOINTS = [
    ("/compare/detail/add.do", "add"),
    ("/compare/detail/save.do", "save"),
    ("/compare/detail/delete.do", "delete"),
    ("/compare/detail/deleteBatch.do", "deleteBatch"),
    ("/compare/detail/edit.do", "edit"),
    ("/compare/detail/update.do", "update"),
]


@pytest.fixture(scope="module", autouse=True)
def _cleanup_reject_sentinel_rows(m05):
    """写路径还原自证：拒绝端点若违规写入只会带 IT-m05-NOP- 哨兵 id，模块尾清扫（正常删除 0 行）。"""
    yield
    m05.cleanup_noop_probe_rows()


def _reject_body(path):
    """合法形态 body（id 带哨兵前缀＝即便被误写也可整体清扫，不污染真实行）。"""
    if "deleteBatch" in path:
        return {"ids": ["IT-m05-NOP-1", "IT-m05-NOP-2"]}
    if "delete" in path:
        return {"id": "IT-m05-NOP-1"}
    return {"id": "IT-m05-NOP-1", "projectId": "IT-m05-NOP-P", "jobName": "IT拒绝回归", "version": 0}


@pytest.mark.parametrize("path,tag", DETAIL_REJECT_ENDPOINTS,
                         ids=["c1", "c3", "c4", "c5", "c6", "c7"])
def test_detail_write_endpoints_reject(api, m05, path, tag):
    status, body = api.post_do(path, _reject_body(path))
    expect(status == 200, "契约 §m05-01…06：拒绝走 HTTP 200＋业务码（不借 HTTP 码） → 实际 status=%s" % status)
    expect(str(body.get("code")) == "1", "契约 §m05-01…06：六写端点拒绝 code=1 → 实际 code=%s" % body.get("code"))
    expect(body.get("msg") == MSG_REJECT,
           "契约 §m05-01…06：拒绝文案逐字（%s） → 实际 msg=%s" % (tag, body.get("msg")))
    if tag == "edit":
        expect("dicItems" not in str(body.get("data")),
               "契约 §m05-05：edit 拒绝响应不回显 dicItems → 实际 data=%s" % body.get("data"))
    sentinel = m05.detail_row("IT-m05-NOP-1")
    expect(sentinel is None, "表结构 §m05：拒绝路径零写库（哨兵 id 不落库） → 实际回读=%s" % sentinel)


@pytest.mark.parametrize("path", [DETAIL_REJECT_ENDPOINTS[0][0]], ids=["c2"])
def test_detail_add_empty_body_http400(api, path):
    status, _j, _text = api.post_raw(path, "")
    expect(status == 400,
           "契约 §m05-01：@RequestBody 未标 required=false→空 body 绑定层 HTTP 400 → 实际 status=%s" % status)
