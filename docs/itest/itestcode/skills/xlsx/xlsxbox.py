# -*- coding: utf-8 -*-
"""Excel 导入类接口测试沙箱（bwtest-xlsx-import-sandbox 技能能力内联版）。

参数一律 import config 取用（环境变量可覆盖）；运行时 token 由调用方传入，
只在内存使用，不落盘、不入库。xlsx 构造以**目标环境下载的模板**为基底
（标准库 zipfile，禁 openpyxl 依赖），与 bw-excel 模板解析口径一致。
注：download_template 的 /supplier/template.do 为旧 bw-boot 系项目归档端点样例，
新项目按本业务模板下载端点替换路径常量，勿直接沿用。
"""
import hashlib
import io
import re
import zipfile

import requests
import urllib3

import config

urllib3.disable_warnings()

XLSX_CT = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
ATT_UPLOAD_PATH = "/sys/att/upload.do"


def _url(path):
    return config.BASE_URL + config.API_PREFIX + path


def upload_xlsx(token, data, filename):
    """bwUpload 单分片协议（action=2 上传 + action=3 合并），返回 attId。"""
    headers = {"bwTicket": token}
    md5, size = hashlib.md5(data).hexdigest(), str(len(data))
    r1 = requests.post(_url(ATT_UPLOAD_PATH), headers=headers, timeout=config.TIMEOUT,
                       data={"action": "2", "md5": md5, "chunks": "1", "chunkSize": size,
                             "chunk": "0", "name": filename, "type": XLSX_CT, "size": size,
                             "lastModifiedDate": "2026-01-01 00:00:00", "filePath": ""},
                       files={"file": (filename, data, XLSX_CT)}, verify=False)
    assert r1.status_code == 200, f"附件分片上传失败 HTTP {r1.status_code}"
    r2 = requests.post(_url(ATT_UPLOAD_PATH), headers=headers, timeout=config.TIMEOUT,
                       data={"action": "3", "md5": md5, "chunks": "1", "fileName": filename,
                             "mainId": "", "mainType": "", "fileSize": size, "filePath": ""},
                       verify=False)
    assert r2.status_code == 200, f"附件合并失败 HTTP {r2.status_code}"
    body = r2.json()
    assert str(body.get("code")) == "0", f"附件合并非 0 码：{body}"
    return (body.get("data") or {}).get("attId")


def download_template(token, import_type):
    """POST /supplier/template.do?importType= 下载归档模板（ZIP 魔数校验）。"""
    r = requests.post(_url("/supplier/template.do"), params={"importType": import_type},
                      headers={"bwTicket": token}, verify=False, timeout=config.TIMEOUT)
    assert r.status_code == 200 and r.content[:2] == b"PK", f"模板下载失败 {r.status_code}"
    return r.content


def template_header(template_bytes):
    """模板表头（sharedStrings 中的字符串序列，模板仅表头行）。"""
    zin = zipfile.ZipFile(io.BytesIO(template_bytes))
    shared = zin.read("xl/sharedStrings.xml").decode("utf-8")
    return re.findall(r"<t[^>]*>([^<]*)</t>", shared)


def build_xlsx(header, rows, template_bytes):
    """以模板为底构造 xlsx：表头保留，数据行自第 2 行起共享字符串写入。

    rows：与 header 等长的字符串列表的列表（数据区）。
    """
    for row in rows:
        assert len(row) == len(header), f"数据行列数 {len(row)} 与表头 {len(header)} 不一致"

    def esc(v):
        return (str(v).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"))

    zin = zipfile.ZipFile(io.BytesIO(template_bytes))
    shared = zin.read("xl/sharedStrings.xml").decode("utf-8")
    base = len(re.findall(r"<si>", shared))
    cells = [v for row in rows for v in row]
    shared = shared.replace("</sst>",
                            "".join(f"<si><t>{esc(v)}</t></si>" for v in cells) + "</sst>")
    total = base + len(cells)
    shared = re.sub(r'count="\d+" uniqueCount="\d+"',
                    f'count="{total}" uniqueCount="{total}"', shared, count=1)
    sheet = zin.read("xl/worksheets/sheet1.xml").decode("utf-8")
    body = []
    for ri, values in enumerate(rows):
        rn = ri + 2
        cs = "".join(f'<c r="{chr(65 + ci)}{rn}" s="2" t="s"><v>{base + ri * len(header) + ci}</v></c>'
                     for ci in range(len(values)))
        body.append(f'<row r="{rn}" spans="1:{len(header)}">{cs}</row>')
    if rows:
        sheet = re.sub(r"<row r=\"2\".*</sheetData>", "".join(body) + "</sheetData>", sheet, flags=re.S)
    sheet = re.sub(r'dimension ref="[^"]+"',
                   f'dimension ref="A1:{chr(64 + len(header))}{1 + len(rows)}"', sheet, count=1)
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as zout:
        for name in zin.namelist():
            if name.endswith("/"):
                continue
            data = zin.read(name)
            if name == "xl/sharedStrings.xml":
                data = shared.encode("utf-8")
            elif name == "xl/worksheets/sheet1.xml":
                data = sheet.encode("utf-8")
            zout.writestr(name, data)
    return buf.getvalue()


def docx_texts(docx_bytes):
    """docx document.xml 全部 <w:t> 文本拼接（断言四部分标题/占位文案）。"""
    zin = zipfile.ZipFile(io.BytesIO(docx_bytes))
    xml = zin.read("word/document.xml").decode("utf-8")
    return "".join(re.findall(r"<w:t[^>]*>([^<]*)</w:t>", xml))
