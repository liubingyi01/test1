# -*- coding: utf-8 -*-
"""m06-s06 批量导出（API-m06-03 POST /result/exportBatch.do，响应三态：文件流/异步 JSON/门禁 JSON）。

设计页＝docs/itest/itestcases/m06_对比成果输出/m06-s06-exportBatch.html，
参数集＝镜像数据源 cases[]；同步流判定＝入选数 ≤50（SwResultAppService.java:377-383，本轮种子入选 2 工程），
文件名拼装 ExportFileStore.java:107-109，门禁文案 ExportGateChecker.java:91-94/:95-100/:110-113，
ALL/FILTERED 忽略 projectIds（ExportBatchRequest.java:43）。
断言止于「响应内容/文件流头部＋openpyxl 解析文件体」层：bw_attr_file 无 DDL，落库层不断言（表结构.md §m06 缺口声明）。
"""
import io
import re
from urllib.parse import unquote

import openpyxl
import pytest

import db_m06
from common.expect import expect

pytestmark = pytest.mark.m06

PATH = "/result/exportBatch.do"


def _filename(resp):
    """Content-Disposition → URLDecode 后文件名（filename*=UTF-8'' 与 filename= 两形态兼容）。"""
    cd = resp.headers.get("Content-Disposition", "")
    m = re.search(r"filename\*?=(?:UTF-8'')?\"?([^\";]+)", cd)
    return unquote(m.group(1)) if m else cd


def _workbook(resp):
    return openpyxl.load_workbook(io.BytesIO(resp.content))


def _cell_texts(wb):
    """全簿非空单元格文本（文件体内容判定基准，不依赖列序/分节布局）。"""
    return [str(c.value) for ws in wb.worksheets for row in ws.iter_rows()
            for c in row if c.value is not None]


def _present_texts(texts, name):
    return any(name in t for t in texts)


def _row2_blob(wb):
    """各 Sheet 第 2 行文本合并（BR-009 筛选条件说明行口径：写入 Sheet 第 2 行）。"""
    return "\n".join(" ".join(str(c.value) for c in list(ws.iter_rows(min_row=2, max_row=2))[0] if c.value is not None)
                     for ws in wb.worksheets)


def test_m06_s06_c1_all_sync_stream(api):
    """镜像 m06-s06-c1｜params={"exportScope":"ALL"}｜expect=文件流 Content-Type=octet-stream（框架统一 MIME，
    SwResultController.java:317-321）、文件名匹配 评审差异分析表_\\d{14}\\.xlsx、openpyxl 可开且文本同时含两工程名
    （BR-004 一个文件/BR-005 每工程分节）。"""
    resp = api.post_stream(PATH, {"exportScope": "ALL"})
    expect(resp.status_code == 200 and "application/octet-stream" in resp.headers.get("Content-Type", ""),
           "m06-s06-c1：同步文件流 Content-Type=application/octet-stream（接口测试设计 m06-s06 基准：入选 2 工程≤50 走同步流）"
           "→ 实际 HTTP=%s Content-Type=%s" % (resp.status_code, resp.headers.get("Content-Type")))
    fname = _filename(resp)
    expect(re.search(r"评审差异分析表_\d{14}\.xlsx", fname),
           "m06-s06-c1：文件名匹配 评审差异分析表_<14位时间戳>.xlsx（接口测试设计 m06-s06 基准：ExportFileStore.java:107-109）→ 实际文件名=%s" % fname)
    texts = _cell_texts(_workbook(resp))
    expect(_present_texts(texts, "m06test-配电站A") and _present_texts(texts, "m06test-配电站B"),
           "m06-s06-c1：文件文本同时含两工程名（接口测试设计 m06-s06 基准：一次批量一个文件 BR-004、每工程分节 BR-005）→ 实际单元格数=%s"
           % len(texts))


def test_m06_s06_c2_filtered_rows_and_note(api):
    """镜像 m06-s06-c2｜params=FILTERED+filterThresholdFlag=OVER_THRESHOLD+filterHitDimension=TOTAL｜
    expect=文件流；汇总表节保留 3 行明细（OVER∩TOTAL 种子 d01-d03，BR-009）；Sheet 第 2 行筛选说明含两值；
    P-B 明细筛空不出现空节明细（BR-005）。"""
    resp = api.post_stream(PATH, {"exportScope": "FILTERED", "filterThresholdFlag": "OVER_THRESHOLD",
                                  "filterHitDimension": "TOTAL"})
    expect("application/octet-stream" in resp.headers.get("Content-Type", ""),
           "m06-s06-c2：仍走同步文件流（接口测试设计 m06-s06 基准：筛选后入选 P-A 1 工程≤50）→ 实际 Content-Type=%s"
           % resp.headers.get("Content-Type"))
    wb = _workbook(resp)
    texts = _cell_texts(wb)
    expect(all(_present_texts(texts, n) for n in db_m06.job_names_hit("合计")),
           "m06-s06-c2：命中行作业名（d01-d03 含「合计」3 行）全部在文件内（接口测试设计 m06-s06 基准：BR-009 行筛选保留 3 行）")
    excluded = [n for n in db_m06.job_names_all() if n not in db_m06.job_names_hit("合计")]
    expect(not any(_present_texts(texts, n) for n in excluded),
           "m06-s06-c2：未命中行作业名不出现在文件内（接口测试设计 m06-s06 基准：行筛选仅保留命中行）→ 意外出现样例=%s"
           % [t for t in texts if any(n in t for n in excluded)][:3])
    row2 = _row2_blob(wb)
    expect("OVER_THRESHOLD" in row2 and "TOTAL" in row2,
           "m06-s06-c2：某 Sheet 第 2 行筛选条件说明文本同时含 OVER_THRESHOLD 与 TOTAL（接口测试设计 m06-s06 基准：BR-009 注明条件）→ 实际第2行=%s"
           % row2[:200])
    expect(not any("m06test-B作业" in t for t in texts),
           "m06-s06-c2：P-B 明细筛空后文件内无 P-B 作业行（接口测试设计 m06-s06 基准：BR-005 剔除不出现空节明细）")


