# -*- coding: utf-8 -*-
"""m03-s05 未匹配条目清单（不分页全量＋sourceType 空串语义）——设计页 m03-s05-misc.html 的脚本镜像。

参数集＝docs/itest/itestcases/_gen/m03.json `scenes[s05].cases[]` 逐行镜像（7 行）；
清单真值基准＝db_m03.match_unmatched（与接口同序：source_type ASC, source_name ASC, id ASC，SQL 无 LIMIT）。
本文件纯查询＝READ_ONLY。
"""
import pytest

import api_m03
import db_m03
from common.expect import expect

READ_ONLY = True
SCENE = "m03-s05"
API_ID = "API-m03-10"

# 响应键集合基准＝UnmatchedVO.java:19-36（类内仅这五个业务字段，无任何主键字段）
UNMATCHED_KEYS = {"sourceType", "sourceCode", "sourceName", "unmatchReason", "dataIssue"}

CASES = [
    {"no": "m03-s05-c01", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}（只上送必填项）",
     "expect": 'HTTP 200＋code=「0」；data 长度＝库内该工程 UNMATCHED 行数（可 >20，证不分页）；'
               "键集合不外泄主键与 matchStatus；unmatchReason 非空行占比＝库内该列非空占比"},
    {"no": "m03-s05-c02", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&sourceType=QUOTA",
     "expect": 'code=「0」；data[].sourceType 全等于 QUOTA，长度＝库内 UNMATCHED＋source_type=QUOTA 行数'},
    {"no": "m03-s05-c03", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&sourceType=PROPOSAL",
     "expect": 'code=「0」；data[].sourceType 全等于 PROPOSAL，长度＝库内同条件行数；与 QUOTA 侧长度之和'
               "＝全量长度（来源划分互斥且全覆盖）"},
    {"no": "m03-s05-c04", "kind": "异常", "violate": "缺必填",
     "params": "sourceType=QUOTA（整条不上送 projectId）",
     "expect": 'HTTP 200＋code=「1」＋msg=「工程ID不能为空」；不得返回 HTTP 400 绑定错误'},
    {"no": "m03-s05-c05", "kind": "异常", "violate": "空值",
     "params": "projectId=&sourceType=（两者均为空串）",
     "expect": 'HTTP 200＋code=「1」＋msg=「工程ID不能为空」（sourceType 空串不参与过滤）'},
    {"no": "m03-s05-c06", "kind": "异常", "violate": "不存在",
     "params": "projectId=P-NOT-EXIST-0001",
     "expect": 'HTTP 200＋code=「0」＋data=[]（空数组非 null）——不校验工程存在性'},
    {"no": "m03-s05-c07", "kind": "异常", "violate": "格式",
     "params": "projectId=${BWTEST_PROJECT_ID}&sourceType=NOT_IN_DICT",
     "expect": 'HTTP 200＋code=「0」＋data=[]——SQL 只做等值拼接、不校验字典合法性'},
]


def _unmatched(api, **query_kw):
    status, body = api.post_do(api_m03.url_with(API_ID, **query_kw), {})
    return status, body


