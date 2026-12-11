package com.bw.test.matchjob.txn;

import com.bw.biz.extract.model.SwProposalItem;
import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.biz.extract.service.ISwProposalItemService;
import com.bw.biz.extract.service.ISwQuotaItemService;
import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.biz.matchjob.service.ISwJobMatchService;
import com.bw.biz.matchjob.service.ISwStdJobRefService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.BwDicItems;
import com.bw.test.matchjob.dto.CandidateVO;
import com.bw.test.matchjob.dto.JobMatchVO;
import com.bw.test.matchjob.dto.MatchRunResp;
import com.bw.test.matchjob.dto.MatchSummaryVO;
import com.bw.test.matchjob.dto.UnmatchedVO;
import com.bw.test.matchjob.support.KeywordMatcher;
import com.bw.test.matchjob.support.QuotaCodeMatcher;
import com.bw.test.matchjob.support.StdJob;
import com.bw.test.matchjob.support.StandardJobProvider;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwJobMatchAppService} 单元测试，覆盖设计 03 §5.2 / §7.2 / §3.3 的核心分支。
 *
 * <p><b>覆盖点</b>：入参校验（工程ID为空 / 工程不存在）；模式归一；
 * 库不可用 → 抛需求文案且<b>不落任何结果</b>（不落部分结果）；
 * 幂等的「先删后插」；定额匹配四种结论（命中 / 多候选 / 无命中 / 格式异常）；
 * 工作量匹配三种结论（命中 / 无命中 / 工作量缺失仍命中）；
 * 汇总口径自洽；未匹配清单；候选查看（含截断兜底）；下拉数据源一致性；分页夹逼。</p>
 *
 * @author 开发工程师
 */
public class SwJobMatchAppServiceTest {

    /** 匹配结果服务替身。 */
    @Mock
    private ISwJobMatchService swJobMatchService;

    /** 标准作业条目服务替身。 */
    @Mock
    private ISwStdJobRefService swStdJobRefService;

    /** 定额条目服务替身。 */
    @Mock
    private ISwQuotaItemService swQuotaItemService;

    /** 工作量条目服务替身。 */
    @Mock
    private ISwProposalItemService swProposalItemService;

    /** 工程服务替身。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 数据源适配器替身。 */
    @Mock
    private StandardJobProvider standardJobProvider;

    /** 定额编码匹配器（用真实实现，判定逻辑已由 QuotaCodeMatcherTest 覆盖）。 */
    private QuotaCodeMatcher quotaCodeMatcher;

    /** 关键字匹配器（用真实实现）。 */
    private KeywordMatcher keywordMatcher;

    /** 被测对象，注入替身（spy，见 {@link #setUp()}）。 */
    private SwJobMatchAppService appService;

    /**
     * 初始化 Mockito 注解并装配真实匹配器。
     *
     * <p><b>为什么用 spy 覆盖 {@code currentUser()}</b>：{@code matchAll} 会读取当前登录用户写审计字段，
     * 而 {@code SysUserUtil.getUser()} 在无 Spring 上下文时会抛
     * 「系统未设置用户策略」。该方法在设计上就是为单测预留的替换点（包级可见），
     * 用 spy + {@code doReturn} 让它返回 {@code null}，从而在不依赖登录上下文的前提下
     * 覆盖审计字段为空的路径。</p>
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        quotaCodeMatcher = new QuotaCodeMatcher();
        keywordMatcher = new KeywordMatcher();

        // 用 spy 包住被测对象，替换掉对静态 SysUserUtil 的依赖
        SwJobMatchAppService real = new SwJobMatchAppService();
        appService = org.mockito.Mockito.spy(real);
        org.mockito.Mockito.doReturn(null).when(appService).currentUser();

        injectInto(appService, "swJobMatchService", swJobMatchService);
        injectInto(appService, "swStdJobRefService", swStdJobRefService);
        injectInto(appService, "swQuotaItemService", swQuotaItemService);
        injectInto(appService, "swProposalItemService", swProposalItemService);
        injectInto(appService, "swProjectService", swProjectService);
        injectInto(appService, "standardJobProvider", standardJobProvider);
        injectInto(appService, "quotaCodeMatcher", quotaCodeMatcher);
        injectInto(appService, "keywordMatcher", keywordMatcher);
    }

    /**
     * 通过反射向指定对象注入私有字段。
     *
     * <p><b>为什么不能只用 {@code @InjectMocks}</b>：被测对象是 spy（为覆盖
     * {@code currentUser()}），Mockito 不会对 spy 执行 {@code @InjectMocks} 的字段注入，
     * 故改为显式反射注入，保证替身一定就位。</p>
     *
     * @param target 目标对象
     * @param field  字段名
     * @param value  字段值
     */
    private void injectInto(Object target, String field, Object value) {
        try {
            java.lang.reflect.Field declared = SwJobMatchAppService.class.getDeclaredField(field);
            declared.setAccessible(true);
            declared.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("注入字段失败: " + field, e);
        }
    }

