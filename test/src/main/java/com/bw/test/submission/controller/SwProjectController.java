package com.bw.test.submission.controller;

import com.bw.biz.submission.model.SwProject;
import com.bw.core.controller.ExtendController;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.submission.support.SortParamSanitizer;
import com.bw.test.submission.txn.SwProjectAppService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 送审工程 REST 接口层（设计 §5.1 接口 4~8）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load / delete}
 * 接口形态（路径、入参、鉴权、日志注解），并按设计 §5.2.4 的逐接口契约把
 * {@code load} 覆盖为返回视图对象投影；另补充 {@code voltageOptions}（电压等级选项）
 * 与 {@code reprocess}（重新处理）两个自定义接口。</p>
 *
 * <p><b>为什么覆盖 {@code load} 而不是改 {@code findPage}</b>：父类
 * {@code BaseAppServiceImpl#findPage} 的返回类型 {@code ResponseModel<T>} 中 T 为实体
 * （泛型已固定），在该签名下拿不到 VO；而 {@code ExtendController#load} 是
 * {@code public} 非 {@code final}，覆盖它既不用改框架、也不用改前端。</p>
 *
 * <p><b>路径约定</b>：类级 {@code /submission/project}，{@code load} 为 {@code POST /load}
 * （与框架一致，前端 URL 不变）。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/submission/project")
public class SwProjectController extends ExtendController<SwProject> {

    /** 工程应用服务（事务层）。 */
    @Autowired
    private SwProjectAppService swProjectAppService;

    /** 排序参数净化器，补齐被覆盖掉的框架 {@code checkOrderBySelf} 白名单校验。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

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
     * 工程列表分页查询（设计 §5.2.4，覆盖框架 {@code ExtendController#load}）。
     *
     * <p><b>作用</b>：把框架直出实体的行为改为返回 §5.2.4 约定的视图对象投影——
     * 只上送 {@code id / projectName / voltageLevel / costFileType / fileCount /
     * processStatus / processProgress / batchNo / createTime} 九项，
     * <b>不再上送</b> {@code batchId / folderPath / creator / creatorUserId /
     * updateTime}。其中 {@code folderPath} 含服务器目录结构，属设计 §6.2 点名的
     * 内部路径（安全），不应出接口。</p>
     *
     * <p><b>入参契约不变</b>：沿用 {@code @RequestBody SwProject}（复用框架内置方法的
     * 参数形态，符合框架「复用内置方法可用 Entity」的约定），前端 URL 与入参一字不改；
     * 筛选条件（{@code projectName} 模糊，其余精确）与分页参数（{@code pageOffset} 页码 /
     * {@code pageSize}）语义与覆盖前完全一致。</p>
     *
     * <p><b>边界</b>：{@code pageSize} 上限 100、{@code pageOffset} 小于 1 归一第 1 页后折算行偏移，由
     * {@code SwProjectAppService#loadProjects} 统一夹逼；请求体为 {@code null} 时按无条件
     * 分页返回。</p>
     *
     * <p><b>🔴 排序参数边界（覆盖框架方法必须显式补齐的契约）</b>：Mapper 的排序段是
     * {@code ORDER BY ${sortName} ${sortOrder}}，{@code ${}} 为原样拼接。框架原本在
     * {@code load()} 取数前经 {@code checkOrderBySelf} 做白名单校验，覆盖后该链路不再执行，
     * 故此处<b>必须</b>先经 {@link SortParamSanitizer#sanitize} 净化：
     * {@code sortOrder} 仅允许 {@code asc} / {@code desc}；{@code sortName} 必须命中
     * {@link SwProject} 的字段名（含父类），命中后转成 {@code t.UPPER_SNAKE}，
     * 不命中即拒绝。非法排序参数一律返回失败态，<b>绝不透传到 Mapper</b>。</p>
     *
     * @param request 查询条件 + 分页参数 + 排序参数，可为 {@code null}
     * @return {@code BwResult<PageResp<ProjectListVO>>}，失败时返回失败态
     */
    @Override
    @PostMapping("/load.do")
    @OperateLog(type = "query", code = "swProjectLoad", name = "工程列表查询",
            desc = "分页查询送审工程列表", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult load(@RequestBody SwProject request) {
        try {
            // 先净化排序参数，再取数：补齐被覆盖掉的框架白名单校验，堵住 ORDER BY 注入面
            sortParamSanitizer.sanitize(request, SwProject.class);
            return BwResult.success(swProjectAppService.loadProjects(request));
        } catch (IllegalArgumentException e) {
            // 非法排序参数属可预期输入问题：返回失败态，不记错误日志
            return BwResult.fail(e.getMessage());
        } catch (RuntimeException e) {
            // 查询失败不下抛，转统一失败态，避免前端拿到 500
            return BwResult.fail(e.getMessage());
        }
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
