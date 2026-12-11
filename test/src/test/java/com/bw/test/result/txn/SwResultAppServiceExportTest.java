package com.bw.test.result.txn;

import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.dto.ProjectQueryParam;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.template.service.SourceTemplateProvider;
import com.bw.test.result.dto.ExportBatchRequest;
import com.bw.test.result.dto.ExportOneRequest;
import com.bw.test.result.dto.ExportProgressVO;
import com.bw.test.result.support.ExportAttachmentStore;
import com.bw.test.result.support.ExportDedup;
import com.bw.test.result.support.ExportDictTexts;
import com.bw.test.result.support.ExportFileStore;
import com.bw.test.result.support.ExportGateChecker;
import com.bw.test.result.support.ExportGateOutcome;
import com.bw.test.result.support.ExportProgressHolder;
import com.bw.test.result.support.ExportProgressListener;
import com.bw.test.result.support.ExportSheetNotes;
import com.bw.test.result.support.ExportSubmitOutcome;
import com.bw.test.result.support.ExportSummary;
import com.bw.test.result.support.ExportTaskExecutor;
import com.bw.test.result.support.ResultExporter;
import com.bw.test.submission.support.SortParamSanitizer;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.endsWith;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link SwResultAppService} 导出侧单元测试（设计 06 §5.2.3 / §5.2.4 / §5.2.5 / §7.2，
 * 即接口 3「批量导出」、接口 5「单工程导出」与接口 4 的异步链路部分）。
 *
 * <p><b>覆盖点</b>：① 批量导出的范围必填 / MANUAL 未勾选 / 候选无对比结果三类拒绝
 * （走<b>真实</b> {@link ExportGateChecker}，断言的是门禁源码文案而非替身回显）；
 * ② 门禁「先于一切取数落盘」的接线（三种 scope 整包原样交给门禁）与
 * 拒绝态 / 部分排除态的三态映射；③ 同步路径「临时文件 + 只写流」的落盘事实、
 * 批量命名 {@code 评审差异分析表_{ts}.xlsx}（源码事实：<b>空表标记只属于单工程导出</b>）；
 * ④ 异步路径的阈值切换、进度快照、线程池恰一次提交、任务体「写文件→落附件→置终态→
 * finally 释放去重键」全链，含 exporter 抛异常与线程池拒单两条失败支；⑤ 同参去重命中
 * 复用既有 taskId（不重复起任务）与任务失踪时的失效兜底；⑥ 单工程导出的四道校验、
 * 文件名 {@code {工程名}_对比成果表_{ts}.xlsx}、两表全空的「_无对比数据」标记与
 * 「本工程无对比数据，已导出空表」回执、勾选项原样透传给导出器；⑦ 进度查询的空白拒绝、
 * 未知任务失败终态、真实持有器投影与「有附件才给下载地址」。</p>
 *
 * <p><b>测试替身策略</b>：查询服务 / 门禁 / 字典翻译器 / 导出器 / 线程池 / 去重 / 附件
 * 用 Mockito 替身（线程池用「捕获 Runnable 手动执行」验证任务体，避免真实并发不确定性）；
 * {@link ExportProgressHolder}（进程内纯状态）与 {@link ExportFileStore}（spy 包装真实
 * 实现，{@code tempDir} 指向 {@link TemporaryFolder}）用真实逻辑——只有真落盘才能断言
 * 「文件真的写出、失败半成品真的删除」，只有真持有器才能断言「进度真读自同一实例」。
 * 当前用户经包级私有测试缝 {@code currentUserId()} 用匿名子类钉死为 {@code u1}，
 * 不触碰登录态。私有 {@code @Autowired} 字段一律 {@link ReflectionTestUtils#setField}
 * 注入，不启 Spring 容器。</p>
 *
 * <p><b>断言文案</b>：全部逐字取 {@code SwResultAppService} / {@code ExportGateChecker}
 * 源码常量对应的字面值（写死字面串而非引用常量，常量被改动时本测试必须红）；
 * 文件命名断言取 {@link ExportFileStore} 的常量与静态方法。</p>
 *
 * @author 开发工程师
 */
public class SwResultAppServiceExportTest {

    /** 导出器桩写进输出流的假 xlsx 内容（验证真的落到磁盘文件）。 */
    private static final byte[] PAYLOAD = "FAKE-XLSX-PAYLOAD".getBytes();

    /** 匿名子类钉死的当前用户 ID（异步任务归档附件的上传人）。 */
    private static final String USER_ID = "u1";

    /** 临时目录：真实 ExportFileStore 的落盘根，测试结束由 JUnit 自动清理。 */
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    /** 只读查询服务替身（真实门禁分支下的候选数据源、单工程门禁的投影来源）。 */
    @Mock
    private ISwResultQueryService swResultQueryService;

    /** 工程服务替身（源码中导出链路不经它，注入以证明「不碰 01 册服务」）。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 排序净化器替身（导出链路不使用）。 */
    @Mock
    private SortParamSanitizer sortParamSanitizer;

    /** 门禁替身（默认替身：验证 AppService 与门禁的接线；个别用例换真实门禁）。 */
    @Mock
    private ExportGateChecker gateChecker;

    /** 字典翻译器替身（筛选说明行的中文值来自它，桩掉避免依赖字典服务）。 */
    @Mock
    private ExportDictTexts exportDictTexts;

    /** 字典提供者替身（导出链路不使用）。 */
    @Mock
    private SourceTemplateProvider sourceTemplateProvider;

    /** 导出器替身（捕获传入的工程清单 / 说明行 / 输出流 / 进度监听，并按需抛异常）。 */
    @Mock
    private ResultExporter resultExporter;

    /** 真实进度持有器：异步提交与轮询必须读写同一实例。 */
    private ExportProgressHolder progressHolder;

    /** 线程池替身：捕获提交的 Runnable，由测试决定何时执行（可重现的异步验证）。 */
    @Mock
    private ExportTaskExecutor taskExecutor;

    /** 去重替身（捕获 tryBind 键值、验证 finally 释放）。 */
    @Mock
    private ExportDedup exportDedup;

    /** 附件归档替身（捕获落附件的入参）。 */
    @Mock
    private ExportAttachmentStore attachmentStore;

    /** 落盘支撑：spy 包真实实现，既能验证 createTempFile 调用，也真删半成品文件。 */
    private ExportFileStore fileStore;

    /** 被测事务层，{@code currentUserId()} 已钉死为 u1。 */
    private SwResultAppService svc;

    /** 捕获线程池提交的后台任务，测试内手动执行以断言任务体行为。 */
    private final List<Runnable> capturedTasks = new ArrayList<Runnable>();

    /**
     * 装配事务层：13 个私有依赖逐个注入；同步阈值取设计缺省 50；文件落盘指向本次测试的
     * 临时目录（{@code tempDir} 是私有字段，只能反射改）。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        progressHolder = new ExportProgressHolder();
        fileStore = spy(new ExportFileStore());
        ReflectionTestUtils.setField(fileStore, "tempDir", folder.getRoot().getAbsolutePath());
        svc = new SwResultAppService() {
            @Override
            String currentUserId() {
                return USER_ID;
            }
        };
        ReflectionTestUtils.setField(svc, "swResultQueryService", swResultQueryService);
        ReflectionTestUtils.setField(svc, "swProjectService", swProjectService);
        ReflectionTestUtils.setField(svc, "sortParamSanitizer", sortParamSanitizer);
        ReflectionTestUtils.setField(svc, "gateChecker", gateChecker);
        ReflectionTestUtils.setField(svc, "exportDictTexts", exportDictTexts);
        ReflectionTestUtils.setField(svc, "sourceTemplateProvider", sourceTemplateProvider);
        ReflectionTestUtils.setField(svc, "fileStore", fileStore);
        ReflectionTestUtils.setField(svc, "resultExporter", resultExporter);
        ReflectionTestUtils.setField(svc, "progressHolder", progressHolder);
        ReflectionTestUtils.setField(svc, "taskExecutor", taskExecutor);
        ReflectionTestUtils.setField(svc, "exportDedup", exportDedup);
        ReflectionTestUtils.setField(svc, "attachmentStore", attachmentStore);
        ReflectionTestUtils.setField(svc, "asyncThreshold", 50);
    }

    // ==================== ① exportBatch：范围校验与门禁接线 ====================

    /**
     * 导出范围缺失（null / 全空白）→ 拒绝「请选择导出范围」，且<b>不产生任何文件、不起任务</b>。
     * 源码事实（以源码为准）：范围校验在 {@link ExportGateChecker#check} 内以拒绝态返回
     * （不是 {@link IllegalArgumentException}），AppService 把拒绝文案原样转成 REJECT 结局；
     * 因此本用例换用真实门禁，断言的是门禁源码的文案而不是替身回显。
     */
    @Test
    public void exportBatchRejectsMissingScopeThroughRealGateChecker() throws Exception {
        useRealGateChecker(Arrays.asList(row("P1", "工程甲", "DONE", 3)));

        ExportSubmitOutcome missing = svc.exportBatch(batchRequest(null));
        assertTrue("范围缺失必须是拒绝态", missing.isRejected());
        assertEquals("文案逐字（设计 §5.2.3 入参必填）", "请选择导出范围", missing.getMessage());

        ExportSubmitOutcome blank = svc.exportBatch(batchRequest("   "));
        assertTrue("空白范围 trim 后同样视为缺失", blank.isRejected());
        assertEquals("请选择导出范围", blank.getMessage());

        verifyZeroInteractions(resultExporter, taskExecutor, exportDedup, attachmentStore);
        verify(fileStore, never()).createTempFile(anyString());
    }

    /**
     * MANUAL 且工程勾选为空 → 拒绝「请至少选择一个工程」，且门禁在<b>取数之前</b>前置拦截
     * （源码刻意把该校验排在候选查询之前：否则空勾选会命中「暂无可导出的已完成工程」，
     * 把用户没勾选说成系统没数据）。断言候选查询一次都没发起。
     */
    @Test
    public void exportBatchRejectsManualScopeWithoutSelectedProjects() {
        useRealGateChecker(Arrays.asList(row("P1", "工程甲", "DONE", 3)));
        ExportBatchRequest request = batchRequest(ExportBatchRequest.SCOPE_MANUAL);
        request.setProjectIds(new ArrayList<String>());

        ExportSubmitOutcome outcome = svc.exportBatch(request);

        assertTrue(outcome.isRejected());
        assertEquals("文案逐字（设计 §5.2.3 校验 3）", "请至少选择一个工程", outcome.getMessage());
        verify(swResultQueryService, never()).queryAllProjectExportRows(any(ProjectQueryParam.class));
        verifyZeroInteractions(resultExporter, taskExecutor, fileStore);
    }

    /**
     * MANUAL 勾选了「全空白 ID」：非空列表能过「至少选一个」的前置校验，但收集候选时
     * 空白 ID 全部丢弃 → 候选为空 → 按源码归入「暂无可导出的已完成工程，请先完成处理」
     * （任务清单笼统写作「拒绝」，具体文案以源码 collect 的丢弃规则为准）。
     */
    @Test
    public void exportBatchRejectsManualScopeWithOnlyBlankProjectIds() {
        useRealGateChecker(Arrays.asList(row("P1", "工程甲", "DONE", 3)));
        ExportBatchRequest request = batchRequest(ExportBatchRequest.SCOPE_MANUAL);
        request.setProjectIds(Arrays.asList("  ", null, ""));

        ExportSubmitOutcome outcome = svc.exportBatch(request);

        assertTrue("空白工程 ID 不得当成有效勾选", outcome.isRejected());
        assertEquals("全空白勾选按『无可导出工程』口径拒绝（源码分支）",
                "暂无可导出的已完成工程，请先完成处理", outcome.getMessage());
        verifyZeroInteractions(resultExporter, fileStore, taskExecutor);
    }

    /**
     * 候选全部「已完成但无对比结果」（matchedJobCount ≤ 0）→ 拒绝「所选工程无对比结果可导出」
     * ——门禁区分「系统里没有已完成工程」与「完成了但没算出对比结果」两种全军覆没，
     * 文案不同是为了让用户知道下一步该干什么（BR-003 口径经 AppService 透出）。
     */
    @Test
    public void exportBatchRejectsWhenAllCandidatesHaveNoCompareResult() {
        useRealGateChecker(Arrays.asList(
                row("P1", "工程甲", "DONE", 0),
                row("P2", "工程乙", "DONE", 0)));

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));

        assertTrue(outcome.isRejected());
        assertEquals("文案逐字（设计 §5.2.3 校验 2）", "所选工程无对比结果可导出", outcome.getMessage());
        verifyZeroInteractions(resultExporter, fileStore, taskExecutor);
    }

    /**
     * 三种导出范围（ALL / FILTERED / MANUAL）的接线：源码把「范围分支判定」全部收敛在
     * {@link ExportGateChecker}（{@code ExportFilters.from(...)} 只在门禁<b>通过之后</b>
     * 用于生成说明行，不参与选工程），因此 AppService 必须把<b>整个请求对象原样</b>交给
     * 门禁——scope、筛选字段、勾选 ID 一样都不能丢，否则门禁分不了支。用
     * {@link ArgumentCaptor} 逐次断言传给门禁的就是那一次的原请求实例。
     */
    @Test
    public void exportBatchHandsWholeRequestToGateForEveryScope() throws Exception {
        List<ExportableProjectRow> included =
                Arrays.asList(row("P1", "工程甲", "DONE", 5));
        when(gateChecker.check(any(ExportBatchRequest.class)))
                .thenReturn(ExportGateOutcome.pass(included,
                        new ArrayList<ExportGateOutcome.Excluded>()));
        stubBatchExporter(PAYLOAD, summaryOf(1, 0), null, null, null, null);

        ExportBatchRequest all = batchRequest(ExportBatchRequest.SCOPE_ALL);
        ExportBatchRequest filtered = batchRequest(ExportBatchRequest.SCOPE_FILTERED);
        filtered.setFilterCostFileType("YS");
        ExportBatchRequest manual = batchRequest(ExportBatchRequest.SCOPE_MANUAL);
        manual.setProjectIds(Arrays.asList("P1"));

        svc.exportBatch(all);
        svc.exportBatch(filtered);
        svc.exportBatch(manual);

        ArgumentCaptor<ExportBatchRequest> captor = ArgumentCaptor.forClass(ExportBatchRequest.class);
        verify(gateChecker, times(3)).check(captor.capture());
        assertSame("ALL 范围整包透传", all, captor.getAllValues().get(0));
        assertSame("FILTERED 连筛选字段一起整包透传", filtered, captor.getAllValues().get(1));
        assertSame("MANUAL 连勾选 ID 一起整包透传", manual, captor.getAllValues().get(2));
        assertEquals("YS", captor.getAllValues().get(1).getFilterCostFileType());
        assertEquals(Arrays.asList("P1"), captor.getAllValues().get(2).getProjectIds());
    }

    // ==================== ② exportBatch：三态映射（拒绝 / 部分排除） ====================

    /**
     * 门禁整体拒绝 → AppService 必须映射为 REJECT 结局：拒绝文案逐字透出（前端直接 toast），
     * 且<b>不产生文件、不落盘、不起任务</b>——设计 §7.2「isRejected 时不得生成任何文件」。
     */
    @Test
    public void exportBatchReturnsRejectWhenGateRejects() {
        when(gateChecker.check(any(ExportBatchRequest.class)))
                .thenReturn(ExportGateOutcome.reject("暂无可导出的已完成工程，请先完成处理"));

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));

        assertTrue(outcome.isRejected());
        assertFalse(outcome.isFile());
        assertFalse(outcome.isTask());
        assertEquals("拒绝文案逐字（设计 §5.2.3 校验 1）",
                "暂无可导出的已完成工程，请先完成处理", outcome.getMessage());
        assertNull(outcome.getFile());
        assertNull(outcome.getProgress());
        verifyZeroInteractions(fileStore, resultExporter, taskExecutor, exportDedup, attachmentStore);
    }

    /**
     * 部分排除（放行 1 个 + 排除 1 个）→ 放行态照常出文件；被排除清单不进
     * {@code ExportSubmitOutcome}（源码如此），而是经 {@code gate.describeExcluded()}
     * 拼进 {@link ExportSheetNotes#toCellText()} 的第二行说明，随工程清单一起交给导出器
     * （需求 UC-002「导出结果里列明被排除清单」的落点）。同步分支进度监听必须是
     * {@link ExportProgressListener#NOOP}（同步不占进度缓存）。
     */
    @Test
    public void exportBatchCarriesExcludedProjectsAndFilterNoteIntoSheetNotes() throws Exception {
        List<ExportableProjectRow> included =
                Arrays.asList(row("P1", "工程甲", "DONE", 5));
        List<ExportGateOutcome.Excluded> excluded = Arrays.asList(
                new ExportGateOutcome.Excluded("P2", "工程乙", "无对比结果"));
        when(gateChecker.check(any(ExportBatchRequest.class)))
                .thenReturn(ExportGateOutcome.pass(included, excluded));
        when(exportDictTexts.diffFlagText("OVER_THRESHOLD")).thenReturn("超阈值");
        List<ExportSheetNotes> notesSink = new ArrayList<ExportSheetNotes>();
        List<ExportProgressListener> listenerSink = new ArrayList<ExportProgressListener>();
        stubBatchExporter(PAYLOAD, summaryOf(1, 0), null, null, notesSink, listenerSink);

        ExportBatchRequest request = batchRequest(ExportBatchRequest.SCOPE_MANUAL);
        request.setProjectIds(Arrays.asList("P1"));
        request.setFilterThresholdFlag("OVER_THRESHOLD");
        ExportSubmitOutcome outcome = svc.exportBatch(request);

        assertTrue("部分排除不影响放行", outcome.isFile());
        ExportSheetNotes notes = notesSink.get(0);
        assertEquals("被排除清单经 describeExcluded 进说明行",
                "被排除工程：工程乙（无对比结果）", notes.getExcludedNote());
        assertEquals("筛选说明经 ExportFilters.from(req).describe(...) 生成（BR-009）",
                "筛选条件：差异标记=超阈值", notes.getFilterNote());
        assertSame("同步分支必须传空进度监听", ExportProgressListener.NOOP, listenerSink.get(0));
    }

    // ==================== ③ exportBatch：同步路径落盘与命名 ====================

    /**
     * 同步路径（工程数 ≤ 阈值）：必须走「createTempFile → 导出器只写 OutputStream →
     * 返回 FILE 结局」；断言磁盘文件真实存在于本次临时目录、内容就是导出器写入的字节、
     * 磁盘名带随机前缀（并发同名不覆盖），展示名逐字符合
     * {@code 评审差异分析表_{yyyyMMddHHmmss}.xlsx}；工程清单<b>原对象直传</b>导出器
     * （不重排不改写，顺序即文件分节顺序）；收尾用 {@code deleteTempFile} 演示调用方清理。
     */
    @Test
    public void exportBatchSyncWritesTempFileAndReturnsFileOutcome() throws Exception {
        List<ExportableProjectRow> included = Arrays.asList(
                row("P1", "工程甲", "DONE", 5),
                row("P2", "工程乙", "DONE", 2));
        when(gateChecker.check(any(ExportBatchRequest.class)))
                .thenReturn(ExportGateOutcome.pass(included,
                        new ArrayList<ExportGateOutcome.Excluded>()));
        List<List<ExportableProjectRow>> projectsSink = new ArrayList<List<ExportableProjectRow>>();
        stubBatchExporter(PAYLOAD, summaryOf(3, 1), null, projectsSink, null, null);

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));

        assertTrue("同步阈值内必须直接给文件", outcome.isFile());
        assertBatchNamePattern(outcome.getFileName());
        assertFalse("批量命名不带空表标记", ExportFileStore.isEmptyMarked(outcome.getFileName()));
        assertNull("批量同步路径无附加文案", outcome.getMessage());

        File file = outcome.getFile();
        assertTrue("文件必须真实落盘", file.exists());
        assertEquals("落盘目录 = 注入的临时目录", folder.getRoot().getAbsolutePath(), file.getParent());
        assertEquals("导出器写入的字节必须真的进文件", "FAKE-XLSX-PAYLOAD", readUtf8(file));
        assertSame("工程清单原对象直传导出器", included, projectsSink.get(0));
        verify(fileStore).createTempFile(endsWith("_" + outcome.getFileName()));
        verify(resultExporter, times(1)).exportBatch(any(ExportBatchRequest.class),
                ArgumentMatchers.<ExportableProjectRow>anyList(), any(ExportSheetNotes.class),
                any(OutputStream.class), any(ExportProgressListener.class));

        svc.deleteTempFile(file);
        assertFalse("deleteTempFile 交给真实 fileStore 静默删除", file.exists());
    }

    /**
     * 两表 0 行的批量导出：源码的「空表标记」只作用于单工程导出
     * （{@code oneFileName} 的第三参），批量文件名恒为普通命名且不带附加文案——
     * 空批次照样出仅含表头的文件（与 AC-23 的「不拒绝」口径一致）。任务清单把
     * 「无数据带空表标记」笼统列在批量项下，与源码不符，以源码为准钉死该行为。
     */
    @Test
    public void exportBatchSyncFileNameNeverCarriesEmptyMark() throws Exception {
        when(gateChecker.check(any(ExportBatchRequest.class)))
                .thenReturn(ExportGateOutcome.pass(Arrays.asList(row("P1", "工程甲", "DONE", 5)),
                        new ArrayList<ExportGateOutcome.Excluded>()));
        stubBatchExporter(PAYLOAD, summaryOf(0, 0), null, null, null, null);

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));

        assertTrue("空数据不拒绝，仍出文件", outcome.isFile());
        assertFalse("批量文件名不带 _无对比数据（源码事实）",
                ExportFileStore.isEmptyMarked(outcome.getFileName()));
        assertNull("批量空表也不带附加文案（该文案属于单工程导出）", outcome.getMessage());
    }

    // ==================== ④ exportBatch：异步路径与任务体 ====================

    /**
     * 工程数超过阈值（置 0 触发）→ 返回 TASK 态：进度快照 RUNNING、total=门禁放行数、
     * done=0、percent=0、message=「导出任务已提交，完成后可在下载中心获取」；线程池
     * <b>恰好一次</b>提交；进度能在真实持有器里按同一 taskId 读到；去重键以
     * {@code u1 + 参数指纹} 占位，且指纹按源码口径可独立复算——工程 ID 排序后拼串，
     * 「勾选顺序不同 → 指纹相同」是幂等的前提。此刻任务体未执行：不查库、不落附件。
     */
    @Test
    public void exportBatchSwitchesToAsyncTaskWhenOverThreshold() {
        captureSubmittedTasks();
        when(gateChecker.check(any(ExportBatchRequest.class)))
                .thenReturn(ExportGateOutcome.pass(Arrays.asList(
                        row("P1", "工程甲", "DONE", 5),
                        row("P2", "工程乙", "DONE", 2)),
                        new ArrayList<ExportGateOutcome.Excluded>()));
        ReflectionTestUtils.setField(svc, "asyncThreshold", 0);

        ExportBatchRequest request = batchRequest(ExportBatchRequest.SCOPE_MANUAL);
        request.setProjectIds(Arrays.asList("P22", "P11"));
        ExportSubmitOutcome outcome = svc.exportBatch(request);

        assertTrue(outcome.isTask());
        ExportProgressVO progress = outcome.getProgress();
        assertNotNullProgress(progress);
        assertTrue("任务 ID 是 32 位十六进制串", progress.getTaskId().matches("[0-9a-f]{32}"));
        assertEquals(ExportProgressVO.STATUS_RUNNING, progress.getStatus());
        assertEquals("total = 门禁放行工程数", 2, progress.getTotal());
        assertEquals(0, progress.getDone());
        assertEquals(0, progress.getPercent());
        assertEquals("提交回执逐字（设计 §5.2.3 / §7.2 步骤 4）",
                "导出任务已提交，完成后可在下载中心获取", progress.getMessage());
        assertEquals("结局文案取自进度快照", progress.getMessage(), outcome.getMessage());

        ArgumentCaptor<String> userCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> taskCaptor = ArgumentCaptor.forClass(String.class);
        verify(exportDedup, times(1)).tryBind(userCaptor.capture(), hashCaptor.capture(), taskCaptor.capture());
        assertEquals(USER_ID, userCaptor.getValue());
        assertEquals("去重键按源码可复算：MANUAL 的勾选 ID 排序后拼串",
                ExportDedup.paramHash("batch", "MANUAL", null, null, null, "P11,P22,"),
                hashCaptor.getValue());
        assertEquals("占键的 taskId 就是返回给前端的 taskId", progress.getTaskId(), taskCaptor.getValue());

        verify(taskExecutor, times(1)).submit(any(Runnable.class));
        assertEquals("真实持有器已登记该任务（轮询可读）", ExportProgressVO.STATUS_RUNNING,
                progressHolder.get(progress.getTaskId()).getStatus());
        verifyZeroInteractions(resultExporter, attachmentStore, fileStore);
    }

    /**
     * 异步任务体成功路径：写临时文件 → {@code attachmentStore.persist(文件, 展示名,
     * taskId, u1)} 落附件 → 任务置 DONE（done 补齐到 total、percent=100、带文件名与
     * attId）→ 磁盘临时文件删除（文件已进附件表，不再占临时目录）→ finally 释放去重键。
     * 顺带证明轮询接口能凭同一 taskId 查到 DONE 与框架下载地址，以及异步分支传给导出器
     * 的进度监听不是 NOOP、写回的是本任务的进度记录。
     */
    @Test
    public void asyncTaskBodyPersistsAttachmentAndReleasesDedup() throws Exception {
        captureSubmittedTasks();
        stubGateWithTwoProjects();
        List<ExportProgressListener> listenerSink = new ArrayList<ExportProgressListener>();
        stubBatchExporter(PAYLOAD, summaryOf(2, 1), null, null, null, listenerSink);
        when(attachmentStore.persist(any(File.class), anyString(), anyString(), anyString()))
                .thenReturn("att-77");
        ReflectionTestUtils.setField(svc, "asyncThreshold", 0);

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));
        String taskId = outcome.getProgress().getTaskId();
        ArgumentCaptor<String> bindUser = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> bindHash = ArgumentCaptor.forClass(String.class);
        verify(exportDedup).tryBind(bindUser.capture(), bindHash.capture(), eq(taskId));

        capturedTasks.get(0).run();

        ArgumentCaptor<File> fileCaptor = ArgumentCaptor.forClass(File.class);
        ArgumentCaptor<String> nameCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> mainIdCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> uploaderCaptor = ArgumentCaptor.forClass(String.class);
        verify(attachmentStore, times(1))
                .persist(fileCaptor.capture(), nameCaptor.capture(), mainIdCaptor.capture(), uploaderCaptor.capture());
        assertBatchNamePattern(nameCaptor.getValue());
        assertEquals("附件主键 = 任务 ID", taskId, mainIdCaptor.getValue());
        assertEquals("上传人取当前用户（测试缝钉死的 u1）", USER_ID, uploaderCaptor.getValue());
        assertFalse("归档后临时文件必须删除", fileCaptor.getValue().exists());

        ExportProgressVO progress = svc.exportProgress(taskId);
        assertEquals(ExportProgressVO.STATUS_DONE, progress.getStatus());
        assertEquals("att-77", progress.getAttId());
        assertEquals("DONE 即补齐到 total", 2, progress.getDone());
        assertEquals(100, progress.getPercent());
        assertEquals("/sys/att/download.do", progress.getDownloadUrl());
        assertBatchNamePattern(progress.getFileName());

        verify(exportDedup, times(1)).release(eq(USER_ID), eq(bindHash.getValue()), eq(taskId));

        ExportProgressListener listener = listenerSink.get(0);
        assertNotSame("异步分支不得传空监听", ExportProgressListener.NOOP, listener);
        listener.onProjectDone(1, 2);
        assertEquals("进度监听写回的就是本任务的持有器记录", 1,
                progressHolder.get(taskId).getDone());
    }

    /**
     * 异步任务体失败路径（导出器抛异常）：任务置 FAILED +「导出失败，请稍后重试」
     * （不透出内部异常信息）、<b>不落附件</b>、半成品文件已删、去重键<b>照样</b>释放
     * （finally 释放是「同一参数只有一个在途任务」语义的前提，失败不释放会让用户永远
     * 导不出同参数文件）。
     */
    @Test
    public void asyncTaskBodyMarksFailedAndReleasesWhenExporterThrows() throws Exception {
        captureSubmittedTasks();
        stubGateWithTwoProjects();
        stubBatchExporter(null, null, new IllegalStateException("POI 写盘炸了"), null, null, null);
        ReflectionTestUtils.setField(svc, "asyncThreshold", 0);

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));
        String taskId = outcome.getProgress().getTaskId();
        ArgumentCaptor<String> bindHash = ArgumentCaptor.forClass(String.class);
        verify(exportDedup).tryBind(anyString(), bindHash.capture(), eq(taskId));

        capturedTasks.get(0).run();

        ExportProgressHolder.Task task = progressHolder.get(taskId);
        assertEquals(ExportProgressVO.STATUS_FAILED, task.getStatus());
        assertEquals("失败文案逐字且不泄露内部异常", "导出失败，请稍后重试", task.getMessage());
        verifyZeroInteractions(attachmentStore);
        ArgumentCaptor<String> tempNameCaptor = ArgumentCaptor.forClass(String.class);
        verify(fileStore, times(1)).createTempFile(tempNameCaptor.capture());
        assertTrue("磁盘临时名 = 随机前缀 + 批量展示名：" + tempNameCaptor.getValue(),
                tempNameCaptor.getValue().matches("[0-9a-f]{32}_" + Pattern.quote(ExportFileStore.BATCH_PREFIX)
                        + "\\d{14}" + Pattern.quote(ExportFileStore.XLSX_EXT)));
        assertFalse("半成品必须删除", new File(folder.getRoot(), tempNameCaptor.getValue()).exists());
        verify(exportDedup, times(1)).release(eq(USER_ID), eq(bindHash.getValue()), eq(taskId));
    }

    /**
     * 线程池立刻执行（同步化的池 / 极快任务）：任务体在 {@code submit} 返回前已置 DONE，
     * 提交回执里的快照如实反映 DONE + attId + percent=100 + 下载地址，但 {@code message}
     * 被覆盖回「导出任务已提交…」——这是源码 {@code vo.setMessage(MSG_TASK_SUBMITTED)}
     * 的既成事实（对前端语义无害：状态与 attId 才是取件依据），本用例把该竞态行为钉死，
     * 防止将来误改。
     */
    @Test
    public void asyncSubmissionRunsImmediatelyReflectsDoneStateWithSubmittedMessage() throws Exception {
        runSubmittedTasksInline();
        stubGateWithTwoProjects();
        stubBatchExporter(PAYLOAD, summaryOf(2, 2), null, null, null, null);
        when(attachmentStore.persist(any(File.class), anyString(), anyString(), anyString()))
                .thenReturn("att-immediate");
        ReflectionTestUtils.setField(svc, "asyncThreshold", 0);

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));

        assertTrue(outcome.isTask());
        ExportProgressVO progress = outcome.getProgress();
        assertEquals("任务抢先完成时快照如实反映 DONE", ExportProgressVO.STATUS_DONE, progress.getStatus());
        assertEquals("att-immediate", progress.getAttId());
        assertEquals(100, progress.getPercent());
        assertEquals("/sys/att/download.do", progress.getDownloadUrl());
        assertEquals("message 被提交回执覆盖（源码事实）",
                "导出任务已提交，完成后可在下载中心获取", progress.getMessage());
        verify(exportDedup, times(1)).release(eq(USER_ID), anyString(), eq(progress.getTaskId()));
    }

    /**
     * 线程池拒单（队列满抛 {@link RejectedExecutionException}）：立即把任务置 FAILED
     * 并回「导出任务较多，请稍后重试」的拒绝态——不能让轮询端永远 RUNNING；去重键同样
     * 当场释放。FAILED 状态可凭 tryBind 时占住的 taskId 从真实持有器复核。
     */
    @Test
    public void exportBatchRejectsBusyWhenExecutorRefusesSubmission() {
        doThrow(new RejectedExecutionException("线程池已满"))
                .when(taskExecutor).submit(any(Runnable.class));
        stubGateWithTwoProjects();
        ReflectionTestUtils.setField(svc, "asyncThreshold", 0);

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));

        assertTrue("提交失败降级为拒绝态", outcome.isRejected());
        assertEquals("文案逐字", "导出任务较多，请稍后重试", outcome.getMessage());
        ArgumentCaptor<String> taskIdCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(exportDedup).tryBind(eq(USER_ID), hashCaptor.capture(), taskIdCaptor.capture());
        ExportProgressHolder.Task task = progressHolder.get(taskIdCaptor.getValue());
        assertEquals("任务已置失败终态（不留 RUNNING）", ExportProgressVO.STATUS_FAILED, task.getStatus());
        assertEquals("导出任务较多，请稍后重试", task.getMessage());
        verify(exportDedup, times(1)).release(eq(USER_ID), eq(hashCaptor.getValue()), eq(taskIdCaptor.getValue()));
        verifyZeroInteractions(resultExporter, attachmentStore, fileStore);
    }

    // ==================== ⑤ exportBatch：同参去重 ====================

    /**
     * 同参去重命中（tryBind 返回既有 taskId）→ 不重复起任务：线程池零提交、不落盘，
     * 直接把<b>既有任务</b>的进度快照作为 TASK 结局返回（连 total/done/percent 都取
     * 自持有器里的在途任务，而不是本次请求的假想总数）。
     */
    @Test
    public void exportBatchReusesInFlightTaskOnDedupHit() {
        stubGateWithTwoProjects();
        progressHolder.init("in-flight-task-1", 5);
        progressHolder.updateDone("in-flight-task-1", 1);
        when(exportDedup.tryBind(eq(USER_ID), anyString(), anyString())).thenReturn("in-flight-task-1");
        ReflectionTestUtils.setField(svc, "asyncThreshold", 0);

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));

        assertTrue(outcome.isTask());
        assertEquals("复用既有任务的进度而非新起任务", "in-flight-task-1", outcome.getProgress().getTaskId());
        assertEquals(5, outcome.getProgress().getTotal());
        assertEquals(1, outcome.getProgress().getDone());
        assertEquals(20, outcome.getProgress().getPercent());
        assertEquals(ExportProgressVO.STATUS_RUNNING, outcome.getProgress().getStatus());
        verify(taskExecutor, never()).submit(any(Runnable.class));
        verifyZeroInteractions(resultExporter, attachmentStore, fileStore);
    }

    /**
     * 去重命中但既有任务已不在持有器（进程内被淘汰）→ 按「任务已失效」兜底
     * （FAILED +「导出任务已失效，请重新导出」），依然不起新任务——宁可让用户重新点，
     * 也不给一个查无此单的 RUNNING。
     */
    @Test
    public void exportBatchReturnsExpiredProgressWhenDedupTargetMissing() {
        stubGateWithTwoProjects();
        when(exportDedup.tryBind(eq(USER_ID), anyString(), anyString())).thenReturn("ghost-task-9");
        ReflectionTestUtils.setField(svc, "asyncThreshold", 0);

        ExportSubmitOutcome outcome = svc.exportBatch(batchRequest(ExportBatchRequest.SCOPE_ALL));

        assertTrue(outcome.isTask());
        assertEquals("ghost-task-9", outcome.getProgress().getTaskId());
        assertEquals(ExportProgressVO.STATUS_FAILED, outcome.getProgress().getStatus());
        assertEquals("失效文案逐字", "导出任务已失效，请重新导出", outcome.getProgress().getMessage());
        assertNull(outcome.getProgress().getDownloadUrl());
        verify(taskExecutor, never()).submit(any(Runnable.class));
    }

    // ==================== ⑥ exportOne：校验、命名与内容勾选 ====================

    /**
     * 单工程导出工程 ID 空白：源码走 {@code requireProjectId} 抛
     * {@link IllegalArgumentException}（「工程ID不能为空」，Controller 转失败态），
     * <b>不是</b> REJECT 结局——任务清单写作「拒绝」，以源码为准钉死为异常语义；
     * 且异常先于一切取数发生（防全表扫描）。null 与全空白两种写法行为一致。
     */
    @Test
    public void exportOneRejectsBlankProjectIdWithIllegalArgument() {
        ExportOneRequest nullId = new ExportOneRequest();
        nullId.setExportContents(Arrays.asList(ExportOneRequest.CONTENT_COMPARE));
        try {
            svc.exportOne(nullId);
            fail("工程 ID 缺失必须拒绝");
        } catch (IllegalArgumentException e) {
            assertEquals("工程ID不能为空", e.getMessage());
        }

        ExportOneRequest blankId = oneRequest("   ", ExportOneRequest.CONTENT_COMPARE);
        try {
            svc.exportOne(blankId);
            fail("空白工程 ID 必须拒绝");
        } catch (IllegalArgumentException e) {
            assertEquals("工程ID不能为空", e.getMessage());
        }
        verifyZeroInteractions(swResultQueryService, fileStore, resultExporter);
    }

    /**
     * 未勾选任何导出内容（空列表 / null）→ 拒绝「请至少选择一项导出内容」（设计 §5.2.5
     * 校验 2）。关键顺序断言：该判定在<b>工程取数之前</b>（源码先判 contents 再查
     * {@code queryProjectExportRow}），因此工程投影一次都不该被查询。
     */
    @Test
    public void exportOneRejectsWhenNoExportContentSelected() {
        ExportOneRequest empty = oneRequest("P1");
        empty.setExportContents(new ArrayList<String>());
        ExportSubmitOutcome byEmpty = svc.exportOne(empty);
        assertTrue(byEmpty.isRejected());
        assertEquals("文案逐字（设计 §5.2.5 校验 2）", "请至少选择一项导出内容", byEmpty.getMessage());

        ExportOneRequest nullContents = oneRequest("P1");
        nullContents.setExportContents(null);
        ExportSubmitOutcome byNull = svc.exportOne(nullContents);
        assertTrue(byNull.isRejected());
        assertEquals("请至少选择一项导出内容", byNull.getMessage());

        verify(swResultQueryService, never()).queryProjectExportRow(anyString());
        verifyZeroInteractions(fileStore, resultExporter);
    }

    /**
     * 单工程门禁（BR-003/BR-004）：工程在导出投影里查无此单 → 「工程不存在：{id}」；
     * 状态非 DONE → 「工程尚未处理完成，暂不可导出」。注意源码的单工程门禁读的是
     * {@code swResultQueryService.queryProjectExportRow}（06 自己的投影），<b>不经</b>
     * 01 册的 {@code swProjectService}——两种拒绝都不产生文件。
     */
    @Test
    public void exportOneRejectsMissingOrNotDoneProject() {
        when(swResultQueryService.queryProjectExportRow("PX")).thenReturn(null);
        ExportSubmitOutcome missing = svc.exportOne(oneRequest("PX", ExportOneRequest.CONTENT_COMPARE));
        assertTrue(missing.isRejected());
        assertEquals("工程不存在：PX", missing.getMessage());

        when(swResultQueryService.queryProjectExportRow("P2"))
                .thenReturn(row("P2", "工程乙", "RUNNING", 4));
        ExportSubmitOutcome notDone = svc.exportOne(oneRequest("P2", ExportOneRequest.CONTENT_COMPARE));
        assertTrue(notDone.isRejected());
        assertEquals("文案逐字（设计 §5.2.5 校验 1）", "工程尚未处理完成，暂不可导出", notDone.getMessage());

        verifyZeroInteractions(fileStore, resultExporter, swProjectService);
    }

    /**
     * 单工程导出正常路径：工程 ID 先 trim 再查投影（「 P1 」按 P1 查）；同步出文件
     * （不走异步、不占去重键）；文件名逐字 {@code {工程名}_对比成果表_{ts}.xlsx}
     * （{@link ExportFileStore#ONE_SUFFIX} / {@link ExportFileStore#XLSX_EXT} 拼接），
     * 不带空表标记、无附加文案；请求对象与工程投影<b>原样直传</b>导出器；工程名含
     * 非法字符时由 {@code oneFileName} 的 sanitize 兜底（文件名不含 {@code *}）。
     */
    @Test
    public void exportOneWritesFileWithProjectNamePattern() throws Exception {
        ExportableProjectRow project = row("P1", "甲*乙", "DONE", 7);
        when(swResultQueryService.queryProjectExportRow("P1")).thenReturn(project);
        List<ExportOneRequest> requestSink = new ArrayList<ExportOneRequest>();
        List<ExportableProjectRow> projectSink = new ArrayList<ExportableProjectRow>();
        List<ExportSheetNotes> notesSink = new ArrayList<ExportSheetNotes>();
        stubOneExporter(PAYLOAD, summaryOf(3, 2), null, requestSink, projectSink, notesSink);

        ExportOneRequest request = oneRequest(" P1 ",
                ExportOneRequest.CONTENT_COMPARE, ExportOneRequest.CONTENT_MATERIAL);
        ExportSubmitOutcome outcome = svc.exportOne(request);

        assertTrue("单工程导出恒为同步文件", outcome.isFile());
        assertTrue("工程名要清洗文件系统非法字符：" + outcome.getFileName(),
                outcome.getFileName().matches("甲_乙" + Pattern.quote(ExportFileStore.ONE_SUFFIX)
                        + "\\d{14}" + Pattern.quote(ExportFileStore.XLSX_EXT)));
        assertFalse(ExportFileStore.isEmptyMarked(outcome.getFileName()));
        assertNull(outcome.getMessage());
        assertTrue(outcome.getFile().exists());
        assertEquals("FAKE-XLSX-PAYLOAD", readUtf8(outcome.getFile()));

        verify(swResultQueryService, times(1)).queryProjectExportRow("P1");
        verify(fileStore).createTempFile(contains(ExportFileStore.ONE_SUFFIX));
        assertSame("请求对象原样直传导出器", request, requestSink.get(0));
        assertSame("工程投影原样直传导出器", project, projectSink.get(0));
        assertTrue("单工程导出默认无筛选说明与排除清单", notesSink.get(0).isEmpty());
    }

    /**
     * 两张表都 0 行（AC-23）：<b>不拒绝</b>，仍出仅含表头的文件；文件名追加
     * {@code _无对比数据} 标记（前端据此提示），message 逐字「本工程无对比数据，已导出空表」
     * ——空表判定以导出器回报的行数汇总为准（{@code ExportSummary.isEmptyContent}），
     * AppService 不再额外发 count 查询（同一口径不查第二遍）。
     */
    @Test
    public void exportOneMarksEmptyFileAndMessageWhenBothSheetsEmpty() throws Exception {
        when(swResultQueryService.queryProjectExportRow("P1"))
                .thenReturn(row("P1", "工程甲", "DONE", 7));
        stubOneExporter(PAYLOAD, summaryOf(0, 0), null, null, null, null);

        ExportSubmitOutcome outcome = svc.exportOne(oneRequest("P1",
                ExportOneRequest.CONTENT_COMPARE, ExportOneRequest.CONTENT_MATERIAL));

        assertTrue("两表全空不拒绝", outcome.isFile());
        assertTrue("空表标记进文件名：" + outcome.getFileName(),
                outcome.getFileName().matches("工程甲" + Pattern.quote(ExportFileStore.ONE_SUFFIX)
                        + "\\d{14}" + Pattern.quote(ExportFileStore.EMPTY_MARK)
                        + Pattern.quote(ExportFileStore.XLSX_EXT)));
        assertTrue(ExportFileStore.isEmptyMarked(outcome.getFileName()));
        assertEquals("文案逐字（设计 §5.2.5 校验 3）", "本工程无对比数据，已导出空表", outcome.getMessage());
    }

    /**
     * BR-006「只写勾选的 Sheet」在 AppService 层的契约：勾选列表（哪怕只有一项）
     * <b>原样透传</b>给导出器、本层绝不改写或补全，且工程投影只查一次、导出器只调一次。
     * Sheet 级「勾 compare 就不查 material」的查询次数断言发生在
     * {@code XlsxResultExporter} 内部（本类以替身注入导出器，够不到其取数循环），
     * 故在本层钉死的是「输入侧不被篡改」这一半。
     */
    @Test
    public void exportOnePassesSelectedContentsThroughUnchanged() throws Exception {
        when(swResultQueryService.queryProjectExportRow("P1"))
                .thenReturn(row("P1", "工程甲", "DONE", 7));
        List<ExportOneRequest> requestSink = new ArrayList<ExportOneRequest>();
        stubOneExporter(PAYLOAD, summaryOf(2, 0), null, requestSink, null, null);

        ExportSubmitOutcome outcome = svc.exportOne(oneRequest("P1", ExportOneRequest.CONTENT_COMPARE));

        assertTrue(outcome.isFile());
        assertEquals("只勾一项时不得被补全成两项",
                Arrays.asList(ExportOneRequest.CONTENT_COMPARE), requestSink.get(0).getExportContents());
        verify(resultExporter, times(1)).exportOne(any(ExportOneRequest.class),
                any(ExportableProjectRow.class), any(ExportSheetNotes.class), any(OutputStream.class));
        verify(swResultQueryService, times(1)).queryProjectExportRow("P1");
    }

    // ==================== ⑦ exportProgress：轮询投影 ====================

    /**
     * 轮询缺任务标识：抛 {@link IllegalArgumentException}（「任务标识不能为空」）而非
     * 返回失败态——轮询不带 taskId 属前端接线错误，异常能让接线问题显式暴露。
     * 覆盖 null 与全空白两种上送。
     */
    @Test
    public void exportProgressRejectsBlankTaskId() {
        try {
            svc.exportProgress(null);
            fail("null 任务标识必须拒绝");
        } catch (IllegalArgumentException e) {
            assertEquals("任务标识不能为空", e.getMessage());
        }
        try {
            svc.exportProgress("  ");
            fail("空白任务标识必须拒绝");
        } catch (IllegalArgumentException e) {
            assertEquals("任务标识不能为空", e.getMessage());
        }
    }

    /**
     * 运行中任务的投影字段逐项取自真实持有器：status=RUNNING、total/done 原样、
     * percent=done/total（§14 第 6 项：进度只在内存）；附件未归档前 {@code attId} 与
     * {@code downloadUrl} 都为 null——进度接口不得凭空给出下载地址。
     */
    @Test
    public void exportProgressReportsRunningFieldsFromRealHolder() {
        progressHolder.init("t-running", 4);
        progressHolder.updateDone("t-running", 2);

        ExportProgressVO vo = svc.exportProgress("t-running");

        assertEquals("t-running", vo.getTaskId());
        assertEquals(ExportProgressVO.STATUS_RUNNING, vo.getStatus());
        assertEquals(4, vo.getTotal());
        assertEquals(2, vo.getDone());
        assertEquals("percent = done/total", 50, vo.getPercent());
        assertNull("进行中无文件名", vo.getFileName());
        assertNull("未落附件不给附件 ID", vo.getAttId());
        assertNull("未落附件不给下载地址", vo.getDownloadUrl());
        assertNull("持有器没写 message 就是 null，不编造回执", vo.getMessage());
    }

    /**
     * 未知 taskId（进程重启 / 伪造）→ FAILED 终态 +「导出任务已失效，请重新导出」并
     * 原样回显 taskId，<b>不返回成功态</b>（避免前端无限轮询）；无附件自然无下载地址。
     */
    @Test
    public void exportProgressReturnsExpiredFailedForUnknownTaskId() {
        ExportProgressVO vo = svc.exportProgress("never-existed");
        assertEquals("never-existed", vo.getTaskId());
        assertEquals(ExportProgressVO.STATUS_FAILED, vo.getStatus());
        assertEquals("失效文案逐字（§14 第 6 项内存语义）", "导出任务已失效，请重新导出", vo.getMessage());
        assertNull(vo.getDownloadUrl());
    }

    /**
     * 完成 / 失败两个终态的下载地址口径（源码 {@code snapshot}）：仅当
     * {@code attId != null} 才回填框架常量 {@code /sys/att/download.do}——失败任务即便
     * 曾登记过总数也只有 FAILED + 失败原因，成功任务凭 attId 走附件下载。
     */
    @Test
    public void exportProgressExposesDownloadUrlOnlyWhenAttPresent() {
        progressHolder.init("t-done", 3);
        progressHolder.markDone("t-done", "评审差异分析表_20240101120000.xlsx", "att-42", null);
        ExportProgressVO done = svc.exportProgress("t-done");
        assertEquals(ExportProgressVO.STATUS_DONE, done.getStatus());
        assertEquals("att-42", done.getAttId());
        assertEquals("有附件才给框架下载地址", "/sys/att/download.do", done.getDownloadUrl());
        assertEquals(100, done.getPercent());
        assertEquals("评审差异分析表_20240101120000.xlsx", done.getFileName());

        progressHolder.init("t-failed", 3);
        progressHolder.markFailed("t-failed", "导出失败，请稍后重试");
        ExportProgressVO failed = svc.exportProgress("t-failed");
        assertEquals(ExportProgressVO.STATUS_FAILED, failed.getStatus());
        assertEquals("导出失败，请稍后重试", failed.getMessage());
        assertNull("失败任务无附件，不给下载地址", failed.getDownloadUrl());
    }

    // ==================== 构造与桩辅助 ====================

    /**
     * 换成<b>真实</b> {@link ExportGateChecker}（只替身化它的查询与字典依赖）：
     * 只有真门禁才能让「范围缺失 / 未勾选 / 无对比结果」三类拒绝给出<b>源码</b>文案，
     * 而不是替身的回显。
     *
     * @param allRows 门禁候选数据源（queryAllProjectExportRows 的返回）
     */
    private void useRealGateChecker(List<ExportableProjectRow> allRows) {
        ExportGateChecker real = new ExportGateChecker();
        ReflectionTestUtils.setField(real, "swResultQueryService", swResultQueryService);
        ReflectionTestUtils.setField(real, "exportDictTexts", exportDictTexts);
        ReflectionTestUtils.setField(svc, "gateChecker", real);
        when(swResultQueryService.queryAllProjectExportRows(ArgumentMatchers.<ProjectQueryParam>any()))
                .thenReturn(allRows);
    }

    /** 门禁替身：固定放行「工程甲 + 工程乙」两个已完成工程（异步用例的公共前置）。 */
    private void stubGateWithTwoProjects() {
        when(gateChecker.check(any(ExportBatchRequest.class)))
                .thenReturn(ExportGateOutcome.pass(Arrays.asList(
                        row("P1", "工程甲", "DONE", 5),
                        row("P2", "工程乙", "DONE", 2)),
                        new ArrayList<ExportGateOutcome.Excluded>()));
    }

    /**
     * 线程池替身改为「只捕获不执行」：任务体由测试在断言点手动 run，
     * 使异步链路（提交返回时 / 执行完成时两个观测点）都可确定性断言。
     */
    private void captureSubmittedTasks() {
        doAnswer(new Answer<Object>() {
            @Override
            public Object answer(InvocationOnMock invocation) {
                capturedTasks.add((Runnable) invocation.getArgument(0));
                return null;
            }
        }).when(taskExecutor).submit(any(Runnable.class));
    }

    /** 线程池替身改为「提交即执行」：模拟池空快跑完的极端时序（提交返回前任务已终态）。 */
    private void runSubmittedTasksInline() {
        doAnswer(new Answer<Object>() {
            @Override
            public Object answer(InvocationOnMock invocation) {
                ((Runnable) invocation.getArgument(0)).run();
                return null;
            }
        }).when(taskExecutor).submit(any(Runnable.class));
    }

    /**
     * 配置批量导出器替身：按 {@code payload} 向 OutputStream 写假字节（证明真的落盘），
     * 回报 {@code summary}；{@code failure} 非空时改为抛异常（覆盖「失败不留半成品」支）。
     * 各 sink 可空，非空时分别收集调用实参（工程清单 / 说明行 / 进度监听）供调用方断言。
     *
     * @param payload      写入输出流的字节，可为 null（不写）
     * @param summary      回报给编排层的行数汇总，failure 非空时忽略
     * @param failure      要抛出的运行时异常，可为 null
     * @param projectsSink 工程清单收集容器，可为 null
     * @param notesSink    说明行收集容器，可为 null
     * @param listenerSink 进度监听收集容器，可为 null
     */
    private void stubBatchExporter(final byte[] payload, final ExportSummary summary,
            final RuntimeException failure, final List<List<ExportableProjectRow>> projectsSink,
            final List<ExportSheetNotes> notesSink, final List<ExportProgressListener> listenerSink)
            throws Exception {
        // 收集容器由调用方持有，无需在桩上再留引用
        when(resultExporter.exportBatch(any(ExportBatchRequest.class),
                ArgumentMatchers.<ExportableProjectRow>anyList(), any(ExportSheetNotes.class),
                any(OutputStream.class), any(ExportProgressListener.class)))
                .thenAnswer(new Answer<ExportSummary>() {
                    @Override
                    public ExportSummary answer(InvocationOnMock invocation) throws IOException {
                        if (failure != null) {
                            throw failure;
                        }
                        OutputStream out = invocation.getArgument(3);
                        if (payload != null) {
                            out.write(payload);
                        }
                        if (projectsSink != null) {
                            projectsSink.add(invocation.<List<ExportableProjectRow>>getArgument(1));
                        }
                        if (notesSink != null) {
                            notesSink.add(invocation.getArgument(2));
                        }
                        if (listenerSink != null) {
                            listenerSink.add(invocation.getArgument(4));
                        }
                        return summary;
                    }
                });
    }

    /**
     * 配置单工程导出器替身（语义同 {@link #stubBatchExporter}，参数换成单工程签名）。
     *
     * @param payload     写入输出流的字节，可为 null
     * @param summary     回报的行数汇总（空表标记的唯一来源）
     * @param failure     要抛出的运行时异常，可为 null
     * @param requestSink 请求收集容器，可为 null
     * @param projectSink 工程投影收集容器，可为 null
     * @param notesSink   说明行收集容器，可为 null
     */
    private void stubOneExporter(final byte[] payload, final ExportSummary summary,
            final RuntimeException failure, final List<ExportOneRequest> requestSink,
            final List<ExportableProjectRow> projectSink, final List<ExportSheetNotes> notesSink)
            throws Exception {
        when(resultExporter.exportOne(any(ExportOneRequest.class), any(ExportableProjectRow.class),
                any(ExportSheetNotes.class), any(OutputStream.class)))
                .thenAnswer(new Answer<ExportSummary>() {
                    @Override
                    public ExportSummary answer(InvocationOnMock invocation) throws IOException {
                        if (failure != null) {
                            throw failure;
                        }
                        OutputStream out = invocation.getArgument(3);
                        if (payload != null) {
                            out.write(payload);
                        }
                        if (requestSink != null) {
                            requestSink.add(invocation.getArgument(0));
                        }
                        if (projectSink != null) {
                            projectSink.add(invocation.getArgument(1));
                        }
                        if (notesSink != null) {
                            notesSink.add(invocation.getArgument(2));
                        }
                        return summary;
                    }
                });
    }

    /** 构造批量导出请求（仅范围字段；其余按「未填筛选 / 未勾选」默认值）。 */
    private ExportBatchRequest batchRequest(String scope) {
        ExportBatchRequest request = new ExportBatchRequest();
        request.setExportScope(scope);
        return request;
    }

    /** 构造单工程导出请求：工程 ID + 若干导出内容勾选项。 */
    private ExportOneRequest oneRequest(String projectId, String... contents) {
        ExportOneRequest request = new ExportOneRequest();
        request.setProjectId(projectId);
        request.setExportContents(new ArrayList<String>(Arrays.asList(contents)));
        return request;
    }

    /** 构造门禁候选行（ID / 名称 / 处理状态 / 已匹配作业数）。 */
    private ExportableProjectRow row(String projectId, String projectName, String status, int matched) {
        ExportableProjectRow row = new ExportableProjectRow();
        row.setProjectId(projectId);
        row.setProjectName(projectName);
        row.setProcessStatus(status);
        row.setMatchedJobCount(matched);
        return row;
    }

    /** 构造导出器回报的行数汇总（两张表的行数即空表判定的输入）。 */
    private ExportSummary summaryOf(int compareRows, int materialRows) {
        ExportSummary summary = new ExportSummary();
        summary.addProject(compareRows, materialRows);
        return summary;
    }

    /** 断言批量展示名逐字为 {@code 评审差异分析表_{14位时间戳}.xlsx}（前缀/后缀取源码常量）。 */
    private void assertBatchNamePattern(String fileName) {
        assertTrue("批量文件名应为 评审差异分析表_{yyyyMMddHHmmss}.xlsx，实际：" + fileName,
                fileName != null && fileName.matches(Pattern.quote(ExportFileStore.BATCH_PREFIX)
                        + "\\d{14}" + Pattern.quote(ExportFileStore.XLSX_EXT)));
    }

    /** 读取文件全部字节按 UTF-8 转串（断言导出器写入的内容真的落盘）。 */
    private String readUtf8(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), "UTF-8");
    }

    /** 进度对象非空断言（三态返回里 TASK 态的进度是必查字段，单独收口便于报错定位）。 */
    private void assertNotNullProgress(ExportProgressVO progress) {
        assertTrue("TASK 结局必须携带进度对象", progress != null);
    }
}