    /**
     * 构造工程实体。
     *
     * @param id            工程 ID
     * @param voltageLevel  电压等级，可为 {@code null}
     * @return 工程
     */
    private SwProject project(String id, String voltageLevel) {
        SwProject project = new SwProject();
        project.setId(id);
        project.setProjectName("测试工程");
        project.setVoltageLevel(voltageLevel);
        return project;
    }

    /**
     * 构造定额条目。
     *
     * @param id        主键
     * @param quotaCode 定额编码，可为 {@code null}
     * @param itemName  项目名称
     * @return 定额条目
     */
    private SwQuotaItem quotaItem(String id, String quotaCode, String itemName) {
        SwQuotaItem item = new SwQuotaItem();
        item.setId(id);
        item.setQuotaCode(quotaCode);
        item.setItemName(itemName);
        item.setUnit("台");
        item.setQuantity(new BigDecimal("2"));
        return item;
    }

    /**
     * 构造工作量条目。
     *
     * @param id       主键
     * @param workItem 工作事项
     * @param qty      工作量，可为 {@code null}
     * @param unit     单位，可为 {@code null}
     * @return 工作量条目
     */
    private SwProposalItem proposalItem(String id, String workItem, BigDecimal qty, String unit) {
        SwProposalItem item = new SwProposalItem();
        item.setId(id);
        item.setWorkItem(workItem);
        item.setWorkQty(qty);
        item.setWorkUnit(unit);
        return item;
    }

    /**
     * 构造 provider 返回的条目。
     *
     * @param id   主键
     * @param name 名称
     * @return 条目
     */
    private StdJob stdJob(String id, String name) {
        StdJob job = new StdJob();
        job.setId(id);
        job.setJobCode("CODE-" + id);
        job.setJobName(name);
        job.setJobUnit("台");
        job.setLaborQuota(new BigDecimal("3"));
        return job;
    }

    // ---------- 入参校验 ----------

    /**
     * 工程 ID 为空：抛 {@link IllegalArgumentException}，不查库。
     */
    @Test(expected = IllegalArgumentException.class)
    public void nullProjectIdShouldThrow() {
        appService.matchAll(null, "ALL");
    }

    /**
     * 工程不存在：抛 {@link IllegalArgumentException}。
     */
    @Test(expected = IllegalArgumentException.class)
    public void missingProjectShouldThrow() {
        when(swProjectService.findById("P1")).thenReturn(null);
        appService.matchAll("P1", "ALL");
    }

    // ---------- 库不可用 = 整体失败 ----------

    /**
     * <b>核心边界</b>：库不可用时抛需求文案，且<b>绝不</b>调用删除与插入
     * （不落部分结果，设计 §3.3 可用性）。
     */
    @Test
    public void unavailableLibraryShouldFailWithoutAnyWrite() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", "110kV"));
        when(standardJobProvider.isAvailable()).thenReturn(false);

        try {
            appService.matchAll("P1", "ALL");
            assertTrue("库不可用必须抛异常", false);
        } catch (IllegalStateException e) {
            assertEquals(SwJobMatchAppService.MSG_QUOTA_LIB_DOWN, e.getMessage());
        }

