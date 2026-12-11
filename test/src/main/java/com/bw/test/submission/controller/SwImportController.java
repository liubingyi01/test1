package com.bw.test.submission.controller;

import com.bw.core.controller.BaseController;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.submission.dto.BatchDetailResp;
import com.bw.test.submission.dto.BatchImportResp;
import com.bw.test.submission.dto.BatchProgressResp;
import com.bw.test.submission.dto.SingleImportResp;
import com.bw.test.submission.txn.SwImportAppService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 送审资料导入 REST 接口层（设计 §5.1 接口 1~3、9）。
 *
 * <p><b>作用</b>：只负责参数接收与结果包装，业务逻辑全部在
 * {@link SwImportAppService}。因需接收 {@link MultipartFile} 且返回自定义 DTO，
 * 框架 {@code ExtendController} 无对应方法，故本类直接继承 {@link BaseController}。</p>
 *
 * <p><b>为什么不继承 ExtendController</b>：{@code ExtendController} 提供的是基于单一实体的
 * {@code index/load/add/edit/delete}，本控制器不面向单表增删改查（设计 §7.1 明确）。</p>
 *
 * <p><b>异常语义</b>：可预期校验失败（{@link IllegalArgumentException}）转成
 * {@code BwResult.fail(msg)}；其余异常向上抛，由框架统一异常处理兜底并记录日志。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/submission")
public class SwImportController extends BaseController {

    /** 导入编排应用服务。 */
    @Autowired
    private SwImportAppService swImportAppService;

    /**
     * 批量导入（设计 §5.2.1）：上传压缩包或散装文件，建立批次后立即返回。
     *
     * <p><b>入参</b>：{@code multipart/form-data}，字段 {@code files}（必填，可多选）
     * 与 {@code remark}（可选，≤100 字）。</p>
     *
     * <p><b>返回</b>：{@code BwResult<BatchImportResp>}，含 batchId / batchNo / status /
     * acceptedFiles / message；前端据 batchId 轮询进度。</p>
     *
     * @param files  送审资料文件数组，必填
     * @param remark 导入说明，可选
     * @return 统一结果包装
     */
    @PostMapping("/batchImport.do")
    @OperateLog(type = "import", code = "sw_batch_import", name = "批量导入",
            desc = "上传送审资料并建立导入批次", riskLevel = RiskLevel.MID,
            eventType = EventType.SERVICE)
    public BwResult<BatchImportResp> batchImport(@RequestParam("files") MultipartFile[] files,
                                                 @RequestParam(value = "remark", required = false) String remark) {
        try {
            return BwResult.success(swImportAppService.batchImport(files, remark));
        } catch (IllegalArgumentException e) {
            // 业务校验失败：返回失败态但不记错误日志，属于可预期输入问题
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 单工程导入（设计 §5.2.2）：同步完成单工程建档并返回明细。
     *
     * <p><b>入参</b>：{@code files}（必填）与 {@code projectName}（可选，≤200，
     * 留空按 BR-005 从文件夹/文件名推导）。</p>
     *
     * <p><b>返回</b>：{@code BwResult<SingleImportResp>}；{@code duplicated=true}
     * 表示同名工程已存在并已新建（重名不拒绝，BR-007）。</p>
     *
     * @param files       工程文件数组，必填
     * @param projectName 工程名称，可选
     * @return 统一结果包装
     */
    @PostMapping("/singleImport.do")
    @OperateLog(type = "import", code = "sw_single_import", name = "单工程导入",
            desc = "导入单个工程的送审资料", riskLevel = RiskLevel.MID,
            eventType = EventType.SERVICE)
    public BwResult<SingleImportResp> singleImport(@RequestParam("files") MultipartFile[] files,
                                                   @RequestParam(value = "projectName", required = false) String projectName) {
        try {
            return BwResult.success(swImportAppService.singleImport(files, projectName));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 查询导入批次进度（设计 §5.2.3）：前端按 2s 间隔轮询。
     *
     * @param batchId 批次 ID，必填
     * @return {@code BwResult<BatchProgressResp>}
     */
    @PostMapping("/batchProgress.do")
    public BwResult<BatchProgressResp> batchProgress(@RequestParam("batchId") String batchId) {
        try {
            return BwResult.success(swImportAppService.batchProgress(batchId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 查看批次结果明细（设计 §5.2.9）：结果弹窗的三个清单数据源。
     *
     * @param batchId 批次 ID，必填
     * @return {@code BwResult<BatchDetailResp>}
     */
    @PostMapping("/batchDetail.do")
    public BwResult<BatchDetailResp> batchDetail(@RequestParam("batchId") String batchId) {
        try {
            return BwResult.success(swImportAppService.batchDetail(batchId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }
}
