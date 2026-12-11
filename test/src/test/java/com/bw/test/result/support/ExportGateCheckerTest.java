package com.bw.test.result.support;

import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.dto.ProjectQueryParam;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.test.result.dto.ExportBatchRequest;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link ExportGateChecker} 的单元测试，对齐设计 06 §5.2.3「导出前置校验」三条文案
 * 与 BR-003「只有已完成且已匹配作业数 &gt; 0 的工程可导出」。
 *
 * <p><b>覆盖点</b>：① 未选导出范围（{@code null} / 空串 / 全空格）→「请选择导出范围」，
 * 且此时<b>不查库</b>；② MANUAL 且未勾工程 →「请至少选择一个工程」，实现把它前移到取数之前，
 * 空勾选不会被误判成「系统里没有已完成工程」（与设计序号的差异已在类注释声明）；
 * ③ 候选集为空 →「暂无可导出的已完成工程，请先完成处理」；④ 候选全是已完成但匹配数为 0 →
 * 「所选工程无对比结果可导出」（与 ③ 必须区分，否则用户不知道该等处理还是该重算）；
 * ⑤ 部分放行时 included 只含合格工程、excluded 带中文原因、说明行文本含工程名与原因；
 * ⑥ 全部合格时 excluded 为空且说明文本为 {@code null}；⑦ MANUAL 勾选了库里已无的工程 →
 * 该工程以「工程不存在或已删除」进说明行，其余照常放行；⑧ FILTERED 只按造价文件类型收集候选，
 * 不合格的其他工程连说明行都不该出现；⑨ 范围大小写与空格归一化；⑩ 脏候选行（{@code null}
 * 或无工程 ID）跳过不判门禁。</p>
 *
 * <p><b>测试替身策略</b>：{@link ISwResultQueryService} 用 Mockito 替身，
 * {@code queryAllProjectExportRows} 用 {@code any()} 匹配（实现传的是 {@code null} 参数，
 * 类型化 {@code any(Class)} 不匹配 {@code null}），另用 captor 核对「门禁取数不带名称模糊条件」；
 * {@link ExportDictTexts} 替身把状态码翻成可控中文，用于核对排除原因文案拼装。</p>
 *
 * @author 开发工程师
 */
public class ExportGateCheckerTest {

    /** 只读查询服务替身。 */
    private ISwResultQueryService queryService;

    /** 字典翻译器替身。 */
    private ExportDictTexts dictTexts;

    /** 被测门禁。 */
    private ExportGateChecker checker;

    /**
     * 装配门禁并打桩状态字典。
     */
    @Before
    public void setUp() {
        queryService = Mockito.mock(ISwResultQueryService.class);
        dictTexts = Mockito.mock(ExportDictTexts.class);
        checker = new ExportGateChecker();
        ReflectionTestUtils.setField(checker, "swResultQueryService", queryService);
        ReflectionTestUtils.setField(checker, "exportDictTexts", dictTexts);
        Mockito.when(dictTexts.projectStatusText("RUNNING")).thenReturn("处理中");
    }

    /**
     * §5.2.3 入参必填：范围为 {@code null}、空串、全空格都拒绝为「请选择导出范围」，
     * 并且一次库都不查（拒绝要发生在取数之前）。
     */
    @Test
    public void shouldRejectWhenExportScopeMissing() {
        assertRejectedWithScope("", ExportGateChecker.MSG_NO_SCOPE);
        assertRejectedWithScope("   ", ExportGateChecker.MSG_NO_SCOPE);

        ExportGateOutcome outcome = checker.check(requestWithScope(null));
        assertTrue("无范围必须拒绝", outcome.isRejected());
        assertEquals("文案逐字", "请选择导出范围", outcome.getRejectedMessage());
        assertEquals("拒绝时不得带出任何工程", 0, outcome.getIncluded().size());
        Mockito.verify(queryService, Mockito.never())
                .queryAllProjectExportRows(ArgumentMatchers.<ProjectQueryParam>any());
    }

