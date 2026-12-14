# -*- coding: utf-8 -*-
"""m04-s13 明细字典下拉（API-m04-09 `POST /material/item/index.do`）——本轮脚本腿形状样本。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s13-index.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s13`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-09 行（`docs/itest/上游材料/字段级参数契约表.md:823-827`）：
`data.dicItems` 恰两组 name=matchStatus（MATCHED／UNMATCHED）、name=sourceTable（TABLE_3A／TABLE_3B），
取证 `SwMaterialAppService.java:217-227`＋`docs/sql/02-dict.sql:127-130`、`:81-84`；本仓侧无失败分支。

本文件对库只读（index.do 不写库）＝前置为空，模块结束无需还原。
"""
import pytest

from common.expect import expect

pytestmark = pytest.mark.m04

PATH = "/material/item/index.do"

# 契约表.md:824-825（字典 SW_MATERIAL_MATCH_STATUS／SW_QUOTA_SOURCE，docs/sql/02-dict.sql:127-130、:81-84）
EXPECT_DIC_GROUPS = ["matchStatus", "sourceTable"]
EXPECT_MATCH_STATUS_VALUES = ["MATCHED", "UNMATCHED"]
EXPECT_SOURCE_TABLE_VALUES = ["TABLE_3A", "TABLE_3B"]
EXPECT_HTTP_OK = 200            # 契约表 §〇：业务失败也回 HTTP 200＋code="1"；本接口无失败分支
EXPECT_HTTP_BAD_BODY = 400      # 契约 API-m04-09：坏 JSON 由框架请求编码层处理，不进业务码

# 镜像 _gen/m04.json#m04-s13 cases[]：4 行＝4 条用例，请求体取值照抄（form＝badjson 对应 c4 违例点「格式」）
CASES = [
    ("c1", "{}", "ok"),
    ("c2", "", "ok"),
    ("c3", '{"projectId": "P01"}', "ok"),
    ("c4", '{"projectId":', "badjson"),
]


def _dic_of(data):
    """data.dicItems → {name: [value,…]}（元素结构 {name, values:[{value,label}]}，契约表.md:145 同款外壳）。"""
    return {g.get("name"): [v.get("value") for v in (g.get("values") or [])]
            for g in ((data or {}).get("dicItems") or [])}


@pytest.mark.parametrize("case_no, body_text, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s13_index_dic_items(api, case_no, body_text, form):
    """c1 空对象／c2 空体／c3 入参被忽略 → 同一组字典；c4 坏 JSON → 框架层 400。"""
    status, body, _text = api.post_raw(PATH, body_text)
    if form == "badjson":
        expect(status == EXPECT_HTTP_BAD_BODY
               and not (isinstance(body, dict) and str(body.get("code")) == "0"),
               "m04-s13-c4：坏 JSON 由框架请求编码层拒（HTTP 400、不存在 code=\"1\" 业务分支）"
               f"（接口测试设计 m04-s13-c4 预期）→ 实际 HTTP={status} body={body}")
        return
    expect(status == EXPECT_HTTP_OK and str((body or {}).get("code")) == "0",
           f"m04-s13-{case_no}：index.do 恒定 code=\"0\"（本仓侧无失败分支）"
           f"（接口测试设计 m04-s13-{case_no} 预期）→ 实际 HTTP={status} body={body}")
    dic = _dic_of((body or {}).get("data"))
    expect(sorted(dic.keys()) == sorted(EXPECT_DIC_GROUPS),
           f"m04-s13-{case_no}：字典恰两组 matchStatus／sourceTable（契约表.md:823-825）"
           f"（接口测试设计 m04-s13-{case_no} 预期）→ 实际键集={sorted(dic.keys())}")
    expect(dic.get("matchStatus") == EXPECT_MATCH_STATUS_VALUES,
           f"m04-s13-{case_no}：matchStatus 码值＝MATCHED／UNMATCHED 两项"
           f"（接口测试设计 m04-s13-{case_no} 预期）→ 实际={dic.get('matchStatus')}")
    expect(dic.get("sourceTable") == EXPECT_SOURCE_TABLE_VALUES,
           f"m04-s13-{case_no}：sourceTable 码值＝TABLE_3A／TABLE_3B 两项"
           f"（接口测试设计 m04-s13-{case_no} 预期）→ 实际={dic.get('sourceTable')}")
