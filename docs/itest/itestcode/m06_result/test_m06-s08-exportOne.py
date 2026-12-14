# -*- coding: utf-8 -*-
"""m06-s08 单工程导出（API-m06-05 POST /result/exportOne.do，恒同步文件流）。

设计页＝docs/itest/itestcases/m06_对比成果输出/m06-s08-exportOne.html，
参数集＝镜像数据源 cases[]；工作表名固定「作业对比汇总表」「装置性材料明细」（BR-007，ExportOneRequest.java:28/:31
＋需求 06-对比成果输出.md:241-242）；勾选决定 Sheet 组成（BR-006）；两表全空不拒绝仍出仅表头文件、
文件名带 _无对比数据（ExportFileStore.java:123-129）；筛选条件写入 Sheet 第 2 行说明（BR-009，
ExportFilters.java:55/:79-82）；门禁文案 SwResultAppService.java:403-413/:799-804/:887-889。
"""
import io
import re
from urllib.parse import unquote

import openpyxl
import pytest

import db_m06
from common.expect import expect

pytestmark = pytest.mark.m06

PATH = "/result/exportOne.do"
SHEET_COMPARE = "作业对比汇总表"
SHEET_MATERIAL = "装置性材料明细"


def _stream(api, body):
    return api.post_stream(PATH, body)


def _filename(resp):
    cd = resp.headers.get("Content-Disposition", "")
    m = re.search(r"filename\*?=(?:UTF-8'')?\"?([^\";]+)", cd)
    return unquote(m.group(1)) if m else cd


def _workbook(resp):
    return openpyxl.load_workbook(io.BytesIO(resp.content))


def _cell_texts(wb):
    return [str(c.value) for ws in wb.worksheets for row in ws.iter_rows()
            for c in row if c.value is not None]


def _sheet_texts(wb, title):
    return [str(c.value) for row in wb[title].iter_rows() for c in row if c.value is not None]


def _row2_text(wb, title):
    row = list(wb[title].iter_rows(min_row=2, max_row=2))[0]
    return " ".join(str(c.value) for c in row if c.value is not None)


def _fail_json(resp):
    expect(resp.status_code == 200 and "octet-stream" not in resp.headers.get("Content-Type", ""),
           "m06-s08：门禁失败返回 JSON 包络而非文件流（接口测试设计 m06-s08 基准：失败态 HTTP 200+code=\"1\"，"
           "接口清单 §3.1）→ 实际 HTTP=%s Content-Type=%s" % (resp.status_code, resp.headers.get("Content-Type")))
    return resp.json()


def test_m06_s08_c1_both_sheets_named(api):
    """镜像 m06-s08-c1｜params={"projectId":"m06test-P-A","exportContents":["COMPARE","MATERIAL"]}｜
    expect=文件流；文件名以「m06test-配电站A_对比成果表_」开头、.xlsx 结尾、无 _无对比数据；
    工作表名含两固定表名（BR-007）。"""
    resp = _stream(api, {"projectId": db_m06.PID_A, "exportContents": ["COMPARE", "MATERIAL"]})
    expect(resp.status_code == 200 and "application/octet-stream" in resp.headers.get("Content-Type", ""),
           "m06-s08-c1：单工程导出恒同步文件流（接口测试设计 m06-s08 基准：无异步分支）→ 实际 HTTP=%s Content-Type=%s"
           % (resp.status_code, resp.headers.get("Content-Type")))
    fname = _filename(resp)
    expect(fname.startswith("m06test-配电站A_对比成果表_") and fname.endswith(".xlsx")
           and "_无对比数据" not in fname,
           "m06-s08-c1：URLDecode 后文件名＝工程名_对比成果表_*.xlsx 且无空表标记（接口测试设计 m06-s08 基准："
           "ExportFileStore.java:123-129）→ 实际文件名=%s" % fname)
    names = _workbook(resp).sheetnames
    expect(SHEET_COMPARE in names and SHEET_MATERIAL in names,
           "m06-s08-c1：工作表名含「作业对比汇总表」与「装置性材料明细」（接口测试设计 m06-s08 基准：两表固定＋名称固定 BR-007）→ 实际表名=%s" % names)


