# -*- coding: utf-8 -*-
"""m06-s04 成果页初始化（API-m06-06 POST /result/index.do）。

设计页＝docs/itest/itestcases/m06_对比成果输出/m06-s04-index.html，
参数集＝镜像数据源 cases[]；门禁判据 processStatus==DONE（SwResultAppService.java:302-309），
空体 required=false 不 400（SwResultController.java:268-269＋单测 SwResultControllerTest.java:417-431），
未知工程报「工程不存在：<id>」（:296-298）。
"""
import pytest

import db_m06
from common.expect import expect

pytestmark = pytest.mark.m06

PATH = "/result/index.do"
_EXPECTED_DIC_NAMES = {"thresholdFlag", "hitDimension", "costFileType", "matchStatus", "processStatus"}


def _post(api, body):
    status, resp = api.post_do(PATH, body)
    return status, resp, (resp or {}).get("data") or {}


def test_m06_s04_c1_done_project_gate_open(api):
    """镜像 m06-s04-c1｜params={"projectId":"m06test-P-A"}｜expect=projectStatus=DONE、canViewReport/canExport=true、
    dicItems 含 thresholdFlag/hitDimension/costFileType/matchStatus/processStatus 五组。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_A})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s04-c1：初始化成功 code=\"0\"（契约成功码）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("projectStatus") == "DONE" and data.get("canViewReport") is True and data.get("canExport") is True,
           "m06-s04-c1：DONE 工程开启查看/导出入口（接口测试设计 m06-s04 基准：门禁判据 processStatus==DONE，"
           "SwResultAppService.java:302-309）→ 实际 projectStatus=%s canViewReport=%s canExport=%s"
           % (data.get("projectStatus"), data.get("canViewReport"), data.get("canExport")))
    dic_names = {d.get("name") for d in (data.get("dicItems") or [])}
    expect(_EXPECTED_DIC_NAMES.issubset(dic_names),
           "m06-s04-c1：dicItems 含 5 组字典（接口测试设计 m06-s04 基准：thresholdFlag/hitDimension/costFileType/"
           "matchStatus/processStatus，SwResultControllerTest.java:276-287）→ 实际组名=%s" % sorted(dic_names))


def test_m06_s04_c2_running_project_gate_closed(api):
    """镜像 m06-s04-c2｜params={"projectId":"m06test-P-C"}｜expect=projectStatus=RUNNING、projectStatusName 译名、
    canViewReport/canExport=false、progress=40、failReason=null（SwResultControllerTest.java:262-270）。"""
    status, resp, data = _post(api, {"projectId": db_m06.PID_C})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s04-c2：RUNNING 工程初始化成功 code=\"0\"（状态非 DONE 不是错误）→ 实际 HTTP=%s code=%s" % (status, resp.get("code")))
    expect(data.get("projectStatus") == "RUNNING" and bool(data.get("projectStatusName")),
           "m06-s04-c2：projectStatus=RUNNING 且 projectStatusName 给出字典译名（接口测试设计 m06-s04 基准）→ 实际 %s/%s"
           % (data.get("projectStatus"), data.get("projectStatusName")))
    expect(data.get("canViewReport") is False and data.get("canExport") is False,
           "m06-s04-c2：非 DONE 关闭查看/导出入口（接口测试设计 m06-s04 基准：门禁判据）→ 实际 canViewReport=%s canExport=%s"
           % (data.get("canViewReport"), data.get("canExport")))
    expect(data.get("progress") == 40,
           "m06-s04-c2：progress=40（接口测试设计 m06-s04 基准：种子 P-C process_progress=40）→ 实际 progress=%s" % data.get("progress"))
    expect(data.get("failReason") is None,
           "m06-s04-c2：RUNNING 无失败原因 failReason=null（接口测试设计 m06-s04 基准：种子 fail_reason NULL，断 NULL 非空串）→ 实际 %r"
           % data.get("failReason"))


def test_m06_s04_c3_empty_body_gates_required_field(api):
    """镜像 m06-s04-c3｜params={"请求体":"整体省略不发送"}｜expect=HTTP 200（required=false 不 400）、
    code="1"、msg=工程ID不能为空。空体经 post_raw 发空串体（不带 JSON body）。"""
    status, resp, text = api.post_raw(PATH, "")
    expect(status == 200,
           "m06-s04-c3：空体不触绑定期 400（接口测试设计 m06-s04 基准：@RequestBody(required=false)，"
           "SwResultController.java:268-269）→ 实际 HTTP=%s body=%r" % (status, (text or "")[:120]))
    expect(str((resp or {}).get("code")) == "1" and (resp or {}).get("msg") == "工程ID不能为空",
           "m06-s04-c3：空体落业务层必填校验 code=\"1\"＋工程ID不能为空（接口测试设计 m06-s04 基准文案）→ 实际 resp=%r"
           % resp)


def test_m06_s04_c4_ghost_project_rejected(api):
    """镜像 m06-s04-c4｜params={"projectId":"m06test-GHOST"}｜expect=code="1"、msg=工程不存在：m06test-GHOST
    （trim 后 findById 取不到即拒，文案拼原 ID，SwResultAppService.java:296-298）。"""
    status, resp, _data = _post(api, {"projectId": db_m06.PID_GHOST})
    expect(status == 200 and str(resp.get("code")) == "1",
           "m06-s04-c4：未知工程＝友好失败态 HTTP 200+code=\"1\"（接口清单 §3.1）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(resp.get("msg") == "工程不存在：" + db_m06.PID_GHOST,
           "m06-s04-c4：msg 拼入原工程 ID（接口测试设计 m06-s04 基准文案）→ 实际 msg=%s" % resp.get("msg"))
