package com.bw.test.result.controller;

import com.bw.core.controller.BaseController;
import com.bw.core.dto.PageResp;
import com.bw.framework.dto.BwResult;
import com.bw.framework.util.ControllerUtil;
import com.bw.framework.util.ExceptionUtil;
import com.bw.framework.util.JSonUtil;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.result.dto.ExportBatchRequest;
import com.bw.test.result.dto.ExportOneRequest;
import com.bw.test.result.dto.ExportProgressQuery;
import com.bw.test.result.dto.ExportProgressVO;
import com.bw.test.result.dto.ExportableProjectQuery;
import com.bw.test.result.dto.ExportableProjectVO;
import com.bw.test.result.dto.ResultCompareQuery;
import com.bw.test.result.dto.ResultCompareVO;
import com.bw.test.result.dto.ResultIndexQuery;
import com.bw.test.result.dto.ResultIndexVO;
import com.bw.test.result.dto.ResultMaterialQuery;
import com.bw.test.result.dto.ResultMaterialVO;
import com.bw.test.result.support.ExportSubmitOutcome;
import com.bw.test.result.txn.SwResultAppService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 对比成果输出 REST 接口层（设计 06 §5.1 接口 1~7，类名对齐 §7.1 {@code SwResultController}）。
 *
 * <p><b>作用</b>：按设计 §5.1 的接口清单逐条开七个接口——两张成果表的查询、批量导出、
 * 导出进度、单工程导出、成果页初始化、可导出工程清单。本类<b>只做</b>参数接收、
 * 三态结局的响应写出与统一结果包装，取数口径 / 门禁 / 同步异步调度全部在
 * {@link SwResultAppService}（见 {@code com.bw.test.result.txn} 包约定：
 * 事务层不接触 Servlet API，响应流由本类负责写）。</p>
 *
 * <p><b>为什么继承 {@link BaseController} 而不是 {@code ExtendController}</b>：
 * 设计 §5.1 明确本模块七个接口<b>全部为自定义</b>——两个查询要跨表组合（05 明细 +
 * 01 工程状态 + 04 材料）并附加派生字段，导出与初始化更不是单表增删改查。
 * 若继承 {@code ExtendController}，会凭空多出 {@code add/edit/delete} 等
 * 对本模块<b>永远不该存在</b>的写接口（本模块不落库，BR-002 只读），
 * 且其 {@code index/load} 路径会与设计 §5.2.6 的 {@code index.do} 语义撞车。
 * 故此做法与同工程 {@code SwImportController}（同为非单表 CRUD）保持一致。</p>
 *
 * <p><b>🔴 文件流接口的响应契约（§5.2.3 / §5.2.5，本类最容易写错的地方）</b>：
 * 两个导出接口返回 {@code void}，由本类直接写 {@code HttpServletResponse}，
 * 一次请求有三种结局，必须区分清楚，否则前端拿到「成功形态的空文件」：
 * ① 门禁/校验不通过 → <b>HTTP 200 +</b> {@code BwResult.fail(msg)} 的 JSON，
 * <b>不产生文件</b>（设计 §5.2.3 校验表逐条如此规定，前端凭 {@code code=1} 弹提示并保留选择）；
 * ② 同步出文件 → {@link ControllerUtil#downFile} 写下载头 + 文件流；
 * ③ 工程数超阈值转后台 → <b>HTTP 200 +</b> {@code BwResult.success(ExportProgressVO)} 的 JSON，
 * 前端从 blob 里识别出 JSON 对象后改为轮询 {@code exportProgress.do}。
 * 导出自身异常（写盘中途失败）→ 按设计 §5.2.3 写 <b>HTTP 500</b> + JSON 错误体，
 * <b>不返回成功形态</b>；此时响应可能已开始提交，只能尽力写出。</p>
 *
 * <p><b>临时文件生命周期</b>：同步导出的文件由事务层落在导出临时目录，
 * 本类在 {@code finally} 里经 {@link SwResultAppService#deleteTempFile} 删除——
 * 放在 {@code finally} 而不是写完就删，是为了异常路径（尤其下载中途断连）
 * 不把半成品留在磁盘上；异步分支的文件由后台任务落附件表后自行删除，不经本类。</p>
 *
 * <p><b>权限</b>：菜单权限由 {@code sw_result} 承载（设计 §6.4，SQL 见 {@code docs/sql/04-menu.sql}）；
 * 需求未要求按钮级权限（导出按钮的可用性由 {@code canExport} 即工程状态控制，属业务门禁），
 * 故本类<b>不加</b> {@code @RequiresPermissions}。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/result")
public class SwResultController extends BaseController {

    /** 导出异常错误码（设计 §5.2.3 异常处理行的 {@code code} 占位，前端可据此区分导出类失败）。 */
    private static final String CODE_EXPORT_ERROR = "EXPORT_ERROR";

    /** 导出异常统一文案（设计 §5.2.3 / §5.2.5 逐字规定，不透出异常堆栈与内部信息）。 */
    private static final String MSG_EXPORT_FAIL = "导出失败，请稍后重试";

    /** 成果输出应用服务（事务层）。 */
    @Autowired
    private SwResultAppService swResultAppService;

    /**
     * 作业对比汇总表分页查询（设计 §5.2.1 接口 1 / UC-001）。
     *
     * <p><b>入参</b>：{@code projectId} 必填，{@code thresholdFlag} / {@code hitDimension}
     * （多选，数组或顿号串均可）/ {@code costFileType} 可选，分页由 bw-table 透传。</p>
     *
     * <p><b>返回</b>：{@code BwResult<PageResp<ResultCompareVO>>}，字段严格对齐需求 UC-001
     * 汇总表列；{@code diffReason} 为<b>只读</b>展示，编辑入口归 05 册。</p>
     *
     * <p><b>失败口径</b>：参数类异常（工程 ID 为空、排序参数非法）文案直接透出，
     * 其余异常交框架全局异常处理兜底并记日志，与 01~05 各 Controller 一致。</p>
     *
     * @param request 查询条件 + 分页/排序参数，可为 {@code null}
     * @return 统一结果包装
     */
    @PostMapping("/compare/load.do")
    @OperateLog(type = "query", code = "swResultCompareLoad", name = "作业对比汇总表查询",
            desc = "分页查询工程内作业与定额的四维度差异", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult<PageResp<ResultCompareVO>> loadCompare(@RequestBody(required = false) ResultCompareQuery request) {
        try {
            return BwResult.success(swResultAppService.loadCompare(request));
        } catch (IllegalArgumentException e) {
            // 可预期输入问题（工程ID为空 / 非法排序参数）：失败态透出文案，不记错误日志
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 装置性材料明细分页查询（设计 §5.2.2 接口 2 / UC-001）。
     *
     * <p><b>入参</b>：{@code projectId} 必填，{@code matchStatus} 精确、
     * {@code materialName} 模糊可选；本接口无排序入参（口径与 04 册材料列表同序）。</p>
     *
     * <p><b>返回</b>：{@code BwResult<PageResp<ResultMaterialVO>>}；未匹配行的
     * {@code matchedName / stdPrice / stdTotalPrice / priceDiff} 为 {@code null}，
     * 由前端显示「—」，后端不填占位值（避免被当成真实 0 价）。</p>
     *
     * @param request 查询条件 + 分页参数，可为 {@code null}
     * @return 统一结果包装
     */
    @PostMapping("/material/load.do")
    @OperateLog(type = "query", code = "swResultMaterialLoad", name = "装置性材料明细查询",
            desc = "分页查询工程内装置性材料的价差与匹配状态", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult<PageResp<ResultMaterialVO>> loadMaterial(@RequestBody(required = false) ResultMaterialQuery request) {
        try {
            return BwResult.success(swResultAppService.loadMaterial(request));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 批量导出（设计 §5.2.3 接口 3 / UC-002，<b>文件流</b>接口）。
     *
     * <p><b>入参</b>：{@code exportScope}（ALL / FILTERED / MANUAL，必填）+
     * {@code projectIds}（MANUAL 时生效）+ 三个 {@code filter*} 筛选条件（BR-009：
     * 参与筛选并写入 Sheet 第 2 行说明）。</p>
     *
     * <p><b>响应三态</b>：见类注释「文件流接口的响应契约」。工程数 ≤ 同步阈值（默认 50）
     * 直接回文件流；&gt; 阈值回 {@code ExportProgressVO} 的 JSON 并转后台。</p>
     *
     * <p><b>为什么在本类内 {@code catch (Exception)}</b>：本接口写的是响应流，
     * 交框架全局异常处理会把响应改写成普通 JSON 且状态为 200，
     * 前端会当成「下载成功但内容为空」；设计 §5.2.3 要求失败写 500 + JSON 错误体，
     * 只能由本类自己收口（临时文件仍在 {@code finally} 删除，不漏半成品）。</p>
     *
     * @param request          批量导出入参，可为 {@code null}（按「未选范围」拒绝）
     * @param servletRequest   当前请求（供框架下载工具判断跨域与文件名编码方式）
     * @param servletResponse  当前响应，由本方法写出文件流或 JSON
     */
    @PostMapping("/exportBatch.do")
    @OperateLog(type = "export", code = "swResultExportBatch", name = "批量导出对比成果",
            desc = "按导出范围生成评审差异分析表（两 Sheet 各按工程分节）", riskLevel = RiskLevel.MID,
            eventType = EventType.SERVICE)
    public void exportBatch(@RequestBody(required = false) ExportBatchRequest request,
                            HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
        long start = System.currentTimeMillis();
        File temp = null;
        try {
            ExportSubmitOutcome outcome = swResultAppService.exportBatch(request);
            if (outcome.isRejected()) {
                writeFailJson(servletResponse, outcome.getMessage());
                return;
            }
            if (outcome.isTask()) {
                writeTaskJson(servletResponse, outcome.getProgress());
                return;
            }
            temp = outcome.getFile();
            writeFileStream(servletRequest, servletResponse, temp, outcome.getFileName(), "批量导出", start);
        } catch (IllegalArgumentException e) {
            // 参数校验失败与门禁拒绝同构：HTTP 200 + 失败态 JSON，不产生文件
            writeFailJson(servletResponse, e.getMessage());
        } catch (Exception e) {
            writeExportError(servletResponse, e, "批量导出");
        } finally {
            swResultAppService.deleteTempFile(temp);
        }
    }

    /**
     * 导出任务进度查询（设计 §5.2.4 接口 4 / UC-002 扩展流程）。
     *
     * <p><b>入参</b>：{@code taskId} 必填（{@code exportBatch} 转后台时返回）。
     * 前端按既有轮询 idiom 定时调用，{@code DONE} 后取 {@code attId} 走框架附件接口
     * {@code /sys/att/download.do} 取文件。</p>
     *
     * <p><b>失败态</b>：任务 ID 为空转失败态文案；未知 / 进程重启后的 ID 由事务层返回
     * {@code FAILED} +「导出任务已失效，请重新导出」，<b>仍是成功包装</b>（业务态），
     * 让前端能正常结束轮询而不是被当成接口异常反复重试。</p>
     *
     * @param request 含 {@code taskId} 的请求体，可为 {@code null}
     * @return {@code BwResult<ExportProgressVO>}
     */
    @PostMapping("/exportProgress.do")
    @OperateLog(type = "query", code = "swResultExportProgress", name = "导出进度查询",
            desc = "查询后台导出任务的完成进度与下载地址", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult<ExportProgressVO> exportProgress(@RequestBody(required = false) ExportProgressQuery request) {
        try {
            return BwResult.success(swResultAppService.exportProgress(request == null ? null : request.getTaskId()));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 单工程导出（设计 §5.2.5 接口 5 / UC-003，<b>文件流</b>接口）。
     *
     * <p><b>入参</b>：{@code projectId} 必填、{@code exportContents}
     * （{@code COMPARE} / {@code MATERIAL}，至少一项，未勾选的表不生成 Sheet——BR-006）
     * 加三个可选 {@code filter*}（筛选态导出，BR-009）。</p>
     *
     * <p><b>与批量导出的差异</b>：单工程<b>恒为同步</b>（设计 §6.4 时限 ≤30s，
     * 转后台反而多一次轮询与附件落库），故响应只有「文件流 / 失败 JSON」两态，
     * 不会出现 {@code ExportProgressVO}；两表全空时<b>不拒绝</b>，
     * 仍回仅含表头的文件（AC-23），提示语已并进文件名标记。</p>
     *
     * @param request         单工程导出入参，可为 {@code null}（按「未选工程」拒绝）
     * @param servletRequest  当前请求（供框架下载工具判断跨域与文件名编码方式）
     * @param servletResponse 当前响应，由本方法写出文件流或 JSON
     */
    @PostMapping("/exportOne.do")
    @OperateLog(type = "export", code = "swResultExportOne", name = "单工程导出对比成果",
            desc = "导出单个工程的作业对比汇总表与装置性材料明细", riskLevel = RiskLevel.MID,
            eventType = EventType.SERVICE)
    public void exportOne(@RequestBody(required = false) ExportOneRequest request,
                          HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
        long start = System.currentTimeMillis();
        File temp = null;
        try {
            ExportSubmitOutcome outcome = swResultAppService.exportOne(request);
            if (outcome.isRejected()) {
                writeFailJson(servletResponse, outcome.getMessage());
                return;
            }
            temp = outcome.getFile();
            writeFileStream(servletRequest, servletResponse, temp, outcome.getFileName(), "单工程导出", start);
        } catch (IllegalArgumentException e) {
            writeFailJson(servletResponse, e.getMessage());
        } catch (Exception e) {
            writeExportError(servletResponse, e, "单工程导出");
        } finally {
            swResultAppService.deleteTempFile(temp);
        }
    }

    /**
     * 成果页初始化（设计 §5.2.6 接口 6 / UC-001、UC-002、UC-003）。
     *
     * <p><b>返回</b>：{@code BwResult<ResultIndexVO>}——字典选项集合（四处一致性：
     * 字典编码只在后端出现，前端只按字段名取选项）、工程处理状态与两个门禁开关
     * （{@code canViewReport} / {@code canExport} 均等于「工程已处理完成」）。</p>
     *
     * <p><b>为什么 {@code required = false}</b>：路由参数缺失时前端可能带空体调用，
     * 交由事务层给出「工程ID不能为空」的失败态，比在参数绑定阶段直接 400 更可定位。</p>
     *
     * @param request 含 {@code projectId} 的请求体，可为 {@code null}
     * @return {@code BwResult<ResultIndexVO>}；工程不存在时返回失败态文案
     */
    @PostMapping("/index.do")
    @OperateLog(type = "query", code = "swResultIndex", name = "对比成果页初始化",
            desc = "读取成果页下拉选项、工程状态与导出门禁", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult<ResultIndexVO> index(@RequestBody(required = false) ResultIndexQuery request) {
        try {
            return BwResult.success(swResultAppService.initIndex(request == null ? null : request.getProjectId()));
        } catch (IllegalArgumentException e) {
            // 「工程ID不能为空」「工程不存在：X」两类文案原样透出，便于用户定位路由参数问题
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 可导出工程清单（设计 §5.2.7 接口 7 / UC-002 导出范围选择）。
     *
     * <p><b>入参</b>：{@code projectName} 模糊 + 分页参数（其余字段忽略）。</p>
     *
     * <p><b>返回</b>：{@code BwResult<PageResp<ExportableProjectVO>>}，只含「已完成且
     * 已匹配作业数 &gt; 0」的工程（BR-003）；{@code selectable} 逐行给出，
     * 前端据此置灰，不必复制一遍门禁规则。</p>
     *
     * @param request 查询条件 + 分页参数，可为 {@code null}
     * @return 统一结果包装
     */
    @PostMapping("/exportableProjects.do")
    @OperateLog(type = "query", code = "swResultExportableProjects", name = "可导出工程清单查询",
            desc = "查询已完成且含对比成果的工程，供批量导出勾选", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult<PageResp<ExportableProjectVO>> exportableProjects(
            @RequestBody(required = false) ExportableProjectQuery request) {
        try {
            return BwResult.success(swResultAppService.exportableProjects(request));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    // ==================== 文件流响应写出 ====================

    /**
     * 写文件下载响应（同步导出成功的唯一出口）。
     *
     * <p><b>实现取舍</b>：直接用框架 {@link ControllerUtil#downFile} 而非手写下载头——
     * 该方法已处理 {@code Content-Disposition} 的 URLEncoder 编码、跨域暴露头、
     * {@code Content-Length} 与流的关闭（设计 §5.2.3 的两条契约由它逐字满足，
     * 仅 {@code Content-Type} 取框架统一的 {@code application/octet-stream}，
     * 与 01 册附件下载、05 册导出保持一致，已记入自检偏差清单）。</p>
     *
     * <p><b>日志</b>：记文件大小与耗时（工程数与行数由事务层记录），
     * 便于按操作日志排查「导出很慢」与「导出文件为空」两类问题。</p>
     *
     * @param servletRequest  当前请求
     * @param servletResponse 当前响应
     * @param temp            已生成的临时文件（调用方负责删除）
     * @param fileName        下载文件名（含空表标记）
     * @param action          日志用的动作名（批量导出 / 单工程导出）
     * @param start           开始时间戳（毫秒），用于计算耗时
     * @throws java.io.IOException 下载头或文件流写出失败
     */
    private void writeFileStream(HttpServletRequest servletRequest, HttpServletResponse servletResponse,
                                 File temp, String fileName, String action, long start) throws java.io.IOException {
        ControllerUtil.downFile(servletRequest, servletResponse, temp, fileName);
        logger.info(action + "响应已写出，file=" + fileName
                + "，size=" + (temp == null ? 0 : temp.length())
                + "，cost=" + (System.currentTimeMillis() - start) + "ms");
    }

    /**
     * 写「校验/门禁不通过」响应：HTTP 200 + {@code BwResult.fail} 的 JSON。
     *
     * <p><b>为什么不是 4xx/5xx</b>：设计 §5.2.3 校验表逐条规定返回
     * {@code BwResult.fail("...")}，前端 {@code request.js} 拦截器对 blob 响应会先按
     * {@code content-type: application/json} 解析请求体，再凭 {@code code=1} 弹提示；
     * 若改成非 200，拦截器走通用错误分支，需求规定的文案（如
     * 「所选工程无对比结果可导出」）就丢了。</p>
     *
     * @param servletResponse 当前响应
     * @param message         设计规定文案
     */
    private void writeFailJson(HttpServletResponse servletResponse, String message) {
        ControllerUtil.printJson(servletResponse, JSonUtil.toJSonString(BwResult.fail(message)));
    }

    /**
     * 写「已转后台任务」响应：HTTP 200 + {@code BwResult.success(ExportProgressVO)} 的 JSON。
     *
     * <p>前端在 {@code responseType: 'blob'} 下拿到的仍是 JSON 对象
     * （拦截器已按 content-type 解析），据此识别为异步任务并开始轮询，
     * 不会误当作下载文件落盘。</p>
     *
     * @param servletResponse 当前响应
     * @param progress        任务进度快照（含 {@code taskId}）
     */
    private void writeTaskJson(HttpServletResponse servletResponse, ExportProgressVO progress) {
        ControllerUtil.printJson(servletResponse, JSonUtil.toJSonString(BwResult.success(progress)));
    }

    /**
     * 写导出异常响应：HTTP 500 + JSON 错误体（设计 §5.2.3 / §5.2.5 异常处理行）。
     *
     * <p><b>字段同时给 {@code msg} 与 {@code message}</b>：前者是框架
     * {@code BwResult} 的字段名（拦截器 {@code code/msg} 分支读它），
     * 后者是设计 §5.2.3 错误体的字面字段名（axios 非 2xx 分支读 {@code message}）。
     * 两个读法都可能命中，就多写一个字段，避免任一前端分支弹「请求发生错误」。</p>
     *
     * <p><b>响应已提交时只记日志</b>：下载头与部分文件流一旦写出，
     * 状态码与响应体都改不了（{@code reset()} 会抛 {@code IllegalStateException}），
     * 此时让用户侧表现为「文件不完整」，由服务端日志定位原因。</p>
     *
     * @param servletResponse 当前响应
     * @param e               导出异常
     * @param action          日志用的动作名
     */
    private void writeExportError(HttpServletResponse servletResponse, Exception e, String action) {
        if (ExceptionUtil.needLog(e)) {
            logger.error(action + "失败", e);
        }
        if (servletResponse.isCommitted()) {
            logger.warn(action + "失败且响应已开始提交，无法改写为错误响应");
            return;
        }
        try {
            servletResponse.reset();
            servletResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            Map<String, String> body = new HashMap<String, String>(4);
            body.put("code", CODE_EXPORT_ERROR);
            body.put("msg", MSG_EXPORT_FAIL);
            body.put("message", MSG_EXPORT_FAIL);
            ControllerUtil.printJson(servletResponse, JSonUtil.toJSonString(body));
        } catch (RuntimeException ex) {
            // 错误响应本身写不出去时无可再兜底，只留日志，不再向上抛避免覆盖原始异常
            logger.error(action + "错误响应写出失败", ex);
        }
    }
}
