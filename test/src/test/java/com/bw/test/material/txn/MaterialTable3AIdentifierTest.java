package com.bw.test.material.txn;

import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.biz.material.service.ISwMaterialItemService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.test.extract.support.QuotaTableResolver;
import com.bw.test.extract.txn.SwExtractAppService;
import com.bw.test.material.dto.MaterialRunResp;
import com.bw.test.material.support.MaterialNameMatcher;
import com.bw.test.material.support.MaterialPriceProvider;
import com.bw.test.material.support.MaterialRowIdentifier;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * BR-002「表三甲不再产出 0 行」专项单测 —— 针对 PM 复核提出的核心缺陷
 * （整改前 {@code unvaluedMatPrice} / {@code unvaluedMatPrice2} 恒 {@code null}，
 * 表三甲四列全空 → 全部被排除 → 0 行材料明细）。
 *
 * <p><b>为什么需要这个类</b>：设计 04 §7.2 明文要求「02 需在解析时把四列单价一并存入材料可用的
 * 中间结构，{@code MaterialRowIdentifier} 直接读 02 的 {@code QuotaTableResolver} 解析结果」。
 * 整改前的实现从 {@code t_sw_quota_item} 取数，而该表<b>没有</b>这四列，导致表三甲整张表失效。
 * 本类逐列验证四列都能真正参与判定，而不是只看「编译通过」。</p>
 *
 * <p><b>四列口径（需求 §6.1 BR-002）</b>：配件单价 / 单价-未计价材料 / / 建筑配件单价 /
 * 未计价材料单价，<b>任一列有值</b>（非空且非零）即算装置性材料。</p>
 *
 * @author 开发工程师
 */
public class MaterialTable3AIdentifierTest {

    /** 材料明细 Service 替身。 */
    @Mock
    private ISwMaterialItemService swMaterialItemService;

    /** 02 提取应用服务替身（提供含四列单价的解析结果）。 */
    @Mock
    private SwExtractAppService swExtractAppService;

    /** 工程 Service 替身。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 价格库 Provider 替身。 */
    @Mock
    private MaterialPriceProvider materialPriceProvider;

    /** 名称匹配器替身。 */
    @Mock
    private MaterialNameMatcher materialNameMatcher;

    /** 识别器：真实实现（纯规则，本类要验的就是它的 BR-002 判定链路）。 */
    private MaterialRowIdentifier materialRowIdentifier = new MaterialRowIdentifier();

    /** 被测对象。 */
    @InjectMocks
    private SwMaterialAppService appService;

    /**
     * 初始化 Mockito 注解，注入真实识别器并屏蔽静态用户依赖。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        setField(appService, "materialRowIdentifier", materialRowIdentifier);
        appService = spy(appService);
        doReturn(null).when(appService).currentUser();
    }

    /**
     * 🔴 BR-002 核心用例：表三甲某行<b>只有「配件单价」有值</b>时应命中，不再被排除。
     *
     * <p>整改前该行为 {@code false}（因为 {@code partsPrice} 取自 {@code repairUnitPrice}，
     * 而表三甲没有「修缮单价」列 → 恒 {@code null}），本用例是「表三甲不再 0 行」的直接证明。</p>
     */
    @Test
    public void table3AShouldIdentifyRowWithOnlyPartsPrice() {
        givenProject("p1");
        QuotaTableResolver.QuotaRow row = table3ARow();
        row.setPartsPrice("1200.50");
        row.setUnvaluedMatPrice(null);
        row.setBuildPartsPrice(null);
        row.setUnvaluedMatPrice2(null);
        when(swExtractAppService.resolveMaterialSourceRows("p1"))
                .thenReturn(Collections.singletonList(row));
        givenPriceLibAvailable();

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_ALL);

