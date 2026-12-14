# -*- coding: utf-8 -*-
"""m02-s04 定额条目分页与筛选（pageSize 夹逼、排序白名单拒绝、等值与模糊口径）——设计页 m02-s04-load.html 的脚本镜像。

参数集＝接口测试设计 docs/itest/itestcases/_gen/m02.json `scenes[s04].cases[]` 逐行镜像（15 行 c01..c15），
端点＝同件 contract[] API-m02-06（@RequestBody SwQuotaItem；路径一律经 api_m02.path() 取，禁写端点字面量）。
基准来源＝db_m02 库内独立读数（红线③，禁 data.count==len(items) 自算自证）：无筛选＝quota_count、
sourceTable＝quota_count_by_source、quotaCode＝quota_count_by_code、itemName＝quota_count_by_item_like、
rowNo＝quota_count_by_row_no、翻页真值＝quota_page_ids（countByExample 口径 SwQuotaItem_SqlMap.xml:229-232、
条件段 :72-86、默认序 ORDER BY t.row_no ASC, t.id ASC ＝ :28）；分页归一口径＝SwExtractAppService.java:531-544
与常量 :103/:106（＝api_m02.DEFAULT_PAGE_SIZE／MAX_PAGE_SIZE 契约常量），排序违例文案＝api_m02 固定文案常量。
业务实值＝运行期 BWTEST_*／夹具取样（pid／quota_code／item_keyword／row_no；缺项由 conftest 记因 skip
＝缺陷 test-m03-02，禁写死定额编码／关键字／行号）。
本场景纯只读（设计件 restore＝只读查询场景，禁在只读场景内 INSERT 造数）＝READ_ONLY；
落库前置由 run_base 夹具跑一次 run.do（行数 ≥21 的前置同 m02-s01 口径），还原由 conftest.run_converge 负责。
全模块禁断 403／500：HTTP 层只允许 401 未登录（c10）与 400 Spring 绑定失败（c09）两条预期，且都带内容/库核对。
"""
import pytest

import api_m02
import db_m02
from common.expect import expect

READ_ONLY = True
SCENE = "m02-s04"
API_ID = "API-m02-06"               # 定额分页（契约表 §m02；调用点 SwQuotaController.java:94-108）
PAGE = api_m02.DEFAULT_PAGE_SIZE    # 契约常量 20（SwExtractAppService.java:103），非业务实值

