# -*- coding: utf-8 -*-
"""m06-s05 可导出工程清单（API-m06-07 POST /result/exportableProjects.do）。

设计页＝docs/itest/itestcases/m06_对比成果输出/m06-s05-exportableProjects.html，
参数集＝镜像数据源 cases[]；入选口径＝DONE 且已匹配作业数>0（BR-003，EXPORTABLE_PARAMETER 段
SwResult_SqlMap.xml:165-173＋SwResultAppService.java:332-334/:341），固定排序 p.create_time DESC, p.id ASC
（SwResult_SqlMap.xml:241）；鉴权按接口清单 §3.3-2 登记口径断 HTTP 401，实测偏离（HTTP 200＋包络 code=401）
即登 code 档缺陷后如实红。
"""
import pytest

import db_m06
from common.expect import expect

pytestmark = pytest.mark.m06

PATH = "/result/exportableProjects.do"


def _post(api, body):
    status, resp = api.post_do(PATH, body)
    return status, resp, (resp or {}).get("data") or {}


def test_m06_s05_c1_br003_selection_set(api):
    """镜像 m06-s05-c1｜params={"projectName":"m06test"}｜expect=projectId 集合＝{P-A,P-B}（P-C 非 DONE、
    P-D 0 明细均剔除，BR-003），每行 matchedJobCount>0、processStatus=DONE、selectable=true（后端计算）。"""
    status, resp, data = _post(api, {"projectName": "m06test"})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s05-c1：清单查询成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    items = data.get("items") or []
    ids = {it.get("projectId") for it in items}
    expect(ids == {db_m06.PID_A, db_m06.PID_B},
           "m06-s05-c1：入选集合＝{m06test-P-A, m06test-P-B}（接口测试设计 m06-s05 基准：BR-003 DONE 且有明细双条件，"
           "P-C 状态剔除、P-D 零明细剔除）→ 实际=%s" % sorted(ids))
    expect(items and all((it.get("matchedJobCount") or 0) > 0 and it.get("processStatus") == "DONE"
                         and it.get("selectable") is True for it in items),
           "m06-s05-c1：每行 matchedJobCount>0、processStatus=DONE、selectable=true（接口测试设计 m06-s05 基准："
           "selectable 由后端算，SwResultAppService.java:341）→ 实际行=%s" % items)


def test_m06_s05_c2_fixed_create_time_desc(api):
    """镜像 m06-s05-c2｜params=+pageNo=1,pageSize=10｜expect=m06test-P-B 在 m06test-P-A 之前
    （create_time DESC 写死 SQL，种子 B 晚于 A，SwResult_SqlMap.xml:241）。"""
    status, resp, data = _post(api, {"projectName": "m06test", "pageNo": 1, "pageSize": 10})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s05-c2：清单查询成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    ids = [it.get("projectId") for it in (data.get("items") or [])]
    expect(ids[:2] == [db_m06.PID_B, db_m06.PID_A],
           "m06-s05-c2：行序 P-B 在 P-A 之前（接口测试设计 m06-s05 基准：p.create_time DESC 固定排序，种子 B 晚于 A）→ 实际序=%s" % ids)


def test_m06_s05_c3_zero_detail_project_filtered_out(api):
    """镜像 m06-s05-c3｜params={"projectName":"空数据"}｜expect=count=0、items=null
    （名称仅命中 P-D 但其 0 明细被 BR-003 过滤，count=0 短路不查列表，SwResultAppService.java:332-334）。"""
    status, resp, data = _post(api, {"projectName": "空数据"})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s05-c3：命中集空仍成功（接口测试设计 m06-s05 基准：过滤为空不报错）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(data.get("count") == 0 and data.get("items") is None,
           "m06-s05-c3：count=0 且 items=null（接口测试设计 m06-s05 基准：P-D 零明细被 BR-003 剔除）→ 实际 count=%s items=%r"
           % (data.get("count"), data.get("items")))


def test_m06_s05_c4_empty_body_success(api):
    """镜像 m06-s05-c4｜params={"请求体":"整体省略不发送"}｜expect=HTTP 200、code="0"、data 含 items/count
    （无条件分页无必填校验，空体亦成功，SwResultControllerTest.java:394-410；与 s04-c3 构成口径对照对）。"""
    status, resp, text = api.post_raw(PATH, "")
    expect(status == 200 and str((resp or {}).get("code")) == "0",
           "m06-s05-c4：空体成功不报必填（接口测试设计 m06-s05 基准：本接口无必填校验）→ 实际 HTTP=%s resp=%r"
           % (status, (text or "")[:120]))
    data = (resp or {}).get("data") or {}
    expect("items" in data and "count" in data,
           "m06-s05-c4：data 含 items/count 结构完整（接口测试设计 m06-s05 基准：PageResp 结构不因空体残缺）→ 实际 data 键=%s"
           % sorted(data.keys()))


def test_m06_s05_c5_anonymous_rejected_before_business(anon_api, api):
    """镜像 m06-s05-c5｜params={"headers":"不携带 bwTicket"}｜expect=契约登记口径 HTTP 401（接口清单 §3.3-2）；
    实测若为 HTTP 200＋包络 code=401 即偏离登记口径，按 code 档登缺陷后如实红。
    另以登录态同参请求对照：登录可得业务数据、匿名不得（内容层对照断言）。"""
    status, resp = anon_api.post_do(PATH, {"projectName": "m06test"})
    expect(status == 401,
           "m06-s05-c5：无登录态被拦截返回 HTTP 401（接口测试设计 m06-s05 基准＝接口清单 §3.3-2 登记口径；"
           "框架通道细节本仓无源码正证，偏离即登 code 档缺陷）→ 实际 HTTP=%s body=%r" % (status, resp))
    expect(str((resp if isinstance(resp, dict) else {}).get("code", "0")) != "0",
           "m06-s05-c5：匿名响应不得为业务成功包络 code=\"0\"（契约：code=\"0\"＝成功，身份失效不产出业务数据）→ 实际 code=%s"
           % (resp if not isinstance(resp, dict) else resp.get("code")))
    status_ok, resp_ok, data_ok = _post(api, {"projectName": "m06test"})
    expect(status_ok == 200 and str(resp_ok.get("code")) == "0" and len(data_ok.get("items") or []) == 2,
           "m06-s05-c5：同参登录态返回 2 行入选清单（接口测试设计 m06-s05 基准：BR-003 集合，登录/匿名内容对照）→ 实际 rows=%s"
           % (data_ok.get("items") or []))
