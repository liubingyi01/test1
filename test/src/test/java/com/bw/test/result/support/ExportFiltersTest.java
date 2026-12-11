package com.bw.test.result.support;

import com.bw.biz.result.dto.CompareQueryParam;
import com.bw.biz.result.dto.MaterialQueryParam;
import com.bw.test.result.dto.ExportBatchRequest;
import com.bw.test.result.dto.ExportOneRequest;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ExportFilters} 单元测试，覆盖设计 06 BR-009「筛选态可复现」：导出的行必须与页面所见一致。
 *
 * <p><b>覆盖点</b>：批量请求的三个 filter 字段映射（命中维度按顿号拆成 {@code List}，供 Mapper 拼 OR LIKE）；
 * 单工程请求额外带 {@code matchStatus}；{@code splitDimensions} 对 null / 空白 / 单值 / 多值 /
 * 含空白元素 / 重复值 / 中英文分隔符的结果；空白条件视为未填（{@code isEmpty} 为真，走全量查询而非按空串过滤）；
 * {@code compareParam} / {@code materialParam} 的 {@code projectId}、行偏移、分块行数
 * （{@code EXPORT_CHUNK_SIZE}）与筛选条件传递正确，且带筛选时不分页参数不丢；
 * {@code describe} 在无筛选时返回 {@code null}（导出器据此不写第二行），有筛选时按
 * 「筛选条件：差异标记=…；命中维度=…；造价文件类型=…；匹配状态=…」逐字拼出中文文案。</p>
 *
 * <p><b>测试替身策略</b>：{@link ExportDictTexts} 是依赖框架字典服务的 {@code @Component} 具体类，
 * 用 {@code Mockito.mock} 造替身并打桩可控中文文案，从而只验证<b>拼接口径</b>本身
 * （字典服务在测试环境未注册，真跑会走降级分支拿不到中文）；其余全部使用真实实现。</p>
 *
 * @author 开发工程师
 */
public class ExportFiltersTest {

    /** 字典翻译替身。 */
    private ExportDictTexts dictTexts;

    /** 空列表常量，用于构造「未填命中维度」。 */
    private List<String> noDimension;

    /**
     * 初始化替身。
     */
    @Before
    public void setUp() {
        dictTexts = mock(ExportDictTexts.class);
        noDimension = new ArrayList<String>();
    }

    // ==================== from：请求 DTO → 筛选载体 ====================

    /**
     * 批量导出请求的三个筛选条件全部映射进来，其中命中维度串按顿号拆成列表；
     * 批量请求没有材料匹配状态字段，故 {@code matchStatus} 为 {@code null}。
     */
    @Test
    public void shouldMapFiltersFromBatchRequest() {
        ExportBatchRequest req = new ExportBatchRequest();
        req.setExportScope(ExportBatchRequest.SCOPE_FILTERED);
        req.setFilterThresholdFlag("OVER_THRESHOLD");
        req.setFilterHitDimension("MANUAL、MATERIAL");
        req.setFilterCostFileType("SETTLEMENT");

        ExportFilters filters = ExportFilters.from(req);

        assertEquals("OVER_THRESHOLD", filters.getThresholdFlag());
        assertEquals(Arrays.asList("MANUAL", "MATERIAL"), filters.getHitDimensions());
        assertEquals("SETTLEMENT", filters.getCostFileType());
        assertNull("批量导出不带材料匹配状态", filters.getMatchStatus());
        assertFalse(filters.isEmpty());
    }

    /**
     * 单工程导出请求带材料匹配状态（作用于材料明细表），且不携带工程维度的造价文件类型。
     */
    @Test
    public void shouldMapFiltersFromOneRequestWithMatchStatus() {
        ExportOneRequest req = new ExportOneRequest();
        req.setProjectId("P1");
        req.setFilterThresholdFlag("DIFF");
        req.setFilterMatchStatus("UNMATCHED");

        ExportFilters filters = ExportFilters.from(req);

        assertEquals("DIFF", filters.getThresholdFlag());
        assertEquals("UNMATCHED", filters.getMatchStatus());
        assertNull("单工程导出不按造价文件类型过滤", filters.getCostFileType());
        assertTrue("命中维度未填时为空列表", filters.getHitDimensions().isEmpty());
    }

    /**
     * 请求未带任何筛选（页面默认态）时映射出的载体必须是「空筛选」，导出走全量口径。
     */
    @Test
    public void shouldMapEmptyFiltersFromPlainRequests() {
        assertTrue(ExportFilters.from(new ExportBatchRequest()).isEmpty());
        assertTrue(ExportFilters.from(new ExportOneRequest()).isEmpty());
    }