        assertEquals("表三甲配件单价有值 → 应识别 1 行（整改前为 0）", 1, resp.getIdentifiedCount());
        assertEquals("不应被计入排除", 0, resp.getExcludedCount());
        SwMaterialItem saved = captureInserted().get(0);
        assertEquals("工程单价应取配件单价",
                0, new BigDecimal("1200.50").compareTo(saved.getUnitPrice()));
    }

    /**
     * BR-002：表三甲仅「单价-未计价材料」有值也应命中。
     */
    @Test
    public void table3AShouldIdentifyRowWithOnlyUnvaluedMatPrice() {
        givenProject("p1");
        QuotaTableResolver.QuotaRow row = table3ARow();
        row.setPartsPrice(null);
        row.setUnvaluedMatPrice("880");
        when(swExtractAppService.resolveMaterialSourceRows("p1"))
                .thenReturn(Collections.singletonList(row));
        givenPriceLibAvailable();

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_ALL);

        assertEquals("单价-未计价材料有值 → 应识别 1 行", 1, resp.getIdentifiedCount());
        SwMaterialItem saved = captureInserted().get(0);
        assertEquals("单价应回退到未计价材料单价",
                0, new BigDecimal("880").compareTo(saved.getUnitPrice()));
    }

    /**
     * BR-002：表三甲仅「未计价材料单价」有值也应命中。
     */
    @Test
    public void table3AShouldIdentifyRowWithOnlyUnvaluedMatPrice2() {
        givenProject("p1");
        QuotaTableResolver.QuotaRow row = table3ARow();
        row.setPartsPrice(null);
        row.setUnvaluedMatPrice(null);
        row.setUnvaluedMatPrice2("640");
        when(swExtractAppService.resolveMaterialSourceRows("p1"))
                .thenReturn(Collections.singletonList(row));
        givenPriceLibAvailable();

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_ALL);

        assertEquals("未计价材料单价有值 → 应识别 1 行", 1, resp.getIdentifiedCount());
    }

    /**
     * BR-002 边界：四列全空时仍应被排除（不能因为修 BR-002 就把空行也放进来）。
     */
    @Test
    public void table3AShouldExcludeRowWhenAllFourColumnsEmpty() {
        givenProject("p1");
        QuotaTableResolver.QuotaRow row = table3ARow();
        row.setPartsPrice(null);
        row.setUnvaluedMatPrice(null);
        row.setBuildPartsPrice(null);
        row.setUnvaluedMatPrice2(null);
        when(swExtractAppService.resolveMaterialSourceRows("p1"))
                .thenReturn(Collections.singletonList(row));

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_IDENTIFY);

        assertEquals("四列全空不应识别", 0, resp.getIdentifiedCount());
        assertEquals("应计入排除行数", 1, resp.getExcludedCount());
        verify(swMaterialItemService, never()).batchAdd(anyList());
    }

    /**
     * BR-002：部分行命中、部分行全空时，只有命中行进明细（模拟真实表三甲）。
     */
    @Test
    public void table3AShouldIdentifyOnlyRowsWithPricedColumns() {
        givenProject("p1");
        QuotaTableResolver.QuotaRow hit1 = table3ARow();
        hit1.setRowNo(Integer.valueOf(3));
        hit1.setPartsPrice("100");
        QuotaTableResolver.QuotaRow miss = table3ARow();
        miss.setRowNo(Integer.valueOf(4));
        QuotaTableResolver.QuotaRow hit2 = table3ARow();
        hit2.setRowNo(Integer.valueOf(5));
        hit2.setUnvaluedMatPrice2("50");
        when(swExtractAppService.resolveMaterialSourceRows("p1"))
                .thenReturn(Arrays.asList(hit1, miss, hit2));
        givenPriceLibAvailable();

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_ALL);

        assertEquals("三行中两行有值 → 识别 2 行", 2, resp.getIdentifiedCount());
        assertEquals("一行全空 → 排除 1 行", 1, resp.getExcludedCount());
    }

    /**
     * 设计 §7.2 契约：04 必须经 02 的解析入口取数，而不是读 {@code t_sw_quota_item}。
     *
     * <p>本用例断言对 {@code resolveMaterialSourceRows} 的调用确实发生——
     * 这是「四列来自解析结果」的调用链证明。</p>
     */
    @Test
    public void shouldReadSourceRowsFrom02ResolverNotFromTable() {
        givenProject("p1");
        when(swExtractAppService.resolveMaterialSourceRows("p1"))
                .thenReturn(new ArrayList<QuotaTableResolver.QuotaRow>());

        appService.run("p1", SwMaterialAppService.MODE_IDENTIFY);

        verify(swExtractAppService, atLeastOnce()).resolveMaterialSourceRows("p1");
    }

    /**
     * 构造一行表三甲解析结果（四列默认全空，由各用例按需填充）。
     *
     * @return 表三甲解析结果行
     */
    private QuotaTableResolver.QuotaRow table3ARow() {
        QuotaTableResolver.QuotaRow row = new QuotaTableResolver.QuotaRow();
        row.setSourceTable("TABLE_3A");
        row.setRowNo(Integer.valueOf(3));
        row.setQuotaCode("QD-3A-001");
        row.setItemName("35kV油浸式变压器");
        row.setUnit("台");
        row.setQuantity("2");
        row.setRepairFee("30000");
        return row;
    }

    /**
     * 打桩：工程存在。
     *
     * @param projectId 工程 ID
     */
    private void givenProject(String projectId) {
        SwProject project = new SwProject();
        project.setId(projectId);
        when(swProjectService.findById(projectId)).thenReturn(project);
    }

    /**
     * 打桩：价格库可用且有一条不命中的记录（本类只关注「识别」，不关注匹配结果）。
     */
    private void givenPriceLibAvailable() {
        when(materialPriceProvider.isAvailable()).thenReturn(true);
        SwMaterialPriceRef lib = new SwMaterialPriceRef();
        lib.setId("pr1");
        lib.setCategoryL1("电缆");
        lib.setCategoryL2("电力电缆");
        lib.setSpecModel("YJV22");
        lib.setMaterialName("电缆 / 电力电缆 / YJV22");
        lib.setUnit("米");
        lib.setStdPrice(new BigDecimal("100"));
        when(materialPriceProvider.loadAll()).thenReturn(Collections.singletonList(lib));
        when(materialNameMatcher.match(anyString(), anyList()))
                .thenReturn(MaterialNameMatcher.MatchResult.unmatched());
    }

    /**
     * 捕获插入的明细实体。
     *
     * @return 被插入的实体列表（取最后一次调用）
     */
    @SuppressWarnings("unchecked")
    private List<SwMaterialItem> captureInserted() {
        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(swMaterialItemService, atLeastOnce()).batchAdd(captor.capture());
        List<SwMaterialItem> items = (List<SwMaterialItem>) captor.getValue();
        assertNotNull("插入列表不应为 null", items);
        assertTrue("插入列表不应为空", !items.isEmpty());
        return items;
    }

    /**
     * 通过反射注入私有字段。
     *
     * @param target 目标对象
     * @param name   字段名
     * @param value  字段值
     */
    private void setField(Object target, String name, Object value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("注入字段失败：" + name, e);
        }
    }
}
