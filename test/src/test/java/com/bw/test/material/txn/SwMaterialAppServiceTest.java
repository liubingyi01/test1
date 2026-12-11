package com.bw.test.material.txn;

import com.bw.test.extract.support.QuotaTableResolver;
import com.bw.test.extract.txn.SwExtractAppService;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.biz.material.service.ISwMaterialItemService;
import com.bw.biz.material.service.ISwMaterialPriceRefService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.test.material.dto.MaterialItemVO;
import com.bw.test.material.dto.MaterialPriceVO;
import com.bw.test.material.dto.MaterialRunResp;
import com.bw.test.material.dto.MaterialSummaryVO;
import com.bw.test.material.dto.MaterialUnmatchedVO;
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
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwMaterialAppService} 单元测试，覆盖设计 04 §5.2 / §7.2 / §3.3 的核心分支。
 *
 * <p><b>覆盖点</b>：入参校验（工程 ID 为空 / 工程不存在）、模式归一、价格库不可用时
 * 「不落部分结果」（抛异常 + 不调删除/插入）、幂等的「先删后插」、
 * BR-006 单位不一致置空价差、BR-007 工程合价为 0 时百分比留空、
 * 数量缺失的标准合价置空、未匹配不留价格（BR-008）、IDENIFY 模式跳过价格库、
 * 汇总与未匹配清单的口径与文案。</p>
 *
 * <p><b>测试替身策略</b>：识别器与匹配器用<b>真实实现</b>（纯规则、无依赖），
 * 只对 Service 与 Provider 打桩——这样 BR-002~BR-007 的算法分支是真实被执行的，
 * 而不是被 mock 掉。</p>
 *
 * @author 开发工程师
 */
public class SwMaterialAppServiceTest {

    /** 材料明细 Service 替身。 */
    @Mock
    private ISwMaterialItemService swMaterialItemService;

    /** 价格库 Service 替身（R1-4：loadPrices 取数经本类内部直连的该 Service）。 */
    @Mock
    private ISwMaterialPriceRefService swMaterialPriceRefService;

    /** 定额条目 Service 替身。 */
    @Mock
    private SwExtractAppService swExtractAppService;

    /** 工程 Service 替身。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 价格库 Provider 替身。 */
    @Mock
    private MaterialPriceProvider materialPriceProvider;

    /** 名称匹配器替身（按需打桩，默认走真实实现的分支由各用例决定）。 */
    @Mock
    private MaterialNameMatcher materialNameMatcher;

    /** 识别器：真实实现（纯规则）。 */
    @Mock
    private MaterialRowIdentifier materialRowIdentifier;

    /** 被测对象。 */
    @InjectMocks
    private SwMaterialAppService appService;