    /**
     * 校验顺序（实现与设计序号的唯一差异）：MANUAL 且未勾工程时直接给「请至少选择一个工程」，
     * <b>不查库</b>——即便库里确实一个已完成工程都没有，也不能把用户的漏勾说成系统没数据。
     * 勾选清单为 {@code null} 与空清单同口径。
     */
    @Test
    public void shouldRejectManualScopeWithoutSelectionBeforeQuerying() {
        ExportBatchRequest nullSelection = requestWithScope(ExportBatchRequest.SCOPE_MANUAL);
        nullSelection.setProjectIds(null);
        assertEquals(ExportGateChecker.MSG_NO_PROJECT_SELECTED,
                checker.check(nullSelection).getRejectedMessage());

        ExportBatchRequest emptySelection = requestWithScope(ExportBatchRequest.SCOPE_MANUAL);
        emptySelection.setProjectIds(new ArrayList<String>());
        ExportGateOutcome outcome = checker.check(emptySelection);
        assertTrue(outcome.isRejected());
        assertEquals("未勾工程不得说成「暂无可导出的已完成工程」", "请至少选择一个工程",
                outcome.getRejectedMessage());
        Mockito.verify(queryService, Mockito.never())
                .queryAllProjectExportRows(ArgumentMatchers.<ProjectQueryParam>any());
    }

    /**
     * 范围大小写与空格归一化：「 manual 」「 all 」等上送形态按标准范围处理
     * （前端与接口拼接传来的值不一定规整，不能因大小写静默拒绝）。
     */
    @Test
    public void shouldNormalizeScopeCaseAndPadding() {
        ExportBatchRequest manual = requestWithScope(" manual ");
        manual.setProjectIds(new ArrayList<String>());
        assertEquals(ExportGateChecker.MSG_NO_PROJECT_SELECTED, checker.check(manual).getRejectedMessage());

        stubProjects(row("P1", "甲站", "DONE", 3, "ZJD"));
        ExportGateOutcome all = checker.check(requestWithScope("all"));
        assertFalse("小写 all 按全部范围放行", all.isRejected());
        assertEquals(1, all.getIncluded().size());
    }

    /**
     * §5.2.3 校验 1：库里没有任何工程（空集合，以及查询服务返回 {@code null} 的兜底）
     * →「暂无可导出的已完成工程，请先完成处理」；门禁取数不带工程名称模糊条件。
     */
    @Test
    public void shouldRejectWhenNoCandidateProjectsAtAll() {
        Mockito.when(queryService.queryAllProjectExportRows(ArgumentMatchers.<ProjectQueryParam>any()))
                .thenReturn(new ArrayList<ExportableProjectRow>());
        ExportGateOutcome empty = checker.check(requestWithScope(ExportBatchRequest.SCOPE_ALL));
        assertTrue(empty.isRejected());
        assertEquals("暂无可导出的已完成工程，请先完成处理", empty.getRejectedMessage());

        Mockito.when(queryService.queryAllProjectExportRows(ArgumentMatchers.<ProjectQueryParam>any()))
                .thenReturn(null);
        assertEquals(ExportGateChecker.MSG_NO_EXPORTABLE,
                checker.check(requestWithScope(ExportBatchRequest.SCOPE_ALL)).getRejectedMessage());

        ArgumentCaptor<ProjectQueryParam> captor = ArgumentCaptor.forClass(ProjectQueryParam.class);
        Mockito.verify(queryService, Mockito.times(2)).queryAllProjectExportRows(captor.capture());
        assertNull("门禁要全量工程，不按名称过滤", captor.getValue());
    }

