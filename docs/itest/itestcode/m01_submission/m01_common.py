# -*- coding: utf-8 -*-
"""m01 送审资料导入·模块公共助手（非 test_ 件，红线机检不扫）。

通道口径＝设计数据源 docs/itest/itestcases/_gen/m01.json contract[]（基线 commit 5e0fb579a1bece1d1638d5705c8ff75cc159e681）：
- API-m01-01/02 batchImport／singleImport＝POST multipart/form-data：文件＝同名 files 多部分，
  业务字段走普通 form part（batchImport＋remark，singleImport＋projectName，留空＝上送空串）；
- API-m01-03/04/07 batchProgress／batchDetail／reprocess＝POST query 通道（参数拼 query string，体＝空 JSON）；
- API-m01-05/08/09 load／index／delete＝POST JSON 体（common.api.Api.post_do 直用，不在本件重复实现）。

红线②（写库还原）：全部写场景经 ITEST_M01 隔离前缀自建，cleanup() 按
「文件行→工程行→批次行」删除（与 API-m01-09 应用层级联清理同序）；批次行按脚本记录的
batch_no 删除（batchNo＝yyyyMMddHHmmss+6随机＝契约 API-m01-01，不能按前缀圈定）。

测试数据：xlsx＝最小真实 xlsx 字节（PK zip 魔数，服务端内容嗅探可识别）；bt1/txt＝明文占位
（bt1 在白名单扩展名内、内容预期进「未识别清单」，＝接口测试设计 m01-s05 前置）。
"""
import io
import zipfile

import requests
import urllib3

import config
from common import trace
from common.api import is_ok, replay_headers  # noqa: F401（is_ok 供各脚本统一判包络）
from common.db import execute as sql_exec, query as sql_query

urllib3.disable_warnings()

PREFIX = "ITEST_M01"                       # 造数隔离前缀（§二·4 只写自建行）
NOT_EXIST_ID = PREFIX + "_NO_SUCH"         # 「不存在」腿统一取值
BLANK = "   "                              # 「空白串」腿统一取值（三个空格）
PROJECT_LIKE = PREFIX.replace("_", "\\_") + r"\_%"   # LIKE 转义下划线，只圈 ITEST_M01_ 前缀行

T_BATCH = config.TABLE_PREFIX + "t_sw_import_batch"
T_PROJECT = config.TABLE_PREFIX + "t_sw_project"
T_FILE = config.TABLE_PREFIX + "t_sw_project_file"


def xlsx_bytes():
    """最小合法 xlsx（真实 OOXML 包字节，PK 头可被内容识别）；确定性字节＝同内容可复现。"""
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w") as z:
        z.writestr("[Content_Types].xml",
                   '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
                   '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
                   '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
                   '<Default Extension="xml" ContentType="application/xml"/>'
                   '<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>'
                   '<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>')
        z.writestr("_rels/.rels",
                   '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
                   '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
                   '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>')
        z.writestr("xl/workbook.xml",
                   '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
                   '<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" '
                   'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">'
                   '<sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets></workbook>')
        z.writestr("xl/_rels/workbook.xml.rels",
                   '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
                   '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
                   '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>')
        z.writestr("xl/worksheets/sheet1.xml",
                   '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
                   '<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">'
                   '<sheetData/></worksheet>')
    return buf.getvalue()


def plain_bytes(text="ITEST_M01 测试附件明文占位"):
    """bt1／txt 等非表格文件的明文内容字节（内容不可被解析＝预期进未识别清单或被格式拒绝）。"""
    return text.encode("utf-8")


def _mp_headers(api):
    headers = replay_headers()          # 防重放三件套（与 common.api 同口径），不带 Content-Type
    if api.token:
        headers["bwTicket"] = api.token
    return headers


def _resp_json(r):
    try:
        return r.json()
    except ValueError:
        return {"_non_json": True, "_text": r.text[:500]}


def mp_post(api, path, fields=None, files=None):
    """multipart 直传（API-m01-01/02）。fields＝普通 form part；files＝[(上传文件名, 字节)]。
    files 传空/None＝只带上送字段不带任何文件部分（＝m01-s01-c4「空数组」腿）。返回 (status, json)。"""
    parts = [(k, (None, str(v))) for k, v in (fields or {}).items()]
    parts += [("files", (name, data, "application/octet-stream")) for name, data in (files or [])]
    r = requests.post(api.url(path), headers=_mp_headers(api), files=parts,
                      verify=False, timeout=config.TIMEOUT)
    body = _resp_json(r)
    trace.log.info("[HTTP] POST %s | 请求=files=%s fields=%s | HTTP=%s code=%s msg=%s | 用例=%s",
                   path, [n for n, _d in (files or [])], fields, r.status_code,
                   (body or {}).get("code"), (body or {}).get("msg"), trace.nodeid())
    return r.status_code, body


def query_post(api, path, params):
    """POST query 通道（API-m01-03/04/07：参数拼 query string，体＝空 JSON 对象）。返回 (status, json)。"""
    headers = _mp_headers(api)
    headers["Content-Type"] = "application/json;charset=UTF-8"
    r = requests.post(api.url(path), headers=headers, params=params, json={},
                      verify=False, timeout=config.TIMEOUT)
    body = _resp_json(r)
    trace.log.info("[HTTP] POST %s?%s | 请求=%s | HTTP=%s code=%s msg=%s | 用例=%s",
                   path, params, params, r.status_code,
                   (body or {}).get("code"), (body or {}).get("msg"), trace.nodeid())
    return r.status_code, body


def import_single(api, files, project_name=None):
    """单工程导入建档（API-m01-02）。project_name=None＝不带该参数；传空串＝显式留空。"""
    fields = {} if project_name is None else {"projectName": project_name}
    return mp_post(api, "/submission/singleImport.do", fields=fields, files=files)


def batch_count(db, intent="对账：统计导入批次表行数（基准快照）"):
    """导入批次表全表 COUNT（＝异常腿「行数与调用前一致」的 SQL 独立基准）。"""
    return sql_query(db, "SELECT COUNT(*) AS n FROM %s" % T_BATCH, (), intent=intent)[0]["n"]


def project_count(db, intent="对账：统计送审工程表行数（基准快照）"):
    """工程表全表 COUNT（SQL 独立基准）。"""
    return sql_query(db, "SELECT COUNT(*) AS n FROM %s" % T_PROJECT, (), intent=intent)[0]["n"]


def cleanup(db, batch_nos=()):
    """红线②收尾清理：文件行→工程行→批次行，只删 ITEST_M01 自建/记录行，不触既有数据。"""
    sql_exec(db, "DELETE FROM %s WHERE project_id IN (SELECT id FROM %s WHERE project_name LIKE %%s)"
             % (T_FILE, T_PROJECT), (PROJECT_LIKE,),
             intent="清理：删除 ITEST_M01 自建工程挂的文件行")
    sql_exec(db, "DELETE FROM %s WHERE project_name LIKE %%s" % T_PROJECT, (PROJECT_LIKE,),
             intent="清理：删除 ITEST_M01 自建工程行")
    nos = [b for b in batch_nos if b]
    if nos:
        ph = ",".join(["%s"] * len(nos))
        sql_exec(db, "DELETE FROM %s WHERE batch_no IN (%s)" % (T_BATCH, ph), tuple(nos),
                 intent="清理：按本轮记录批次号删除自建导入批次行")
