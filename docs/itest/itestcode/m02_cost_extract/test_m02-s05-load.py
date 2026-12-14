# -*- coding: utf-8 -*-
"""m02-s05 工作量条目分页与关键字模糊（like 语义、跨工程空串条件、排序白名单）——设计页 m02-s05-load.html 的脚本镜像。

参数集＝接口测试设计 docs/itest/itestcases/_gen/m02.json `scenes[s05].cases[]` 逐行镜像（12 行，禁增删改）；
端点路径与违例构造值＝api_m02 唯一出口（镜像同件 contract[] API-m02-04，禁在本文件写路径字面量）；
接口侧数值断言的独立基准＝db_m02 库内读数（红线③，禁拿被测响应自算自证＝禁 data.count==len(items)）；
业务实值＝运行期 BWTEST_PROJECT_ID／BWTEST_WORK_ITEM／BWTEST_SOURCE_FILE_ID（夹具取样，缺项由 conftest
记因 skip，禁猜补＝缺陷 docs/itest/bug/LARI-4-8mod/test-m03-02.md）。
落库前置＝run_base 夹具（会话级跑一次 run.do mode=ALL 重算，还原由 conftest 的 run_converge 负责，本文件禁手工还原）；
本文件纯查询＝READ_ONLY；本模块代码无 403/500 分支＝全模块禁断 403/500（api_m02 模块 docstring）。
"""
import pytest

import api_m02
import db_m02
from common.expect import expect

READ_ONLY = True
SCENE = "m02-s05"
API_ID = "API-m02-04"

# 参数集＝cases[] 原文镜像（no／params／expect 逐行照抄，禁扫目录凑用例）
CASES = [
    {"no": "m02-s05-c01", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=1&pageSize=20",
     "expect": "code=「0」；data.count＝库侧该工程 count(*)（countByExample 口径 SwProposalItem_SqlMap.xml:189-193）；"
               "items 每行含 7 个键且 workQty 为 null 的行前端按「—」渲染（ProposalItemVO.java:32）"},
    {"no": "m02-s05-c02", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=2&pageSize=20",
     "expect": "code=「0」；第 2 页与第 1 页 id 集合无交集、行数＝min(20, data.count-20)（PageParamSupport.java:52-60）；"
               "data.count 与 c01 相同"},
    {"no": "m02-s05-c03", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&workItem=${BWTEST_WORK_ITEM}",
     "expect": "code=「0」；items 每行 workItem 均包含入参子串（like concat 语义，SwProposalItem_SqlMap.xml:72-74）；"
               "data.count＝库侧同条件 LIKE 行数（页面搜索区仅此一个文本框，custom.js:34-36）"},
    {"no": "m02-s05-c04", "kind": "异常", "violate": "格式",
     "params": "projectId=${BWTEST_PROJECT_ID}&workItem=%（单个通配符）",
     "expect": "code=「0」不报错；data.count＝库侧 LIKE '%%%' 命中行数＝该工程 work_item 非 NULL 的行数"
               "（通配符经参数化绑定原样进入 concat 模式、不被转义，SwProposalItem_SqlMap.xml:72-74）"},
    {"no": "m02-s05-c05", "kind": "正常", "violate": None,
     "params": "projectId=（上送空串）&pageOffset=1&pageSize=20",
     "expect": "code=「0」；data.count＝t_sw_proposal_item 全表行数（跨工程并集）＞该工程单算的行数"
               "——空串不参与条件（SwProposalItem_SqlMap.xml:66-68），不得断成 code=「1」"},
    {"no": "m02-s05-c06", "kind": "正常", "violate": None,
     "params": "sourceFileId=${BWTEST_SOURCE_FILE_ID}（不带 projectId）",
     "expect": "code=「0」；data.count＝库侧 WHERE source_file_id=入参 的行数（等值条件 SwProposalItem_SqlMap.xml:69-71）；"
               "items 行数＝min(20,data.count)"},
    {"no": "m02-s05-c07", "kind": "异常", "violate": "边界值",
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=1&pageSize=101",
     "expect": "code=「0」；len(items) ≤ 100 且 data.count 与 c01 相同"
               "（pageSize>100 夹到 MAX_PAGE_SIZE=100，SwExtractAppService.java:531-544、常量 :106）"},
    {"no": "m02-s05-c08", "kind": "异常", "violate": "格式",
     "params": "projectId=${BWTEST_PROJECT_ID}&sortName=xyzNotAField&sortOrder=asc",
     "expect": "HTTP 200＋code=「1」＋msg=不支持的排序字段: xyzNotAField（SortParamSanitizer.java:103、"
               "调用点 SwProposalController.java:99）；排序非法时业务层不会被调用（正证 SwQuotaControllerTest.java:184-188）"},
    {"no": "m02-s05-c09", "kind": "异常", "violate": "格式",
     "params": "projectId=${BWTEST_PROJECT_ID}&sortName=rowNo&sortOrder=ASCX",
     "expect": "HTTP 200＋code=「1」＋msg=排序方向仅支持 asc / desc: ASCX（SortParamSanitizer.java:88-94）；"
               "ASC／Desc 两种大小写形态经 trim 统一小写后放行"},
    {"no": "m02-s05-c10", "kind": "异常", "violate": "空值",
     "params": "不发送请求体（空 body，非 {}）",
     "expect": "HTTP 400 在 Spring 绑定阶段失败——@RequestBody SwProposalItem 未加 required=false"
               "（SwProposalController.java:96）；query==null→new SwProposalItem() 兜底仅进程内生效（SwExtractAppService.java:500）"},
    {"no": "m02-s05-c11", "kind": "异常", "violate": "缺必填",
     "params": "不带 bwTicket 请求头，body 同 c01",
     "expect": "HTTP 401 未登录（bwTicket 缺失/过期口径＝web/src/utils/request.js:94）；"
               "方法上为 @Override＋@PostMapping＋@OperateLog、无权限注解，禁断 403（SwProposalController.java:91-95）"},
    {"no": "m02-s05-c12", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=1&pageSize=20（核响应键面与类注释差异）",
     "expect": "items 每行含 keyword 键（可为 null 但键必在）——实现 toProposalVO 仍赋值 keyword（SwExtractAppService.java:577），"
               "与类注释声明的 6 列不含 keyword 不一致（SwProposalController.java:69-71）＝以响应体实际键面为准，本轮按实现键面断言"},
]