def test_m06_s06_c3_blank_scope_gate(api):
    """镜像 m06-s06-c3｜params={"exportScope":"  "}｜expect=HTTP 200，code="1"，msg=请选择导出范围
    （门禁收口 trim 判空，ExportGateChecker.java:91-94）。"""
    resp = api.post_stream(PATH, {"exportScope": "  "})
    body = resp.json()
    expect(resp.status_code == 200 and "octet-stream" not in resp.headers.get("Content-Type", ""),
           "m06-s06-c3：门禁失败返回 JSON 包络而非文件流（接口测试设计 m06-s06 基准：三态之门禁态）→ 实际 Content-Type=%s"
           % resp.headers.get("Content-Type"))
    expect(str(body.get("code")) == "1" and body.get("msg") == "请选择导出范围",
           "m06-s06-c3：code=\"1\"＋msg=请选择导出范围（接口测试设计 m06-s06 基准文案，ExportGateChecker.java:91-94）→ 实际 resp=%r"
           % {k: body.get(k) for k in ("code", "msg")})


def test_m06_s06_c4_manual_empty_selection_gate(api):
    """镜像 m06-s06-c4｜params={"exportScope":"MANUAL","projectIds":[]}｜expect=HTTP 200，code="1"，
    msg=请至少选择一个工程（MANUAL 空勾选先拒于取数前，ExportGateChecker.java:95-100）。"""
    resp = api.post_stream(PATH, {"exportScope": "MANUAL", "projectIds": []})
    body = resp.json()
    expect(resp.status_code == 200 and str(body.get("code")) == "1",
           "m06-s06-c4：空勾选＝友好失败态 HTTP 200+code=\"1\"（接口清单 §3.1）→ 实际 HTTP=%s code=%s"
           % (resp.status_code, body.get("code")))
    expect(body.get("msg") == "请至少选择一个工程",
           "m06-s06-c4：msg=请至少选择一个工程（接口测试设计 m06-s06 基准文案，ExportGateChecker.java:95-100）→ 实际 msg=%s"
           % body.get("msg"))


def test_m06_s06_c5_empty_selection_set_gate(api):
    """镜像 m06-s06-c5｜params=FILTERED+filterCostFileType=ESTIMATE｜expect=HTTP 200，code="1"，
    msg=暂无可导出的已完成工程，请先完成处理（ESTIMATE 合法但库内无该类型可入选工程，BR-003 入选集空，
    ExportGateChecker.java:110-113）。"""
    resp = api.post_stream(PATH, {"exportScope": "FILTERED", "filterCostFileType": "ESTIMATE"})
    body = resp.json()
    expect(resp.status_code == 200 and str(body.get("code")) == "1",
           "m06-s06-c5：入选集空＝友好失败态 HTTP 200+code=\"1\"（接口测试设计 m06-s06 基准）→ 实际 HTTP=%s code=%s"
           % (resp.status_code, body.get("code")))
    expect(body.get("msg") == "暂无可导出的已完成工程，请先完成处理",
           "m06-s06-c5：msg=暂无可导出的已完成工程，请先完成处理（接口测试设计 m06-s06 基准文案，ExportGateChecker.java:110-113）→ 实际 msg=%s"
           % body.get("msg"))


def test_m06_s06_c6_all_ignores_project_ids(api):
    """镜像 m06-s06-c6｜params=ALL+projectIds=[m06test-P-A]｜expect=文件流不被勾选校验拦截
    （ALL/FILTERED 忽略 projectIds，仅 MANUAL 消费，ExportBatchRequest.java:43）、Content-Type=octet-stream。"""
    resp = api.post_stream(PATH, {"exportScope": "ALL", "projectIds": [db_m06.PID_A]})
    expect(resp.status_code == 200 and "application/octet-stream" in resp.headers.get("Content-Type", ""),
           "m06-s06-c6：ALL 携带勾选不触发 MANUAL 校验仍出流（接口测试设计 m06-s06 基准：projectIds 被忽略）"
           "→ 实际 HTTP=%s Content-Type=%s" % (resp.status_code, resp.headers.get("Content-Type")))
    expect(resp.content[:2] == b"PK",
           "m06-s06-c6：文件体为 xlsx zip 签名 PK 开头（接口测试设计 m06-s06 基准：BR-008 导出格式 xlsx）→ 实际前两字节=%r"
           % resp.content[:2])
    expect(_present_texts(_cell_texts(_workbook(resp)), "m06test-配电站A"),
           "m06-s06-c6：文件含 P-A 分节内容（接口测试设计 m06-s06 基准：ALL 语义覆盖全部入选工程）")
