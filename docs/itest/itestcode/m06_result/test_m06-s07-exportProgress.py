# -*- coding: utf-8 -*-
"""m06-s07 导出任务进度（API-m06-04 POST /result/exportProgress.do，内存注册表兜底态）。

设计页＝docs/itest/itestcases/m06_对比成果输出/m06-s07-exportProgress.html，
参数集＝镜像数据源 cases[]；未知 taskId 兜底 FAILED 不抛错不 404（SwResultAppService.java:705-711），
downloadUrl 仅 attId 非空才生成（ExportProgressVO.java:27-63），空白/显式 null 共用 trim 判空出口
（SwResultAppService.java:436-438；SwResultController.java:214）。
"""
import pytest

import db_m06
from common.expect import expect

pytestmark = pytest.mark.m06

PATH = "/result/exportProgress.do"


def _post(api, body):
    status, resp = api.post_do(PATH, body)
    return status, resp, (resp or {}).get("data") or {}


def test_m06_s07_c1_unknown_task_failed_fallback(api):
    """镜像 m06-s07-c1｜params={"taskId":"f0e1d2c3b4a5968778695a4b3c2d1e0f"}｜expect=HTTP 200，code="0"，
    data.status=FAILED、message=导出任务已失效，请重新导出、downloadUrl=null（注册表无此任务兜底态）。"""
    status, resp, data = _post(api, {"taskId": db_m06.TASK_ID_UNKNOWN})
    expect(status == 200 and str(resp.get("code")) == "0",
           "m06-s07-c1：未知任务走兜底态而非报错/404（接口测试设计 m06-s07 基准：不抛错语义）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(data.get("status") == "FAILED" and data.get("message") == "导出任务已失效，请重新导出",
           "m06-s07-c1：status=FAILED＋message=导出任务已失效，请重新导出（接口测试设计 m06-s07 基准文案，"
           "SwResultAppService.java:705-711）→ 实际 status=%s message=%s" % (data.get("status"), data.get("message")))
    expect(data.get("downloadUrl") is None,
           "m06-s07-c1：downloadUrl=null（接口测试设计 m06-s07 基准：仅 attId 非空才生成，ExportProgressVO.java:27-63）→ 实际 downloadUrl=%r"
           % data.get("downloadUrl"))


def test_m06_s07_c2_blank_task_id(api):
    """镜像 m06-s07-c2｜params={"taskId":""}｜expect=HTTP 200，code="1"，msg=任务标识不能为空
    （空白判空，SwResultAppService.java:436-438）。"""
    status, resp, _data = _post(api, {"taskId": ""})
    expect(status == 200 and str(resp.get("code")) == "1",
           "m06-s07-c2：空任务号＝友好失败态 HTTP 200+code=\"1\"（接口清单 §3.1）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(resp.get("msg") == "任务标识不能为空",
           "m06-s07-c2：msg=任务标识不能为空（接口测试设计 m06-s07 基准文案）→ 实际 msg=%s" % resp.get("msg"))


def test_m06_s07_c3_null_task_id_same_exit(api):
    """镜像 m06-s07-c3｜params={"taskId":null}｜expect=与空串同出口：HTTP 200，code="1"，msg=任务标识不能为空
    （显式 null 与空串分形探针，同一 trim 判空，SwResultController.java:214）。"""
    status, resp, _data = _post(api, {"taskId": None})
    expect(status == 200 and str(resp.get("code")) == "1",
           "m06-s07-c3：null 任务号与空串同判空出口（接口测试设计 m06-s07 基准：分形对）→ 实际 HTTP=%s code=%s"
           % (status, resp.get("code")))
    expect(resp.get("msg") == "任务标识不能为空",
           "m06-s07-c3：msg=任务标识不能为空（接口测试设计 m06-s07 基准文案）→ 实际 msg=%s" % resp.get("msg"))