    // ==================== splitDimensions：多值拆分 ====================

    /**
     * null 与空白串都拆成空列表（不返回 null，调用方无需判空）。
     */
    @Test
    public void shouldSplitNullAndBlankIntoEmptyList() {
        assertTrue(ExportFilters.splitDimensions(null).isEmpty());
        assertTrue(ExportFilters.splitDimensions("   ").isEmpty());
        assertTrue(ExportFilters.splitDimensions("").isEmpty());
    }

    /**
     * 单值与顿号多值按原顺序拆出，顺序即页面勾选顺序（导出说明行需与页面一致）。
     */
    @Test
    public void shouldSplitSingleAndMultiValues() {
        assertEquals(Arrays.asList("MANUAL"), ExportFilters.splitDimensions("MANUAL"));
        assertEquals(Arrays.asList("MANUAL", "MATERIAL", "MECH_INCOME"),
                ExportFilters.splitDimensions("MANUAL、MATERIAL、MECH_INCOME"));
    }

    /**
     * 兼容用户手工输入的逗号 / 分号（含全角）与空白分隔，避免分隔符不同导致静默查不到数据。
     */
    @Test
    public void shouldSplitMixedSeparators() {
        assertEquals(Arrays.asList("A", "B", "C", "D"), ExportFilters.splitDimensions("A,B，C;D"));
        assertEquals(Arrays.asList("A", "B"), ExportFilters.splitDimensions(" A ； B\t"));
    }

    /**
     * 拆分结果去掉空白元素并去重：前端多选与「、」串里可能出现重复或空项，
     * 重复条件会让 Mapper 拼出多余的 OR LIKE。
     */
    @Test
    public void shouldSkipBlankItemsAndDeduplicate() {
        assertEquals(Arrays.asList("A", "B"), ExportFilters.splitDimensions("A、、B、 、A"));
    }

    // ==================== isEmpty：空值语义 ====================

    /**
     * 四个条件全未填（含只填空白串）时为空筛选；任一条件有值即非空。
     */
    @Test
    public void shouldJudgeEmptyByTrimmedValues() {
        assertTrue(new ExportFilters(null, noDimension, null, null).isEmpty());
        assertTrue("空白串等价于未填", new ExportFilters("  ", noDimension, "", " ").isEmpty());
        assertFalse(new ExportFilters("OVER_THRESHOLD", noDimension, null, null).isEmpty());
        assertFalse(new ExportFilters(null, Arrays.asList("MANUAL"), null, null).isEmpty());
        assertFalse(new ExportFilters(null, noDimension, "SETTLEMENT", null).isEmpty());
        assertFalse(new ExportFilters(null, noDimension, null, "MATCHED").isEmpty());
    }

    /**
     * 构造时对命中维度做防御性拷贝：请求对象后续被改动不能影响已在跑的导出任务。
     */
    @Test
    public void shouldDefensivelyCopyDimensions() {
        List<String> dims = new ArrayList<String>(Arrays.asList("MANUAL"));
        ExportFilters filters = new ExportFilters(" OVER_THRESHOLD ", dims, null, null);

        dims.add("MATERIAL");

        assertEquals(Arrays.asList("MANUAL"), filters.getHitDimensions());
        assertEquals("条件值两端空白被去掉", "OVER_THRESHOLD", filters.getThresholdFlag());
    }

    // ==================== compareParam / materialParam：查询条件构造 ====================

    /**
     * 汇总表查询条件带上工程 ID、三个筛选条件与行偏移 / 分块行数，且不写排序参数
     * （走 Mapper 的确定性默认排序，保证导出行序稳定）。
     */
    @Test
    public void shouldBuildCompareParamWithFiltersAndChunk() {
        ExportFilters filters = new ExportFilters("OVER_THRESHOLD",
                Arrays.asList("MANUAL", "MATERIAL"), "SETTLEMENT", "MATCHED");

        CompareQueryParam param = filters.compareParam("P1", 5000, ExportFilters.EXPORT_CHUNK_SIZE);

        assertEquals("P1", param.getProjectId());
        assertEquals("OVER_THRESHOLD", param.getThresholdFlag());
        assertEquals(Arrays.asList("MANUAL", "MATERIAL"), param.getHitDimensions());
        assertEquals("SETTLEMENT", param.getCostFileType());
        assertEquals(Integer.valueOf(5000), param.getBeginNum());
        assertEquals(Integer.valueOf(ExportFilters.EXPORT_CHUNK_SIZE), param.getPageSize());
        assertNull("导出不自带排序列", param.getSortName());
        assertNull("导出不自带排序方向", param.getSortOrder());
    }

