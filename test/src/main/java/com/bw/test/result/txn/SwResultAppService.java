package com.bw.test.result.txn;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.result.dto.CompareQueryParam;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.dto.MaterialQueryParam;
import com.bw.biz.result.dto.ProjectQueryParam;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.BwDicItems;
import com.bw.core.dto.PageResp;
import com.bw.core.template.service.BaseTemplateRule;
import com.bw.core.template.service.SourceTemplateAbstractService.SourceTypeEnum;
import com.bw.core.template.service.SourceTemplateProvider;
import com.bw.core.txn.BaseAppServiceImpl;
import com.bw.core.user.SysUser;
import com.bw.core.user.SysUserUtil;
import com.bw.test.result.dto.ExportBatchRequest;
import com.bw.test.result.dto.ExportOneRequest;
import com.bw.test.result.dto.ExportProgressVO;
import com.bw.test.result.dto.ExportableProjectQuery;
import com.bw.test.result.dto.ExportableProjectVO;
import com.bw.test.result.dto.ResultCompareQuery;
import com.bw.test.result.dto.ResultCompareVO;
import com.bw.test.result.dto.ResultIndexVO;
import com.bw.test.result.dto.ResultMaterialQuery;
import com.bw.test.result.dto.ResultMaterialVO;
import com.bw.test.result.support.ExportAttachmentStore;
import com.bw.test.result.support.ExportDedup;
import com.bw.test.result.support.ExportDictTexts;
import com.bw.test.result.support.ExportFileStore;
import com.bw.test.result.support.ExportFilters;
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
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * 对比成果输出应用服务（事务层），06 模块唯一用例入口
 * （设计 06 §7.1 {@code SwResultAppService} / §7.2 核心方法）。
 *
 * <p><b>职责边界</b>：本类只做「参数校验 + 门禁判定 + 同步/异步调度 + 实体到 VO 投影」，
 * 不做差异计算（BR-002「只查不算」：所有取值都是 05/04 落库值，本类不重算、不回写），
 * 也不写 Excel（表头与分节在 {@link XlsxResultExporter} 内部），
 * 更<b>不接触任何 Servlet API</b>（见 {@code com.bw.test.result.txn} 包说明）：
 * 要出文件时只交出一个落好的临时文件，响应流由 Controller 写。</p>
 *
 * <p><b>为什么 {@code exportBatch} 不直接返回文件流</b>（设计 §7.2 与实现对齐说明）：
 * 同步与异步两条路径必须共用同一份导出实现。若事务层直写 {@code HttpServletResponse}，
 * 异步分支就得再造一套「落盘 + 落附件」逻辑，两份实现必然漂移。故本层返回
 * {@link ExportSubmitOutcome}（三态：拒绝 / 文件 / 后台任务），由 Controller 分别处理。</p>
 *
 * <p><b>数据可见范围</b>：01~05 的列表按当前用户过滤，本模块的导出是「按工程取全部已完成
 * 工程」，因此走 {@link ISwResultQueryService}（跨表只读 Mapper），不走带用户过滤的 05 Service。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwResultAppService extends BaseAppServiceImpl<SwProject> {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(SwResultAppService.class);

    /** 默认每页条数（设计 §5.2.1「默认 1 / 20」）。 */
    static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页条数上限（设计 §5.2.1「上限 100」）。 */
    static final int MAX_PAGE_SIZE = 100;

    /** 工程处理状态：已完成（字典 {@code SW_PROJECT_STATUS}，门禁唯一判据）。 */
    static final String STATUS_DONE = "DONE";

    /** 字典编码：差异标记。 */
    static final String DICT_DIFF_FLAG = "SW_DIFF_FLAG";

    /** 字典编码：命中维度。 */
    static final String DICT_DIFF_DIMENSION = "SW_DIFF_DIMENSION";

    /** 字典编码：材料匹配状态。 */
    static final String DICT_MATERIAL_MATCH_STATUS = "SW_MATERIAL_MATCH_STATUS";

    /** 字典编码：造价文件类型。 */
    static final String DICT_COST_FILE_TYPE = "SW_COST_FILE_TYPE";

    /** 字典编码：工程处理状态。 */
    static final String DICT_PROJECT_STATUS = "SW_PROJECT_STATUS";

    /** 字典取值参数模板（与框架 paraService 的约定一致，对齐 05 册写法）。 */
    static final String DICTPARAM = "dictEng=%s";

    /** 数据字典 Bean 名（框架固定）。 */
    static final String PARA_SERVICE = "paraService";

    /** 异常兜底文案（设计 §5.2.3 异常处理，不泄露堆栈与内部信息）。 */
    static final String MSG_EXPORT_FAIL = "导出失败，请稍后重试";

    /** 线程池饱和 / 任务提交失败的提示文案（设计未规定，按「稍后再试」口径取）。 */
    static final String MSG_BUSY = "导出任务较多，请稍后重试";

    /** 异步任务提交回执（设计 §5.2.3 / §7.2 步骤 4，逐字）。 */
    static final String MSG_TASK_SUBMITTED = "导出任务已提交，完成后可在下载中心获取";

    /** 任务已失效（进程重启或 taskId 伪造）时的提示（设计 §14 第 6 项：不做持久化与清理）。 */
    static final String MSG_TASK_EXPIRED = "导出任务已失效，请重新导出";

    /** 空表导出提示（设计 §5.2.5 校验 3，逐字）。 */
    static final String MSG_EMPTY_EXPORT = "本工程无对比数据，已导出空表";

    /** 单工程导出：未完成门禁文案（设计 §5.2.5 校验 1，逐字）。 */
    static final String MSG_NOT_DONE = "工程尚未处理完成，暂不可导出";

    /** 单工程导出：导出内容未选（设计 §5.2.5 校验 2，逐字）。 */
    static final String MSG_NO_CONTENT = "请至少选择一项导出内容";

    /** 只读查询服务（本模块唯一取数入口）。 */
    @Autowired
    private ISwResultQueryService swResultQueryService;

    /** 工程服务（读取处理状态与失败原因，01 册资产，只读）。 */
    @Autowired
    private ISwProjectService swProjectService;

    /** 排序白名单净化器（补齐 {@code ORDER BY ${}} 的注入防线，复用 01 册实现）。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

    /** 导出门禁（BR-003 / BR-004 唯一判定处）。 */
    @Autowired
    private ExportGateChecker gateChecker;

    /** 字典中文名翻译（表头筛选说明与状态名）。 */
    @Autowired
    private ExportDictTexts exportDictTexts;

    /** 数据字典选项提供者（框架组件，按 {@code dictEng} 取码值）。 */
    @Autowired
    private SourceTemplateProvider sourceTemplateProvider;

    /** 导出落盘支撑（临时目录 + 文件命名）。 */
    @Autowired
    private ExportFileStore fileStore;

    /** 导出实现（扩展点，本期唯一实现为 xlsx）。 */
    @Autowired
    private ResultExporter resultExporter;

    /** 异步任务进度持有器。 */
    @Autowired
    private ExportProgressHolder progressHolder;

    /** 异步任务线程池。 */
    @Autowired
    private ExportTaskExecutor taskExecutor;

    /** 同参去重（幂等，设计 §3.3 ⑥ / §7.2 步骤 2）。 */
    @Autowired
    private ExportDedup exportDedup;

    /** 异步导出完成后的附件归档。 */
    @Autowired
    private ExportAttachmentStore attachmentStore;

    /**
     * 同步导出阈值（工程数 &gt; 本值转后台任务）。
     *
     * <p>设计 §5.2.4 与 §14 第 5 项定为 50；配成配置项便于联调时用小数据量验证异步链路，
     * 缺省值即设计值，不改 {@code application.yml} 也能按设计跑。</p>
     */
    @Value("${bwapp.sw.export.async-threshold:50}")
    private int asyncThreshold = 50;

    /**
     * 返回基类所需的只读查询服务。
     *
     * <p>基类的通用写方法（add / update / delete）在本模块<b>不可用</b>：
     * {@link ISwResultQueryService} 的实现对这些方法一律抛异常（BR-002）。</p>
     *
     * @return 只读查询服务
     */
    @Override
    protected ISwResultQueryService getBaseService() {
        return swResultQueryService;
    }

    /**
     * 作业对比汇总表分页查询（设计 §5.2.1 / §7.2，只查不算）。
     *
     * <p><b>入参语义</b>：{@code projectId} 必填；{@code thresholdFlag} 精确；
     * {@code hitDimension} 支持「、」分隔多值（多选筛选，命中任一即可）；
     * {@code costFileType} 经工程表过滤；分页 {@code pageOffset}（1-based，框架
     * {@code BaseModel} 与前端 BwTable 的既有键名）优先，兼容设计的 {@code pageNo}。</p>
     *
     * <p><b>关键边界</b>：页大小夹到 1~{@value #MAX_PAGE_SIZE}；排序段是
     * {@code ORDER BY ${sortName} ${sortOrder}}，先经 {@link SortParamSanitizer} 白名单净化，
     * 非法排序参数抛 {@link IllegalArgumentException}，<b>绝不透传到 Mapper</b>。</p>
     *
     * @param query 查询条件 + 分页/排序参数，可为 {@code null}
     * @return {@code items} 为 VO 列表（无差异原因为 {@code null}，前端显示「—」），
     * {@code count} 为同口径总数；{@code projectId} 为空抛异常
     */
    public PageResp<ResultCompareVO> loadCompare(ResultCompareQuery query) {
        ResultCompareQuery condition = query == null ? new ResultCompareQuery() : query;
        String projectId = requireProjectId(condition.getProjectId());
        int pageSize = normalizePageSize(condition.getPageSize());
        int beginNum = normalizeBeginNum(condition.getPageOffset(), condition.getPageNo(), pageSize);
        // 白名单校验放在取数之前：sortName 会被 Controller 直传，净化后才是 t.UPPER_SNAKE 形态
        sortParamSanitizer.sanitize(condition, SwCompareDetail.class);

        CompareQueryParam param = new CompareQueryParam();
        param.setProjectId(projectId);
        param.setThresholdFlag(trimToNull(condition.getThresholdFlag()));
        param.setHitDimensions(ExportFilters.splitDimensions(condition.getHitDimension()));
        param.setCostFileType(trimToNull(condition.getCostFileType()));
        param.setSortName(condition.getSortName());
        param.setSortOrder(condition.getSortOrder());
        param.setBeginNum(beginNum);
        param.setPageSize(pageSize);

        int count = swResultQueryService.countCompare(param);
        List<SwCompareDetail> rows = count > 0 ? swResultQueryService.queryComparePage(param) : null;
        return pageOf(toCompareVos(rows), count);
    }

    /**
     * 装置性材料明细分页查询（设计 §5.2.2 / §7.2）。
     *
     * <p><b>入参语义</b>：{@code projectId} 必填；{@code matchStatus} 精确；
     * {@code materialName} 模糊；分页口径与 {@link #loadCompare} 一致。</p>
     *
     * <p><b>不接排序入参</b>：设计 §5.2.2 未提供排序列，Mapper 固定按
     * {@code source_table, source_row_no, id} 排序，与 04 册材料列表同序，避免两套口径。</p>
     *
     * @param query 查询条件 + 分页参数，可为 {@code null}
     * @return {@code items} 为 VO 列表（未匹配行价差为 {@code null}），{@code count} 为总数
     */
    public PageResp<ResultMaterialVO> loadMaterial(ResultMaterialQuery query) {
        ResultMaterialQuery condition = query == null ? new ResultMaterialQuery() : query;
        String projectId = requireProjectId(condition.getProjectId());
        int pageSize = normalizePageSize(condition.getPageSize());
        int beginNum = normalizeBeginNum(condition.getPageOffset(), condition.getPageNo(), pageSize);

        MaterialQueryParam param = new MaterialQueryParam();
        param.setProjectId(projectId);
        param.setMatchStatus(trimToNull(condition.getMatchStatus()));
        param.setMaterialName(trimToNull(condition.getMaterialName()));
        param.setBeginNum(beginNum);
        param.setPageSize(pageSize);

        int count = swResultQueryService.countMaterial(param);
        List<SwMaterialItem> rows = count > 0 ? swResultQueryService.queryMaterialPage(param) : null;
        return pageOf(toMaterialVos(rows), count);
    }

    /**
     * 成果页初始化（设计 §5.2.6）：字典 + 工程状态 + 两个门禁开关。
     *
     * <p><b>四处一致性</b>：{@code dicItems[].name} 必须等于前端字段 {@code prop}
     * （{@code thresholdFlag} / {@code hitDimension} / {@code matchStatus} /
     * {@code costFileType} / {@code processStatus}），字典编码只出现在后端。
     * 其中 {@code processStatus} 超出设计 §5.2.6 的四项清单，是 §6.3 导出弹窗
     * 状态列翻中文所必需（已记入自检偏差清单）。</p>
     *
     * <p><b>门禁</b>：{@code canViewReport} / {@code canExport} 都等于
     * {@code processStatus == DONE}（需求 UC-001「失败/处理中不展示报表」、
     * UC-003「未完成禁止导出」）；字典取数异常<b>不阻断页面</b>，降级为空集合，
     * 前端按 {@code custom.js} 的兜底映射渲染。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 初始化视图对象
     * @throws IllegalArgumentException 工程 ID 为空或工程不存在
     */
    public ResultIndexVO initIndex(String projectId) {
        String id = requireProjectId(projectId);
        SwProject project = swProjectService.findById(id);
        if (project == null) {
            throw new IllegalArgumentException("工程不存在：" + id);
        }

        ResultIndexVO vo = new ResultIndexVO();
        vo.setDicItems(loadDicItems(id));
        boolean done = isDone(project.getProcessStatus());
        vo.setProjectStatus(project.getProcessStatus());
        vo.setProjectStatusName(exportDictTexts.projectStatusText(project.getProcessStatus()));
        vo.setFailReason(project.getFailReason());
        vo.setProgress(project.getProcessProgress() == null ? 0 : project.getProcessProgress());
        vo.setCanViewReport(done);
        vo.setCanExport(done);
        return vo;
    }

    /**
     * 可导出工程清单（设计 §5.2.7）：批量导出弹窗「手工勾选」的数据源。
     *
     * <p><b>口径</b>：只返回 {@code DONE} 且已匹配作业数 &gt; 0 的工程（BR-003），
     * 但 {@code selectable} 仍逐行计算——SQL 已过滤，正常情况下恒为 {@code true}，
     * 保留字段是为让前端不必再复制一条门禁规则（规则改一处即可）。</p>
     *
     * @param query 仅取 {@code projectName} 模糊条件与分页参数，其余字段忽略；可为 {@code null}
     * @return {@code items} 为可导出工程行，{@code count} 为总数
     */
    public PageResp<ExportableProjectVO> exportableProjects(ExportableProjectQuery query) {
        ExportableProjectQuery condition = query == null ? new ExportableProjectQuery() : query;
        int pageSize = normalizePageSize(condition.getPageSize());
        int beginNum = normalizeBeginNum(condition.getPageOffset(), condition.getPageNo(), pageSize);

        ProjectQueryParam param = new ProjectQueryParam();
        param.setProjectName(trimToNull(condition.getProjectName()));
        param.setBeginNum(beginNum);
        param.setPageSize(pageSize);

        int count = swResultQueryService.countExportableProjects(param);
        List<ExportableProjectVO> items = new ArrayList<ExportableProjectVO>();
        if (count > 0) {
            for (ExportableProjectRow row : swResultQueryService.queryExportableProjects(param)) {
                ExportableProjectVO vo = new ExportableProjectVO();
                vo.setProjectId(row.getProjectId());
                vo.setProjectName(row.getProjectName());
                vo.setProcessStatus(row.getProcessStatus());
                vo.setMatchedJobCount(row.getMatchedJobCount());
                vo.setSelectable(isDone(row.getProcessStatus()) && row.getMatchedJobCount() > 0);
                items.add(vo);
            }
        }
        return pageOf(items, count);
    }

    /**
     * 批量导出（设计 §5.2.3 / §7.2 步骤 1~5）。
     *
     * <p><b>步骤</b>：① {@link ExportGateChecker#check} 门禁（含「被排除清单」）；
     * ② 同参去重（{@link ExportDedup}，命中在途任务直接复用其 {@code taskId}）；
     * ③ 工程数 ≤ {@code asyncThreshold} → 同步落临时文件；
     * ④ 工程数 &gt; 阈值 → 提交后台任务，立即返回 {@code RUNNING} 进度；
     * ⑤ 全程由 {@link ExportProgressHolder} 维护 {@code done/total/percent}。</p>
     *
     * <p><b>去重键的生命周期</b>：同步分支秒级完成、<b>不占</b>去重键（无在途状态可保护）；
     * 异步分支在后台任务结束（成功或失败）时释放，保证「同一用户同一参数只有一个<b>在途</b>
     * 任务」，且任务结束后仍可再次导出同一批工程。</p>
     *
     * @param request 批量导出入参（导出范围 + 工程勾选 + 筛选条件），可为 {@code null}
     * @return 提交结果三态：REJECT（门禁拒绝，不产生文件）/ FILE（临时文件 + 文件名）/
     * TASK（异步任务进度快照）
     * @throws IllegalStateException 导出写文件失败（半成品文件已删除）
     */
    public ExportSubmitOutcome exportBatch(ExportBatchRequest request) {
        ExportBatchRequest req = request == null ? new ExportBatchRequest() : request;
        ExportGateOutcome gate = gateChecker.check(req);
        if (gate.isRejected()) {
            return ExportSubmitOutcome.reject(gate.getRejectedMessage());
        }
        final List<ExportableProjectRow> projects = gate.getIncluded();
        final ExportSheetNotes notes = new ExportSheetNotes(
                ExportFilters.from(req).describe(exportDictTexts), gate.describeExcluded());
        final String fileName = ExportFileStore.batchFileName(ExportFileStore.timestamp());

        if (projects.size() <= asyncThreshold) {
            WrittenFile written = writeBatchToFile(req, projects, notes, fileName,
                    ExportProgressListener.NOOP);
            LOG.info("批量导出（同步）完成，工程数=" + projects.size()
                    + "，明细行数=" + written.getSummary().totalRows() + "，file=" + fileName);
            return ExportSubmitOutcome.file(written.getFile(), fileName, null);
        }
        return submitAsyncBatch(req, projects, notes, fileName);
    }

    /**
     * 单工程导出（设计 §5.2.5 / §7.2 {@code exportOne} 步骤 1~4）：同步出文件。
     *
     * <p><b>校验（按设计顺序）</b>：① 工程 {@code DONE}；② {@code exportContents} 非空；
     * ③ 两张表都无数据时<b>不拒绝</b>，仍出仅含表头的文件（AC-23）。</p>
     *
     * <p><b>为什么不进异步</b>：单工程数据量可控（设计 §6.4「单工程导出 ≤30s」），
     * 转后台反而多一次轮询与附件落库。</p>
     *
     * @param request 单工程导出入参，可为 {@code null}
     * @return REJECT（未完成 / 未选内容 / 工程不存在）或 FILE（文件名两表全空时带
     * 「_无对比数据」标记，并在 {@code message} 给出「本工程无对比数据，已导出空表」）
     * @throws IllegalStateException 导出写文件失败（半成品文件已删除）
     */
    public ExportSubmitOutcome exportOne(ExportOneRequest request) {
        ExportOneRequest req = request == null ? new ExportOneRequest() : request;
        String projectId = requireProjectId(req.getProjectId());
        if (req.getExportContents() == null || req.getExportContents().isEmpty()) {
            return ExportSubmitOutcome.reject(MSG_NO_CONTENT);
        }
        ExportableProjectRow project = swResultQueryService.queryProjectExportRow(projectId);
        if (project == null) {
            return ExportSubmitOutcome.reject("工程不存在：" + projectId);
        }
        if (!isDone(project.getProcessStatus())) {
            return ExportSubmitOutcome.reject(MSG_NOT_DONE);
        }

        String stamp = ExportFileStore.timestamp();
        WrittenFile written = writeOneToFile(req, project, stamp);
        boolean emptyContent = written.getSummary() != null && written.getSummary().isEmptyContent();
        String fileName = ExportFileStore.oneFileName(project.getProjectName(), stamp, emptyContent);
        LOG.info("单工程导出完成，projectId=" + projectId + "，对比行数=" + written.getSummary().getCompareRows()
                + "，材料行数=" + written.getSummary().getMaterialRows() + "，file=" + fileName);
        return ExportSubmitOutcome.file(written.getFile(), fileName, emptyContent ? MSG_EMPTY_EXPORT : null);
    }

    /**
     * 导出任务进度查询（设计 §5.2.4）。
     *
     * <p><b>未知 taskId</b>：进度只存内存（设计 §14 第 6 项：首版不做持久化与清理任务），
     * 进程重启或 taskId 伪造时返回 {@code FAILED} +「导出任务已失效，请重新导出」，
     * <b>不返回成功态</b>，避免前端无限轮询。</p>
     *
     * @param taskId 异步导出任务 ID，必填
     * @return 进度快照（含 {@code attId}，完成时前端据此走 {@code /sys/att/download.do} 下载）
     * @throws IllegalArgumentException 任务标识为空
     */
    public ExportProgressVO exportProgress(String taskId) {
        if (isBlank(taskId)) {
            throw new IllegalArgumentException("任务标识不能为空");
        }
        ExportProgressHolder.Task task = progressHolder.get(taskId);
        if (task == null) {
            return expiredProgress(taskId);
        }
        return snapshot(taskId, task);
    }

    // ==================== 内部实现 ====================

    /**
     * 同步分支：把批量导出写进临时文件（与异步分支共用同一份导出实现）。
     *
     * @param req      批量导出入参
     * @param projects 门禁通过的工程列表
     * @param notes    两 Sheet 的筛选说明与被排除清单
     * @param fileName 展示文件名（磁盘名另加随机前缀，避免同名覆盖）
     * @param listener 逐工程进度监听（同步分支传 {@link ExportProgressListener#NOOP}）
     * @return 落好的临时文件与行数汇总（汇总供操作日志使用）
     * @throws IllegalStateException 落盘失败（半成品文件已删除）
     */
    private WrittenFile writeBatchToFile(ExportBatchRequest req, List<ExportableProjectRow> projects,
            ExportSheetNotes notes, String fileName, ExportProgressListener listener) {
        File file = newTempFile(fileName);
        ExportSummary summary;
        try {
            OutputStream out = new FileOutputStream(file);
            try {
                summary = resultExporter.exportBatch(req, projects, notes, out, listener);
            } finally {
                closeQuietly(out, file);
            }
        } catch (Exception e) {
            fileStore.quietDelete(file);
            LOG.error("批量导出写文件失败，原因=" + e.getMessage(), e);
            throw new IllegalStateException(MSG_EXPORT_FAIL, e);
        }
        return new WrittenFile(file, summary);
    }

    /**
     * 单工程导出的落盘实现（与批量导出共用导出器，只写 {@link OutputStream}，不触碰响应流）。
     *
     * <p><b>空表判定口径</b>：以导出器返回的行数汇总为准（两张表都是 0 行才算空表），
     * 不再额外发一次 count 查询——同一份筛选条件不产生第二套口径。</p>
     *
     * @param req     单工程导出入参
     * @param project 工程导出信息（工程名用于文件命名）
     * @param stamp   文件名时间戳（由调用方一次取得，磁盘名与展示名共用同一时刻）
     * @return 落好的临时文件与行数汇总
     * @throws IllegalStateException 落盘失败（半成品文件已删除）
     */
    private WrittenFile writeOneToFile(ExportOneRequest req, ExportableProjectRow project, String stamp) {
        File file = newTempFile(ExportFileStore.oneFileName(project.getProjectName(), stamp, false));
        ExportSummary summary;
        try {
            OutputStream out = new FileOutputStream(file);
            try {
                summary = resultExporter.exportOne(req, project,
                        new ExportSheetNotes(ExportFilters.from(req).describe(exportDictTexts), null), out);
            } finally {
                closeQuietly(out, file);
            }
        } catch (Exception e) {
            fileStore.quietDelete(file);
            LOG.error("单工程导出失败 projectId=" + req.getProjectId() + "，原因=" + e.getMessage(), e);
            throw new IllegalStateException(MSG_EXPORT_FAIL, e);
        }
        return new WrittenFile(file, summary);
    }

    /**
     * 异步分支：占去重键 → 初始化进度 → 提交线程池 → 后台写文件并归档为附件。
     *
     * <p><b>幂等</b>：同一用户同一参数指纹已有在途任务时直接复用其 {@code taskId}
     * （设计 §3.3 ⑥），不重复起任务——重复点击与重复提交都不产生两份文件。</p>
     *
     * <p><b>失败处理</b>：提交被拒（队列满）时立即把任务置 {@code FAILED} 并释放去重键，
     * 让轮询端能看到终态而不是无限 {@code RUNNING}。</p>
     *
     * @param req      批量导出入参
     * @param projects 门禁通过的工程列表
     * @param notes    两 Sheet 备注
     * @param fileName 展示文件名
     * @return TASK 结果（{@code RUNNING} + 提交回执），或命中在途任务的进度快照
     */
    private ExportSubmitOutcome submitAsyncBatch(final ExportBatchRequest req,
            final List<ExportableProjectRow> projects, final ExportSheetNotes notes, final String fileName) {
        final String userId = currentUserId();
        final String paramHash = ExportDedup.paramHash("batch", req.getExportScope(),
                req.getFilterThresholdFlag(), req.getFilterHitDimension(), req.getFilterCostFileType(),
                joinedProjectIds(req));
        final String taskId = newTaskId();
        String inFlight = exportDedup.tryBind(userId, paramHash, taskId);
        if (inFlight != null) {
            ExportProgressHolder.Task exist = progressHolder.get(inFlight);
            LOG.info("同参导出任务已在途，复用 taskId=" + inFlight + "，userId=" + userId);
            return ExportSubmitOutcome.task(exist == null ? expiredProgress(inFlight)
                    : snapshot(inFlight, exist));
        }

        progressHolder.init(taskId, projects.size());
        try {
            taskExecutor.submit(new Runnable() {
                @Override
                public void run() {
                    runAsyncBatch(taskId, userId, paramHash, req, projects, notes, fileName);
                }
            });
        } catch (RuntimeException e) {
            progressHolder.markFailed(taskId, MSG_BUSY);
            exportDedup.release(userId, paramHash, taskId);
            LOG.error("异步导出任务提交失败，taskId=" + taskId + "，原因=" + e.getMessage(), e);
            return ExportSubmitOutcome.reject(MSG_BUSY);
        }

        ExportProgressVO vo = snapshot(taskId, progressHolder.get(taskId));
        vo.setMessage(MSG_TASK_SUBMITTED);
        LOG.info("异步导出已提交，taskId=" + taskId + "，工程数=" + projects.size()
                + "，队列中=" + taskExecutor.getQueuedCount() + "，执行中=" + taskExecutor.getActiveCount());
        return ExportSubmitOutcome.task(vo);
    }

    /**
     * 后台任务体：写文件 → 归档为附件 → 置终态 → 释放去重键。
     *
     * <p><b>为什么在 finally 释放去重键</b>：去重键的意义是「同一参数只有一个<b>在途</b>
     * 任务」，任务结束后必须释放，否则同一用户再也无法二次导出同一批工程。</p>
     *
     * <p><b>附件归档失败</b>（{@code attId == null}）时任务置 {@code FAILED}：
     * 文件没有落进附件表就无法经 {@code /sys/att/download.do} 取回，
     * 报「成功」只会让用户拿不到文件。</p>
     *
     * @param taskId    任务 ID
     * @param userId    发起人（附件上传人）
     * @param paramHash 参数指纹（释放去重键用）
     * @param req       批量导出入参
     * @param projects  工程列表
     * @param notes     两 Sheet 备注
     * @param fileName  展示文件名
     */
    private void runAsyncBatch(final String taskId, final String userId, final String paramHash,
            ExportBatchRequest req, List<ExportableProjectRow> projects, ExportSheetNotes notes,
            String fileName) {
        try {
            WrittenFile written = writeBatchToFile(req, projects, notes, fileName, progressListener(taskId));
            File file = written.getFile();
            String attId = attachmentStore.persist(file, fileName, taskId, userId);
            fileStore.quietDelete(file);
            if (attId == null) {
                progressHolder.markFailed(taskId, MSG_EXPORT_FAIL);
                LOG.error("异步导出文件归档失败，taskId=" + taskId + "，file=" + fileName);
                return;
            }
            progressHolder.markDone(taskId, fileName, attId, null);
            LOG.info("异步导出完成，taskId=" + taskId + "，file=" + fileName + "，attId=" + attId);
        } catch (Exception e) {
            progressHolder.markFailed(taskId, MSG_EXPORT_FAIL);
            LOG.error("异步导出失败，taskId=" + taskId + "，原因=" + e.getMessage(), e);
        } finally {
            exportDedup.release(userId, paramHash, taskId);
        }
    }

    /**
     * 构造逐工程进度监听：导出器每写完一个工程就写回进度持有器（轮询读同一实例）。
     *
     * @param taskId 任务 ID
     * @return 进度监听器
     */
    private ExportProgressListener progressListener(final String taskId) {
        return new ExportProgressListener() {
            @Override
            public void onProjectDone(int done, int total) {
                progressHolder.updateDone(taskId, done);
            }
        };
    }

    /**
     * 五个下拉的数据源（设计 §5.2.6），任一异常降级为空集合，不阻断成果页。
     *
     * @param projectId 工程 ID（仅用于异常日志定位）
     * @return 字典项列表（{@code name} = 前端字段 prop）
     */
    private List<BwDicItems> loadDicItems(String projectId) {
        List<BaseTemplateRule> rules = new ArrayList<BaseTemplateRule>();
        rules.add(new BaseTemplateRule("thresholdFlag",
                String.format(DICTPARAM, DICT_DIFF_FLAG), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        rules.add(new BaseTemplateRule("hitDimension",
                String.format(DICTPARAM, DICT_DIFF_DIMENSION), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        rules.add(new BaseTemplateRule("matchStatus",
                String.format(DICTPARAM, DICT_MATERIAL_MATCH_STATUS), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        rules.add(new BaseTemplateRule("costFileType",
                String.format(DICTPARAM, DICT_COST_FILE_TYPE), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        rules.add(new BaseTemplateRule("processStatus",
                String.format(DICTPARAM, DICT_PROJECT_STATUS), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        try {
            List<BwDicItems> dicItems = sourceTemplateProvider
                    .getBwDicItemsList(rules.toArray(new BaseTemplateRule[] {}));
            return dicItems == null ? new ArrayList<BwDicItems>() : dicItems;
        } catch (RuntimeException e) {
            LOG.warn("成果页字典初始化异常，前端按兜底映射渲染，projectId=" + projectId
                    + "，原因=" + e.getMessage(), e);
            return new ArrayList<BwDicItems>();
        }
    }

    /**
     * 按展示文件名生成唯一磁盘文件（并发导出不同用户可能同名，故加随机前缀）。
     *
     * @param fileName 展示文件名
     * @return 临时文件
     * @throws IllegalStateException 临时目录不可写
     */
    private File newTempFile(String fileName) {
        try {
            return fileStore.createTempFile(newTaskId() + "_" + fileName);
        } catch (Exception e) {
            LOG.error("导出临时文件创建失败，file=" + fileName + "，原因=" + e.getMessage(), e);
            throw new IllegalStateException(MSG_EXPORT_FAIL, e);
        }
    }

    /**
     * 关闭输出流；关闭失败只记日志（文件随后由调用方删除或照常出流）。
     *
     * @param out  输出流
     * @param file 目标文件（仅用于日志定位）
     */
    private void closeQuietly(OutputStream out, File file) {
        try {
            out.close();
        } catch (Exception e) {
            LOG.warn("关闭导出输出流失败，file=" + file.getAbsolutePath() + "，原因=" + e.getMessage(), e);
        }
    }

    /**
     * 进度快照转 VO。
     *
     * @param taskId 任务 ID
     * @param task   进度记录
     * @return 前端进度 VO
     */
    private ExportProgressVO snapshot(String taskId, ExportProgressHolder.Task task) {
        ExportProgressVO vo = new ExportProgressVO();
        vo.setTaskId(taskId);
        vo.setStatus(task.getStatus());
        vo.setTotal(task.getTotal());
        vo.setDone(task.getDone());
        vo.setPercent(task.getPercent());
        vo.setFileName(task.getFileName());
        vo.setAttId(task.getAttId());
        vo.setMessage(task.getMessage());
        if (task.getAttId() != null) {
            vo.setDownloadUrl(ExportProgressVO.DOWNLOAD_URL);
        }
        return vo;
    }

    /**
     * 构造「任务已失效」的终态 VO（未知 taskId 的兜底）。
     *
     * @param taskId 任务 ID
     * @return {@code FAILED} 状态 VO
     */
    private ExportProgressVO expiredProgress(String taskId) {
        ExportProgressVO vo = new ExportProgressVO();
        vo.setTaskId(taskId);
        vo.setStatus(ExportProgressVO.STATUS_FAILED);
        vo.setMessage(MSG_TASK_EXPIRED);
        return vo;
    }

    /**
     * 对比明细实体转 VO（18 列中「工程名称」由导出器按分节补，列表页不展示）。
     *
     * @param rows 明细行，可为 {@code null}
     * @return VO 列表（始终非 {@code null}）
     */
    private List<ResultCompareVO> toCompareVos(List<SwCompareDetail> rows) {
        List<ResultCompareVO> list = new ArrayList<ResultCompareVO>();
        if (rows == null) {
            return list;
        }
        for (SwCompareDetail row : rows) {
            ResultCompareVO vo = new ResultCompareVO();
            vo.setJobName(row.getJobName());
            vo.setDeviceUnit(row.getDeviceUnit());
            vo.setJobLabor(row.getJobLabor());
            vo.setJobMaterial(row.getJobMaterial());
            vo.setJobMachine(row.getJobMachine());
            vo.setJobTotal(row.getJobTotal());
            vo.setQuotaCode(row.getQuotaCode());
            vo.setQuotaLabor(row.getQuotaLabor());
            vo.setQuotaMaterial(row.getQuotaMaterial());
            vo.setQuotaMachine(row.getQuotaMachine());
            vo.setQuotaTotal(row.getQuotaTotal());
            vo.setDiffLabor(row.getDiffLabor());
            vo.setDiffMaterial(row.getDiffMaterial());
            vo.setDiffMachine(row.getDiffMachine());
            vo.setDiffTotal(row.getDiffTotal());
            vo.setThresholdFlag(row.getThresholdFlag());
            vo.setHitDimensions(row.getHitDimensions());
            vo.setDiffReason(row.getDiffReason());
            list.add(vo);
        }
        return list;
    }

    /**
     * 材料明细实体转 VO（未匹配行 {@code matchedName}/{@code stdPrice}/{@code priceDiff} 为 {@code null}）。
     *
     * @param rows 材料行，可为 {@code null}
     * @return VO 列表（始终非 {@code null}）
     */
    private List<ResultMaterialVO> toMaterialVos(List<SwMaterialItem> rows) {
        List<ResultMaterialVO> list = new ArrayList<ResultMaterialVO>();
        if (rows == null) {
            return list;
        }
        for (SwMaterialItem row : rows) {
            ResultMaterialVO vo = new ResultMaterialVO();
            vo.setMaterialName(row.getMaterialName());
            vo.setMatchedName(row.getMatchedName());
            vo.setUnit(row.getUnit());
            vo.setQuantity(row.getQuantity());
            vo.setUnitPrice(row.getUnitPrice());
            vo.setTotalPrice(row.getTotalPrice());
            vo.setStdPrice(row.getStdPrice());
            vo.setStdTotalPrice(row.getStdTotalPrice());
            vo.setPriceDiff(row.getPriceDiff());
            vo.setMatchStatus(row.getMatchStatus());
            list.add(vo);
        }
        return list;
    }

    /**
     * 组装分页返回体（{@code items} 与 {@code count} 同源，避免前端翻页丢总数）。
     *
     * @param <T>   行类型
     * @param items 当前页数据
     * @param count 同口径总数
     * @return 框架分页返回体
     */
    private <T> PageResp<T> pageOf(List<T> items, int count) {
        PageResp<T> page = new PageResp<T>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 工程 ID 必填校验（与 05 册文案一致，Controller 转失败态）。
     *
     * @param projectId 工程 ID
     * @return 去除首尾空白后的工程 ID
     * @throws IllegalArgumentException 工程 ID 为空
     */
    private String requireProjectId(String projectId) {
        if (isBlank(projectId)) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        return projectId.trim();
    }

    /**
     * 页大小归一：非法值取默认 20，超上限夹到 100（设计 §5.2.1）。
     *
     * @param pageSize 请求页大小，可为 {@code null}
     * @return 合法页大小
     */
    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return pageSize > MAX_PAGE_SIZE ? MAX_PAGE_SIZE : pageSize;
    }

    /**
     * 折算 SQL 行偏移。
     *
     * <p><b>键名优先级</b>：{@code pageOffset} 是框架 {@code BaseModel} 与前端 BwTable
     * 的既有键名（1-based 页码；{@code BaseAppServiceImpl#findPage} 也是用它经
     * {@code PageUtil} 算 {@code beginNum}），设计 §5.2.1 写的 {@code pageNo} 作兜底，
     * 两者都缺省按第 1 页。</p>
     *
     * @param pageOffset 框架页码（1-based），可为 {@code null}
     * @param pageNo     设计页码（1-based），可为 {@code null}
     * @param pageSize   页大小（已归一）
     * @return 非负行偏移
     */
    private int normalizeBeginNum(Integer pageOffset, Integer pageNo, int pageSize) {
        return (pickPage(pageOffset, pageNo) - 1) * pageSize;
    }

    /**
     * 取生效页码（1-based），解决「{@code pageNo} 兜底永不生效」的框架陷阱。
     *
     * <p><b>为什么不能判空</b>：{@code BaseModel#setPageOffset} 的实现是
     * {@code this.pageOffset = value == null || value <= 0 ? 1 : value}（{@code pageSize}
     * 同理带默认值），运行期 {@code pageOffset} <b>永不为 null</b>；调用方只按设计键名传
     * {@code pageNo} 时，{@code pageOffset} 会停在默认值 1，用「是否为 null」判缺失
     * 会让 {@code pageNo} 永远被忽略、翻页永远停在第 1 页。</p>
     *
     * <p><b>优先级</b>：① {@code pageOffset > 1} 必然是前端 BwTable 的真实翻页 → 用它；
     * ② 否则 {@code pageNo > 1} 说明调用方按设计键名翻页 → 用 {@code pageNo}；
     * ③ 两者都停在第 1 页（含未传）时按第 1 页。两个键名同时给值且都 &gt;1 时框架键名胜出，
     * 与 {@code findPage} 的既有口径一致。</p>
     *
     * @param pageOffset 框架页码（1-based），可为 {@code null}
     * @param pageNo     设计键名页码（1-based），可为 {@code null}
     * @return 生效页码，恒 ≥ 1
     */
    private int pickPage(Integer pageOffset, Integer pageNo) {
        if (pageOffset != null && pageOffset > 1) {
            return pageOffset.intValue();
        }
        if (pageNo != null && pageNo > 1) {
            return pageNo.intValue();
        }
        return 1;
    }

    /**
     * 工程 ID 列表拼成稳定串（排序后拼接，保证「同一组工程」得到同一去重指纹）。
     *
     * @param req 批量导出入参
     * @return 拼接串（无勾选时为空串）
     */
    private String joinedProjectIds(ExportBatchRequest req) {
        List<String> ids = req.getProjectIds() == null
                ? new ArrayList<String>() : new ArrayList<String>(req.getProjectIds());
        Collections.sort(ids);
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            sb.append(id).append(',');
        }
        return sb.toString();
    }

    /**
     * 工程是否处理完成（门禁唯一判据，BR-004）。
     *
     * @param processStatus 工程处理状态码，可为 {@code null}
     * @return 已完成返回 {@code true}
     */
    private boolean isDone(String processStatus) {
        return STATUS_DONE.equals(processStatus);
    }

    /**
     * 字符串是否为空白。
     *
     * @param text 待判字符串
     * @return {@code null} 或去空白后为空返回 {@code true}
     */
    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    /**
     * 空白串转 {@code null}（避免把 {@code ""} 当筛选条件写进 SQL 判空分支）。
     *
     * @param text 原始串
     * @return 去空白后的串，空白时 {@code null}
     */
    private String trimToNull(String text) {
        return isBlank(text) ? null : text.trim();
    }

    /**
     * 新任务/文件标识：UUID 去横线，长度固定 32。
     *
     * @return 唯一标识串
     */
    private String newTaskId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 删除同步导出留下的临时文件（响应写完后由 Controller 调用）。
     *
     * <p>异步分支由后台任务自行删除，不需要本方法。删除失败只记 WARN，
     * 不影响已经送达用户的文件（设计 §14 第 6 项：首版不做定时清理任务）。</p>
     *
     * @param file 待删文件，可为 {@code null}
     */
    public void deleteTempFile(File file) {
        fileStore.quietDelete(file);
    }

    /**
     * 一次落盘的结果：临时文件 + 导出器回报的行数汇总。
     *
     * <p>两者必须成对返回：文件给 Controller 出流（或给附件表归档），行数汇总用于
     * 操作日志与「空表」判定——若只返回文件，上层就得为拿行数再查一次库。</p>
     */
    private static final class WrittenFile {

        /** 已写完的临时文件。 */
        private final File file;

        /** 导出器回报的行数汇总（含空表标记）。 */
        private final ExportSummary summary;

        /**
         * @param file    已写完的临时文件
         * @param summary 行数汇总
         */
        private WrittenFile(File file, ExportSummary summary) {
            this.file = file;
            this.summary = summary;
        }

        File getFile() {
            return file;
        }

        ExportSummary getSummary() {
            return summary;
        }
    }

    /**
     * 当前登录用户 ID（异步任务归档附件的上传人）。
     *
     * <p>取不到登录态时退回固定串，让非 Web 线程（或测试环境）仍能完成导出。</p>
     *
     * @return 用户 ID
     */
    String currentUserId() {
        SysUser user = currentUser();
        return user == null || isBlank(user.getUserId()) ? "system" : user.getUserId();
    }

    /**
     * 当前登录用户（包可见便于单元测试打桩，对齐 05 册写法）。
     *
     * @return 登录用户，未登录时 {@code null}
     */
    SysUser currentUser() {
        try {
            return SysUserUtil.getUser();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
