package com.bw.test.material.controller;

import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.core.dto.IdsReq;
import com.bw.framework.dto.BwResult;
import com.bw.test.material.txn.SwMaterialAppService;
import com.bw.test.material.txn.SwMaterialPriceRefAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwMaterialPriceRefController} 单元测试（R1-4，响应 G3 第 1 轮打回 B-4）。
 *
 * <p><b>为什么补本类</b>：G3 判定本 Controller 直注 biz Service 并传参给 AppService
 * 违反 A1 分层边界；整改后「Controller 只调 AppService 单一入口」与
 * 「六个继承写端点只读拒绝（BR-009）」这两项契约此前均无测试锚定
 * （写端点治理形态是全仓正例，必须锁死防回归），故随整改补齐。</p>
 *
 * <p><b>覆盖点</b>：{@code load} 委托单一入口 {@code loadPrices(request)}（不再传入
 * biz Service）、非法排序参数在入口前被拦下、业务异常转失败态不抛 500、
 * 六个写端点逐一返回统一只读拒绝态、{@code index} 返回空 {@code dicItems} 的
 * 框架形态、{@code getBaseAppService} 装配只读 AppService。</p>
 *
 * @author 开发工程师
 */
public class SwMaterialPriceRefControllerTest {

    /** 材料匹配应用服务替身（价格库分页投影的单一入口）。 */
    @Mock
    private SwMaterialAppService swMaterialAppService;

    /** 价格库只读应用服务替身（仅验证框架装配指向）。 */
    @Mock
    private SwMaterialPriceRefAppService swMaterialPriceRefAppService;

    /** 排序参数净化器：真实实现（纯规则）。 */
    @Spy
    private SortParamSanitizer sortParamSanitizer = new SortParamSanitizer();

    /** 被测对象。 */
    @InjectMocks
    private SwMaterialPriceRefController controller;

    /**
     * 初始化 Mockito 注解。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    /**
     * A1 单一入口契约：合法查询只调 {@code swMaterialAppService.loadPrices(request)}，
     * 请求对象原样透传（Controller 已无 biz Service 可传）。
     */
    @Test
    public void shouldDelegateLoadToAppServiceSingleEntry() {
        SwMaterialPriceRef query = new SwMaterialPriceRef();
        query.setCategoryL1("变压器");
        when(swMaterialAppService.loadPrices(any(SwMaterialPriceRef.class)))
                .thenReturn(new com.bw.core.dto.PageResp<com.bw.test.material.dto.MaterialPriceVO>());

        BwResult result = controller.load(query);

        assertEquals("合法查询应为成功态", BwResult.SUCCESS, result.getCode());
        verify(swMaterialAppService).loadPrices(query);
    }

    /**
     * 安全边界：非法排序参数必须在入口被净化器拦下，
     * <b>不得</b>把原始 {@code ${}} 拼接值透传到 AppService / Mapper。
     */
    @Test
    public void shouldSanitizeSortParamsBeforeLoad() {
        SwMaterialPriceRef query = new SwMaterialPriceRef();
        query.setSortName("evil; drop table t_sw_material_price_ref");
        query.setSortOrder("asc");

        BwResult result = controller.load(query);

        assertNotEquals("非法排序参数应为失败态", BwResult.SUCCESS, result.getCode());
        verify(swMaterialAppService, never()).loadPrices(any());
    }

    /**
     * 失败态口径：AppService 抛出的业务 / 参数异常转 {@code BwResult.fail}，
     * 异常信息逐字透出，<b>不抛 500</b>（与 S1/S2 同口径）。
     */
    @Test
    public void shouldConvertBusinessFailureToFailResult() {
        when(swMaterialAppService.loadPrices(any()))
                .thenThrow(new IllegalStateException("价格库不可用"));

        BwResult result = controller.load(new SwMaterialPriceRef());

        assertNotEquals("应为失败态", BwResult.SUCCESS, result.getCode());
        assertEquals("失败原因应逐字透出", "价格库不可用", result.getMsg());
    }

    /**
     * BR-009 只读治理（全仓正例，锁死防回归）：六个继承写端点
     * {@code add/save/delete/deleteBatch/edit/update} 全部返回统一只读拒绝态。
     */
    @Test
    public void shouldRejectAllInheritedWriteEndpoints() {
        String expected = "设备材料价格库为只读引用，本系统不向两库写入";
        BwResult[] rejected = new BwResult[]{
                controller.add(new SwMaterialPriceRef()),
                controller.save(new SwMaterialPriceRef()),
                controller.delete(new SwMaterialPriceRef()),
                controller.deleteBatch(new IdsReq()),
                controller.edit(new SwMaterialPriceRef()),
                controller.update(new SwMaterialPriceRef()),
        };
        String[] names = new String[]{"add", "save", "delete", "deleteBatch", "edit", "update"};
        for (int i = 0; i < rejected.length; i++) {
            assertNotEquals(names[i] + " 应为失败态", BwResult.SUCCESS, rejected[i].getCode());
            assertEquals(names[i] + " 拒绝文案应逐字一致", expected, rejected[i].getMsg());
        }
    }

    /**
     * 框架形态：{@code index} 返回与 {@code buildIndexMain} 对齐的结构，
     * {@code dicItems} 为空数组（价格页三个筛选字段均为文本输入，设计 §6.2）。
     */
    @Test
    public void shouldReturnEmptyDicItemsOnIndex() {
        BwResult result = controller.index(null);

        assertEquals("初始化应为成功态", BwResult.SUCCESS, result.getCode());
        assertNotNull("返回体不得为 null", result.getData());
        @SuppressWarnings("unchecked")
        java.util.Map<String, Object> modelMap = (java.util.Map<String, Object>) result.getData();
        assertTrue("dicItems 应为空集合",
                ((java.util.List<Object>) modelMap.get("dicItems")).isEmpty());
    }

    /**
     * 框架装配：{@code getBaseAppService} 必须返回只读 AppService 实例，
     * 保证框架装配链路不因整改而断裂（写操作兜底拒绝的另一道防线）。
     */
    @Test
    public void shouldWireReadOnlyAppServiceForFramework() {
        assertSame("应装配价格库只读 AppService",
                swMaterialPriceRefAppService, controller.getBaseAppService());
    }
}