    /**
     * §5.2.3 校验 2：候选工程都已完成但已匹配作业数为 0 →「所选工程无对比结果可导出」，
     * 而不是「暂无可导出的已完成工程」——两条文案对应两种不同的用户动作。
     */
    @Test
    public void shouldRejectWithNoCompareResultWhenEveryDoneProjectHasZeroMatches() {
        stubProjects(row("P1", "甲站", "DONE", 0, "ZJD"), row("P2", "乙站", "done", 0, "ZJD"));

        ExportGateOutcome outcome = checker.check(requestWithScope(ExportBatchRequest.SCOPE_ALL));

        assertTrue(outcome.isRejected());
        assertEquals("所选工程无对比结果可导出", outcome.getRejectedMessage());
        assertEquals("拒绝时不放行任何工程", 0, outcome.getIncluded().size());
    }

    /**
     * 已完成判定用状态码而非中文：候选全是 RUNNING / PENDING 时属于「还没处理完」，
     * 文案回到「暂无可导出的已完成工程」（此时没有任何已完成工程，不该说成无对比结果）。
     * 状态码比较区分大小写，小写 {@code done} 不算已完成。
     */
    @Test
    public void shouldRejectAsNoExportableWhenNoCandidateIsDone() {
        stubProjects(row("P1", "甲站", "RUNNING", 5, "ZJD"), row("P2", "乙站", "PENDING", 9, "ZJD"),
                row("P3", "丙站", "done", 7, "ZJD"));

        ExportGateOutcome outcome = checker.check(requestWithScope(ExportBatchRequest.SCOPE_ALL));

        assertTrue(outcome.isRejected());
        assertEquals(ExportGateChecker.MSG_NO_EXPORTABLE, outcome.getRejectedMessage());
    }

    /**
     * 部分放行：合格工程进 included（顺序保持取数顺序），未完成与无对比结果的工程进 excluded
     * 并带中文原因（未完成原因里带字典翻译出的状态中文），说明行文本含工程名与原因，
     * 供 Sheet 第二行「被排除工程：…」使用（需求 UC-002 扩展流程）。
     */
    @Test
    public void shouldPassQualifiedProjectsAndRecordExcludedReasons() {
        stubProjects(row("P1", "甲站110kV新建工程", "DONE", 5, "ZJD"),
                row("P2", "乙站35kV改造工程", "RUNNING", 8, "ZJD"),
                row("P3", "丙站220kV扩建工程", "DONE", 0, "ZJD"));

        ExportGateOutcome outcome = checker.check(requestWithScope(ExportBatchRequest.SCOPE_ALL));

        assertFalse("有合格工程就要放行", outcome.isRejected());
        assertEquals(1, outcome.getIncluded().size());
        assertEquals("P1", outcome.getIncluded().get(0).getProjectId());
        assertEquals(2, outcome.getExcluded().size());
        assertEquals("乙站35kV改造工程", outcome.getExcluded().get(0).getProjectName());
        assertEquals("未完成处理：处理中", outcome.getExcluded().get(0).getReason());
        assertEquals("P3", outcome.getExcluded().get(1).getProjectId());
        assertEquals("无对比结果", outcome.getExcluded().get(1).getReason());

        String notes = outcome.describeExcluded();
        assertTrue("说明行要有前缀", notes.startsWith("被排除工程："));
        assertTrue("说明行含被排除工程名", notes.contains("乙站35kV改造工程（未完成处理：处理中）"));
        assertTrue("说明行含第二个被排除工程", notes.contains("丙站220kV扩建工程（无对比结果）"));
    }

    /**
     * 全部合格时不产出说明行：excluded 为空清单（不是 {@code null}，调用方可直接遍历），
     * {@code describeExcluded()} 返回 {@code null}，导出器据此<b>不写</b>第二行（BR-009）。
     */
    @Test
    public void shouldLeaveExcludedEmptyAndNotesNullWhenAllQualify() {
        stubProjects(row("P1", "甲站", "DONE", 5, "ZJD"), row("P2", "乙站", "DONE", 1, "PDF"));

        ExportGateOutcome outcome = checker.check(requestWithScope(ExportBatchRequest.SCOPE_ALL));

        assertFalse(outcome.isRejected());
        assertEquals(2, outcome.getIncluded().size());
        assertTrue(outcome.getExcluded().isEmpty());
        assertNull("无排除项时不产出说明文本", outcome.describeExcluded());
    }

