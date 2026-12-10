package com.bw.test.submission.controller;

import com.bw.biz.submission.model.SwProject;
import com.bw.core.controller.ExtendController;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.submission.txn.SwProjectAppService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 送审工程 REST 接口层（设计 §5.1 接口 4~8）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load / delete}
 * 三个通用接口（工程列表初始化、分页查询、删除），并在其上补充
 * {@code voltageOptions}（电压等级选项）与 {@code reprocess}（重新处理）两个自定义接口。</p>
 *
 * <p><b>复用而非重写</b>：{@code load} 返回 {@code BwResult<PageResp<SwProject>>}；
 * 若要返回 {@code ProjectListVO} 投影，前端可直接按字段名取值，多出的内部字段
 * （如 {@code folderPath}）不参与展示——这是设计 §5.2.4「复用 ExtendController.load」
 * 的直接结果。需要投影时走 {@code SwProjectAppService#loadProjects}。</p>
 *
 * <p><b>路径约定</b>：类级 {@code /submission/project}，与设计 §5.1 一致。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/submission/project")
public class SwProjectController extends ExtendController<SwProject> {

    /** 工程应用服务（事务层）。 */
    @Autowired
    private SwProjectAppService swProjectAppService;

    /**
     * 返回框架通用接口所需的 AppService。
     *
     * @return 工程应用服务
     */
    @Override
    protected IBaseAppService<SwProject> getBaseAppService() {
        return swProjectAppService;
    }

    /**
     * 电压等级选项查询（设计 §5.2.6）。
     *
     * <p><b>作用</b>：返回已导入工程中出现过的非空电压等级去重值，供列表页
     * 「电压等级」下拉使用。该字段是动态业务数据而非字典，故独立成接口。</p>
     *
     * <p><b>返回</b>：{@code BwResult<List<String>>}，无数据时为空列表（非 null）。</p>
     *
     * @return 统一结果包装
     */
    @PostMapping("/voltageOptions.do")
    public BwResult<List<String>> voltageOptions() {
        try {
            return BwResult.success(swProjectAppService.voltageOptions());
        } catch (RuntimeException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 重新处理失败的工程（设计 §5.2.8）。
     *
     * <p><b>前置约束</b>：工程当前状态必须为 {@code FAILED}，否则返回失败态；
     * 成功时状态置 {@code PENDING}、进度归 0、清空失败原因，<b>不新增工程记录</b>。</p>
     *
     * <p><b>幂等</b>：对同一工程重复调用时，第二次因状态已非 FAILED 而失败，
     * 天然阻止重复触发下游重算。</p>
     *
     * @param projectId 工程 ID，必填
     * @return {@code BwResult<Void>}
     */
    @PostMapping("/reprocess.do")
    @OperateLog(type = "update", code = "sw_project_reprocess", name = "重新处理工程",
            desc = "将失败工程重置为待处理", riskLevel = RiskLevel.MID,
            eventType = EventType.SERVICE)
    public BwResult<Void> reprocess(@RequestParam("projectId") String projectId) {
        try {
            swProjectAppService.reprocess(projectId);
            return BwResult.success();
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }
}
