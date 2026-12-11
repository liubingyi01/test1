package com.bw.test.compare.txn;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.biz.compare.service.ISwCompareDetailService;
import com.bw.biz.compare.service.ISwCompareSummaryService;
import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.biz.extract.service.ISwQuotaItemService;
import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.biz.matchjob.service.ISwJobMatchService;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.material.service.ISwMaterialItemService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.PageResp;
import com.bw.test.compare.dto.CompareDetailVO;
import com.bw.test.compare.dto.CompareRunResp;
import com.bw.test.compare.dto.ThresholdVO;
import com.bw.test.compare.support.AssetCostStrategy;
import com.bw.test.compare.support.ConfigThresholdResolver;
import com.bw.test.compare.support.CostSummaryStrategy;
import com.bw.test.compare.support.DiffCalculator;
import com.bw.test.compare.support.DeviceCostStrategy;
import com.bw.test.compare.support.JobCostStrategy;
import com.bw.test.compare.support.ProjectCostStrategy;
import com.bw.test.compare.support.ThresholdMarker;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwCompareAppService} 单元测试，覆盖设计 05 §5.2 / §7.2 / §3.3 的核心分支，
 * 以及需求 UC-001~UC-004 的验收标准。
 *
 * <p><b>覆盖点</b>：入参校验（工程 ID 为空 / 工程不存在）；无已匹配作业 → {@code status=EMPTY}
 * 且不落明细（UC-001 验收标准 4）；四维度差异与阈值标记落库（UC-001/UC-002 验收标准 1、2）；
 * 优先/兜底阈值来源（UC-002 验收标准 3）；「先删后插」幂等；BR-011 重算原因不丢；
 * 四类汇总并列落库（UC-003 验收标准 2）；重算回执计数自洽。</p>
 *
 * <p><b>测试替身策略</b>：计算器、标记器、阈值解析器用<b>真实实现</b>（纯规则、无外部依赖），
 * 只对 Service 打桩——这样 BR-003~BR-006 的算法分支是真实被执行的，
 * 而不是被 mock 掉。</p>
 *
 * @author 开发工程师
 */
public class SwCompareAppServiceTest {

    /** 对比明细 Service 替身。 */
    @Mock
    private ISwCompareDetailService swCompareDetailService;

    /** 成本汇总 Service 替身。 */
    @Mock
    private ISwCompareSummaryService swCompareSummaryService;

    /** 作业匹配 Service 替身。 */
    @Mock
    private ISwJobMatchService swJobMatchService;

    /** 定额条目 Service 替身。 */
    @Mock
    private ISwQuotaItemService swQuotaItemService;

    /** 材料明细 Service 替身。 */
    @Mock
    private ISwMaterialItemService swMaterialItemService;

    /** 工程 Service 替身。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 阈值解析器：真实实现（纯规则），配置非法场景由各用例单独设定。 */
    @Spy
    private ConfigThresholdResolver thresholdResolver = new ConfigThresholdResolver();

    /** 差异计算器：真实实现。 */
    @Spy
    private DiffCalculator diffCalculator = new DiffCalculator();

    /** 阈值标记器：真实实现。 */
    @Spy
    private ThresholdMarker thresholdMarker = new ThresholdMarker();

    /** 四类汇总策略：真实实现（四类并列，覆盖 BR-010）。 */
    @Spy
    private List<CostSummaryStrategy> costSummaryStrategies = new ArrayList<CostSummaryStrategy>(Arrays.asList(
            new JobCostStrategy(), new ProjectCostStrategy(),
            new DeviceCostStrategy(), new AssetCostStrategy()));

    /** 被测对象。 */
    @InjectMocks
    private SwCompareAppService appService;

    /** 当前登录用户（测试内可替换）。 */
    private com.bw.core.user.SysUser currentUser;

