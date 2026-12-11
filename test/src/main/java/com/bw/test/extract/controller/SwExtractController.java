package com.bw.test.extract.controller;

import com.bw.core.controller.BaseController;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.extract.dto.ExtractOverviewVO;
import com.bw.test.extract.dto.ExtractRunResp;
import com.bw.test.extract.txn.SwExtractAppService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工程造价信息提取 REST 接口层（设计 02 §5.1 接口 1、7 / §7.1 {@code SwExtractController}）。
 *
 * <p><b>作用</b>：暴露两个自定义接口——{@code run}（触发/重跑提取）与
 * {@code overview}（提取概览与 50% 阈值警示）。类级路径 {@code /extract}，与设计 §5.1 一致。</p>
 *
 * <p><b>为什么不继承 ExtendController</b>：本控制器没有对应的单表 CRUD 语义
 * （提取是编排动作，概览是聚合查询），按设计 §7.1 的分层表直接继承
 * {@link BaseController} 即可。</p>
 *
 * <p><b>异常语义</b>：可预期的业务校验失败（工程ID为空、工程不存在）转成
 * {@code BwResult.fail}；解析阶段的失败<b>不是 HTTP 错误</b>，通过返回体的
 * {@code status} / {@code failReason} 表达（设计 §3.3 统一异常处理：提取是异步链路）。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/extract")
public class SwExtractController extends BaseController {

    /** 提取应用服务（事务层）。 */
    @Autowired
    private SwExtractAppService swExtractAppService;

    /**
     * 触发工程信息提取（设计 §5.2.1 接口 1，可手工重跑）。
     *
     * <p><b>作用</b>：按 {@code mode} 提取该工程的定额条目与 / 或工作量条目；
     * 重复调用是幂等的（先删后插，同一事务）。</p>
     *
     * <p><b>操作日志</b>：本接口是写操作，按设计 §10.2 步骤 6 加 {@code @OperateLog}，
     * 记录谁对哪个工程发起了重跑。</p>
     *
     * @param projectId 工程 ID，必填
     * @param mode      提取模式：ALL（默认）/ QUOTA / PROPOSAL，可空
     * @return {@code BwResult<ExtractRunResp>}，含两类行数、未取到编码行数与状态
     */
    @PostMapping("/run.do")
    @OperateLog(type = "update", code = "sw_extract_run", name = "工程造价信息提取",
            desc = "触发或重跑工程的定额与工作量信息提取", riskLevel = RiskLevel.MID,
            eventType = EventType.SERVICE)
    public BwResult<ExtractRunResp> run(@RequestParam("projectId") String projectId,
                                        @RequestParam(value = "mode", required = false) String mode) {
        try {
            return BwResult.success(swExtractAppService.extractAll(projectId, mode));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 提取概览（设计 §5.2.7 接口 7 / UC-001 的 50% 阈值警示）。
     *
     * <p><b>作用</b>：返回定额条目总数、未取到编码行数及其占比、是否触发黄条警示、
     * 工作量条目数以及是否找到技术实施方案段落。警示文案由后端给出，前端直接展示，
     * 保证与需求文案逐字一致。</p>
     *
     * <p><b>占比口径</b>：{@code unmatchedCodeCount / quotaRowCount * 100}，两位小数；
     * 分母为 0 时占比 0 且不告警。占比 <b>≥ 50%</b> 触发黄条。</p>
     *
     * @param projectId 工程 ID，必填
     * @return {@code BwResult<ExtractOverviewVO>}
     */
    @PostMapping("/overview.do")
    public BwResult<ExtractOverviewVO> overview(@RequestParam("projectId") String projectId) {
        try {
            return BwResult.success(swExtractAppService.overview(projectId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }
}
