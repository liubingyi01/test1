# -*- coding: utf-8 -*-
"""m05-s02 成本汇总写端点只读拒绝回归（API-m05-13…18，R1-2 治理）。

镜像设计：docs/itest/itestcases/_gen/m05.json m05-s02（7 用例）；设计页 m05-s02-add_save_delete.html。
口径：拒绝文案为「成本汇总」版（与明细版不同源）；空 body＝HTTP 400（契约 §m05-13…18）。
"""
import pytest

from common.expect import expect

pytestmark = pytest.mark.m05

MSG_REJECT_SUMMARY = "成本汇总仅由 /compare/run.do 重算写入，不支持单行新增/修改/删除"

SUMMARY_REJECT_ENDPOINTS = [
    ("/compare/summary/add.do", "add"),
    ("/compare/summary/save.do", "save"),
    ("/compare/summary/delete.do", "delete"),
    ("/compare/summary/deleteBatch.do", "deleteBatch"),
    ("/compare/summary/edit.do", "edit"),
    ("/compare/summary/update.do", "update"),
]


@pytest.fixture(scope="module", autouse=True)
def _cleanup_reject_sentinel_rows(m05):
    """写路径还原自证：违规写入只会带 IT-m05-NOP- 哨兵 id，模块尾清扫（正常删除 0 行）。"""
    yield
    m05.cleanup_noop_probe_rows()


def _reject_body(path):
    if "deleteBatch" in path:
        return {"ids": ["IT-m05-NOP-S1", "IT-m05-NOP-S2"]}
    if "delete" in path:
        return {"id": "IT-m05-NOP-S1"}
    return {"projectId": "IT-m05-NOP-P", "summaryType": "JOB", "objectKey": "IT-m05-NOP-K",
            "engineerTotal": 100, "standardTotal": 90}


@pytest.mark.parametrize("path,tag", SUMMARY_REJECT_ENDPOINTS,
                         ids=["c1", "c3", "c4", "c5", "c6", "c7"])
def test_summary_write_endpoints_reject(api, m05, path, tag):
    status, body = api.post_do(path, _reject_body(path))
    expect(status == 200, "契约 §m05-13…18：拒绝走 HTTP 200＋业务码 → 实际 status=%s" % status)
    expect(str(body.get("code")) == "1", "契约 §m05-13…18：汇总六写端点拒绝 code=1 → 实际 code=%s" % body.get("code"))
    expect(body.get("msg") == MSG_REJECT_SUMMARY,
           "契约 §m05-13…18：拒绝文案逐字（成本汇总版，%s） → 实际 msg=%s" % (tag, body.get("msg")))
    if tag == "edit":
        expect("dicItems" not in str(body.get("data")),
               "契约 §m05-17：edit 拒绝响应不回显 dicItems → 实际 data=%s" % body.get("data"))
    rows = m05.query("SELECT id FROM t_sw_compare_summary WHERE id LIKE 'IT-m05-NOP-S%'",
                     intent="m05-s02 自证：哨兵前缀汇总行零写入回读")
    expect(not rows, "表结构 §m05：拒绝路径零写库（哨兵 id 不落库） → 实际回读行数=%d" % len(rows))


@pytest.mark.parametrize("path", [SUMMARY_REJECT_ENDPOINTS[0][0]], ids=["c2"])
def test_summary_add_empty_body_http400(api, path):
    status, _j, _text = api.post_raw(path, "")
    expect(status == 400,
           "契约 §m05-13：@RequestBody 未标 required=false→空 body 绑定层 HTTP 400 → 实际 status=%s" % status)
