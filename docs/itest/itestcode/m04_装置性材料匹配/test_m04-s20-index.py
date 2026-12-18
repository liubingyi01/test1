# -*- coding: utf-8 -*-
"""m04-s20 价格库页初始化的空字典装配（API-m04-20 `POST /material/price/index.do`）。

设计页＝`docs/itest/itestcases/m04_装置性材料匹配/m04-s20-index.html`
数据源＝`docs/itest/itestcases/_gen/m04.json#m04-s20`（用例参数逐行镜像其 cases[]）
预期口径＝契约表 API-m04-20 行（`docs/itest/上游材料/字段级参数契约表.md:981-992`）：
`request` 可空（`@RequestBody(required=false)`，`SwMaterialPriceRefController.java:192`）且本仓完全忽略——
方法体不引用 request、不调 super.index（与 API-m04-09 形状同源但实现不同源，:190-197）；
`data` 只有键 `dicItems` 且恒为空数组（:193-196；事务层 getDics 同为空列表，
`SwMaterialPriceRefAppService.java:103`；原因＝本页三个筛选字段均为文本输入，javadoc :183-185）；
本仓无失败分支（方法体恒定 BwResult.success，:196），非法 JSON→HTTP 400 由框架请求编码层处理（契约 err 行）。

本接口不查业务表＝无库内前置、无还原（读侧差异见设计前置：与 m04-s13 不同，本接口字典由本仓直接构造为空集合）。
"""
import pytest

from common.expect import expect

pytestmark = pytest.mark.m04
READ_ONLY = True  # 纯只读查询脚本（红线②申报：本文件无写动作、不与库交互）

PATH = "/material/price/index.do"

EXPECT_HTTP_OK = 200            # 契约表 §〇：成功包络 HTTP 200＋code="0"
EXPECT_HTTP_BAD_BODY = 400      # 契约 API-m04-20：非法 JSON 由框架请求编码层处理，不进业务码
EXPECT_DIC_KEYS = ["dicItems"]  # data 只有一个键 dicItems（SwMaterialPriceRefController.java:193-196）
EXPECT_EMPTY_DICS = []          # 字典恒为空数组（筛选字段均为文本输入，:183-185；getDics 同源 SwMaterialPriceRefAppService.java:103）

# 镜像 _gen/m04.json#m04-s20 cases[]：2 行＝2 条用例，request JSON 文本照抄（c2 违例点「格式」＝坏 JSON）
CASES = [
    ("c1", '{"categoryL1":"大类A"}', "ignore"),
    ("c2", '{"categoryL1":', "badjson"),
]


@pytest.mark.parametrize("case_no, body_text, form", CASES, ids=[c[0] for c in CASES])
def test_m04_s20_price_index_dics(api, case_no, body_text, form):
    """c1 入参被忽略→dicItems=[] 且与 body={} 逐字相同；c2 坏 JSON→HTTP 400。"""
    status, resp, _text = api.post_raw(PATH, body_text)
    if form == "badjson":
        expect(status == EXPECT_HTTP_BAD_BODY
               and not (isinstance(resp, dict) and str(resp.get("code")) == "0"),
               f"m04-s20-{case_no}：坏 JSON 由框架请求编码层拒"
               "（HTTP 400、不存在 code=\"1\" 业务分支，方法体恒定 success，"
               f"SwMaterialPriceRefController.java:196）（接口测试设计 m04-s20-{case_no} 预期）"
               f"→ 实际 HTTP={status} body={resp}")
        return
    # c1：带筛选字段与 body={} 各调一次——方法体不引用 request，两次响应必须逐字相同
    status0, resp0, _text0 = api.post_raw(PATH, "{}")
    data = (resp or {}).get("data")
    data0 = (resp0 or {}).get("data")
    expect(status == EXPECT_HTTP_OK and status0 == EXPECT_HTTP_OK
           and str((resp or {}).get("code")) == "0" and str((resp0 or {}).get("code")) == "0",
           f"m04-s20-c1：带筛选字段与空 body 两次调用均 HTTP 200＋code=\"0\"（本仓无失败分支）"
           f"（接口测试设计 m04-s20-c1 预期）→ 实际 HTTP={status}/{status0}"
           f" code={(resp or {}).get('code')}/{(resp0 or {}).get('code')}")
    expect(isinstance(data, dict) and sorted(data.keys()) == EXPECT_DIC_KEYS
           and data.get("dicItems") == EXPECT_EMPTY_DICS,
           f"m04-s20-c1：data 只有一个键 dicItems 且值为空数组 []（SwMaterialPriceRefController.java:193-196）"
           f"（接口测试设计 m04-s20-c1 预期）→ 实际 data={data}")
    expect(data == data0,
           f"m04-s20-c1：dicItems 与 body={{}} 时逐字相同（方法体不引用 request，入参被完全忽略，"
           f"SwMaterialPriceRefController.java:192-196）（接口测试设计 m04-s20-c1 预期）"
           f"→ 实际 data={data} body空时 data={data0}")