def test_m06_s08_c2_empty_project_header_only(api):
    """镜像 m06-s08-c2｜params=projectId P-D 双勾选｜expect=仍文件流成功（两表全空放行 BR-006）、文件名以
    _无对比数据.xlsx 结尾、两表均仅表头行数据行数 0。"""
    resp = _stream(api, {"projectId": db_m06.PID_D, "exportContents": ["COMPARE", "MATERIAL"]})
    expect(resp.status_code == 200 and "application/octet-stream" in resp.headers.get("Content-Type", ""),
           "m06-s08-c2：两表全空不拒绝仍出流（接口测试设计 m06-s08 基准：单工程导出默认含两张表 BR-006/AC-23）→ 实际 HTTP=%s"
           % resp.status_code)
    fname = _filename(resp)
    expect(fname.endswith("_无对比数据.xlsx"),
           "m06-s08-c2：文件名以 _无对比数据.xlsx 结尾（接口测试设计 m06-s08 基准：空表标记 ExportFileStore.java:123-129）→ 实际文件名=%s" % fname)
    wb = _workbook(resp)
    expect(SHEET_COMPARE in wb.sheetnames and SHEET_MATERIAL in wb.sheetnames,
           "m06-s08-c2：仅表头文件仍含两固定工作表（接口测试设计 m06-s08 基准 BR-006/BR-007）→ 实际表名=%s" % wb.sheetnames)
    texts = _cell_texts(wb)
    seeded = db_m06.job_names_all() + db_m06.material_names_all()
    expect(not any(any(n in t for n in seeded) for t in texts),
           "m06-s08-c2：两工作表数据行数 0（接口测试设计 m06-s08 基准：P-D 零明细，任何种子行名不得出现，仅表头 BR-006）")


def test_m06_s08_c3_check_compare_only(api):
    """镜像 m06-s08-c3｜params=exportContents=["COMPARE"]｜expect=工作表仅「作业对比汇总表」一个，
    材料明细表 absent（勾选决定 Sheet 组成，ExportOneRequest.java:28/:31）。"""
    resp = _stream(api, {"projectId": db_m06.PID_A, "exportContents": ["COMPARE"]})
    names = _workbook(resp).sheetnames
    expect(names == [SHEET_COMPARE],
           "m06-s08-c3：勾选 COMPARE 仅生成汇总表一张（接口测试设计 m06-s08 基准：未勾选不生成 BR-006，枚举 COMPARE/MATERIAL）→ 实际表名=%s" % names)


def test_m06_s08_c4_empty_contents_rejected(api):
    """镜像 m06-s08-c4｜params=exportContents=[]｜expect=HTTP 200，code="1"，msg=请至少选择一项导出内容
    （空集合拒绝，文案常量 SwResultAppService.java:404-406）。"""
    body = _fail_json(_stream(api, {"projectId": db_m06.PID_A, "exportContents": []}))
    expect(str(body.get("code")) == "1" and body.get("msg") == "请至少选择一项导出内容",
           "m06-s08-c4：code=\"1\"＋msg=请至少选择一项导出内容（接口测试设计 m06-s08 基准文案）→ 实际 resp=%r"
           % {k: body.get(k) for k in ("code", "msg")})


def test_m06_s08_c5_null_project_id(api):
    """镜像 m06-s08-c5｜params={"projectId":null,...}｜expect=HTTP 200，code="1"，msg=工程ID不能为空
    （null 与空白共用同一判空校验，SwResultAppService.java:799-804）。"""
    body = _fail_json(_stream(api, {"projectId": None, "exportContents": ["COMPARE"]}))
    expect(str(body.get("code")) == "1" and body.get("msg") == "工程ID不能为空",
           "m06-s08-c5：code=\"1\"＋msg=工程ID不能为空（接口测试设计 m06-s08 基准：null 分形与空白同出口）→ 实际 resp=%r"
           % {k: body.get(k) for k in ("code", "msg")})


def test_m06_s08_c6_ghost_project_rejected(api):
    """镜像 m06-s08-c6｜params=projectId m06test-GHOST｜expect=HTTP 200，code="1"，msg=工程不存在：m06test-GHOST
    （trim 后按主键取工程失败即拒，文案拼原 ID，SwResultAppService.java:407-410）。"""
    body = _fail_json(_stream(api, {"projectId": db_m06.PID_GHOST, "exportContents": ["COMPARE"]}))
    expect(str(body.get("code")) == "1" and body.get("msg") == "工程不存在：" + db_m06.PID_GHOST,
           "m06-s08-c6：code=\"1\"＋msg 拼原工程 ID（接口测试设计 m06-s08 基准文案）→ 实际 resp=%r"
           % {k: body.get(k) for k in ("code", "msg")})


def test_m06_s08_c7_running_project_rejected(api):
    """镜像 m06-s08-c7｜params=projectId P-C（RUNNING）｜expect=HTTP 200，code="1"，msg=工程尚未处理完成，暂不可导出
    （门禁判据 processStatus==DONE，SwResultAppService.java:411-413/:887-889）。"""
    body = _fail_json(_stream(api, {"projectId": db_m06.PID_C, "exportContents": ["COMPARE"]}))
    expect(str(body.get("code")) == "1" and body.get("msg") == "工程尚未处理完成，暂不可导出",
           "m06-s08-c7：RUNNING 处于 DONE 门禁不通过的最近状态被拒（接口测试设计 m06-s08 基准文案）→ 实际 resp=%r"
           % {k: body.get(k) for k in ("code", "msg")})


