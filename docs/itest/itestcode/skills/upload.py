# -*- coding: utf-8 -*-
"""跨模块统一附件上传客户端：博微框架 /sys/att/upload.do（bwUpload 协议）。

契约取证（博微(bw)框架通用口径，源自旧 bw-boot 系测试库实测验证件；框架控制器在附件
jar 内、仓库无源码，以下以「前端实况调用＋服务端配置＋业务侧消费代码」三方为事实源；
**新项目须按本口径自行复核**）：
- 端点＝POST {BASE_URL}{API_PREFIX}/sys/att/upload.do，multipart/form-data，
  鉴权头 bwTicket（前端 src/api/systemAdmin.js:408 upload(data)）；
- 分片三步（前端 src/components/system/BwUpload/localUpload/bwUpload.vue:119-200）：
  action=1 分片检测（md5/chunks/chunkSize/chunk/filePath）
  action=2 分片上传（＋name/type/size/lastModifiedDate/file=分片字节）
  action=3 合并分片（md5/chunks/fileName/mainId/mainType/fileSize/filePath）
  → 响应 BwResult{code,msg,data{attId}}，code=='0' 成功；
- 分片大小＝2MB（前端 config chunkSize=2*1024*1024）；fastDfs=false
  → 不分片初始化（action=4），所有请求 filePath=''；
- 单分片文件（≤2MB）可省 action=1，直连 2→3（skills/xlsx/xlsxbox.py 真实执行验证通过）；本模块按全三步发送（＝前端实况），兼容性更稳；
- 服务端限制（旧项目实测 application.yml 配置值，新项目须复核）：spring multipart
  max-file-size/max-request-size=100000000（约 95.4MB）；附件落盘
  pathRoot=/bwdata/upload/、分片临时区 pathTemp=/bwdata/upload/temp/；
- **合并步（action=3）文件类型校验＝2026-10-28 真实环境逐字节实测钉死**：
  ① 扩展名 ∈ `att.extAllowedFileType`（bwbd7/bwsd7/bpz17/bqd9/sqd9/bpq17/
  sbqd9/ssqd9/bps17）或 txt → 直接放行；
  ② 扩展名不在表内时按**字节魔数内容识别**兜底——内容能识别为已注册格式
  （xlsx/doc/zip＝PK 头、pdf＝%PDF 等）即放行（＝m01 轮 .xlsx 上传通过的真实
  原因：内容是合法 xlsx 字节）；
  ③ 扩展名不在表内**且**内容不可识别 → 拒绝（「附件类型不在允许的范围内」；
  扩展名走表判定失败有时报「附件类型<ext>不在允许的范围内」）；
  ④ `type`（MIME）字段服务端**不参与**该判定（octet-stream/xlsx MIME/text-plain
  任意组合同结果，实测 A~F 六用例矩阵）。
  ⇒ 实践口径：上传 office/二进制原件须传**真实内容字节**（空文件/随机字节
  会被拒）；博微加密扩展名（.bwbd7 等）可携任意字节过表判定。
- 同族端点（前端 bwUpload.vue:354/397/405）：download.do／delete.do／list.do，
  参数一律 **JSON {id: attId}**（form-data 提交＝HTTP 500，实测）；
  list.do {mainId,mainType} 查已上传列表。
- 附件登记表＝应用库 **`bw_attr_file`**（表名 attr≠att，2026-10-28 实探钉死）：
  fd_id＝attId／fd_name＝文件名／fd_size＝字节数／**fd_md5＝整文件 MD5（合并步
  客户端口径逐字节一致，实测）**／fd_type＝mainType／fd_upload_time；delete.do
  ＝硬删行（实测删后查无行）→ 表里查到的行必可下载。**幂等上传＝先按
  fd_md5 查表命中即回旧 attId、未命中才上传**（＝内容相同不重传；注意导入
  成功后服务端会删附件＝行消失、下次自动重传，与上条口径自洽）。
业务侧消费口径（上传后 attId 的用与清；旧项目业务代码实测口径，新项目须复核）：
- 业务接口只收 attId 字符串（服务端 ParamAssert 判空），
  服务端经 attachFileFacade.queryAttachFileById/downLoad 取回字节；
- **导入类业务成功后服务端自动删除该附件**（业务侧 cleanupAttachment 类清理逻辑）
  → 导入成功后的 attId 不可复用；
  需要二次引用（失败分支/联动场景）必须重新上传。

红线：token 只在内存/会话使用，不落盘不入库；文件名/字节由调用方负责
测试前缀与自清理口径（见各模块 helper）。
"""
import hashlib
import mimetypes
import os
import time