# 参数集＝cases[] 原文镜像（no／params／expect 逐行照抄，禁扫目录凑用例）
CASES = [
    {"no": "m02-s04-c01", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=1&pageSize=20",
     "expect": "code=「0」；data.count＝库侧该工程 count(*)（countByExample 口径 SwQuotaItem_SqlMap.xml:229-232）；"
               "len(items)＝min(20,data.count) 且 items 逐行 source_table ∈ 字典两码值（QuotaItemVO.java:26）"},
    {"no": "m02-s04-c02", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=2&pageSize=20",
     "expect": "code=「0」；第 2 页与第 1 页的 id 集合交集为空，行数＝min(20, data.count-20)"
               "（行偏移 (pageOffset-1)×pageSize，PageParamSupport.java:52-60）"},
    {"no": "m02-s04-c03", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}（body 不含 pageSize 与 pageOffset）",
     "expect": "code=「0」；len(items) ≤ 20 且 data.count 与 c01 相同——pageSize 未上送时取 "
               "DEFAULT_PAGE_SIZE=20（SwExtractAppService.java:531-544、常量 :103）"},
    {"no": "m02-s04-c04", "kind": "异常", "violate": "边界值",
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=1&pageSize=100",
     "expect": "code=「0」；len(items) ≤ 100 且 data.count 与 c01 相同（上限 MAX_PAGE_SIZE 夹逼，"
               "SwExtractAppService.java:531-544、常量 :106）"},
    {"no": "m02-s04-c05", "kind": "异常", "violate": "边界值",
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=1&pageSize=0",
     "expect": "code=「0」不报错；len(items) ≤ 20——pageSize<1 被归一为 20（SwExtractAppService.java:531-544），"
               "不得断成 code=「1」或 5xx"},
    {"no": "m02-s04-c06", "kind": "异常", "violate": "边界值",
     "params": "projectId=${BWTEST_PROJECT_ID}&pageOffset=1&pageSize=101",
     "expect": "code=「0」；len(items) ≤ 100——pageSize>100 夹到上限 100，不透传 101 给 LIMIT"
               "（SwExtractAppService.java:531-544、常量 :106）"},
    {"no": "m02-s04-c07", "kind": "异常", "violate": "格式",
     "params": "projectId=${BWTEST_PROJECT_ID}&sortName=xyzNotAField&sortOrder=asc",
     "expect": "HTTP 200＋code=「1」＋msg=不支持的排序字段: xyzNotAField（SortParamSanitizer.java:103、"
               "调用点 SwQuotaController.java:102）；业务层与 Mapper 均不被调用"
               "（正证 SwQuotaControllerTest.java:105-115），${} 拼接不进 SQL"},
    {"no": "m02-s04-c08", "kind": "异常", "violate": "格式",
     "params": "projectId=${BWTEST_PROJECT_ID}&sortName=rowNo&sortOrder=ascending",
     "expect": "HTTP 200＋code=「1」＋msg=排序方向仅支持 asc / desc: ascending（SortParamSanitizer.java:88-94）；"
               "desc／DESC／两侧带空格的 desc 三种形态经 trim 后统一小写回写并放行"
               "（SortParamSanitizer.java:88-94）"},
    {"no": "m02-s04-c09", "kind": "异常", "violate": "空值",
     "params": "不发送请求体（空 body，非 {}）",
     "expect": "HTTP 400 在 Spring 参数绑定阶段失败——@RequestBody SwQuotaItem 未设 required=false"
               "（SwQuotaController.java:99）；AppService 的 query==null→new SwQuotaItem() 兜底 "
               "HTTP 侧触发不到（SwExtractAppService.java:469）"},
    {"no": "m02-s04-c10", "kind": "异常", "violate": "缺必填",
     "params": "不带 bwTicket 请求头，body 同 c01",
     "expect": "HTTP 401 未登录（bwTicket 缺失/过期口径＝web/src/utils/request.js:94）；"
               "本接口无接口级权限注解，禁断 403（SwQuotaController.java:94-98）"},
    {"no": "m02-s04-c11", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&sourceTable=TABLE_3A",
     "expect": "code=「0」；items 每行 sourceTable＝TABLE_3A（等值条件 SwQuotaItem_SqlMap.xml:75-77）；"
               "data.count＝库侧同条件行数＝t_sw_quota_item 中 source_table='TABLE_3A' 的行数（BR-001 取数范围）"},
    {"no": "m02-s04-c12", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&quotaCode=${BWTEST_QUOTA_CODE}",
     "expect": "code=「0」；items 每行 quotaCode 逐字等于入参（精确等值、非模糊，BR-003；"
               "SwQuotaItem_SqlMap.xml:78-80）；data.count＝库侧同编码行数且 ≥1"
               "（同一编码在本表可多行并存＝本表无唯一键，表结构.md §m02）"},
    {"no": "m02-s04-c13", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&itemName=${BWTEST_ITEM_KEYWORD}",
     "expect": "code=「0」；items 每行 itemName 均包含入参子串（like concat('%',#{itemName},'%') 语义，"
               "SwQuotaItem_SqlMap.xml:81-83）；data.count＝库侧 LIKE 同条件行数"},
    {"no": "m02-s04-c14", "kind": "异常", "violate": "格式",
     "params": "projectId=${BWTEST_PROJECT_ID}&sourceTable=TABLE_9Z（字典域外取值）",
     "expect": "code=「0」＋data.count=0＋items 为空数组（后端不做枚举校验、条件透传，域外值只查不到数据，"
               "SwQuotaItem.java:41），不得断 code=「1」或 5xx"},
    {"no": "m02-s04-c15", "kind": "正常", "violate": None,
     "params": "projectId=${BWTEST_PROJECT_ID}&rowNo=1",
     "expect": "code=「0」；data.count＝SELECT count(*) FROM t_sw_quota_item WHERE project_id=入参 AND row_no=1 "
               "的行数（等值条件 SwQuotaItem_SqlMap.xml:84-86）；items 元素无 rowNo 键"
               "（响应面止于 dataIssue，QuotaItemVO.java:50）"},
]