        verify(swJobMatchService, never()).deleteByProjectId(anyString());
        verify(swJobMatchService, never()).batchAdd(anyList());
    }

    /**
     * 只跑工作量匹配时，失败文案应换成「标准作业库不可用」（文案与执行范围对应）。
     */
    @Test
    public void proposalOnlyModeShouldUseProposalMessage() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", null));
        when(standardJobProvider.isAvailable()).thenReturn(false);

        try {
            appService.matchAll("P1", "PROPOSAL");
            assertTrue(false);
        } catch (IllegalStateException e) {
            assertEquals(SwJobMatchAppService.MSG_PROPOSAL_LIB_DOWN, e.getMessage());
        }
    }

    // ---------- 幂等：先删后插 ----------

    /**
     * 重跑匹配：必须先按工程删除旧结果再插入（设计 §3.3 ①）。
     */
    @Test
    public void shouldDeleteBeforeInsert() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", "110kV"));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        when(swQuotaItemService.queryList(any(SwQuotaItem.class)))
                .thenReturn(Collections.singletonList(quotaItem("Q1", "Q-110", "更换隔离开关")));
        when(standardJobProvider.findByQuotaCode("Q-110"))
                .thenReturn(Collections.singletonList(stdJob("J1", "更换隔离开关")));

        appService.matchAll("P1", "QUOTA");

        verify(swJobMatchService).deleteByProjectId("P1");
        verify(swJobMatchService).batchAdd(anyList());
    }

    // ---------- 定额匹配四种结论 ----------

    /**
     * 定额匹配命中：应绑定作业条目与四维基准（冗余供 05 使用）。
     */
    @Test
    public void quotaMatchedShouldBindJobAndQuotas() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", "110kV"));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        when(swQuotaItemService.queryList(any(SwQuotaItem.class)))
                .thenReturn(Collections.singletonList(quotaItem("Q1", "Q-110", "更换隔离开关")));
        when(standardJobProvider.findByQuotaCode("Q-110"))
                .thenReturn(Collections.singletonList(stdJob("J1", "更换隔离开关")));

        MatchRunResp resp = appService.matchAll("P1", "QUOTA");

        assertEquals("SUCCESS", resp.getStatus());
        assertEquals(1, resp.getMatchedCount());
        assertEquals(0, resp.getUnmatchedCount());

        SwJobMatch saved = captureSingleBatch();
        assertEquals("MATCHED", saved.getMatchStatus());
        assertEquals("J1", saved.getJobId());
        assertEquals("更换隔离开关", saved.getJobName());
        assertNotNull(saved.getLaborQuota());
        assertEquals("QUOTA", saved.getSourceType());
        assertEquals("Q1", saved.getSourceId());
        assertEquals("Q-110", saved.getSourceCode());
    }

    /**
     * 定额匹配多候选：应标注「存在多条候选」并记录候选数。
     */
    @Test
    public void quotaMultiCandidateShouldBeFlagged() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", "110kV"));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        when(swQuotaItemService.queryList(any(SwQuotaItem.class)))
                .thenReturn(Collections.singletonList(quotaItem("Q1", "Q-110", "更换隔离开关")));
        StdJob first = stdJob("J1", "更换隔离开关");
        first.setVoltageLevel("110kV");
        StdJob second = stdJob("J2", "更换隔离开关");
        second.setVoltageLevel("110kV");
        when(standardJobProvider.findByQuotaCode("Q-110")).thenReturn(Arrays.asList(first, second));

        MatchRunResp resp = appService.matchAll("P1", "QUOTA");

        assertEquals(1, resp.getMultiCandidateCount());
        SwJobMatch saved = captureSingleBatch();
        assertEquals(Integer.valueOf(2), saved.getCandidateCount());
        assertEquals("存在多条候选", saved.getDataIssue());
        assertTrue(saved.getCandidateIds().contains("J1"));
    }

    /**
     * 定额匹配无命中：落 {@code UNMATCHED} 并写明原因（BR-003 未匹配零静默）。
     */
    @Test
    public void quotaNotMatchedShouldPersistUnmatchedRow() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", "110kV"));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        when(swQuotaItemService.queryList(any(SwQuotaItem.class)))
                .thenReturn(Collections.singletonList(quotaItem("Q1", "Q-999", "未知项目")));
        when(standardJobProvider.findByQuotaCode("Q-999")).thenReturn(new ArrayList<StdJob>());

        MatchRunResp resp = appService.matchAll("P1", "QUOTA");

        assertEquals(0, resp.getMatchedCount());
        assertEquals(1, resp.getUnmatchedCount());
        SwJobMatch saved = captureSingleBatch();
        assertEquals("UNMATCHED", saved.getMatchStatus());
        assertEquals(QuotaCodeMatcher.REASON_NOT_FOUND, saved.getUnmatchReason());
        assertNull(saved.getJobId());
        assertEquals(Integer.valueOf(0), saved.getCandidateCount());
    }

    /**
     * 定额编码为空：判「定额编码格式异常」（区别于全库无命中）。
     */
    @Test
    public void blankQuotaCodeShouldBeBadFormat() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", "110kV"));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        when(swQuotaItemService.queryList(any(SwQuotaItem.class)))
                .thenReturn(Collections.singletonList(quotaItem("Q1", null, "无编码项目")));

        appService.matchAll("P1", "QUOTA");

        SwJobMatch saved = captureSingleBatch();
        assertEquals("UNMATCHED", saved.getMatchStatus());
        assertEquals(QuotaCodeMatcher.REASON_BAD_CODE, saved.getUnmatchReason());
    }

    // ---------- 工作量匹配三种结论 ----------

    /**
     * 工作量匹配命中：应记录命中关键字。
     */
    @Test
    public void proposalMatchedShouldRecordKeyword() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", null));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        SwProposalItem item = proposalItem("P1I", "更换隔离开关", new BigDecimal("5"), "台");
        item.setKeyword("更换隔离开关");
        when(swProposalItemService.queryByProjectId("P1")).thenReturn(Collections.singletonList(item));
        when(standardJobProvider.findByKeyword("更换隔离开关"))
                .thenReturn(Collections.singletonList(stdJob("J1", "更换隔离开关")));

        MatchRunResp resp = appService.matchAll("P1", "PROPOSAL");

        assertEquals(1, resp.getMatchedCount());
        SwJobMatch saved = captureSingleBatch();
        assertEquals("MATCHED", saved.getMatchStatus());
        assertEquals("PROPOSAL", saved.getSourceType());
        assertEquals("更换隔离开关", saved.getMatchedKeyword());
        // PROPOSAL 侧无定额编码（设计 §4.2「PROPOSAL 时为空」）
        assertNull(saved.getSourceCode());
    }

    /**
     * 工作量无命中：落 {@code UNMATCHED} + 「关键字无命中」。
     */
    @Test
    public void proposalNoKeywordShouldBeUnmatched() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", null));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        when(swProposalItemService.queryByProjectId("P1"))
                .thenReturn(Collections.singletonList(
                        proposalItem("P1I", "不存在的作业", new BigDecimal("5"), "台")));
        when(standardJobProvider.findByKeyword("不存在的作业")).thenReturn(new ArrayList<StdJob>());

        appService.matchAll("P1", "PROPOSAL");

        SwJobMatch saved = captureSingleBatch();
        assertEquals("UNMATCHED", saved.getMatchStatus());
        assertEquals(KeywordMatcher.REASON_NO_KEYWORD, saved.getUnmatchReason());
    }

    /**
     * 工作量缺失：<b>仍判已匹配</b>并标注「工作量缺失」（BR-006）。
     */
    @Test
    public void proposalMissingQtyShouldStillMatchWithIssue() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", null));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        when(swProposalItemService.queryByProjectId("P1"))
                .thenReturn(Collections.singletonList(proposalItem("P1I", "更换隔离开关", null, null)));
        when(standardJobProvider.findByKeyword("更换隔离开关"))
                .thenReturn(Collections.singletonList(stdJob("J1", "更换隔离开关")));

        appService.matchAll("P1", "PROPOSAL");

        SwJobMatch saved = captureSingleBatch();
        assertEquals("MATCHED", saved.getMatchStatus());
        assertNotNull(saved.getDataIssue());
        assertTrue(saved.getDataIssue().contains(KeywordMatcher.ISSUE_QTY_MISSING));
    }

    // ---------- 模式与空输入 ----------

    /**
     * 非法模式归一为 ALL：两类都跑。
     */
    @Test
    public void invalidModeShouldFallBackToAll() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", "110kV"));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        when(swQuotaItemService.queryList(any(SwQuotaItem.class)))
                .thenReturn(Collections.singletonList(quotaItem("Q1", "Q-110", "更换隔离开关")));
        when(swProposalItemService.queryByProjectId("P1"))
                .thenReturn(Collections.singletonList(
                        proposalItem("P1I", "更换隔离开关", new BigDecimal("1"), "台")));
        when(standardJobProvider.findByQuotaCode("Q-110"))
                .thenReturn(Collections.singletonList(stdJob("J1", "更换隔离开关")));
        when(standardJobProvider.findByKeyword("更换隔离开关"))
                .thenReturn(Collections.singletonList(stdJob("J1", "更换隔离开关")));

        MatchRunResp resp = appService.matchAll("P1", "NOT_A_MODE");

        // 两类各 1 条，模式归一为 ALL 才会得到 2
        assertEquals(2, resp.getMatchedCount());
    }

    /**
     * 工程无定额条目也无工作量条目：不抛异常，计数全 0，且仍执行删除（清理旧结果）。
     */
    @Test
    public void emptyProjectShouldSucceedWithZeroCounts() {
        when(swProjectService.findById("P1")).thenReturn(project("P1", "110kV"));
        when(standardJobProvider.isAvailable()).thenReturn(true);
        when(swQuotaItemService.queryList(any(SwQuotaItem.class))).thenReturn(new ArrayList<SwQuotaItem>());
        when(swProposalItemService.queryByProjectId("P1")).thenReturn(new ArrayList<SwProposalItem>());

        MatchRunResp resp = appService.matchAll("P1", "ALL");

        assertEquals("SUCCESS", resp.getStatus());
        assertEquals(0, resp.getMatchedCount());
        assertEquals(0, resp.getUnmatchedCount());
        verify(swJobMatchService).deleteByProjectId("P1");
        verify(swJobMatchService, never()).batchAdd(anyList());
    }

    // ---------- 汇总口径 ----------

    /**
     * 汇总：总数 = 已匹配 + 未匹配（未匹配同样落库，故必然自洽）。
     */
    @Test
    public void summaryShouldBeConsistent() {
        when(swJobMatchService.countByTypeAndStatus("P1", "QUOTA", "MATCHED")).thenReturn(3);
        when(swJobMatchService.countByTypeAndStatus("P1", "QUOTA", "UNMATCHED")).thenReturn(2);
        when(swJobMatchService.countByTypeAndStatus("P1", "PROPOSAL", "MATCHED")).thenReturn(1);
        when(swJobMatchService.countByTypeAndStatus("P1", "PROPOSAL", "UNMATCHED")).thenReturn(4);
        when(swJobMatchService.countMultiCandidate("P1")).thenReturn(2);

        MatchSummaryVO summary = appService.summary("P1");

        assertEquals(5, summary.getQuotaTotal());
        assertEquals(3, summary.getQuotaMatched());
        assertEquals(2, summary.getQuotaUnmatched());
        assertEquals(5, summary.getProposalTotal());
        assertEquals(2, summary.getMultiCandidateCount());
    }

    /**
     * 汇总：工程 ID 为空抛异常。
     */
    @Test(expected = IllegalArgumentException.class)
    public void summaryWithBlankProjectShouldThrow() {
        appService.summary("  ");
    }

    // ---------- 未匹配清单 ----------

    /**
     * 未匹配清单：原因原样透出，不做展示层二次推断。
     */
    @Test
    public void unmatchedShouldPassThroughReason() {
        SwJobMatch row = new SwJobMatch();
        row.setSourceType("QUOTA");
        row.setSourceCode("Q-999");
        row.setSourceName("未知项目");
        row.setUnmatchReason(QuotaCodeMatcher.REASON_NOT_FOUND);
        row.setDataIssue("数值格式异常");
        when(swJobMatchService.queryUnmatched("P1", null)).thenReturn(Collections.singletonList(row));

        List<UnmatchedVO> list = appService.unmatched("P1", null);

        assertEquals(1, list.size());
        assertEquals(QuotaCodeMatcher.REASON_NOT_FOUND, list.get(0).getUnmatchReason());
        assertEquals("数值格式异常", list.get(0).getDataIssue());
    }

    /**
     * 未匹配清单：工程 ID 为空抛异常。
     */
    @Test(expected = IllegalArgumentException.class)
    public void unmatchedWithBlankProjectShouldThrow() {
        appService.unmatched("", null);
    }

    // ---------- 候选查看 ----------

    /**
     * 候选查看：按落库的 {@code candidate_ids} 回查，并标记选中项。
     */
    @Test
    public void candidatesShouldMarkSelected() {
        SwJobMatch match = new SwJobMatch();
        match.setId("M1");
        match.setSourceCode("Q-110");
        match.setSourceType("QUOTA");
        match.setJobId("J1");
        match.setCandidateIds("J1,J2");
        when(swJobMatchService.findMatchById("M1")).thenReturn(match);

        SwStdJobRef ref1 = new SwStdJobRef();
        ref1.setId("J1");
        ref1.setJobName("条目一");
        SwStdJobRef ref2 = new SwStdJobRef();
        ref2.setId("J2");
        ref2.setJobName("条目二");
        when(swStdJobRefService.findByIds(Arrays.asList("J1", "J2")))
                .thenReturn(Arrays.asList(ref1, ref2));

        List<CandidateVO> list = appService.candidates("M1");

        assertEquals(2, list.size());
        assertTrue(list.get(0).isSelected());
        assertFalse(list.get(1).isSelected());
    }

    /**
     * 候选查看：{@code candidate_ids} 为空时按来源编码实时重查（设计 §14 第 6 项兜底）。
     */
    @Test
    public void candidatesShouldRequeryWhenIdsMissing() {
        SwJobMatch match = new SwJobMatch();
        match.setId("M1");
        match.setSourceCode("Q-110");
        match.setSourceType("QUOTA");
        match.setCandidateIds(null);
        when(swJobMatchService.findMatchById("M1")).thenReturn(match);
        when(standardJobProvider.findByQuotaCode("Q-110"))
                .thenReturn(Collections.singletonList(stdJob("J9", "重查到的条目")));

        SwStdJobRef ref = new SwStdJobRef();
        ref.setId("J9");
        ref.setJobName("重查到的条目");
        when(swStdJobRefService.findByIds(Collections.singletonList("J9")))
                .thenReturn(Collections.singletonList(ref));

        List<CandidateVO> list = appService.candidates("M1");

        assertEquals(1, list.size());
        assertEquals("J9", list.get(0).getJobId());
        assertFalse(list.get(0).isSelected());
    }

    /**
     * 候选查看：匹配结果不存在时抛异常。
     */
    @Test(expected = IllegalArgumentException.class)
    public void candidatesWithMissingMatchShouldThrow() {
        when(swJobMatchService.findMatchById("NOPE")).thenReturn(null);
        appService.candidates("NOPE");
    }

    // ---------- 分页与投影 ----------

    /**
     * 匹配结果分页：{@code pageSize} 超上限应夹到 100，{@code pageOffset} 小于 1（框架 setter 归一为 1）按首页。
     */
    @Test
    public void loadMatchesShouldClampPaging() {
        SwJobMatch query = new SwJobMatch();
        query.setProjectId("P1");
        query.setPageOffset(Integer.valueOf(-5));
        query.setPageSize(Integer.valueOf(9999));
        when(swJobMatchService.queryCount(any(SwJobMatch.class))).thenReturn(0);
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(new ArrayList<SwJobMatch>());

        appService.loadMatches(query);

        assertEquals(Integer.valueOf(0), query.getBeginNum());
        assertEquals(Integer.valueOf(100), query.getPageSize());
    }

    /**
     * 行偏移契约（R1-1）：{@code pageOffset=2}、{@code pageSize=25} → 折算 {@code beginNum=25}。
     */
    @Test
    public void loadMatchesShouldConvertPageOffsetToRowOffset() {
        SwJobMatch query = new SwJobMatch();
        query.setProjectId("P1");
        query.setPageOffset(Integer.valueOf(2));
        query.setPageSize(Integer.valueOf(25));
        when(swJobMatchService.queryCount(any(SwJobMatch.class))).thenReturn(0);
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(new ArrayList<SwJobMatch>());

        appService.loadMatches(query);

        assertEquals("行偏移 =（页码 - 1）×页大小", Integer.valueOf(25), query.getBeginNum());
    }

    /**
     * 匹配结果分页：视图对象只含列表列，内部字段不上送。
     */
    @Test
    public void loadMatchesShouldProjectToVo() {
        SwJobMatch row = new SwJobMatch();
        row.setId("M1");
        row.setProjectId("P1");
        row.setSourceId("SRC1");
        row.setJobId("J1");
        row.setJobName("条目一");
        row.setCandidateIds("J1,J2");
        row.setMatchStatus("MATCHED");
        when(swJobMatchService.queryCount(any(SwJobMatch.class))).thenReturn(1);
        when(swJobMatchService.queryPage(any(SwJobMatch.class))).thenReturn(Collections.singletonList(row));

        com.bw.core.dto.PageResp<JobMatchVO> page = appService.loadMatches(new SwJobMatch());

        assertEquals(1, page.getCount());
        assertEquals(1, page.getItems().size());
        JobMatchVO vo = page.getItems().get(0);
        assertEquals("M1", vo.getId());
        assertEquals("条目一", vo.getJobName());
        assertEquals("MATCHED", vo.getMatchStatus());
    }

    // ---------- 下拉数据源 ----------

    /**
     * 下拉数据源：{@code dicItems[].name} 必须等于前端字段 prop（sourceType / matchStatus），
     * 且取值与 {@code docs/sql/02-dict.sql} 的 {@code code_value} 逐字一致。
     */
    @Test
    public void getDicsShouldMatchFrontendPropsAndDictValues() {
        List<BwDicItems> items = appService.getDics("index", new SwJobMatch());
        assertEquals(2, items.size());

        BwDicItems sourceType = items.get(0);
        assertEquals("sourceType", sourceType.getName());
        List<Map<String, String>> sourceValues = sourceType.getValues();
        assertEquals("QUOTA", sourceValues.get(0).get("value"));
        assertEquals("定额条目", sourceValues.get(0).get("label"));
        assertEquals("PROPOSAL", sourceValues.get(1).get("value"));
        assertEquals("技术实施方案", sourceValues.get(1).get("label"));

        BwDicItems matchStatus = items.get(1);
        assertEquals("matchStatus", matchStatus.getName());
        List<Map<String, String>> statusValues = matchStatus.getValues();
        assertEquals("MATCHED", statusValues.get(0).get("value"));
        assertEquals("已匹配", statusValues.get(0).get("label"));
        assertEquals("UNMATCHED", statusValues.get(1).get("value"));
        assertEquals("未匹配", statusValues.get(1).get("label"));
    }

    /**
     * 取出本轮单条批次插入的内容，供断言落库字段。
     *
     * @return 唯一一条被插入的匹配结果
     */
    @SuppressWarnings("unchecked")
    private SwJobMatch captureSingleBatch() {
        org.mockito.ArgumentCaptor<List> captor =
                org.mockito.ArgumentCaptor.forClass(List.class);
        verify(swJobMatchService).batchAdd(captor.capture());
        List<List> allBatches = captor.getAllValues();
        assertFalse("必须有落库批次", allBatches.isEmpty());
        List<SwJobMatch> first = allBatches.get(0);
        assertEquals(1, first.size());
        return first.get(0);
    }
}
