package com.bw.test.compare.txn;

import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.biz.compare.service.ISwCompareSummaryService;
import com.bw.core.dto.PageResp;
import com.bw.test.compare.dto.CostSummaryVO;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwCompareSummaryAppService} 单元测试，覆盖设计 05 §5.2.4 / §5.2.5 的服务层契约。
 *
 * <p><b>覆盖点</b>：分页夹逼（默认 1/20、上限 100、非正页码归一）；VO 投影只上送
 * 设计 §6.2 允许的字段；金额与差额占比的 {@code null} 语义原样透出
 * （不得在投影阶段兜底成 0）。</p>
 *
 * @author 开发工程师
 */
public class SwCompareSummaryAppServiceTest {

    /** 成本汇总 Service 替身。 */
    @Mock
    private ISwCompareSummaryService swCompareSummaryService;

    /** 被测对象。 */
    @InjectMocks
    private SwCompareSummaryAppService appService;

    /**
     * 初始化 Mockito 注解。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        when(swCompareSummaryService.queryCount(any(SwCompareSummary.class))).thenReturn(0);
        when(swCompareSummaryService.queryPage(any(SwCompareSummary.class)))
                .thenReturn(new ArrayList<SwCompareSummary>());
    }

    /**
     * 分页夹逼：{@code pageSize} 超上限时夹到 100（设计 §5.2.2 上限）。
     */
    @Test
    public void shouldClampPageSizeToUpperBound() {
        SwCompareSummary query = new SwCompareSummary();
        query.setPageSize(Integer.valueOf(999));

        appService.loadSummaries(query);

        assertEquals(Integer.valueOf(100), query.getPageSize());
    }

    /**
     * 分页默认值：未传 {@code pageSize} 时按 20（设计 §5.2.2 默认）。
     */
    @Test
    public void shouldApplyDefaultPageSize() {
        SwCompareSummary query = new SwCompareSummary();

        appService.loadSummaries(query);

        assertEquals(Integer.valueOf(20), query.getPageSize());
        assertEquals(Integer.valueOf(0), query.getBeginNum());
    }

    /**
     * 分页边界：{@code pageSize} 为 0 或负数时退回默认 20，避免 LIMIT 0 查出空页。
     */
    @Test
    public void shouldFallbackPageSizeWhenNonPositive() {
        SwCompareSummary query = new SwCompareSummary();
        query.setPageSize(Integer.valueOf(0));

        appService.loadSummaries(query);

        assertEquals(Integer.valueOf(20), query.getPageSize());
    }

    /**
     * 页码折算（R1-1 口径）：{@code pageOffset=3}、{@code pageSize=20} → 行偏移 {@code beginNum=40}。
     */
    @Test
    public void shouldConvertPageOffsetToBeginNum() {
        SwCompareSummary query = new SwCompareSummary();
        query.setPageOffset(Integer.valueOf(3));
        query.setPageSize(Integer.valueOf(20));

        appService.loadSummaries(query);

        assertEquals(Integer.valueOf(40), query.getBeginNum());
    }

    /**
     * 行偏移契约（R1-1）：{@code pageOffset=2}、{@code pageSize=20} → 折算 {@code beginNum=20}，
     * 第 2 页不得再返回第 1 页的内容。
     */
    @Test
    public void shouldConvertSecondPageOffsetToRowOffset() {
        SwCompareSummary query = new SwCompareSummary();
        query.setPageOffset(Integer.valueOf(2));
        query.setPageSize(Integer.valueOf(20));

        appService.loadSummaries(query);

        assertEquals("行偏移 =（页码 - 1）×页大小", Integer.valueOf(20), query.getBeginNum());
    }

    /**
     * 页码边界：{@code pageOffset} 小于 1（框架 setter 归一为 1）时按第 1 页处理，行偏移归零。
     */
    @Test
    public void shouldTreatNonPositivePageAsFirst() {
        SwCompareSummary query = new SwCompareSummary();
        query.setPageOffset(Integer.valueOf(-5));

        appService.loadSummaries(query);

        assertEquals(Integer.valueOf(0), query.getBeginNum());
    }

    /**
     * 入参为 {@code null} 时安全：自行构造条件，不抛 NPE。
     */
    @Test
    public void shouldTolerateNullQuery() {
        PageResp<CostSummaryVO> page = appService.loadSummaries(null);

        assertNotNull(page);
        assertNotNull("items 不得为 null", page.getItems());
    }