    /**
     * MANUAL 勾选了库里已无（已删除）的工程：该工程以「工程不存在或已删除」进说明行，
     * 库里还在且合格的工程照常放行——不能因为一个失效勾选就整单失败。
     */
    @Test
    public void shouldReportSelectedProjectsMissingFromDatabase() {
        stubProjects(row("P1", "甲站", "DONE", 3, "ZJD"));
        ExportBatchRequest req = requestWithScope(ExportBatchRequest.SCOPE_MANUAL);
        req.setProjectIds(Arrays.asList("P1", "P404"));

        ExportGateOutcome outcome = checker.check(req);

        assertFalse("失效勾选不影响其余工程导出", outcome.isRejected());
        assertEquals(1, outcome.getIncluded().size());
        assertEquals(1, outcome.getExcluded().size());
        assertEquals("P404", outcome.getExcluded().get(0).getProjectId());
        assertEquals("工程不存在或已删除", outcome.getExcluded().get(0).getReason());
        assertTrue("说明行要能定位到失效工程", outcome.describeExcluded().contains("P404（工程不存在或已删除）"));
    }

    /**
     * MANUAL 勾选项里的空格与空值容错：带首尾空格的 ID 去空格后照样匹配到工程，
     * 空串与 {@code null} 项既不匹配也不算「库里已无」（否则说明行会冒出无意义的排除项）。
     */
    @Test
    public void shouldTrimAndSkipBlankSelectedIds() {
        stubProjects(row("P1", "甲站", "DONE", 3, "ZJD"));
        ExportBatchRequest req = requestWithScope(ExportBatchRequest.SCOPE_MANUAL);
        req.setProjectIds(Arrays.asList(" P1 ", "", null));

        ExportGateOutcome outcome = checker.check(req);

        assertFalse(outcome.isRejected());
        assertEquals(1, outcome.getIncluded().size());
        assertTrue("空串与 null 不算失效勾选", outcome.getExcluded().isEmpty());
    }

    /**
     * MANUAL 勾选项全部失效（库里一个都没有）：候选为空 → 按「暂无可导出的已完成工程」整单拒绝，
     * 不产出只含说明行的空文件。
     */
    @Test
    public void shouldRejectWhenEverySelectedProjectIsMissing() {
        stubProjects(row("P1", "甲站", "DONE", 3, "ZJD"));
        ExportBatchRequest req = requestWithScope(ExportBatchRequest.SCOPE_MANUAL);
        req.setProjectIds(Arrays.asList("P404", "P405"));

        ExportGateOutcome outcome = checker.check(req);

        assertTrue(outcome.isRejected());
        assertEquals(ExportGateChecker.MSG_NO_EXPORTABLE, outcome.getRejectedMessage());
    }

    /**
     * FILTERED 范围只按<b>工程级</b>条件（造价文件类型）收集候选：不匹配的工程连排除清单都不进
     * （差异标记 / 命中维度是明细行级条件，只影响写多少行，不影响选哪些工程）；
     * 未填造价文件类型时按全部候选处理。
     */
    @Test
    public void shouldCollectFilteredCandidatesByCostFileTypeOnly() {
        stubProjects(row("P1", "甲站", "DONE", 3, "ZJD"), row("P2", "乙站", "DONE", 4, "PDF"),
                row("P3", "丙站", "RUNNING", 2, "ZJD"));
        ExportBatchRequest req = requestWithScope(ExportBatchRequest.SCOPE_FILTERED);
        req.setFilterCostFileType("ZJD");

        ExportGateOutcome outcome = checker.check(req);

        assertFalse(outcome.isRejected());
        assertEquals("只收造价文件类型匹配的工程", 1, outcome.getIncluded().size());
        assertEquals("P1", outcome.getIncluded().get(0).getProjectId());
        assertEquals("未匹配的工程不进排除清单", 1, outcome.getExcluded().size());
        assertEquals("P3", outcome.getExcluded().get(0).getProjectId());

        ExportGateOutcome noType = checker.check(requestWithScope(ExportBatchRequest.SCOPE_FILTERED));
        assertFalse(noType.isRejected());
        assertEquals("未填类型即全部候选", 2, noType.getIncluded().size());
        assertEquals(1, noType.getExcluded().size());
    }

