package com.bw.test.matchjob.controller;

import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.core.controller.ExtendController;
import com.bw.core.dto.IdsReq;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.matchjob.txn.SwStdJobRefAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 标准作业条目查询 REST 接口层（设计 03 §5.1 接口 7 / §7.1 {@code SwStdJobRefController}）。
 *
 * <p><b>作用</b>：为「标准作业条目查看页（只读）」提供分页查询与下拉初始化，
 * 属于<b>辅助核对</b>能力——让人能看清匹配结果到底绑到了什么条目上。</p>
 *
 * <p><b>只读约束</b>：本类<b>只复用</b>框架的 {@code index / load}，不提供
 * {@code add / update / delete}。标准作业条目由三库同步维护，业务侧不得改动
 * （设计 §12.2 第 5 项：三库数据的增量同步不属本期，表结构仅预留字段）。
 * 框架基类 {@code ExtendController} 公开继承的 {@code add / save / delete /
 * deleteBatch / edit / update} 六个写端点，此前未覆写、仍会注册成可用的单行写入口
 * （与只读约束矛盾），现按 {@code SwMaterialPriceRefController} 正例<b>全部覆写为
 * 只读拒绝</b>（LARI-10 R1-2 写端点治理），路径保持
 * {@code /matchjob/stdJob/{add|save|delete|deleteBatch|edit|update}.do}。</p>
 *
 * <p><b>路径约定</b>：类级 {@code /matchjob/stdJob}，与设计 §5.1 接口 7 一致；
 * 与 {@link SwJobMatchController} 的 {@code /matchjob/*} 各段互不重叠。</p>
 *
 * <p><b>权限</b>：菜单权限由 {@code sw_stdjob} 承载（§6.4）；按钮权限需求未要求，不加按钮权限注解。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/matchjob/stdJob")
public class SwStdJobRefController extends ExtendController<SwStdJobRef> {

    /** 标准作业条目应用服务（只读）。 */
    @Autowired
    private SwStdJobRefAppService swStdJobRefAppService;

    /** 排序参数净化器，补齐被覆盖掉的框架 {@code checkOrderBySelf} 白名单校验。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

    /**
     * 返回框架通用接口所需的 AppService。
     *
     * @return 标准作业条目应用服务
     */
    @Override
    protected IBaseAppService<SwStdJobRef> getBaseAppService() {
        return swStdJobRefAppService;
    }

    /**
     * 只读拒绝：标准作业条目不支持单行新增（LARI-10 R1-2 写端点治理）。
     *
     * <p>条目由三库同步维护（设计 §12.2 第 5 项），业务侧只读。</p>
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/add.do")
    public BwResult add(@RequestBody SwStdJobRef request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：标准作业条目不支持单行保存（LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/save.do")
    public BwResult save(@RequestBody SwStdJobRef mainModel) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：标准作业条目不支持单行删除（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/delete.do")
    public BwResult delete(@RequestBody SwStdJobRef request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：标准作业条目不支持批量删除（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/deleteBatch.do")
    public BwResult deleteBatch(@RequestBody IdsReq request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：标准作业条目不支持编辑初始化（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/edit.do")
    public BwResult edit(@RequestBody SwStdJobRef request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：标准作业条目不支持单行更新（LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/update.do")
    public BwResult update(@RequestBody SwStdJobRef mainModel) {
        return readOnlyRejected();
    }

    /**
     * 构造「只读拒绝」统一失败态：三库数据业务侧只读（BR 口径同价格库只读先例）。
     *
     * @return 统一失败态
     */
    private BwResult readOnlyRejected() {
        return BwResult.fail("标准作业条目由三库同步维护，业务侧只读，不支持单行新增/修改/删除");
    }

    /**
     * 标准作业条目分页查询（设计 §5.2.7，覆盖框架 {@code ExtendController#load}）。
     *
     * <p><b>作用</b>：把框架直出实体的行为改为返回视图对象投影，隐藏
     * {@code syncTime / sourceLib / 审计字段}（设计 §6.2 明列「不展示」）。</p>
     *
     * <p><b>入参契约不变</b>：{@code jobCode} 精确、{@code jobName} 模糊、{@code quotaCode} 精确、
     * {@code voltageLevel} / {@code deviceType} 精确；分页默认 20、上限 100。</p>
     *
     * <p><b>🔴 排序参数边界</b>：同 {@code SwJobMatchController#load}——覆盖 {@code load}
     * 后框架的 {@code checkOrderBySelf} 不再执行，必须显式经
     * {@link SortParamSanitizer#sanitize} 净化 {@code sortName / sortOrder}，
     * 否则 {@code ${sortName}} 成为注入面。</p>
     *
     * @param request 查询条件 + 分页参数 + 排序参数，可为 {@code null}
     * @return {@code BwResult<PageResp<StdJobVO>>}，失败时返回失败态
     */
    @Override
    @PostMapping("/load.do")
    @OperateLog(type = "query", code = "swStdJobLoad", name = "标准作业条目查询",
            desc = "分页查询标准作业条目（只读核对）", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult load(@RequestBody SwStdJobRef request) {
        try {
            // 先净化排序参数，再取数：堵住 ORDER BY 注入面
            sortParamSanitizer.sanitize(request, SwStdJobRef.class);
            return BwResult.success(swStdJobRefAppService.loadStdJobs(request));
        } catch (RuntimeException e) {
            return BwResult.fail(e.getMessage());
        }
    }
}