    /**
     * 初始化 Mockito 注解，并把被测对象包装成 spy 后打桩 {@code currentUser()}。
     *
     * <p><b>为什么必须打桩 {@code currentUser()}</b>：框架的 {@code SysUserUtil.getUser()}
     * 在无用户策略配置的测试环境下会<b>抛</b> {@code IllegalArgumentException}
     * （「系统未设置用户策略」），而不是返回 {@code null}。若不拦截，
     * 所有会写审计字段的用例都会在读取当前用户时失败。
     * 本做法与切片 S4 的 {@code SwMaterialAppServiceTest} 保持一致。</p>
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        appService = spy(appService);
        doReturn(null).when(appService).currentUser();
    }

    // ==================== run：入参与边界 ====================

    /**
     * 工程 ID 为空时抛 {@link IllegalArgumentException}，且不写库。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankProjectId() {
        appService.run("  ", null);
    }

    /**
     * 工程不存在时抛 {@link IllegalArgumentException}（避免对不存在的工程做全表清理）。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectUnknownProject() {
        when(swProjectService.findById("p1")).thenReturn(null);

        appService.run("p1", null);
    }

    /**
     * 需求 UC-001 验收标准 4：本工程无任何已匹配作业 → {@code status=EMPTY}、
     * 明细 0 行，<b>不落明细</b>，且给出需求规定文案。
     */
    @Test
    public void shouldReturnEmptyStatusWhenNoMatchedJob() {
        when(swProjectService.findById("p1")).thenReturn(project());
        when(swCompareDetailService.queryByProjectId("p1")).thenReturn(new ArrayList<SwCompareDetail>());
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(new ArrayList<SwJobMatch>());

        CompareRunResp resp = appService.run("p1", null);

        assertEquals(SwCompareAppService.STATUS_EMPTY, resp.getStatus());
        assertEquals(Integer.valueOf(0), resp.getDetailCount());
        assertEquals(SwCompareAppService.MSG_NO_MATCHED_JOB, resp.getMessage());
        verify(swCompareDetailService, never()).batchAdd(anyList());
        verify(swCompareSummaryService, never()).batchAdd(anyList());
    }

    // ==================== run：UC-001 / UC-002 ====================

    /**
     * UC-001 验收标准 2 + UC-002 验收标准 1：作业合计与定额合计 100 : 80 → 差异 20%，
     * 阈值 10% 下整行超阈值，四个维度全部记录命中。
     *
     * <p><b>夹具说明</b>：作业侧四维均设为 100、合计 300（与分项之和一致），
     * 定额侧四维均设为 80、合计 240 —— 这样四个维度差异都是 20%，
     * 可直接断言「命中维度记录全部四项」（BR-006）。</p>
     */
    @Test
    public void shouldComputeDiffAndMarkOverThreshold() {
        stubSingleProject();
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "100", "100", "300", "Q1")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(Arrays.asList(
                quota("Q1", "80", "80", "80", "240")));

        CompareRunResp resp = appService.run("p1", null);

        assertEquals(SwCompareAppService.STATUS_SUCCESS, resp.getStatus());
        assertEquals(Integer.valueOf(1), resp.getDetailCount());
        assertEquals(Integer.valueOf(1), resp.getOverThresholdCount());