    /**
     * 未知导出范围（设计只定义 ALL / FILTERED / MANUAL）：不猜语义，收不到候选 →
     * 按「暂无可导出的已完成工程」拒绝。锁定该兜底口径，避免后来者把未知范围静默当成 ALL。
     */
    @Test
    public void shouldRejectUnknownScopeInsteadOfGuessingItAsAll() {
        stubProjects(row("P1", "甲站", "DONE", 3, "ZJD"));

        ExportGateOutcome outcome = checker.check(requestWithScope("WHOLE_PROJECT"));

        assertTrue("未知范围不得静默放行", outcome.isRejected());
        assertEquals(ExportGateChecker.MSG_NO_EXPORTABLE, outcome.getRejectedMessage());
        Mockito.verify(queryService).queryAllProjectExportRows(ArgumentMatchers.<ProjectQueryParam>any());
    }

    /**
     * 脏候选行容错：查询服务返回 {@code null} 行与无工程 ID 的行都跳过，不参与门禁判定，
     * 也不进排除清单（没有 ID 的工程无法向用户说明）。
     */
    @Test
    public void shouldSkipCandidateRowsWithoutProjectId() {
        ExportableProjectRow noId = new ExportableProjectRow();
        noId.setProjectName("无 ID 工程");
        noId.setProcessStatus("RUNNING");
        stubProjects(null, noId, row("P1", "甲站", "DONE", 2, "ZJD"));

        ExportGateOutcome outcome = checker.check(requestWithScope(ExportBatchRequest.SCOPE_ALL));

        assertFalse(outcome.isRejected());
        assertEquals(1, outcome.getIncluded().size());
        assertTrue("脏行不进排除清单", outcome.getExcluded().isEmpty());
    }

    /**
     * 断言指定范围文案被拒绝且文案一致。
     *
     * @param scope    导出范围
     * @param expected 期望文案
     */
    private void assertRejectedWithScope(String scope, String expected) {
        ExportGateOutcome outcome = checker.check(requestWithScope(scope));
        assertTrue("范围「" + scope + "」应被拒绝", outcome.isRejected());
        assertEquals(expected, outcome.getRejectedMessage());
    }

    /**
     * 打桩库内全部工程行。
     *
     * @param rows 工程行
     */
    private void stubProjects(ExportableProjectRow... rows) {
        Mockito.when(queryService.queryAllProjectExportRows(ArgumentMatchers.<ProjectQueryParam>any()))
                .thenReturn(Arrays.asList(rows));
    }

    /**
     * 构造只带导出范围的请求（其余条件不填）。
     *
     * @param scope 导出范围
     * @return 批量导出请求
     */
    private static ExportBatchRequest requestWithScope(String scope) {
        ExportBatchRequest req = new ExportBatchRequest();
        req.setExportScope(scope);
        return req;
    }

    /**
     * 构造一条工程导出信息行。
     *
     * @param projectId  工程 ID
     * @param name       工程名称
     * @param status     处理状态码
     * @param matched    已匹配作业数
     * @param costType   造价文件类型
     * @return 工程行
     */
    private static ExportableProjectRow row(String projectId, String name, String status,
                                            int matched, String costType) {
        ExportableProjectRow row = new ExportableProjectRow();
        row.setProjectId(projectId);
        row.setProjectName(name);
        row.setProcessStatus(status);
        row.setMatchedJobCount(matched);
        row.setCostFileType(costType);
        return row;
    }
}