    /**
     * VO 投影：只上送 §6.2 允许字段，且金额 / 差额占比的 {@code null} 原样保留。
     *
     * <p>这是「未匹配不写 0」在服务层的最后一环——若投影时兜底成 0，
     * 前面计算阶段的所有 {@code null} 语义都会在这一步被抹掉。</p>
     */
    @Test
    @SuppressWarnings("unchecked")
    public void shouldProjectNullAmountsWithoutFallback() {
        SwCompareSummary row = new SwCompareSummary();
        row.setId("s1");
        row.setProjectId("p1");
        row.setSummaryType("DEVICE");
        row.setObjectKey("k1");
        row.setObjectName("某材料");
        row.setEngineerTotal(null);
        row.setStandardTotal(null);
        row.setCostDiff(null);
        row.setDiffPct(null);
        row.setItemCount(Integer.valueOf(3));
        row.setDataIssue("材料匹配未完成");
        when(swCompareSummaryService.queryPage(any(SwCompareSummary.class)))
                .thenReturn(Arrays.asList(row));
        when(swCompareSummaryService.queryCount(any(SwCompareSummary.class))).thenReturn(1);

        PageResp<CostSummaryVO> page = appService.loadSummaries(new SwCompareSummary());

        assertEquals(1, page.getItems().size());
        CostSummaryVO vo = page.getItems().get(0);
        assertEquals("DEVICE", vo.getSummaryType());
        assertEquals("某材料", vo.getObjectName());
        assertEquals(Integer.valueOf(3), vo.getItemCount());
        assertNull("工程侧不得兜底成 0", vo.getEngineerTotal());
        assertNull("标准侧不得兜底成 0", vo.getStandardTotal());
        assertNull("差额不得兜底成 0", vo.getCostDiff());
        assertNull("差额占比不得兜底成 0", vo.getDiffPct());
        assertEquals(1, page.getCount());
    }

    /**
     * 分页计数口径：{@code count} 取自 {@code queryCount}，与 {@code queryPage} 同条件。
     */
    @Test
    @SuppressWarnings("unchecked")
    public void shouldUseSameConditionForCountAndPage() {
        when(swCompareSummaryService.queryCount(any(SwCompareSummary.class))).thenReturn(42);

        PageResp<CostSummaryVO> page = appService.loadSummaries(new SwCompareSummary());

        assertEquals(42, page.getCount());
        ArgumentCaptor<SwCompareSummary> pageCaptor = ArgumentCaptor.forClass(SwCompareSummary.class);
        ArgumentCaptor<SwCompareSummary> countCaptor = ArgumentCaptor.forClass(SwCompareSummary.class);
        verify(swCompareSummaryService).queryPage(pageCaptor.capture());
        verify(swCompareSummaryService).queryCount(countCaptor.capture());
        assertEquals("计数与取数必须同一分页参数",
                pageCaptor.getValue().getPageSize(), countCaptor.getValue().getPageSize());
    }

    /**
     * 差额占比正常值：工程侧非 0 时原样透出（不重算、不改精度）。
     */
    @Test
    public void shouldKeepProvidedDiffPct() {
        SwCompareSummary row = new SwCompareSummary();
        row.setSummaryType("JOB");
        row.setEngineerTotal(new BigDecimal("100.00"));
        row.setDiffPct(new BigDecimal("20.0000"));
        when(swCompareSummaryService.queryPage(any(SwCompareSummary.class)))
                .thenReturn(Arrays.asList(row));

        PageResp<CostSummaryVO> page = appService.loadSummaries(new SwCompareSummary());

        assertEquals(0, new BigDecimal("20.0000").compareTo(page.getItems().get(0).getDiffPct()));
    }

    /**
     * 空结果：无数据时返回空列表而非 {@code null}（前端据此显示空态）。
     */
    @Test
    public void shouldReturnEmptyItemsWhenNoData() {
        PageResp<CostSummaryVO> page = appService.loadSummaries(new SwCompareSummary());

        assertNotNull(page.getItems());
        assertEquals(0, page.getItems().size());
    }

    /**
     * 页码停在第 1 页（{@code pageOffset=1}）时行偏移应为 0，供分页断言佐证。
     */
    @Test
    public void shouldExposeNonNegativeBeginNum() {
        SwCompareSummary query = new SwCompareSummary();
        query.setPageOffset(Integer.valueOf(1));

        appService.loadSummaries(query);

        assertEquals(Integer.valueOf(0), query.getBeginNum());
    }
}