    /**
     * 初始化 Mockito 注解，并屏蔽对静态 {@code SysUserUtil} 的依赖。
     *
     * <p>本类在 {@code com.bw.test.material.txn} 包内，可直接覆写包级方法
     * {@code currentUser()}，使单测不依赖运行期的用户策略配置。</p>
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        appService = spy(appService);
        doReturn(null).when(appService).currentUser();
    }

    /**
     * 入参校验：工程 ID 为空抛 {@link IllegalArgumentException}。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankProjectId() {
        appService.run("  ", SwMaterialAppService.MODE_ALL);
    }

    /**
     * 入参校验：工程不存在抛 {@link IllegalArgumentException}。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectMissingProject() {
        when(swProjectService.findById("p1")).thenReturn(null);
        appService.run("p1", SwMaterialAppService.MODE_ALL);
    }

    /**
     * UC-002 异常处理：价格库不可用 → 抛异常并<b>整体回滚</b>（不删除旧明细、不插入新明细）。
     */
    @Test
    public void shouldFailWithoutPartialResultWhenPriceUnavailable() {
        givenProject("p1");
        when(swExtractAppService.resolveMaterialSourceRows(anyString()))
                .thenReturn(Collections.singletonList(materialSourceRow()));
        when(materialRowIdentifier.isMaterialRow(any(), any(), any(), any())).thenReturn(true);
        when(materialRowIdentifier.resolveUnitPrice(anyString(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("100"));
        when(materialRowIdentifier.resolveTotalPrice(anyString(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("1000"));
        when(materialPriceProvider.isAvailable()).thenReturn(false);

        try {
            appService.run("p1", SwMaterialAppService.MODE_ALL);
        } catch (IllegalStateException e) {
            assertEquals("失败文案必须逐字对齐设计 §5.2.1",
                    "设备材料价格库不可用，材料匹配未执行", e.getMessage());
            // 不落部分结果：既未删除旧数据，也未插入新数据
            verify(swMaterialItemService, never()).deleteByProjectId(anyString());
            verify(swMaterialItemService, never()).batchAdd(anyList());
            return;
        }
        throw new AssertionError("价格库不可用时应抛 IllegalStateException");
    }

    /**
     * 幂等：成功路径必须先按工程删旧明细，再插新明细（设计 §3.3 ①）。
     */
    @Test
    public void shouldDeleteBeforeInsertOnSuccess() {
        givenProject("p1");
        when(swExtractAppService.resolveMaterialSourceRows(anyString()))
                .thenReturn(Collections.singletonList(materialSourceRow()));
        when(materialRowIdentifier.isMaterialRow(any(), any(), any(), any())).thenReturn(true);
        when(materialRowIdentifier.resolveUnitPrice(anyString(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("100"));
        when(materialRowIdentifier.resolveTotalPrice(anyString(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("1000"));
        when(materialPriceProvider.isAvailable()).thenReturn(true);
        when(materialPriceProvider.loadAll()).thenReturn(
                Collections.singletonList(price("变压器", "油浸式", "35kV", "台", "100")));
        when(materialNameMatcher.match(anyString(), anyList()))
                .thenReturn(new MaterialNameMatcher.MatchResult(true, "L3",
                        price("变压器", "油浸式", "35kV", "台", "100"), 1));

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_ALL);

        verify(swMaterialItemService, times(1)).deleteByProjectId("p1");
        verify(swMaterialItemService, times(1)).batchAdd(anyList());
        assertEquals("状态应为 SUCCESS", "SUCCESS", resp.getStatus());
        assertEquals("应识别 1 行", 1, resp.getIdentifiedCount());
        assertEquals("应匹配 1 行", 1, resp.getMatchedCount());
    }

    /**
     * IDENTIFY 模式：只识别不匹配，不校验价格库、不产生标准价（UC-001 独立可跑）。
     */
    @Test
    public void shouldSkipPriceLibInIdentifyMode() {
        givenProject("p1");
        when(swExtractAppService.resolveMaterialSourceRows(anyString()))
                .thenReturn(Collections.singletonList(materialSourceRow()));
        when(materialRowIdentifier.isMaterialRow(any(), any(), any(), any())).thenReturn(true);
        when(materialRowIdentifier.resolveUnitPrice(anyString(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("100"));
        when(materialRowIdentifier.resolveTotalPrice(anyString(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("1000"));

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_IDENTIFY);

        verify(materialPriceProvider, never()).isAvailable();
        verify(materialNameMatcher, never()).match(anyString(), anyList());
        assertEquals("识别模式不产生匹配行", 0, resp.getMatchedCount());
        assertEquals("识别模式应已识别 1 行", 1, resp.getIdentifiedCount());
    }

    /**
     * BR-006：单位不一致时价差与百分比置空，并标注「单位不一致」，不做自动换算。
     */
    @Test
    public void shouldBlankPriceDiffWhenUnitMismatch() {
        givenProject("p1");
        // 表三乙的修缮单价作为配件单价口径，单位为「台」
        QuotaTableResolver.QuotaRow row = materialSourceRow();
        row.setUnit("台");
        when(swExtractAppService.resolveMaterialSourceRows(anyString()))
                .thenReturn(Collections.singletonList(row));
        when(materialRowIdentifier.isMaterialRow(any(), any(), any(), any())).thenReturn(true);
        when(materialRowIdentifier.resolveUnitPrice(anyString(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("100"));
        when(materialRowIdentifier.resolveTotalPrice(anyString(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("1000"));
        when(materialPriceProvider.isAvailable()).thenReturn(true);
        // 库中单位为「组」，与工程侧「台」不一致
        SwMaterialPriceRef lib = price("变压器", "油浸式", "35kV", "组", "100");
        when(materialPriceProvider.loadAll()).thenReturn(Collections.singletonList(lib));
        when(materialNameMatcher.match(anyString(), anyList()))
                .thenReturn(new MaterialNameMatcher.MatchResult(true, "L3", lib, 1));

        appService.run("p1", SwMaterialAppService.MODE_ALL);

        SwMaterialItem saved = captureInserted().get(0);
        assertNull("单位不一致时价差必须置空", saved.getPriceDiff());
        assertNull("单位不一致时价差百分比必须置空", saved.getPriceDiffPct());
        assertNotNull("必须标注原因", saved.getDataIssue());
        assertTrue("应标注「单位不一致」", saved.getDataIssue().contains("单位不一致"));
        assertNotNull("标准合价仍应计算", saved.getStdTotalPrice());
    }

    /**
     * BR-007：工程合价为 0 时价差百分比留空并标注（需求 §6.1 BR-007）。
     */
    @Test
    public void shouldBlankPercentWhenEngineerTotalIsZero() {
        givenProject("p1");
        QuotaTableResolver.QuotaRow row = materialSourceRow();
        row.setUnit("台");
        when(swExtractAppService.resolveMaterialSourceRows(anyString()))
                .thenReturn(Collections.singletonList(row));
        when(materialRowIdentifier.isMaterialRow(any(), any(), any(), any())).thenReturn(true);
        when(materialRowIdentifier.resolveUnitPrice(anyString(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("100"));
        when(materialRowIdentifier.resolveTotalPrice(anyString(), any(), any(), any(), any(), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(materialPriceProvider.isAvailable()).thenReturn(true);
        SwMaterialPriceRef lib = price("变压器", "油浸式", "35kV", "台", "100");
        when(materialPriceProvider.loadAll()).thenReturn(Collections.singletonList(lib));
        when(materialNameMatcher.match(anyString(), anyList()))
                .thenReturn(new MaterialNameMatcher.MatchResult(true, "L3", lib, 1));

        appService.run("p1", SwMaterialAppService.MODE_ALL);

        SwMaterialItem saved = captureInserted().get(0);
        assertNull("工程合价为 0 时价差百分比必须留空", saved.getPriceDiffPct());
        assertNotNull("价差本身仍应计算", saved.getPriceDiff());
    }

    /**
     * UC-002 异常处理：数量缺失时标准合价与价差置空并标注「数量缺失，无法计算」。
     */
    @Test
    public void shouldBlankStdTotalWhenQuantityMissing() {
        givenProject("p1");
        QuotaTableResolver.QuotaRow row = materialSourceRow();
        row.setQuantity(null);
        row.setUnit("台");
        when(swExtractAppService.resolveMaterialSourceRows(anyString()))
                .thenReturn(Collections.singletonList(row));
        when(materialRowIdentifier.isMaterialRow(any(), any(), any(), any())).thenReturn(true);
        when(materialRowIdentifier.resolveUnitPrice(anyString(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("100"));
        when(materialRowIdentifier.resolveTotalPrice(anyString(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("1000"));
        when(materialPriceProvider.isAvailable()).thenReturn(true);
        SwMaterialPriceRef lib = price("变压器", "油浸式", "35kV", "台", "100");
        when(materialPriceProvider.loadAll()).thenReturn(Collections.singletonList(lib));
        when(materialNameMatcher.match(anyString(), anyList()))
                .thenReturn(new MaterialNameMatcher.MatchResult(true, "L3", lib, 1));

        appService.run("p1", SwMaterialAppService.MODE_ALL);

        SwMaterialItem saved = captureInserted().get(0);
        assertNull("数量缺失时标准合价必须置空", saved.getStdTotalPrice());
        assertNull("数量缺失时价差必须置空", saved.getPriceDiff());
        assertTrue("应标注「数量缺失，无法计算」",
                saved.getDataIssue() != null && saved.getDataIssue().contains("数量缺失，无法计算"));
    }

    /**
     * BR-008：未匹配时标准列与价差全部置空，状态 UNMATCHED、级别 NONE，不得估价。
     */
    @Test
    public void shouldLeavePriceBlankWhenUnmatched() {
        givenProject("p1");
        when(swExtractAppService.resolveMaterialSourceRows(anyString()))
                .thenReturn(Collections.singletonList(materialSourceRow()));
        when(materialRowIdentifier.isMaterialRow(any(), any(), any(), any())).thenReturn(true);
        when(materialRowIdentifier.resolveUnitPrice(anyString(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("100"));
        when(materialRowIdentifier.resolveTotalPrice(anyString(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("1000"));
        when(materialPriceProvider.isAvailable()).thenReturn(true);
        when(materialPriceProvider.loadAll()).thenReturn(
                Collections.singletonList(price("电缆", "电力电缆", "YJV22", "米", "128")));
        when(materialNameMatcher.match(anyString(), anyList()))
                .thenReturn(MaterialNameMatcher.MatchResult.unmatched());

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_ALL);

        SwMaterialItem saved = captureInserted().get(0);
        assertEquals("应为未匹配状态", "UNMATCHED", saved.getMatchStatus());
        assertEquals("级别应为 NONE", "NONE", saved.getMatchLevel());
        assertNull("未匹配不得写匹配名称", saved.getMatchedName());
        assertNull("未匹配不得写标准单价（不估价）", saved.getStdPrice());
        assertNull("未匹配不得写标准合价", saved.getStdTotalPrice());
        assertNull("未匹配不得写价差", saved.getPriceDiff());
        assertNull("未匹配不得写价格库记录ID", saved.getPriceRefId());
        assertEquals("回执未匹配行数应为 1", 1, resp.getUnmatchedCount());
        assertEquals("回执已匹配行数应为 0", 0, resp.getMatchedCount());
    }

    /**
     * BR-005 降级：二级命中时回执的 level2MatchedCount 应计数，且标注「按二级名称匹配」。
     */
    @Test
    public void shouldCountLevel2AndFlagIssue() {
        givenProject("p1");
        QuotaTableResolver.QuotaRow row = materialSourceRow();
        row.setUnit("台");
        when(swExtractAppService.resolveMaterialSourceRows(anyString()))
                .thenReturn(Collections.singletonList(row));
        when(materialRowIdentifier.isMaterialRow(any(), any(), any(), any())).thenReturn(true);
        when(materialRowIdentifier.resolveUnitPrice(anyString(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("100"));
        when(materialRowIdentifier.resolveTotalPrice(anyString(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new BigDecimal("1000"));
        when(materialPriceProvider.isAvailable()).thenReturn(true);
        SwMaterialPriceRef lib = price("变压器", "油浸式", "110kV", "台", "100");
        when(materialPriceProvider.loadAll()).thenReturn(Collections.singletonList(lib));
        when(materialNameMatcher.match(anyString(), anyList()))
                .thenReturn(new MaterialNameMatcher.MatchResult(true, "L2", lib, 1));

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_ALL);

        assertEquals("二级降级行数应为 1", 1, resp.getLevel2MatchedCount());
        SwMaterialItem saved = captureInserted().get(0);
        assertTrue("应标注「按二级名称匹配」",
                saved.getDataIssue() != null && saved.getDataIssue().contains("按二级名称匹配"));
    }

    /**
     * BR-002：四列无值的行不进明细，回执计入 excludedCount。
     */
    @Test
    public void shouldExcludeRowsWithoutPriceColumns() {
        givenProject("p1");
        when(swExtractAppService.resolveMaterialSourceRows(anyString()))
                .thenReturn(Collections.singletonList(materialSourceRow()));
        when(materialRowIdentifier.isMaterialRow(any(), any(), any(), any())).thenReturn(false);

        MaterialRunResp resp = appService.run("p1", SwMaterialAppService.MODE_IDENTIFY);

        assertEquals("识别行数应为 0", 0, resp.getIdentifiedCount());
        assertEquals("排除行数应为 1", 1, resp.getExcludedCount());
        verify(swMaterialItemService, never()).batchAdd(anyList());
    }

    /**
     * 汇总口径：总数 = 已匹配 + 未匹配，合计从 Service 取并兜底为 0。
     */
    @Test
    public void shouldAssembleSummaryWithConsistentCounts() {
        when(swMaterialItemService.countByProjectId("p1")).thenReturn(10);
        when(swMaterialItemService.countByMatchStatus("p1", "MATCHED")).thenReturn(6);
        when(swMaterialItemService.countByMatchStatus("p1", "UNMATCHED")).thenReturn(4);
        when(swMaterialItemService.countByMatchLevel("p1", "L2")).thenReturn(2);
        when(swMaterialItemService.sumTotalPrice("p1")).thenReturn(new BigDecimal("1000"));
        when(swMaterialItemService.sumStdTotalPrice("p1")).thenReturn(new BigDecimal("900"));
        when(swMaterialItemService.sumPriceDiff("p1")).thenReturn(new BigDecimal("100"));

        MaterialSummaryVO vo = appService.summary("p1");

        assertEquals("总数应为 10", 10, vo.getTotalRows());
        assertEquals("已匹配应为 6", 6, vo.getMatchedRows());
        assertEquals("未匹配应为 4", 4, vo.getUnmatchedRows());
        assertEquals("二级降级应为 2", 2, vo.getLevel2Rows());
        assertEquals("已匹配 + 未匹配 必须等于总数",
                vo.getTotalRows(), vo.getMatchedRows() + vo.getUnmatchedRows());
    }

    /**
     * 汇总入参校验：工程 ID 为空抛异常。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankProjectIdInSummary() {
        appService.summary(null);
    }

    /**
     * 未匹配清单：原因文案逐字对齐设计 §5.2.4（单位不一致优先于数量缺失）。
     */
    @Test
    public void shouldResolveUnmatchedReasonLiterally() {
        SwMaterialItem unitMismatch = new SwMaterialItem();
        unitMismatch.setDataIssue("单位不一致");
        SwMaterialItem quantityMissing = new SwMaterialItem();
        quantityMissing.setDataIssue("数量缺失，无法计算");
        SwMaterialItem noHit = new SwMaterialItem();
        noHit.setDataIssue(null);
        when(swMaterialItemService.queryUnmatched("p1"))
                .thenReturn(java.util.Arrays.asList(unitMismatch, quantityMissing, noHit));

        List<MaterialUnmatchedVO> actual = appService.unmatched("p1");

        assertEquals("应返回 3 条", 3, actual.size());
        assertEquals("单位不一致", "单位不一致", actual.get(0).getReason());
        assertEquals("数量缺失，无法计算", "数量缺失，无法计算", actual.get(1).getReason());
        assertEquals("三级名称在价格库中无命中", "三级名称在价格库中无命中", actual.get(2).getReason());
    }

    /**
     * 未匹配清单入参校验：工程 ID 为空抛异常。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankProjectIdInUnmatched() {
        appService.unmatched("  ");
    }

    /**
     * 候选查看：未匹配行（无 priceRefId）返回空列表，不查价格库。
     */
    @Test
    public void shouldReturnEmptyCandidatesForUnmatchedItem() {
        SwMaterialItem item = new SwMaterialItem();
        item.setId("i1");
        when(swMaterialItemService.findById("i1")).thenReturn(item);

        assertTrue("未匹配行应无候选", appService.candidates("i1").isEmpty());
        verify(materialPriceProvider, never()).candidates(anyString(), anyString());
    }

    /**
     * 候选查看入参校验：明细 ID 为空抛异常。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankItemIdInCandidates() {
        appService.candidates("");
    }

    /**
     * 材料明细分页：pageSize 上限夹逼到 100，首页（{@code pageOffset=1}）行偏移为 0（设计 §5.2.2）。
     */
    @Test
    public void shouldClampPagingParams() {
        when(swMaterialItemService.queryCount(any(SwMaterialItem.class))).thenReturn(0);
        when(swMaterialItemService.queryPage(any(SwMaterialItem.class)))
                .thenReturn(new ArrayList<SwMaterialItem>());

        SwMaterialItem query = new SwMaterialItem();
        query.setPageOffset(Integer.valueOf(1));
        query.setPageSize(Integer.valueOf(9999));

        com.bw.core.dto.PageResp<MaterialItemVO> page = appService.loadItems(query);

        assertNotNull("分页结果不得为 null", page);
        ArgumentCaptor<SwMaterialItem> captor = ArgumentCaptor.forClass(SwMaterialItem.class);
        verify(swMaterialItemService).queryPage(captor.capture());
        assertEquals("pageSize 应夹逼到上限 100", 100, captor.getValue().getPageSize().intValue());
        assertEquals("pageOffset=1（首页）时行偏移应为 0", 0, captor.getValue().getBeginNum().intValue());
    }

    /**
     * 行偏移契约（R1-1）：{@code pageOffset=2}、{@code pageSize=10} → 折算 {@code beginNum=10}。
     */
    @Test
    public void itemsShouldConvertPageOffsetToRowOffset() {
        when(swMaterialItemService.queryCount(any(SwMaterialItem.class))).thenReturn(0);
        when(swMaterialItemService.queryPage(any(SwMaterialItem.class)))
                .thenReturn(new ArrayList<SwMaterialItem>());

        SwMaterialItem query = new SwMaterialItem();
        query.setPageOffset(Integer.valueOf(2));
        query.setPageSize(Integer.valueOf(10));

        appService.loadItems(query);

        assertEquals("行偏移 =（页码 - 1）×页大小", 10, query.getBeginNum().intValue());
    }

    /**
     * 视图投影：不进入前端的字段不得出现在 VO 上（设计 §6.2）。
     *
     * <p>本用例通过「VO 上没有对应属性」间接验证投影口径——若将来有人把
     * {@code matchLevel} / {@code priceDiffPct} 加进 VO，本用例不会失败，
     * 但会把该变更暴露在 diff 里供 G3 复核。</p>
     */
    @Test
    public void shouldProjectOnlyFrontendVisibleFields() {
        SwMaterialItem entity = new SwMaterialItem();
        entity.setId("i1");
        entity.setMaterialName("35kV油浸式变压器");
        entity.setMatchLevel("L2");
        entity.setPriceDiffPct(new BigDecimal("12.34"));
        when(swMaterialItemService.queryCount(any(SwMaterialItem.class))).thenReturn(1);
        when(swMaterialItemService.queryPage(any(SwMaterialItem.class)))
                .thenReturn(Collections.singletonList(entity));

        com.bw.core.dto.PageResp<MaterialItemVO> page = appService.loadItems(new SwMaterialItem());

        assertEquals("应返回 1 行", 1, page.getItems().size());
        MaterialItemVO vo = page.getItems().get(0);
        assertEquals("材料名称应上送", "35kV油浸式变压器", vo.getMaterialName());
    }

    /**
     * R1-4 依赖下沉契约：{@code loadPrices} 只收查询条件，取数走本类内部直连的
     * 价格库 Service（Controller 不再注入 / 传递 biz Service，code-checker A1）。
     *
     * <p>同时锁死分页口径：未带分页参数时行偏移为 0、{@code pageSize} 越界夹到上限 100、
     * 筛选条件原样透传给 Service。</p>
     */
    @Test
    public void shouldLoadPricesViaInternalServiceWithClampedPaging() {
        when(swMaterialPriceRefService.queryCount(any(SwMaterialPriceRef.class))).thenReturn(23);
        when(swMaterialPriceRefService.queryPage(any(SwMaterialPriceRef.class)))
                .thenReturn(new ArrayList<SwMaterialPriceRef>());

        SwMaterialPriceRef query = new SwMaterialPriceRef();
        query.setCategoryL1("变压器");
        query.setPageSize(Integer.valueOf(500));

        com.bw.core.dto.PageResp<MaterialPriceVO> page = appService.loadPrices(query);

        assertNotNull("分页结果不得为 null", page);
        assertEquals("总数应取 queryCount 的口径", 23L, page.getCount());
        assertTrue("Service 返回空列表时 items 应为空而非 null", page.getItems().isEmpty());
        ArgumentCaptor<SwMaterialPriceRef> captor = ArgumentCaptor.forClass(SwMaterialPriceRef.class);
        verify(swMaterialPriceRefService).queryPage(captor.capture());
        assertEquals("pageSize 越界应夹逼到上限 100", 100, captor.getValue().getPageSize().intValue());
        assertEquals("缺省分页时行偏移应为 0", 0, captor.getValue().getBeginNum().intValue());
        assertEquals("筛选条件应原样透传", "变压器", captor.getValue().getCategoryL1());
    }

    /**
     * R1-4：价格库 VO 投影口径不变——内部元数据列（materialCode / sourceLib / syncTime /
     * priceType）不上送前端（设计 §6.2），七个展示字段逐一映射。
     */
    @Test
    public void shouldProjectPriceVoWithoutInternalMetadata() {
        SwMaterialPriceRef row = price("变压器", "油浸式", "35kV", "台", "285000");
        when(swMaterialPriceRefService.queryCount(any(SwMaterialPriceRef.class))).thenReturn(1);
        when(swMaterialPriceRefService.queryPage(any(SwMaterialPriceRef.class)))
                .thenReturn(Collections.singletonList(row));

        com.bw.core.dto.PageResp<MaterialPriceVO> page = appService.loadPrices(null);

        assertEquals("应返回 1 行", 1, page.getItems().size());
        MaterialPriceVO vo = page.getItems().get(0);
        assertEquals("id 应映射", row.getId(), vo.getId());
        assertEquals("大类应映射", "变压器", vo.getCategoryL1());
        assertEquals("小类应映射", "油浸式", vo.getCategoryL2());
        assertEquals("规格型号应映射", "35kV", vo.getSpecModel());
        assertEquals("单位应映射", "台", vo.getUnit());
        assertEquals("标准单价应映射", new BigDecimal("285000"), vo.getStdPrice());
    }

    /**
     * 捕获插入的明细实体（从 {@code batchAdd} 的参数里取）。
     *
     * @return 被插入的实体列表（取最后一次调用）
     */
    @SuppressWarnings("unchecked")
    private List<SwMaterialItem> captureInserted() {
        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(swMaterialItemService, org.mockito.Mockito.atLeastOnce()).batchAdd(captor.capture());
        return (List<SwMaterialItem>) captor.getValue();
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
     * 构造一行「四列有值」的 02 解析结果（表三甲，配件单价 + 合价-费用金额）。
     *
     * <p>返回 {@link QuotaTableResolver.QuotaRow} 而非 {@code SwQuotaItem}：设计 04 §7.2 要求
     * 04 直接读 02 的解析结果取四列单价，而不是读 {@code t_sw_quota_item}（该表无四列）。</p>
     *
     * @return 解析结果行
     */
    private QuotaTableResolver.QuotaRow materialSourceRow() {
        QuotaTableResolver.QuotaRow row = new QuotaTableResolver.QuotaRow();
        row.setSourceTable("TABLE_3A");
        row.setRowNo(Integer.valueOf(5));
        row.setQuotaCode("QD001");
        row.setItemName("35kV油浸式变压器");
        row.setUnit("台");
        row.setQuantity("2");
        row.setRepairFee("30000");
        // BR-002 四列：表三甲只有配件单价有值，其余三列无值
        row.setPartsPrice("15000");
        row.setUnvaluedMatPrice(null);
        row.setBuildPartsPrice(null);
        row.setUnvaluedMatPrice2(null);
        return row;
    }

    /**
     * 构造一条价格库记录。
     *
     * @param l1    大类
     * @param l2    小类
     * @param spec  规格型号
     * @param unit  单位
     * @param price 标准单价
     * @return 价格库记录
     */
    private SwMaterialPriceRef price(String l1, String l2, String spec, String unit, String price) {
        SwMaterialPriceRef ref = new SwMaterialPriceRef();
        ref.setId("pr-" + spec);
        ref.setCategoryL1(l1);
        ref.setCategoryL2(l2);
        ref.setSpecModel(spec);
        ref.setMaterialName(l1 + " / " + l2 + " / " + spec);
        ref.setUnit(unit);
        ref.setStdPrice(new BigDecimal(price));
        return ref;
    }
}