def test_m06_s08_c8_filter_threshold_rows_and_note(api):
    """镜像 m06-s08-c8｜params=双勾选+filterThresholdFlag=OVER_THRESHOLD｜expect=汇总表数据行=7（种子超阈值 7 行，
    ExportFilters.java:55）；材料 Sheet 仍 5 行（阈值筛选不作用于材料表）；汇总表第 2 行说明含 OVER_THRESHOLD（BR-009）。"""
    resp = _stream(api, {"projectId": db_m06.PID_A, "exportContents": ["COMPARE", "MATERIAL"],
                         "filterThresholdFlag": "OVER_THRESHOLD"})
    wb = _workbook(resp)
    cmp_texts = _sheet_texts(wb, SHEET_COMPARE)
    present = db_m06.job_names_over()
    absent = db_m06.job_names_not_over()
    hit = sum(1 for n in present if any(n in t for t in cmp_texts))
    expect(hit == len(present) == 7,
           "m06-s08-c8：汇总表 Sheet 数据行＝7（接口测试设计 m06-s08 基准：种子 OVER_THRESHOLD 7 行按唯一作业名逐行定位，"
           "ExportFilters.java:55）→ 实际命中 %s/7" % hit)
    expect(not any(any(n in t for t in cmp_texts) for n in absent),
           "m06-s08-c8：非超阈值 18 行不出现（接口测试设计 m06-s08 基准：行筛选仅保留命中行）")
    mat_texts = _sheet_texts(wb, SHEET_MATERIAL)
    missing_mat = [n for n in db_m06.material_names_all() if not any(n in t for t in mat_texts)]
    expect(not missing_mat,
           "m06-s08-c8：材料明细 Sheet 仍 5 行（接口测试设计 m06-s08 基准：阈值筛选不作用于材料表）→ 实际缺失=%s"
           % [n for n in db_m06.material_names_all() if not any(n in t for t in mat_texts)])
    expect("OVER_THRESHOLD" in _row2_text(wb, SHEET_COMPARE),
           "m06-s08-c8：汇总表第 2 行筛选条件说明含 OVER_THRESHOLD（接口测试设计 m06-s08 基准：BR-009 写入 Sheet 第 2 行）→ 实际第2行=%s"
           % _row2_text(wb, SHEET_COMPARE)[:200])


def test_m06_s08_c9_filter_match_status_rows_and_note(api):
    """镜像 m06-s08-c9｜params=双勾选+filterMatchStatus=UNMATCHED｜expect=材料明细数据行=2（ExportFilters.java:79-82）；
    汇总表 25 行不受材料筛选影响；材料表筛选说明含 UNMATCHED（BR-009）。"""
    resp = _stream(api, {"projectId": db_m06.PID_A, "exportContents": ["COMPARE", "MATERIAL"],
                         "filterMatchStatus": "UNMATCHED"})
    wb = _workbook(resp)
    mat_texts = _sheet_texts(wb, SHEET_MATERIAL)
    expect(all(any(n in t for t in mat_texts) for n in db_m06.material_names_by_status("UNMATCHED")),
           "m06-s08-c9：材料明细 Sheet 数据行＝2（接口测试设计 m06-s08 基准：UNMATCHED 种子 2 行，ExportFilters.java:79-82）")
    expect(not any(any(n in t for t in mat_texts) for n in db_m06.material_names_by_status("MATCHED")),
           "m06-s08-c9：MATCHED 3 行不出现（接口测试设计 m06-s08 基准：行筛选仅保留命中行）")
    cmp_texts = _sheet_texts(wb, SHEET_COMPARE)
    expect(all(any(n in t for t in cmp_texts) for n in db_m06.job_names_all()),
           "m06-s08-c9：汇总表 Sheet 25 行不受材料筛选影响（接口测试设计 m06-s08 基准：筛选各管各表）→ 实际缺失=%s"
           % [n for n in db_m06.job_names_all() if not any(n in t for t in cmp_texts)])
    expect("UNMATCHED" in _row2_text(wb, SHEET_MATERIAL),
           "m06-s08-c9：材料表第 2 行筛选条件说明含 UNMATCHED（接口测试设计 m06-s08 基准：BR-009）→ 实际第2行=%s"
           % _row2_text(wb, SHEET_MATERIAL)[:200])