    /**
     * 材料明细查询条件只带匹配状态（材料表没有差异标记 / 命中维度列），分块大小同样生效。
     */
    @Test
    public void shouldBuildMaterialParamWithMatchStatusAndChunk() {
        ExportFilters filters = new ExportFilters("OVER_THRESHOLD",
                Arrays.asList("MANUAL"), "SETTLEMENT", "UNMATCHED");

        MaterialQueryParam param = filters.materialParam("P2", 0, ExportFilters.EXPORT_CHUNK_SIZE);

        assertEquals("P2", param.getProjectId());
        assertEquals("UNMATCHED", param.getMatchStatus());
        assertNull("导出按工程取数，不带材料名称模糊词", param.getMaterialName());
        assertEquals(Integer.valueOf(0), param.getBeginNum());
        assertEquals(Integer.valueOf(ExportFilters.EXPORT_CHUNK_SIZE), param.getPageSize());
    }

    /**
     * 导出分块行数为 5000：单工程一次最多取这么多行，避免把大工程全部明细读进内存（设计 §3.3 性能口径）。
     */
    @Test
    public void shouldUseFiveThousandRowsExportChunk() {
        assertEquals(5000, ExportFilters.EXPORT_CHUNK_SIZE);
    }

    /**
     * 无筛选条件时说明行为 {@code null}，导出器据此<b>不写</b>第二行（数据仍从第 2 行开始）。
     * 替身对四个翻译入口一律返回空 / 空白串，验证「字典没翻出中文就不留空项」。
     */
    @Test
    public void shouldDescribeNothingWhenNoFilter() {
        when(dictTexts.diffFlagText(ArgumentMatchers.<String>any())).thenReturn("");
        when(dictTexts.dimensionTexts(ArgumentMatchers.<String>any())).thenReturn("   ");
        when(dictTexts.costFileTypeText(ArgumentMatchers.<String>any())).thenReturn(null);
        when(dictTexts.matchStatusText(ArgumentMatchers.<String>any())).thenReturn("");

        assertNull(new ExportFilters(null, noDimension, null, null).describe(dictTexts));
    }

    /**
     * 四项筛选齐全时按设计口径逐字拼出中文说明行（固定前缀 + 全角分号分隔 + 「=」连接）。
     */
    @Test
    public void shouldDescribeAllFiltersWithChineseTexts() {
        ExportFilters filters = new ExportFilters("OVER_THRESHOLD",
                Arrays.asList("MANUAL", "MATERIAL"), "SETTLEMENT", "UNMATCHED");
        when(dictTexts.diffFlagText("OVER_THRESHOLD")).thenReturn("超阈值");
        when(dictTexts.dimensionTexts("MANUAL、MATERIAL")).thenReturn("人工、材料");
        when(dictTexts.costFileTypeText("SETTLEMENT")).thenReturn("结算书");
        when(dictTexts.matchStatusText("UNMATCHED")).thenReturn("未匹配");

        assertEquals("筛选条件：差异标记=超阈值；命中维度=人工、材料；造价文件类型=结算书；匹配状态=未匹配",
                filters.describe(dictTexts));
    }

    /**
     * 命中维度以「、」拼成单串后交给字典翻译器统一翻译（翻译器内部再拆多值），
     * 并验证未填的条件不会在说明行留下「造价文件类型=」这类空项。
     */
    @Test
    public void shouldPassJoinedDimensionsToDictAndSkipBlankItems() {
        ExportFilters filters = new ExportFilters("DIFF", Arrays.asList("MANUAL", "MATERIAL"), null, null);
        when(dictTexts.diffFlagText("DIFF")).thenReturn("有差异");
        when(dictTexts.dimensionTexts(ArgumentMatchers.<String>any())).thenReturn("人工、材料");
        ArgumentCaptor<String> joined = ArgumentCaptor.forClass(String.class);

        String note = filters.describe(dictTexts);

        assertEquals("筛选条件：差异标记=有差异；命中维度=人工、材料", note);
        verify(dictTexts).dimensionTexts(joined.capture());
        assertEquals("MANUAL、MATERIAL", joined.getValue());
    }
}