import requests
import urllib3

import config

urllib3.disable_warnings()

ATT_UPLOAD_PATH = "/sys/att/upload.do"
ATT_DOWNLOAD_PATH = "/sys/att/download.do"
ATT_DELETE_PATH = "/sys/att/delete.do"
DEFAULT_CHUNK_SIZE = 2 * 1024 * 1024
UPLOAD_TIMEOUT = int(os.getenv("BWTEST_UPLOAD_TIMEOUT", "900"))


def _url(path):
    return config.BASE_URL + config.API_PREFIX + path


def _headers(token):
    h = {"bwTicket": token} if token else {}
    return h


def guess_type(filename):
    """按扩展名猜 MIME，猜不到回落 octet-stream（服务端不按 type 做强校验）。"""
    return mimetypes.guess_type(filename)[0] or "application/octet-stream"


def upload_bytes(token, data, filename, chunk_size=DEFAULT_CHUNK_SIZE,
                 main_id="", main_type="mainFile", session=None):
    """按 bwUpload 三步协议上传内存字节，返回 attId。

    data＝bytes；filename＝上传文件名（服务端记录名＝此值，业务侧按名留痕/校验）。
    单分片（len(data)<=chunk_size）也走三步全量＝前端实况口径。
    """
    if isinstance(data, str):
        data = data.encode("utf-8")
    total = len(data)
    md5 = hashlib.md5(data).hexdigest()
    chunks = max(1, (total + chunk_size - 1) // chunk_size)
    s = session or requests.Session()
    last_modified = time.strftime("%Y-%m-%d %H:%M:%S")

    for i in range(chunks):
        part = data[i * chunk_size:(i + 1) * chunk_size]
        common = {"md5": md5, "chunks": str(chunks), "chunk": str(i),
                  "chunkSize": str(len(part)), "filePath": ""}
        chk = s.post(_url(ATT_UPLOAD_PATH), headers=_headers(token), timeout=UPLOAD_TIMEOUT,
                     data=dict(common, action="1"), verify=False)
        if chk.status_code != 200:
            raise RuntimeError(f"附件分片检测失败 HTTP {chk.status_code}（chunk {i}/{chunks}）")
        up = s.post(_url(ATT_UPLOAD_PATH), headers=_headers(token), timeout=UPLOAD_TIMEOUT,
                    data=dict(common, action="2", name=filename, type=guess_type(filename),
                              size=str(total), lastModifiedDate=last_modified),
                    files={"file": (filename, part, guess_type(filename))}, verify=False)
        if up.status_code != 200:
            raise RuntimeError(f"附件分片上传失败 HTTP {up.status_code}（chunk {i}/{chunks}）")

    mg_s = session or requests.Session()
    mg = mg_s.post(_url(ATT_UPLOAD_PATH), headers=_headers(token), timeout=UPLOAD_TIMEOUT,
                   data={"action": "3", "md5": md5, "chunks": str(chunks),
                         "fileName": filename, "mainId": main_id, "mainType": main_type,
                         "fileSize": str(total), "filePath": ""}, verify=False)
    if mg.status_code != 200:
        raise RuntimeError(f"附件合并失败 HTTP {mg.status_code}")
    body = mg.json()
    if str(body.get("code", "0")) != "0":
        raise RuntimeError(f"附件合并失败：{body.get('msg')}（检查文件字节是否为真实内容，见本文件头类型校验口径）")
    att_id = (body.get("data") or {}).get("attId")
    if not att_id:
        raise RuntimeError(f"附件合并成功但无 attId：{body}")
    return att_id


def upload_file(token, path, **kwargs):
    """上传磁盘文件（如 `docs/itest/测试文档/测试数据(附件）/` 点名原件），默认文件名＝basename。
    可 kwargs 传 filename= 覆盖上传名（测试前缀留痕用）。"""
    with open(path, "rb") as f:
        data = f.read()
    return upload_bytes(token, data, kwargs.pop("filename", os.path.basename(path)), **kwargs)


def download_bytes(token, att_id, session=None):
    """按 attId 下载附件字节，返回 (bytes, filename)；用于上传后回读对账。
    参数＝JSON {id: attId}（前端 bwUpload.vue:397＋2026-10-28 实测：JSON→200
    文件流，form-data→HTTP 500）。"""
    s = session or requests.Session()
    r = s.post(_url(ATT_DOWNLOAD_PATH), headers={**_headers(token), "Content-Type": "application/json"},
               json={"id": att_id}, verify=False, timeout=UPLOAD_TIMEOUT)
    if r.status_code != 200:
        raise RuntimeError(f"附件下载失败 HTTP {r.status_code} attId={att_id}")
    body = r.content
    if body[:16].lstrip().startswith(b'{"code"') or body[:16].lstrip().startswith(b'{ "code"'):
        raise RuntimeError(f"附件下载返回业务包络（非文件流）：{body[:200]!r}")
    cd = r.headers.get("Content-Disposition", "")
    filename = ""
    if "filename" in cd:
        filename = cd.split("filename=")[-1].strip('"; ')
    return body, filename


def delete_att(token, att_id, session=None):
    """按 attId 删除附件（清理上传残留；业务导入成功后服务端已自删的会失败＝无害跳过）。
    参数＝JSON {id: attId}（前端 bwUpload.vue:354）。返回是否删除成功。"""
    s = session or requests.Session()
    r = s.post(_url(ATT_DELETE_PATH), headers={**_headers(token), "Content-Type": "application/json"},
               json={"id": att_id}, verify=False, timeout=UPLOAD_TIMEOUT)
    try:
        return r.status_code == 200 and str((r.json() or {}).get("code", "0")) == "0"
    except ValueError:
        return False


def query_att_by_md5(md5, db=None):
    """按整文件 MD5 查附件登记表 `bw_attr_file`（fd_md5 列，2026-10-28 实测与
    客户端提交值逐字节一致），命中返回最新一条 attId（fd_id），未命中返回 None。
    db＝common.db.connect() 连接（推荐复用场景夹具连接）；缺省自开自闭。"""
    own = db is None
    if own:
        import common.db
        db = common.db.connect()
    try:
        cur = db.cursor()
        cur.execute("SELECT fd_id FROM bw_attr_file WHERE fd_md5=%s "
                    "ORDER BY fd_upload_time DESC LIMIT 1", (md5,))
        row = cur.fetchone()
        return row["fd_id"] if row else None
    finally:
        if own:
            db.close()


def upload_bytes_idempotent(token, data, filename, db=None, **kwargs):
    """幂等上传＝先按内容 MD5 查 `bw_attr_file`，已有同内容附件→直接返回其 attId
    （不重传），没有→upload_bytes 上传并返回新 attId。
    配套前提：导入成功后服务端硬删附件（行消失）→已消费的旧件不会被误命中。"""
    if isinstance(data, str):
        data = data.encode("utf-8")
    att_id = query_att_by_md5(hashlib.md5(data).hexdigest(), db=db)
    if att_id:
        return att_id
    return upload_bytes(token, data, filename, **kwargs)


def upload_file_idempotent(token, path, db=None, **kwargs):
    """upload_file 的幂等版：内容已入库→回旧 attId，否则上传。用法同 upload_file
    （附件优先复用＝策略点名原件直接用它）。"""
    with open(path, "rb") as f:
        data = f.read()
    return upload_bytes_idempotent(token, data, kwargs.pop("filename", os.path.basename(path)),
                                   db=db, **kwargs)