@pytest.mark.m03
@pytest.mark.parametrize("case", CASES, ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07"])
def test_m03_s05_unmatched(api, db, pid, case):
    """一参数化行＝设计用例一行（c01…c07 ↔ m03-s05-c{K}）。"""
    # 数值断言基准＝db_m03.match_unmatched 的 SQL 库内真值（不分页、同排序口径），
    # 交叉核对用契约表 API-m03-12 summary 同口径计数。
    base_rows = db_m03.match_unmatched(db, pid)

    if case["no"] == "m03-s05-c01":
        status, body = _unmatched(api, projectId=pid)
        data = api_m03.data_of(body)
        expect(status == 200 and api_m03.code_of(body) == "0",
               'HTTP 200＋code="0" → 实际 HTTP=%s code=%s' % (status, api_m03.code_of(body)))
        expect(isinstance(data, list) and len(data) == len(base_rows),
               "data 长度＝库内 UNMATCHED 行数且不分页（基准＝SQL 真值行数） → 实际 %s vs 库内 %s"
               % (len(data or []), len(base_rows)))
        expect(len(data or []) > 0 and all(set(x) == UNMATCHED_KEYS for x in data),
               "每项仅五个业务键、不外泄 id/matchStatus（基准＝UnmatchedVO.java:19-36 字段集）"
               " → 实际键集合 %s（清单行数 %s）"
               % (sorted({k for x in (data or []) for k in x}), len(data or [])))
        api_reason_cnt = len([x for x in (data or []) if (x.get("unmatchReason") or "").strip()])
        db_reason_cnt = len([r for r in base_rows if (r.get("unmatch_reason") or "").strip()])
        expect(api_reason_cnt == db_reason_cnt,
               "unmatchReason 非空行数＝库内该列非空行数（基准＝SQL 真值逐行取值） → 实际 %s vs 库内 %s"
               % (api_reason_cnt, db_reason_cnt))

    elif case["no"] == "m03-s05-c02":
        status, body = _unmatched(api, projectId=pid, sourceType="QUOTA")
        data = api_m03.data_of(body) or []
        base = db_m03.match_unmatched(db, pid, "QUOTA")
        expect(api_m03.code_of(body) == "0", 'code="0" → 实际 code=%s' % api_m03.code_of(body))
        expect(all(x["sourceType"] == "QUOTA" for x in data),
               "data[].sourceType 全部等于 QUOTA → 实际取值集合 %s" % sorted({x["sourceType"] for x in data}))
        expect(len(data) == len(base),
               "长度＝库内 UNMATCHED＋source_type=QUOTA 行数（基准＝SQL 真值行数） → 实际 %s vs 库内 %s"
               % (len(data), len(base)))

    elif case["no"] == "m03-s05-c03":
        _, quota = _unmatched(api, projectId=pid, sourceType="QUOTA")
        status, prop = _unmatched(api, projectId=pid, sourceType="PROPOSAL")
        dq, dp = api_m03.data_of(quota) or [], api_m03.data_of(prop) or []
        base_p = db_m03.match_unmatched(db, pid, "PROPOSAL")
        expect(api_m03.code_of(prop) == "0", 'code="0" → 实际 code=%s' % api_m03.code_of(prop))
        expect(all(x["sourceType"] == "PROPOSAL" for x in dp),
               "data[].sourceType 全部等于 PROPOSAL → 实际取值集合 %s" % sorted({x["sourceType"] for x in dp}))
        expect(len(dp) == len(base_p),
               "长度＝库内 UNMATCHED＋source_type=PROPOSAL 行数（基准＝SQL 真值行数） → 实际 %s vs 库内 %s"
               % (len(dp), len(base_p)))
        expect(len(dq) + len(dp) == len(base_rows),
               "两侧长度之和＝全量长度（码表 SW_MATCH_SOURCE 互斥且全覆盖，基准＝SQL 真值行数）"
               " → %s+%s vs 全量 %s" % (len(dq), len(dp), len(base_rows)))

    elif case["no"] == "m03-s05-c04":
        status, body = _unmatched(api, projectId=api_m03.OMIT, sourceType="QUOTA")
        expect(status == 200,
               "必填缺失走业务失败包络而非 HTTP 400 绑定错误（@RequestParam 手工判空） → 实际 HTTP=%s"
               % status)
        expect(api_m03.code_of(body) == "1" and body["msg"] == "工程ID不能为空",
               'code="1"＋msg=工程ID不能为空 → 实际 code=%s msg=%s'
               % (api_m03.code_of(body), body and body["msg"]))

    elif case["no"] == "m03-s05-c05":
        status, body = _unmatched(api, projectId="", sourceType="")
        expect(status == 200 and api_m03.code_of(body) == "1",
               '两参数皆空串 → HTTP 200＋code="1"（非空清单且 code=0） → 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(body)))
        expect(body["msg"] == "工程ID不能为空",
               "空串 projectId 仍走判空分支，不得断成空清单 → 实际 msg=%s" % (body and body["msg"]))

    elif case["no"] == "m03-s05-c06":
        status, body = _unmatched(api, projectId=api_m03.NOT_EXIST_PID)
        expect(status == 200 and api_m03.code_of(body) == "0",
               '不校验工程存在性 → HTTP 200＋code="0" → 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(body)))
        expect(api_m03.data_of(body) == [],
               '不存在的工程返回空数组而非 null（契约表 code_note 行） → 实际 data=%s'
               % (api_m03.data_of(body),))

    else:  # m03-s05-c07
        status, body = _unmatched(api, projectId=pid, sourceType="NOT_IN_DICT")
        expect(status == 200 and api_m03.code_of(body) == "0",
               '码表外 sourceType 不是参数校验失败 → 实际 HTTP=%s code=%s'
               % (status, api_m03.code_of(body)))
        expect(api_m03.data_of(body) == [],
               "码表外等值返回空清单 → 实际 data=%s" % (api_m03.data_of(body),))