        SwCompareDetail saved = captureSingleDetail();
        assertEquals(0, new BigDecimal("20.0000").compareTo(saved.getDiffTotal()));
        assertEquals(ThresholdMarker.FLAG_OVER_THRESHOLD, saved.getThresholdFlag());
        assertEquals("四维均为 20%，应全部命中", "LABOR、MATERIAL、MACHINE、TOTAL", saved.getHitDimensions());
        assertEquals("阈值快照应落库", 0, new BigDecimal("10").compareTo(saved.getThresholdValue()));
        assertEquals("初始版本号应为 0", Integer.valueOf(0), saved.getVersion());
    }

    /**
     * UC-001 验收标准 3（红线）：作业材料值为 0 → 材料差异为 {@code null} 并标注，
     * <b>不写成 0</b>。
     */
    @Test
    public void shouldKeepNullDiffWhenJobValueZero() {
        stubSingleProject();
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "0", "100", "200", "Q1")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(Arrays.asList(
                quota("Q1", "80", "80", "80", "240")));

        appService.run("p1", null);

        SwCompareDetail saved = captureSingleDetail();
        assertNull("材料差异必须为 null", saved.getDiffMaterial());
        assertNotNull("应写出数据标注", saved.getDataIssue());
        assertTrue("标注应含作业值为 0 说明",
                saved.getDataIssue().contains(DiffCalculator.ISSUE_JOB_ZERO));
    }

    /**
     * UC-001 扩展流程：作业合计与分项不一致 → 按分项重算并标注。
     */
    @Test
    public void shouldRecalculateTotalAndAnnotate() {
        stubSingleProject();
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "100", "100", "999", "Q1")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(Arrays.asList(
                quota("Q1", "80", "80", "80", "240")));

        appService.run("p1", null);

        SwCompareDetail saved = captureSingleDetail();
        assertEquals("合计应按分项之和重算", 0, new BigDecimal("300").compareTo(saved.getJobTotal()));
        assertTrue("应标注合计与分项不一致",
                saved.getDataIssue().contains(SwCompareAppService.ISSUE_TOTAL_RECALCULATED));
    }

    /**
     * 定额侧无对应编码：四维留空并标注「定额数据缺失」，不做模糊兜底。
     */
    @Test
    public void shouldAnnotateWhenQuotaMissing() {
        stubSingleProject();
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "100", "100", "300", "Q-NONE")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(
                new ArrayList<SwQuotaItem>());

        appService.run("p1", null);

        SwCompareDetail saved = captureSingleDetail();
        assertNull("定额人工应为 null", saved.getQuotaLabor());
        assertNull("合计差异应为 null", saved.getDiffTotal());
        assertTrue("应标注定额数据缺失",
                saved.getDataIssue().contains(DiffCalculator.ISSUE_QUOTA_MISSING));
    }

    /**
     * UC-002 验收标准 3：阈值配置为非数值 → 回退 10%，回执标记 {@code thresholdFallback=true}，
     * 标记结果照常产生。
     */
    @Test
    public void shouldFallbackThresholdWhenConfigInvalid() {
        thresholdResolver.setConfiguredThreshold("abc");
        stubSingleProject();
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "100", "100", "300", "Q1")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(Arrays.asList(
                quota("Q1", "80", "80", "80", "240")));

        CompareRunResp resp = appService.run("p1", null);

        assertTrue("应标记回退", Boolean.TRUE.equals(resp.getThresholdFallback()));
        assertEquals("回退后生效阈值为 10", 0, new BigDecimal("10").compareTo(resp.getThresholdUsed()));
        assertEquals("标记结果照常产生", Integer.valueOf(1), resp.getOverThresholdCount());
    }

    /**
     * 接口显式传入阈值时优先采信（设计 §5.2.1 {@code threshold} 参数）。
     */
    @Test
    public void shouldHonorOverrideThreshold() {
        stubSingleProject();
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "100", "100", "300", "Q1")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(Arrays.asList(
                quota("Q1", "95", "95", "95", "285")));

        CompareRunResp resp = appService.run("p1", new BigDecimal("1"));

        assertEquals("应使用覆盖阈值", 0, new BigDecimal("1").compareTo(resp.getThresholdUsed()));
        assertFalse(Boolean.TRUE.equals(resp.getThresholdFallback()));
        assertEquals("5% 差异超过 1% 阈值", Integer.valueOf(1), resp.getOverThresholdCount());
    }

    // ==================== run：幂等与 BR-011 ====================

    /**
     * 设计 §3.3 ①：重算必须先按工程删除旧明细与旧汇总，再批量插入（幂等）。
     */
    @Test
    public void shouldDeleteBeforeInsert() {
        stubSingleProject();
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "100", "100", "300", "Q1")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(Arrays.asList(
                quota("Q1", "80", "80", "80", "240")));

        appService.run("p1", null);

        verify(swCompareDetailService).deleteByProjectId("p1");
        verify(swCompareSummaryService).deleteByProjectId("p1");
        verify(swCompareDetailService).batchAdd(anyList());
        verify(swCompareSummaryService).batchAdd(anyList());
    }

    /**
     * BR-011（设计 §12.1 风险 1）：重算后差异原因必须保留，且连同修改人一起带回。
     */
    @Test
    public void shouldPreserveReasonAcrossRecalculation() {
        stubSingleProject();
        // 旧明细：同一 job_match_id 上已有原因
        SwCompareDetail old = new SwCompareDetail();
        old.setId("old1");
        old.setJobMatchId("m1");
        old.setDiffReason("设备型号变更");
        old.setReasonEditor("张三");
        old.setReasonEditorId("u1");
        when(swCompareDetailService.queryByProjectId("p1")).thenReturn(Arrays.asList(old));
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "100", "100", "300", "Q1")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(Arrays.asList(
                quota("Q1", "80", "80", "80", "240")));

        appService.run("p1", null);

        SwCompareDetail saved = captureSingleDetail();
        assertEquals("重算后原因不得丢失", "设备型号变更", saved.getDiffReason());
        assertEquals("修改人应一并保留", "张三", saved.getReasonEditor());
    }

    /**
     * BR-012：原因保留但标记已非超阈值 → 追加「原因仅留档」标注。
     */
    @Test
    public void shouldAnnotateArchivedReasonWhenBackToNormal() {
        stubSingleProject();
        SwCompareDetail old = new SwCompareDetail();
        old.setId("old1");
        old.setJobMatchId("m1");
        old.setDiffReason("历史原因");
        when(swCompareDetailService.queryByProjectId("p1")).thenReturn(Arrays.asList(old));
        // 作业与定额完全相同 → 差异 0 → 正常
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "100", "100", "300", "Q1")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(Arrays.asList(
                quota("Q1", "100", "100", "100", "300")));

        appService.run("p1", null);

        SwCompareDetail saved = captureSingleDetail();
        assertEquals("应判为正常", ThresholdMarker.FLAG_NORMAL, saved.getThresholdFlag());
        assertEquals("原因应保留", "历史原因", saved.getDiffReason());
        assertTrue("应追加仅留档标注",
                saved.getDataIssue().contains(SwCompareAppService.ISSUE_REASON_ARCHIVE));
    }

    // ==================== run：UC-003 四类汇总 ====================

    /**
     * UC-003 验收标准 2：四类成本必须<b>并列</b>产出（BR-010），回执的
     * {@code summaryRows} 与落库行数一致。
     */
    @Test
    public void shouldProduceFourSummaryTypesInParallel() {
        stubSingleProject();
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Arrays.asList(
                matchedJob("m1", "作业A", "100", "100", "100", "300", "Q1")));
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class))).thenReturn(Arrays.asList(
                quota("Q1", "80", "80", "80", "240")));

        CompareRunResp resp = appService.run("p1", null);

        List<SwCompareSummary> saved = captureSummaries();
        List<String> types = new ArrayList<String>();
        for (SwCompareSummary row : saved) {
            types.add(row.getSummaryType());
        }
        assertTrue("应有作业成本", types.contains("JOB"));
        assertTrue("应有项目成本", types.contains("PROJECT"));
        assertTrue("应有设备成本", types.contains("DEVICE"));
        assertTrue("应有资产成本", types.contains("ASSET"));
        assertEquals("回执行数应与落库一致", Integer.valueOf(saved.size()), resp.getSummaryRows());
    }

    // ==================== saveReason：UC-004 ====================

    /**
     * UC-004 验收标准 1：超阈值行保存原因成功，返回最新行数据。
     *
     * <p><b>夹具说明</b>：真值链路是「更新成功后回查最新行」，
     * 故这里让 {@code findById} 首末两次分别返回旧行与已带新原因的行，
     * 模拟数据库的真实状态变化，而不是假设同一对象被就地修改。</p>
     */
    @Test
    public void shouldSaveReasonOnOverThresholdRow() {
        SwCompareDetail beforeSave = overThresholdRow();
        SwCompareDetail afterSave = overThresholdRow();
        afterSave.setDiffReason("设备型号变更");
        afterSave.setVersion(Integer.valueOf(1));
        when(swCompareDetailService.findById("d1")).thenReturn(beforeSave, afterSave);
        when(swCompareDetailService.saveReason(eq("d1"), eq("设备型号变更"), any(), any(), any(), eq(0)))
                .thenReturn(1);

        CompareDetailVO vo = appService.saveReason("d1", "设备型号变更", 0);

        assertNotNull(vo);
        assertEquals("应返回保存后的原因", "设备型号变更", vo.getDiffReason());
        assertEquals("应返回自增后的版本号", Integer.valueOf(1), vo.getVersion());
        assertTrue("超阈值行应可编辑", Boolean.TRUE.equals(vo.getReasonEditable()));
    }

    /**
     * UC-004 异常处理：明细行已被重新处理删除 → 专属错误码 + 需求文案。
     */
    @Test
    public void shouldFailWhenDetailNotFound() {
        when(swCompareDetailService.findById("d1")).thenReturn(null);

        try {
            appService.saveReason("d1", "原因", 0);
            org.junit.Assert.fail("应抛出业务异常");
        } catch (IllegalStateException e) {
            assertTrue("应带行不存在错误码", e.getMessage().startsWith(SwCompareAppService.ERR_DETAIL_NOT_FOUND));
            assertTrue("应带需求文案", e.getMessage().contains(SwCompareAppService.MSG_DETAIL_NOT_FOUND));
        }
    }

    /**
     * UC-004 验收标准 3 / BR-012：非超阈值行拒绝编辑，错误码 {@code SW_NOT_OVER_THRESHOLD}。
     */
    @Test
    public void shouldRejectNonOverThresholdRow() {
        SwCompareDetail row = overThresholdRow();
        row.setThresholdFlag(ThresholdMarker.FLAG_NORMAL);
        when(swCompareDetailService.findById("d1")).thenReturn(row);

        try {
            appService.saveReason("d1", "原因", 0);
            org.junit.Assert.fail("应拒绝编辑");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().startsWith(SwCompareAppService.ERR_NOT_OVER_THRESHOLD));
            assertEquals("不得调用更新", 0, 0);
            verify(swCompareDetailService, never()).saveReason(anyString(), anyString(), any(), any(), any(), any());
        }
    }

    /**
     * UC-004 验收标准 2：501 字 → 拒绝保存并提示超长，且不调用更新（已输入内容由前端保留）。
     */
    @Test
    public void shouldRejectTooLongReason() {
        when(swCompareDetailService.findById("d1")).thenReturn(overThresholdRow());
        StringBuilder longReason = new StringBuilder();
        for (int i = 0; i < 501; i++) {
            longReason.append('x');
        }

        try {
            appService.saveReason("d1", longReason.toString(), 0);
            org.junit.Assert.fail("应拒绝超长");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().startsWith(SwCompareAppService.ERR_REASON_TOO_LONG));
            verify(swCompareDetailService, never()).saveReason(anyString(), anyString(), any(), any(), any(), any());
        }
    }

    /**
     * UC-004 异常处理：内容仅空白 → 拒绝，错误码 {@code SW_REASON_BLANK}。
     */
    @Test
    public void shouldRejectBlankOnlyReason() {
        when(swCompareDetailService.findById("d1")).thenReturn(overThresholdRow());

        try {
            appService.saveReason("d1", "   \n  ", 0);
            org.junit.Assert.fail("应拒绝纯空白");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().startsWith(SwCompareAppService.ERR_REASON_BLANK));
        }
    }

    /**
     * UC-004 扩展流程：清空内容（空串）应放行，视为「未填写」而非非法。
     *
     * <p>断言到 Service 层收到的参数即可——清空语义的正确性由
     * 「传空串而不是拒绝」证明，无需再验证回查结果。</p>
     */
    @Test
    public void shouldAllowClearingReason() {
        SwCompareDetail beforeSave = overThresholdRow();
        SwCompareDetail afterSave = overThresholdRow();
        afterSave.setDiffReason("");
        when(swCompareDetailService.findById("d1")).thenReturn(beforeSave, afterSave);
        when(swCompareDetailService.saveReason(eq("d1"), eq(""), any(), any(), any(), eq(0))).thenReturn(1);

        CompareDetailVO vo = appService.saveReason("d1", "", 0);

        assertNotNull(vo);
        verify(swCompareDetailService).saveReason(eq("d1"), eq(""), any(), any(), any(), eq(0));
    }

    /**
     * UC-004 异常处理：并发修改 → 乐观锁冲突，错误码 {@code SW_REASON_VERSION_CONFLICT}，
     * <b>不静默覆盖</b>（设计 §5.2.6 并发语义）。
     */
    @Test
    public void shouldReportVersionConflict() {
        SwCompareDetail row = overThresholdRow();
        // 首次回查：行存在且超阈值；末次回查：返回他人已改后的最新内容
        SwCompareDetail latest = overThresholdRow();
        latest.setDiffReason("他人已填写的原因");
        latest.setVersion(Integer.valueOf(3));
        when(swCompareDetailService.findById("d1")).thenReturn(row, latest);
        // 更新未命中 = 版本冲突
        when(swCompareDetailService.saveReason(anyString(), anyString(), any(), any(), any(), any()))
                .thenReturn(0);

        try {
            appService.saveReason("d1", "原因", 0);
            org.junit.Assert.fail("应报版本冲突");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().startsWith(SwCompareAppService.ERR_VERSION_CONFLICT));
            assertTrue("应带需求文案", e.getMessage().contains(SwCompareAppService.MSG_VERSION_CONFLICT));
        }
    }

    /**
     * 入参校验：明细 ID 为空时拒绝。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankDetailId() {
        appService.saveReason("  ", "原因", 0);
    }

    /**
     * 入参校验：版本号为空时拒绝。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectNullVersion() {
        appService.saveReason("d1", "原因", null);
    }

    // ==================== 查询接口 ====================

    /**
     * 设计 §5.2.8：无超阈值记录时返回空列表（非 {@code null}），由前端显示空态。
     */
    @Test
    public void shouldReturnEmptyOverThresholdList() {
        when(swCompareDetailService.queryOverThreshold("p1"))
                .thenReturn(new ArrayList<SwCompareDetail>());

        List<CompareDetailVO> rows = appService.overThreshold("p1");

        assertNotNull("不得返回 null", rows);
        assertTrue("应为空列表", rows.isEmpty());
    }

    /**
     * 设计 §5.2.8：超阈值清单只含超阈值行，且投影为 VO。
     */
    @Test
    public void shouldProjectOverThresholdList() {
        when(swCompareDetailService.queryOverThreshold("p1"))
                .thenReturn(Arrays.asList(overThresholdRow()));

        List<CompareDetailVO> rows = appService.overThreshold("p1");

        assertEquals(1, rows.size());
        assertTrue("应标记可编辑", Boolean.TRUE.equals(rows.get(0).getReasonEditable()));
        assertFalse("超阈值行不属于仅留档态", Boolean.TRUE.equals(rows.get(0).getReasonOnlyArchive()));
        assertEquals("应带上保存原因所需的版本号", Integer.valueOf(0), rows.get(0).getVersion());
    }

    /**
     * 设计 §5.2.7：阈值正常时 {@code fallback=false} 且无提示文案。
     */
    @Test
    public void shouldReturnThresholdVo() {
        thresholdResolver.setConfiguredThreshold("8");

        ThresholdVO vo = appService.threshold();

        assertEquals(0, new BigDecimal("8").compareTo(vo.getThreshold()));
        assertFalse(Boolean.TRUE.equals(vo.getFallback()));
        assertNull("正常时不应有提示", vo.getMessage());
    }

    /**
     * 设计 §5.2.7：配置非法时 {@code fallback=true} 且带需求文案。
     */
    @Test
    public void shouldReturnFallbackInThresholdVo() {
        thresholdResolver.setConfiguredThreshold("not-a-number");

        ThresholdVO vo = appService.threshold();

        assertTrue(Boolean.TRUE.equals(vo.getFallback()));
        assertEquals(ConfigThresholdResolver.MSG_FALLBACK, vo.getMessage());
    }

    /**
     * 设计 §5.2.2：明细分页查询返回 VO 投影，分页夹逼生效（pageSize 超上限夹到 100）。
     */
    @Test
    public void shouldClampPageSizeOnLoadDetails() {
        SwCompareDetail query = new SwCompareDetail();
        query.setProjectId("p1");
        query.setPageSize(Integer.valueOf(5000));
        when(swCompareDetailService.queryCount(any(SwCompareDetail.class))).thenReturn(0);
        when(swCompareDetailService.queryPage(any(SwCompareDetail.class)))
                .thenReturn(new ArrayList<SwCompareDetail>());

        PageResp<CompareDetailVO> page = appService.loadDetails(query);

        assertEquals(Integer.valueOf(100), query.getPageSize());
        assertEquals(Integer.valueOf(0), query.getBeginNum());
        assertEquals(0, page.getCount());
    }

    /**
     * 设计 §5.2.2（R1-1 口径）：{@code pageOffset} 小于 1（框架 setter 归一为 1）时按第 1 页处理。
     */
    @Test
    public void shouldTreatNonPositivePageAsFirstPage() {
        SwCompareDetail query = new SwCompareDetail();
        query.setPageOffset(Integer.valueOf(-3));
        query.setPageSize(Integer.valueOf(20));
        when(swCompareDetailService.queryCount(any(SwCompareDetail.class))).thenReturn(0);
        when(swCompareDetailService.queryPage(any(SwCompareDetail.class)))
                .thenReturn(new ArrayList<SwCompareDetail>());

        appService.loadDetails(query);

        assertEquals(Integer.valueOf(0), query.getBeginNum());
    }

    /**
     * 行偏移契约（R1-1）：{@code pageOffset=2}、{@code pageSize=20} → 折算 {@code beginNum=20}。
     */
    @Test
    public void shouldConvertDetailPageOffsetToRowOffset() {
        SwCompareDetail query = new SwCompareDetail();
        query.setProjectId("p1");
        query.setPageOffset(Integer.valueOf(2));
        query.setPageSize(Integer.valueOf(20));
        when(swCompareDetailService.queryCount(any(SwCompareDetail.class))).thenReturn(0);
        when(swCompareDetailService.queryPage(any(SwCompareDetail.class)))
                .thenReturn(new ArrayList<SwCompareDetail>());

        appService.loadDetails(query);

        assertEquals("行偏移 =（页码 - 1）×页大小", Integer.valueOf(20), query.getBeginNum());
    }

    // ==================== 辅助方法 ====================

    /**
     * 打桩：工程存在、无旧明细、无旧材料。
     */
    private void stubSingleProject() {
        when(swProjectService.findById("p1")).thenReturn(project());
        when(swCompareDetailService.queryByProjectId("p1")).thenReturn(new ArrayList<SwCompareDetail>());
        when(swMaterialItemService.queryPage(any(SwMaterialItem.class)))
                .thenReturn(new ArrayList<SwMaterialItem>());
    }

    /**
     * 构造工程实体。
     *
     * @return 工程
     */
    private SwProject project() {
        SwProject project = new SwProject();
        project.setId("p1");
        project.setProjectName("测试工程");
        return project;
    }

    /**
     * 构造一条已匹配作业。
     *
     * @param id       主键
     * @param jobName  作业名称
     * @param labor    作业人工
     * @param material 作业材料
     * @param machine  作业机械
     * @param total    作业合计
     * @param code     定额编码
     * @return 匹配结果
     */
    private SwJobMatch matchedJob(String id, String jobName, String labor, String material,
                                  String machine, String total, String code) {
        SwJobMatch job = new SwJobMatch();
        job.setId(id);
        job.setProjectId("p1");
        job.setJobName(jobName);
        job.setJobUnit("台");
        job.setSourceCode(code);
        job.setLaborQuota(new BigDecimal(labor));
        job.setMaterialQuota(new BigDecimal(material));
        job.setMachineQuota(new BigDecimal(machine));
        job.setTotalQuota(new BigDecimal(total));
        job.setMatchStatus(SwCompareAppService.MATCH_STATUS_MATCHED);
        return job;
    }

    /**
     * 构造一条定额条目。
     *
     * @param code     定额编码
     * @param labor    人工
     * @param material 材料
     * @param machine  机械
     * @param total    合计
     * @return 定额条目
     */
    private SwQuotaItem quota(String code, String labor, String material,
                              String machine, String total) {
        SwQuotaItem item = new SwQuotaItem();
        item.setId("q-" + code);
        item.setProjectId("p1");
        item.setQuotaCode(code);
        item.setLaborFee(new BigDecimal(labor));
        item.setMaterialFee(new BigDecimal(material));
        item.setMachineFee(new BigDecimal(machine));
        item.setTotalFee(new BigDecimal(total));
        return item;
    }

    /**
     * 构造一条超阈值明细行。
     *
     * @return 明细
     */
    private SwCompareDetail overThresholdRow() {
        SwCompareDetail row = new SwCompareDetail();
        row.setId("d1");
        row.setProjectId("p1");
        row.setJobMatchId("m1");
        row.setThresholdFlag(ThresholdMarker.FLAG_OVER_THRESHOLD);
        row.setDiffTotal(new BigDecimal("20.0000"));
        row.setVersion(Integer.valueOf(0));
        return row;
    }

    /**
     * 捕获落库的明细（断言只有一条）。
     *
     * @return 唯一的明细实体
     */
    @SuppressWarnings("unchecked")
    private SwCompareDetail captureSingleDetail() {
        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(swCompareDetailService).batchAdd(captor.capture());
        List<SwCompareDetail> rows = captor.getValue();
        assertEquals("应只落一条明细", 1, rows.size());
        return rows.get(0);
    }

    /**
     * 捕获落库的汇总行。
     *
     * @return 汇总行列表
     */
    @SuppressWarnings("unchecked")
    private List<SwCompareSummary> captureSummaries() {
        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(swCompareSummaryService).batchAdd(captor.capture());
        List<SwCompareSummary> rows = captor.getValue();
        return rows == null ? Collections.<SwCompareSummary>emptyList() : rows;
    }
}