def _load(client, **fields):
    """@RequestBody 型分页查询（OMIT＝整条不上送该键，""＝上送空串，两口径禁混用＝api_m02.body_of 语义）。"""
    return client.post_do(api_m02.path(API_ID), api_m02.body_of(**fields))


@pytest.mark.m02
@pytest.mark.parametrize("case", CASES,
                         ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07", "c08", "c09", "c10", "c11", "c12"])
def test_m02_s05_proposal_load(api, db, pid, run_base, work_item, source_file_id, anon_api, case):
    """一参数化行＝设计用例一行（junit 参数号 c01…c12 与用例号 m02-s05-c{K} 逐行对齐）。

    数值断言基准一律取 db_m02 库内同条件读数（红线③），禁拿被测响应自算自证；
    落库行数前置由 run_base 保证，库内行数为 0／第 2 页不可观察＝按设计前置口径记因 skip，禁造数。
    """
    if case["no"] == "m02-s05-c01":
        # 无筛选 count＝库内该工程行数；键面＝ProposalItemVO 七键（ProposalItemVO.java:23-41＝api_m02.PROPOSAL_VO_KEYS 同源）
        base = db_m02.proposal_count(db, pid)
        if base == 0:
            pytest.skip("该工程 t_sw_proposal_item 落库行数 0＝数据前置不足（设计前置口径，缺陷 test-m03-02 记因，禁造数）")
        status, body = _load(api, projectId=pid, pageOffset=1, pageSize=api_m02.DEFAULT_PAGE_SIZE)
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               'HTTP 200＋code="0" 分页成功（基准＝契约表 §m02 API-m02-04 成功包络 BwResult<PageResp>）'
               " → 实际 HTTP=%s code=%s msg=%s" % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(api_m02.count_of(body) == base,
               "data.count＝库侧该工程 count(*)（基准＝SQL count(*)，countByExample 口径 SwProposalItem_SqlMap.xml:189-193；"
               "接口测试设计 m02-s05-c01） → 实际 count=%s vs 库内 %s" % (api_m02.count_of(body), base))
        expect(len(items) == min(api_m02.DEFAULT_PAGE_SIZE, base),
               "缺省页大小 20 生效（基准＝契约 pageSize 行缺省 20，归一 SwExtractAppService.java:531-544）"
               " → 实际 items=%s vs 期望 min(20, 库内 count=%s)" % (len(items), base))
        expect(all(set(api_m02.PROPOSAL_VO_KEYS) <= set(it.keys()) for it in items),
               "items 每行含 ProposalItemVO 七键键面（基准＝ProposalItemVO.java:23-41 声明键面，与 api_m02.PROPOSAL_VO_KEYS 同源；"
               "接口测试设计 m02-s05-c01） → 实际首行键=%s" % (items and sorted(items[0].keys()),))
        partial = [it for it in items if it.get("workQty") is None]
        expect(all(it.get("workUnit") is None or it.get("dataIssue") for it in partial),
               "BR-007 留空口径：workQty 为 null 的行 workUnit 同行亦 null 或 dataIssue 非空（基准＝需求 §6.1 BR-007；"
               "接口测试设计 m02-s05 步骤 4） → 实际违例行=%s" % (partial[:1],))

    elif case["no"] == "m02-s05-c02":
        # 翻页不重叠＝两页 id 集合交集为空＋第 2 页行数＝min(20, count-20)（行偏移 (pageOffset-1)×pageSize，PageParamSupport.java:52-60）
        base = db_m02.proposal_count(db, pid)
        if base <= api_m02.DEFAULT_PAGE_SIZE:
            pytest.skip("该工程工作量行数 %s ≤20＝第 2 页不可观察（设计前置 ≥21 行口径，不足＝记因，禁伪造行号造数）" % base)
        _, b1 = _load(api, projectId=pid, pageOffset=1, pageSize=api_m02.DEFAULT_PAGE_SIZE)
        status, b2 = _load(api, projectId=pid, pageOffset=2, pageSize=api_m02.DEFAULT_PAGE_SIZE)
        ids1 = {it.get("id") for it in api_m02.items_of(b1)}
        items2 = api_m02.items_of(b2)
        ids2 = {it.get("id") for it in items2}
        expect(status == 200 and api_m02.code_of(b2) == "0",
               '第 2 页仍 HTTP 200＋code="0"（基准＝契约表 §m02 API-m02-04 成功包络） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(b2)))
        expect(ids1.isdisjoint(ids2),
               "第 2 页与第 1 页 id 集合无交集（基准＝行偏移 (pageOffset-1)×pageSize，PageParamSupport.java:52-60；"
               "接口测试设计 m02-s05-c02） → 实际交集 id=%s" % (sorted(ids1 & ids2)[:5],))
        expect(len(items2) == min(api_m02.DEFAULT_PAGE_SIZE, base - api_m02.DEFAULT_PAGE_SIZE),
               "第 2 页行数＝min(20, count-20)（基准＝库内 SQL count(*) 快照 %s＋行偏移口径 PageParamSupport.java:52-60）"
               " → 实际 items=%s vs 期望 %s"
               % (base, len(items2), min(api_m02.DEFAULT_PAGE_SIZE, base - api_m02.DEFAULT_PAGE_SIZE)))
        expect(api_m02.count_of(b2) == base,
               "data.count 与 c01 相同＝同条件库侧 count(*) 不随页码变（基准＝SQL count(*)，SwProposalItem_SqlMap.xml:189-193）"
               " → 实际 count=%s vs 库内 %s" % (api_m02.count_of(b2), base))

    elif case["no"] == "m02-s05-c03":
        # workItem 模糊＝like concat('%',#{workItem},'%')（SwProposalItem_SqlMap.xml:72-74）；子串取夹具，禁写死业务实值
        base = db_m02.proposal_count_workitem_like(db, pid, work_item)
        if base == 0:
            pytest.skip("workItem 取样子串库内命中 0 行＝夹具取样前置不足（缺陷 test-m03-02 记因）")
        status, body = _load(api, projectId=pid, workItem=work_item)
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               'workItem 模糊查询走成功包络（基准＝契约 workItem 行模糊过滤、无校验） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(body)))
        expect(api_m02.count_of(body) == base,
               "count＝库侧同条件 LIKE 行数（基准＝SQL count(*) work_item like concat，SwProposalItem_SqlMap.xml:72-74；"
               "接口测试设计 m02-s05-c03） → 实际 count=%s vs 库内 %s" % (api_m02.count_of(body), base))
        expect(items and all(work_item in (it.get("workItem") or "") for it in items),
               "like 语义＝items 每行 workItem 均包含入参子串（基准＝like concat 口径 SwProposalItem_SqlMap.xml:72-74）"
               " → 实际首 3 行=%s" % ([it.get("workItem") for it in items[:3]],))

    elif case["no"] == "m02-s05-c04":
        # 上送单个通配符 → LIKE '%%%' 命中该工程 work_item 非 NULL 全集＝通配符经参数化绑定不被转义
        # （SwProposalItem_SqlMap.xml:72-74；接口测试设计 m02-s05-c04：禁断成"匹配字面 %"）
        base = db_m02.proposal_count_workitem_notnull(db, pid)
        status, body = _load(api, projectId=pid, workItem="%")
        expect(status == 200 and api_m02.code_of(body) == "0",
               '上送通配符不报错走成功包络（基准＝契约 workItem 行无长度与正则校验＝透传） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(body)))
        expect(api_m02.count_of(body) == base,
               "count＝库侧 LIKE '%%%' 命中行数＝该工程 work_item 非 NULL 行数（基准＝SQL count(*)，"
               "通配符经参数化绑定原样进 concat 模式不被转义，SwProposalItem_SqlMap.xml:72-74；接口测试设计 m02-s05-c04）"
               " → 实际 count=" + str(api_m02.count_of(body)) + " vs 库内 " + str(base))

    elif case["no"] == "m02-s05-c05":
        # projectId 上送空串＝条件不参与＝跨工程并集（SwProposalItem_SqlMap.xml:66-68），基准＝全表行数；禁断成 code="1"
        pid_rows = db_m02.proposal_count(db, pid)
        all_rows = db_m02.proposal_count_all(db)
        if all_rows <= pid_rows:
            pytest.skip("全表行数＝该工程行数＝库内仅本工程落库行＝跨工程并集前置不足（缺陷 test-m03-02 记因），"
                        "对照断言不成立属数据面而非接口面")
        status, body = _load(api, projectId="", pageOffset=1, pageSize=api_m02.DEFAULT_PAGE_SIZE)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '空串 projectId 不参与条件、仍 code="0"（基准＝契约 projectId 行空串不参与，SwProposalItem_SqlMap.xml:66-68，'
               '不得断成 code="1"） → 实际 HTTP=%s code=%s msg=%s'
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(api_m02.count_of(body) == all_rows,
               "count＝t_sw_proposal_item 全表行数（跨工程并集）（基准＝SQL count(*) 全表，空串条件不参与口径 "
               "SwProposalItem_SqlMap.xml:66-68；接口测试设计 m02-s05-c05） → 实际 count=%s vs 库内全表 %s"
               % (api_m02.count_of(body), all_rows))
        expect(api_m02.count_of(body) > pid_rows,
               "全表行数＞该工程单算行数＝跨工程并集可观察（基准＝SQL count(*) 两路库内读数，条件不参与口径 "
               "SwProposalItem_SqlMap.xml:66-68） → 实际 count=%s vs 本工程 %s"
               % (api_m02.count_of(body), pid_rows))

    elif case["no"] == "m02-s05-c06":
        # 只上送 sourceFileId（projectId 整条不上送＝OMIT）：等值基准＝库内 WHERE source_file_id 行数（SwProposalItem_SqlMap.xml:69-71）
        base = db_m02.proposal_count_by_file(db, source_file_id)
        status, body = _load(api, projectId=api_m02.OMIT, sourceFileId=source_file_id)
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '仅 sourceFileId 条件走成功包络（基准＝契约 sourceFileId 行等值、前端不上送的内部字段）'
               " → 实际 HTTP=%s code=%s" % (status, api_m02.code_of(body)))
        expect(api_m02.count_of(body) == base,
               "count＝库侧 WHERE source_file_id=入参 行数（基准＝SQL count(*) 等值条件，SwProposalItem_SqlMap.xml:69-71；"
               "接口测试设计 m02-s05-c06） → 实际 count=%s vs 库内 %s" % (api_m02.count_of(body), base))
        expect(len(items) == min(api_m02.DEFAULT_PAGE_SIZE, base),
               "items 行数＝min(20, data.count)（基准＝契约 pageSize 行缺省 20＋SQL count(*) 库内快照）"
               " → 实际 items=%s vs 库内 count=%s" % (len(items), base))

    elif case["no"] == "m02-s05-c07":
        # pageSize=101 夹逼上限 100（SwExtractAppService.java:531-544、常量 :106），count 与 c01 基准相同不随 pageSize 变
        base = db_m02.proposal_count(db, pid)
        if base == 0:
            pytest.skip("该工程 t_sw_proposal_item 落库行数 0＝数据前置不足（设计前置口径，缺陷 test-m03-02 记因）")
        status, body = _load(api, projectId=pid, pageOffset=1, pageSize=101)
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               'pageSize=101 不报错走归一路径（基准＝契约 pageSize 行 >100 夹到上限） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(body)))
        expect(len(items) <= api_m02.MAX_PAGE_SIZE,
               "pageSize=101 夹到 MAX_PAGE_SIZE=100 而非整表返回（基准＝契约 pageSize 行夹逼口径，归一实现 "
               "SwExtractAppService.java:531-544、常量 SwExtractAppService.java:106） → 实际 items=%s 上限=%s"
               % (len(items), api_m02.MAX_PAGE_SIZE))
        expect(api_m02.count_of(body) == base,
               "data.count 与 c01 相同＝库侧该工程 count(*) 不随 pageSize 变（基准＝SQL count(*)，"
               "SwProposalItem_SqlMap.xml:189-193） → 实际 count=%s vs 库内 %s" % (api_m02.count_of(body), base))

    elif case["no"] == "m02-s05-c08":
        # sortName 白名单外＝业务失败包络＋拒绝文案（SortParamSanitizer.java:103、调用点 SwProposalController.java:99；禁断 403/500）；
        # 业务层未被调用＝库内行数不变（正证 SwQuotaControllerTest.java:184-188）
        base = db_m02.proposal_count(db, pid)
        status, body = _load(api, projectId=pid, sortName=api_m02.BAD_SORT_FIELD, sortOrder="asc")
        expect(status == 200 and api_m02.code_of(body) == "1",
               '排序字段违例 → HTTP 200＋code="1" 业务失败包络（基准＝契约表 §m02 API-m02-04 err_impl 行，禁断 403/500）'
               " → 实际 HTTP=%s code=%s" % (status, api_m02.code_of(body)))
        expect(api_m02.msg_of(body) == api_m02.ERR_SORT_FIELD_PREFIX + api_m02.BAD_SORT_FIELD,
               "msg 逐字＝「不支持的排序字段: 」＋原值（基准＝文案 SortParamSanitizer.java:103、调用点 "
               "SwProposalController.java:99；接口测试设计 m02-s05-c08） → 实际 msg=%s" % (api_m02.msg_of(body),))
        expect(db_m02.proposal_count(db, pid) == base,
               "排序非法不进业务层（load 未执行）＝库内该工程工作量行数不变（基准＝调用前 SQL count(*) 快照，"
               "排序违例先于业务层锚 SwProposalController.java:99） → 实际 %s vs 调用前 %s"
               % (db_m02.proposal_count(db, pid), base))

    elif case["no"] == "m02-s05-c09":
        # sortOrder=ASCX 枚举外＝拒绝（SortParamSanitizer.java:88-94）；ASC 大写形态经 trim 统一小写放行＝反例对照
        base = db_m02.proposal_count(db, pid)
        status, body = _load(api, projectId=pid, sortName="rowNo", sortOrder=api_m02.BAD_SORT_ORDER_UPPER)
        expect(status == 200 and api_m02.code_of(body) == "1",
               '方向违例走业务失败包络（基准＝契约 sortOrder 行仅 asc/desc，禁断 403/500） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(body)))
        expect(api_m02.msg_of(body) == api_m02.ERR_SORT_ORDER_PREFIX + api_m02.BAD_SORT_ORDER_UPPER,
               "msg 逐字＝「排序方向仅支持 asc / desc: 」＋原值，含空格与斜杠（基准＝文案 SortParamSanitizer.java:88-94、"
               "调用点 SwProposalController.java:99；接口测试设计 m02-s05-c09） → 实际 msg=%s" % (api_m02.msg_of(body),))
        _, ok_body = _load(api, projectId=pid, sortName="rowNo", sortOrder="ASC")
        expect(api_m02.code_of(ok_body) == "0" and api_m02.count_of(ok_body) == base,
               'sortOrder="ASC" 大写形态经 trim 统一小写放行（基准＝SortParamSanitizer.java:88-94 trim 口径；'
               "count＝库内 SQL count(*)） → 实际 code=%s count=%s vs 库内 %s"
               % (api_m02.code_of(ok_body), api_m02.count_of(ok_body), base))

    elif case["no"] == "m02-s05-c10":
        # 不发送请求体（空 body，非 {}）＝Spring 绑定阶段 HTTP 400（@RequestBody 未加 required=false，SwProposalController.java:96；
        # AppService 的 query==null 兜底 HTTP 侧触发不到＝业务层未被调用，库内行数不变）
        base = db_m02.proposal_count(db, pid)
        status, json_body, text = api.post_raw(api_m02.path(API_ID), "")
        expect(status == 400 and not (isinstance(json_body, dict) and api_m02.code_of(json_body) == "0"
                                      and api_m02.data_of(json_body)),
               '空请求体绑定失败 → HTTP 400 且响应体非成功包络（基准＝契约表 §m02 API-m02-04 err_impl 行，'
               "@RequestBody SwProposalItem 未加 required=false，锚 SwProposalController.java:96）"
               " → 实际 HTTP=%s body=%s" % (status, (text or "")[:120]))
        expect(db_m02.proposal_count(db, pid) == base,
               "绑定阶段失败未进业务层＝库内该工程工作量行数不变（基准＝调用前 SQL count(*) 快照，"
               "锚 SwProposalController.java:96；接口测试设计 m02-s05-c10） → 实际 %s vs 调用前 %s"
               % (db_m02.proposal_count(db, pid), base))

    elif case["no"] == "m02-s05-c11":
        # 匿名客户端（无 bwTicket）＝HTTP 401（web/src/utils/request.js:94 口径）＋响应体非成功包络；方法无权限注解＝禁断 403
        # （SwProposalController.java:91-95）
        status, body = anon_api.post_do(api_m02.path(API_ID),
                                        api_m02.body_of(projectId=pid, pageOffset=1, pageSize=api_m02.DEFAULT_PAGE_SIZE))
        expect(status == 401 and not (api_m02.code_of(body) == "0" and api_m02.data_of(body)),
               'HTTP 401 未登录且响应体非成功包络（基准＝契约表 §m02 API-m02-04 auth 行与错误契约，bwTicket 缺失/过期口径'
               " web/src/utils/request.js:94；禁断 403，SwProposalController.java:91-95） → 实际 HTTP=%s code=%s"
               % (status, api_m02.code_of(body)))

    else:  # m02-s05-c12
        # 响应键面以实现为准：toProposalVO 仍赋值 keyword（SwExtractAppService.java:577），与类注释 6 列声明
        # （SwProposalController.java:69-71）＝实现/注释漂移 → 键值可为 null 但键必在（接口测试设计 m02-s05-c12）
        base = db_m02.proposal_count(db, pid)
        if base == 0:
            pytest.skip("该工程 t_sw_proposal_item 落库行数 0＝数据前置不足（缺陷 test-m03-02 记因），键面无行可核")
        status, body = _load(api, projectId=pid, pageOffset=1, pageSize=api_m02.DEFAULT_PAGE_SIZE)
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '成功包络（基准＝契约表 §m02 API-m02-04 成功包络） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(body)))
        expect(items and all("keyword" in it for it in items),
               'items 每行含 keyword 键（值可为 null 但键必在）＝实现键面覆盖类注释 6 列声明（基准＝键赋值点 '
               "SwExtractAppService.java:577 vs 类注释漂移 SwProposalController.java:69-71；接口测试设计 m02-s05-c12）"
               " → 实际首行键=%s" % (items and sorted(items[0].keys()),))