def _load(client, **fields):
    """@RequestBody 型分页端点：OMIT＝整条不上送该键（区别于上送空串），路径经 api_m02.path() 取。"""
    return client.post_do(api_m02.path(API_ID), api_m02.body_of(**fields))


def _ids_of(body):
    return [x.get("id") for x in api_m02.items_of(body)]


@pytest.mark.m02
@pytest.mark.parametrize("case", CASES,
                         ids=["c01", "c02", "c03", "c04", "c05", "c06", "c07", "c08",
                              "c09", "c10", "c11", "c12", "c13", "c14", "c15"])
def test_m02_s04_quota_load(api, anon_api, db, pid, run_base, quota_code, item_keyword, row_no, case):
    """一参数化行＝设计用例一行（junit 参数号 c01…c15 与场景页用例号 m02-s04-c{K} 一一对应）。"""
    # 所有 data.count 的独立基准＝db_m02 库内读数（红线③）：无筛选＝quota_count（countByExample 口径
    # SwQuotaItem_SqlMap.xml:229-232），条件项在各分支内取 quota_count_by_*（条件段 :72-86）；
    # 分页长度基准＝契约常量 api_m02.DEFAULT_PAGE_SIZE／MAX_PAGE_SIZE（SwExtractAppService.java:103/:106、
    # 归一 :531-544），行偏移＝PageParamSupport.java:52-60，禁拿被测响应自算自证。
    total = db_m02.quota_count(db, pid)

    if case["no"] == "m02-s04-c01":
        # c01：设计口径＝count 对库、len(items)=min(20,库内行数)、逐行 sourceTable 落在字典两码值内
        status, body = _load(api, projectId=pid, pageOffset=1, pageSize=PAGE)
        data = api_m02.data_of(body) or {}
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '第 1 页应 HTTP 200＋code="0"（基准＝契约表 §m02 API-m02-06 错误码枚举行）'
               " → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(data.get("count") == total,
               "data.count＝库侧该工程 count(*)（基准＝SQL countByExample 口径 SwQuotaItem_SqlMap.xml:229-232）"
               " → 实际 %s vs 库内 %s" % (data.get("count"), total))
        expect(len(items) == min(PAGE, total),
               "len(items)＝min(20, 库内行数)（基准＝契约常量 DEFAULT_PAGE_SIZE＝SwExtractAppService.java:103"
               " ＋ db_m02 count(*) 读数） → 实际 %s vs 期望 %s" % (len(items), min(PAGE, total)))
        expect(_ids_of(body) == db_m02.quota_page_ids(db, pid, PAGE, 0),
               "第 1 页 id 序列＝库内默认序真值（基准＝SQL order by row_no asc,id asc 读数，"
               "锚 SwQuotaItem_SqlMap.xml:28） → 首个差异 index=%s"
               % next((i for i, (a, b) in enumerate(zip(_ids_of(body),
                                                       db_m02.quota_page_ids(db, pid, PAGE, 0)))
                       if a != b), "-"))
        expect(all(x.get("sourceTable") in (api_m02.SOURCE_TABLE_A, api_m02.SOURCE_TABLE_B) for x in items),
               "items 逐行 sourceTable ∈ 字典两码值（基准＝码表 SW_QUOTA_SOURCE＝docs/sql/02-dict.sql:83-84；"
               "响应键锚 QuotaItemVO.java:26） → 实际取值域 %s"
               % sorted({x.get("sourceTable") for x in items}, key=str))

    elif case["no"] == "m02-s04-c02":
        # c02：设计口径＝pageOffset=2 与第 1 页 id 无交集、行数＝min(20, count-20)（行偏移 (pageOffset-1)*pageSize）
        _, page1 = _load(api, projectId=pid, pageOffset=1, pageSize=PAGE)
        status, page2 = _load(api, projectId=pid, pageOffset=2, pageSize=PAGE)
        ids1, ids2 = _ids_of(page1), _ids_of(page2)
        d1, d2 = api_m02.data_of(page1) or {}, api_m02.data_of(page2) or {}
        overlap = set(ids1) & set(ids2)
        expect(status == 200 and api_m02.code_of(page2) == "0",
               '第 2 页应 HTTP 200＋code="0"（基准＝契约表 §m02 API-m02-06 成功包络行）'
               " → 实际 HTTP=%s code=%s" % (status, api_m02.code_of(page2)))
        expect(not overlap,
               "两页 id 集合交集为空（基准＝行偏移 (pageOffset-1)*pageSize，锚 PageParamSupport.java:52-60）"
               " → 交集 %s" % sorted(overlap, key=str))
        expect(ids2 == db_m02.quota_page_ids(db, pid, PAGE, PAGE),
               "第 2 页 id 序列＝库内默认序真值第 21~40 行（基准＝SQL limit/offset 读数，默认序锚 "
               "SwQuotaItem_SqlMap.xml:28、偏移口径 PageParamSupport.java:52-60）"
               " → 实际 %s 条 vs 库内 %s 条" % (len(ids2), len(db_m02.quota_page_ids(db, pid, PAGE, PAGE))))
        expect(len(ids2) == min(PAGE, max(total - PAGE, 0)),
               "第 2 页行数＝min(20, 库内 count-20)（基准＝db_m02 count(*) 读数＋契约常量 :103）"
               " → 实际 %s vs 期望 %s" % (len(ids2), min(PAGE, max(total - PAGE, 0))))
        expect(d2.get("count") == d1.get("count") == total,
               "count 不随分页变化（基准＝同条件 SQL count(*) 读数，锚 SwQuotaItem_SqlMap.xml:229-232）"
               " → 第2页 %s／第1页 %s／库内 %s" % (d2.get("count"), d1.get("count"), total))

    elif case["no"] == "m02-s04-c03":
        # c03：设计口径＝pageSize/pageOffset 整条不上送（OMIT）→ 取 DEFAULT_PAGE_SIZE=20，count 与 c01 同源
        status, body = _load(api, projectId=pid, pageOffset=api_m02.OMIT, pageSize=api_m02.OMIT)
        data = api_m02.data_of(body) or {}
        expect(status == 200 and api_m02.code_of(body) == "0",
               '两键均不上送仍应 code="0"（基准＝契约表 pageOffset/pageSize 行「无（归一处理）」）'
               " → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(len(api_m02.items_of(body)) <= PAGE,
               "len(items) ≤ 20——未上送 pageSize 取 DEFAULT_PAGE_SIZE（基准＝契约常量 "
               "SwExtractAppService.java:103、归一 :531-544） → 实际 %s" % len(api_m02.items_of(body)))
        expect(data.get("count") == total,
               "data.count 与 c01 相同＝库侧同条件 count(*)（基准＝SQL 读数，锚 SwQuotaItem_SqlMap.xml:229-232）"
               " → 实际 %s vs 库内 %s" % (data.get("count"), total))

    elif case["no"] == "m02-s04-c04":
        # c04：设计口径＝pageSize=100 为上限边界，原样生效且不改变 count
        status, body = _load(api, projectId=pid, pageOffset=1, pageSize=100)
        data = api_m02.data_of(body) or {}
        expect(status == 200 and api_m02.code_of(body) == "0",
               'pageSize=100 上限边界应 code="0"（基准＝契约表 pageSize 行 1..100）'
               " → 实际 HTTP=%s code=%s" % (status, api_m02.code_of(body)))
        expect(len(api_m02.items_of(body)) <= api_m02.MAX_PAGE_SIZE,
               "len(items) ≤ 100（基准＝契约常量 MAX_PAGE_SIZE＝SwExtractAppService.java:106、夹逼 :531-544）"
               " → 实际 %s" % len(api_m02.items_of(body)))
        expect(data.get("count") == total,
               "data.count 与 c01 相同＝库侧同条件 count(*)（基准＝SQL 读数，锚 SwQuotaItem_SqlMap.xml:229-232）"
               " → 实际 %s vs 库内 %s" % (data.get("count"), total))

    elif case["no"] == "m02-s04-c05":
        # c05：设计口径＝pageSize=0 被归一为 20，不得断成 code="1" 或 5xx
        status, body = _load(api, projectId=pid, pageOffset=1, pageSize=0)
        data = api_m02.data_of(body) or {}
        expect(status == 200 and api_m02.code_of(body) == "0",
               'pageSize=0 归一而非报错（基准＝归一口径 SwExtractAppService.java:531-544；禁断 code="1"／5xx）'
               " → 实际 HTTP=%s code=%s msg=%s"
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(len(api_m02.items_of(body)) <= PAGE,
               "len(items) ≤ 20——pageSize<1 归一为 20（基准＝契约常量 SwExtractAppService.java:103、归一 :531-544）"
               " → 实际 %s" % len(api_m02.items_of(body)))
        expect(data.get("count") == total,
               "data.count 与 c01 相同＝库侧同条件 count(*)（基准＝SQL 读数，锚 SwQuotaItem_SqlMap.xml:229-232）"
               " → 实际 %s vs 库内 %s" % (data.get("count"), total))

    elif case["no"] == "m02-s04-c06":
        # c06：设计口径＝pageSize=101 夹到上限 100，不透传 101 给 LIMIT
        status, body = _load(api, projectId=pid, pageOffset=1, pageSize=101)
        data = api_m02.data_of(body) or {}
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               'pageSize=101 应夹逼而非报错（基准＝归一口径 SwExtractAppService.java:531-544）'
               " → 实际 HTTP=%s code=%s" % (status, api_m02.code_of(body)))
        expect(len(items) <= api_m02.MAX_PAGE_SIZE,
               "len(items) ≤ 100——101 夹到 MAX_PAGE_SIZE（基准＝契约常量 SwExtractAppService.java:106；"
               "LIMIT 拼接锚 SwQuotaItem_SqlMap.xml:13-19） → 实际 %s" % len(items))
        expect(data.get("count") == total,
               "data.count 与 c01 相同＝库侧同条件 count(*)（基准＝SQL 读数，锚 SwQuotaItem_SqlMap.xml:229-232）"
               " → 实际 %s vs 库内 %s" % (data.get("count"), total))

    elif case["no"] == "m02-s04-c07":
        # c07：设计口径＝白名单外排序字段 → code="1"＋逐字文案，业务层/Mapper 不被调用（不进 ${} 拼接）
        status, body = _load(api, projectId=pid, sortName=api_m02.BAD_SORT_FIELD, sortOrder="asc")
        expect(status == 200 and api_m02.code_of(body) == "1",
               '排序字段违例＝业务失败包络而非 HTTP 错误（基准＝契约表 §m02 err_impl；禁断 403/500）'
               ' → 实际 HTTP=%s code=%s' % (status, api_m02.code_of(body)))
        expect(api_m02.msg_of(body) == api_m02.ERR_SORT_FIELD_PREFIX + api_m02.BAD_SORT_FIELD,
               "msg 逐字＝「不支持的排序字段: xyzNotAField」含冒号与空格（基准＝契约表 §m02 err_impl 逐字镜像；"
               "文案锚 SortParamSanitizer.java:103、调用点 SwQuotaController.java:102） → 实际 msg=%s"
               % (api_m02.msg_of(body),))
        expect(api_m02.data_of(body) is None,
               "白名单拒绝时业务层与 Mapper 均不被调用、不退化默认页（基准＝接口测试设计 m02-s04-c07，"
               "正证 SwQuotaControllerTest.java:105-115） → 实际 data=%s" % (api_m02.data_of(body),))

    elif case["no"] == "m02-s04-c08":
        # c08：设计口径＝sortOrder 非法 → code="1"＋逐字文案；desc/DESC/带空格 desc 经 trim 归一后放行
        status, body = _load(api, projectId=pid, sortName="rowNo", sortOrder=api_m02.BAD_SORT_ORDER)
        expect(status == 200 and api_m02.code_of(body) == "1",
               '排序方向违例 → HTTP 200＋code="1"（基准＝契约表 §m02 err_impl；禁断 403/500）'
               " → 实际 HTTP=%s code=%s" % (status, api_m02.code_of(body)))
        expect(api_m02.msg_of(body) == api_m02.ERR_SORT_ORDER_PREFIX + api_m02.BAD_SORT_ORDER,
               "msg 逐字＝「排序方向仅支持 asc / desc: ascending」含空格与斜杠（基准＝契约表 §m02 err_impl；"
               "文案锚 SortParamSanitizer.java:88-94） → 实际 msg=%s" % (api_m02.msg_of(body),))
        # 同条设计口径的放行侧：两侧带空格的 desc 经 trim＋小写回写后应正常出数（只读查询，无落库面）
        _, ok_body = _load(api, projectId=pid, sortName="rowNo", sortOrder=" DESC ")
        expect(api_m02.code_of(ok_body) == "0",
               'sortOrder=" DESC " 经 trim 后统一小写回写并放行（基准＝SortParamSanitizer.java:88-94）'
               " → 实际 code=%s msg=%s" % (api_m02.code_of(ok_body), api_m02.msg_of(ok_body)))
        expect((api_m02.data_of(ok_body) or {}).get("count") == total,
               "放行形态的 count 仍＝库侧同条件 count(*)（基准＝SQL 读数，锚 SwQuotaItem_SqlMap.xml:229-232）"
               " → 实际 %s vs 库内 %s" % ((api_m02.data_of(ok_body) or {}).get("count"), total))

    elif case["no"] == "m02-s04-c09":
        # c09：设计口径＝不发送请求体（空 body，非 {}）→ Spring 绑定阶段 HTTP 400，业务层未被调用
        status, body, text = api.post_raw(api_m02.path(API_ID), "")
        rows_now = db_m02.quota_count(db, pid)
        expect(status == 400,
               "空请求体在 Spring 参数绑定阶段失败＝HTTP 400（基准＝接口测试设计 m02-s04-c09；"
               "@RequestBody 未设 required=false＝SwQuotaController.java:99） → 实际 HTTP=%s 响应体前 120 字=%s"
               % (status, (text or "")[:120]))
        expect(body is None or api_m02.code_of(body) != "0",
               "响应体不是成功包络（红线①：HTTP 层用例必须带内容核对） → 实际 body=%s" % (body,))
        expect(rows_now == total,
               "业务层未被调用＝该工程 t_sw_quota_item 行数不变（基准＝调用前 db_m02 count(*) 读数，"
               "锚 SwQuotaItem_SqlMap.xml:229-232；AppService 兜底 HTTP 侧触发不到＝:469）"
               " → 实际 %s vs 调用前 %s" % (rows_now, total))

    elif case["no"] == "m02-s04-c10":
        # c10：设计口径＝缺 bwTicket → HTTP 401；本接口无接口级权限注解＝禁断 403
        status, body = _load(anon_api, projectId=pid, pageOffset=1, pageSize=PAGE)
        expect(status == 401,
               "缺 bwTicket 应 HTTP 401 未登录（基准＝接口测试设计 m02-s04-c10；bwTicket 缺失/过期口径"
               "＝web/src/utils/request.js:94；无接口级权限注解＝禁断 403，锚 SwQuotaController.java:94-98）"
               " → 实际 HTTP=%s" % status)
        expect(api_m02.data_of(body) is None,
               "未登录响应无业务 data（红线①：HTTP 层用例必须带内容核对） → 实际 code=%s data=%s"
               % (api_m02.code_of(body), api_m02.data_of(body)))

    elif case["no"] == "m02-s04-c11":
        # c11：设计口径＝sourceTable 等值过滤，count 对库侧同条件行数
        base = db_m02.quota_count_by_source(db, pid, api_m02.SOURCE_TABLE_A)
        status, body = _load(api, projectId=pid, sourceTable=api_m02.SOURCE_TABLE_A)
        data = api_m02.data_of(body) or {}
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '域内等值筛选应 HTTP 200＋code="0"（基准＝契约表 sourceTable 行） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(body)))
        expect(all(x.get("sourceTable") == api_m02.SOURCE_TABLE_A for x in items),
               "items 每行 sourceTable＝TABLE_3A（基准＝等值条件 SQL 段 SwQuotaItem_SqlMap.xml:75-77）"
               " → 实际取值域 %s" % sorted({x.get("sourceTable") for x in items}, key=str))
        expect(data.get("count") == base,
               "data.count＝库侧同条件行数（基准＝SQL count(*) where source_table='TABLE_3A'，"
               "条件段锚 SwQuotaItem_SqlMap.xml:75-77；BR-001 取数范围） → 实际 %s vs 库内 %s"
               % (data.get("count"), base))
        expect(len(items) == min(PAGE, base),
               "len(items)＝min(20, 同条件行数)（基准＝契约常量 :103＋db_m02 同条件 SQL 读数）"
               " → 实际 %s vs 期望 %s" % (len(items), min(PAGE, base)))

    elif case["no"] == "m02-s04-c12":
        # c12：设计口径＝quotaCode 精确等值（非模糊），同编码可多行并存（本表无唯一键，表结构.md §m02）
        base = db_m02.quota_count_by_code(db, pid, quota_code)
        status, body = _load(api, projectId=pid, quotaCode=quota_code)
        data = api_m02.data_of(body) or {}
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '在册编码等值筛选应 code="0"（基准＝契约表 quotaCode 行） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(body)))
        expect(all(x.get("quotaCode") == quota_code for x in items),
               "items 每行 quotaCode 逐字等于入参＝精确等值非模糊（基准＝BR-003；等值条件 SQL 段锚 "
               "SwQuotaItem_SqlMap.xml:78-80） → 实际取值域 %s"
               % sorted({x.get("quotaCode") for x in items}, key=str))
        expect(data.get("count") == base,
               "data.count＝库侧同编码行数（基准＝SQL count(*) where quota_code=夹具取样值，"
               "条件段锚 SwQuotaItem_SqlMap.xml:78-80） → 实际 %s vs 库内 %s" % (data.get("count"), base))
        expect(base >= 1,
               "在册编码行数 ≥1 且同编码可多行并存（基准＝表结构.md §m02 本表无唯一键；编码取夹具 "
               "quota_code＝db_m02.quota_code_one 取样，禁写死业务实值） → 库内 %s 行" % base)

    elif case["no"] == "m02-s04-c13":
        # c13：设计口径＝itemName 模糊 like concat('%',#{itemName},'%')，count 对库侧 LIKE 同条件行数
        base = db_m02.quota_count_by_item_like(db, pid, item_keyword)
        status, body = _load(api, projectId=pid, itemName=item_keyword)
        data = api_m02.data_of(body) or {}
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '模糊筛选应 code="0"（基准＝契约表 itemName 行「无校验」） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(body)))
        expect(all(item_keyword in (x.get("itemName") or "") for x in items),
               "items 每行 itemName 均包含入参子串（基准＝like concat('%',#{itemName},'%') 语义，"
               "条件段锚 SwQuotaItem_SqlMap.xml:81-83） → 未命中样例 %s"
               % [x.get("itemName") for x in items if item_keyword not in (x.get("itemName") or "")][:3])
        expect(data.get("count") == base,
               "data.count＝库侧 LIKE 同条件行数（基准＝SQL count(*) where item_name like concat，"
               "条件段锚 SwQuotaItem_SqlMap.xml:81-83） → 实际 %s vs 库内 %s" % (data.get("count"), base))

    elif case["no"] == "m02-s04-c14":
        # c14：设计口径＝字典域外取值不报错（后端不校验枚举），条件透传只查不到数据；禁断 code="1"／5xx
        base_out = db_m02.quota_count_by_source(db, pid, api_m02.SOURCE_TABLE_OUT)
        status, body = _load(api, projectId=pid, sourceTable=api_m02.SOURCE_TABLE_OUT)
        expect(status == 200 and api_m02.code_of(body) == "0",
               '域外 sourceTable＝TABLE_9Z 应 HTTP 200＋code="0"（基准＝契约表 sourceTable 行「码表外值 count=0」；'
               '禁断 code="1"／5xx，锚 SwQuotaItem.java:41） → 实际 HTTP=%s code=%s msg=%s'
               % (status, api_m02.code_of(body), api_m02.msg_of(body)))
        expect(api_m02.count_of(body) == base_out == 0,
               "data.count＝库侧同条件行数且为 0（基准＝SQL count(*) where source_table='TABLE_9Z'，"
               "条件段锚 SwQuotaItem_SqlMap.xml:75-77；域外＝码表 SW_QUOTA_SOURCE 之外＝docs/sql/02-dict.sql:83-84）"
               " → 实际 %s vs 库内 %s" % (api_m02.count_of(body), base_out))
        expect(api_m02.items_of(body) == [],
               "items 为空数组（基准＝接口测试设计 m02-s04-c14；PageResp 键面＝api_m02.PAGE_KEYS）"
               " → 实际 %s 条" % len(api_m02.items_of(body)))

    else:  # m02-s04-c15
        # c15：设计口径＝rowNo 等值过滤（响应面不回显 rowNo，只与库侧同条件行数对账；行号取夹具真值）
        base = db_m02.quota_count_by_row_no(db, pid, row_no)
        status, body = _load(api, projectId=pid, rowNo=row_no)
        data = api_m02.data_of(body) or {}
        items = api_m02.items_of(body)
        expect(status == 200 and api_m02.code_of(body) == "0",
               'rowNo 等值筛选应 code="0"（基准＝契约表 rowNo 行） → 实际 HTTP=%s code=%s'
               % (status, api_m02.code_of(body)))
        expect(data.get("count") == base,
               "data.count＝库侧 row_no 等值行数（基准＝SQL count(*) where row_no=夹具取样值，"
               "条件段锚 SwQuotaItem_SqlMap.xml:84-86） → 实际 %s vs 库内 %s" % (data.get("count"), base))
        expect(all("rowNo" not in x for x in items),
               "items 元素无 rowNo 键（基准＝QuotaItemVO 键面止于 dataIssue＝QuotaItemVO.java:50，"
               "api_m02.QUOTA_VO_ABSENT_KEYS 含 rowNo） → 首行键面 %s"
               % (sorted(items[0].keys()) if items else "-"))
