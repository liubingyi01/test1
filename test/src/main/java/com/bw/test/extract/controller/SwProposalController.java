package com.bw.test.extract.controller;

import com.bw.biz.extract.model.SwProposalItem;
import com.bw.core.controller.ExtendController;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.extract.txn.SwExtractAppService;
import com.bw.test.extract.txn.SwProposalAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工作量条目 REST 接口层（设计 02 §5.1 接口 5、6 / §7.1 {@code SwProposalController}）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load} 接口形态，
 * 并按设计 §5.2.5 的逐接口契约把 {@code load} 覆盖为返回视图对象投影。
 * 本模块该场景<b>无下拉字段</b>（设计 §5.2.6：{@code dicItems} 可为空），
 * 故不额外提供自定义接口。</p>
 *
 * <p><b>为什么覆盖 {@code load}</b>：与 {@code SwQuotaController} 同理——框架
 * {@code findPage} 的泛型固定为实体，拿不到 VO；{@code ExtendController#load} 是
 * {@code public} 非 {@code final}，覆盖它即可在不改框架、不改前端的前提下上送投影。</p>
 *
 * <p><b>路径约定</b>：类级 {@code /extract/proposal}，与设计 §5.1 一致。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/extract/proposal")
public class SwProposalController extends ExtendController<SwProposalItem> {

    /** 工作量条目应用服务（仅供通用接口复用）。 */
    @Autowired
    private SwProposalAppService swProposalAppService;

    /** 提取应用服务（承载列表投影查询）。 */
    @Autowired
    private SwExtractAppService swExtractAppService;

    /** 排序参数净化器，补齐被覆盖掉的框架 {@code checkOrderBySelf} 白名单校验。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

    /**
     * 返回框架通用接口所需的应用服务。
     *
     * <p>框架 {@code ExtendController<T>} 要求与实体同类型的 {@code IBaseAppService<T>}；
     * 工作量条目的通用查询由 {@link SwProposalAppService} 转发到
     * {@code ISwProposalItemService}，提取编排仍在 {@code SwExtractAppService}。</p>
     *
     * @return 工作量条目应用服务
     */
    @Override
    protected IBaseAppService<SwProposalItem> getBaseAppService() {
        return swProposalAppService;
    }

    /**
     * 工作量条目分页查询（设计 §5.2.5，覆盖框架 {@code ExtendController#load}）。
     *
     * <p><b>作用</b>：把框架直出实体的行为改为返回 §5.2.5 约定的视图对象投影——
     * 只上送 {@code id / workItem / workQty / workUnit / sourceText / dataIssue}，
     * <b>不再上送</b> {@code projectId / sourceFileId / rowNo} 与审计字段
     * （设计 §6.2「明确不进入前端的字段」：{@code keyword} 在「来源位置」中隐含）。</p>
     *
     * <p><b>入参契约不变</b>：沿用 {@code @RequestBody SwProposalItem}；{@code projectId}
     * 精确、{@code workItem} 模糊，分页参数语义与覆盖前一致。</p>
     *
     * <p><b>边界</b>：{@code pageSize} 上限 100、{@code pageOffset} 小于 1 归一第 1 页后折算行偏移，
     * 由 {@code SwExtractAppService#loadProposalItems} 统一夹逼；请求体为 {@code null}
     * 时按无条件分页返回。</p>
     *
     * <p><b>🔴 排序参数边界（覆盖框架方法必须显式补齐的契约）</b>：Mapper 的排序段是
     * {@code ORDER BY ${sortName} ${sortOrder}}，{@code ${}} 为原样拼接。框架原本在
     * {@code load()} 取数前经 {@code checkOrderBySelf} 做白名单校验，覆盖后该链路不再执行，
     * 故此处<b>必须</b>先经 {@link SortParamSanitizer#sanitize} 净化：
     * {@code sortOrder} 仅允许 {@code asc} / {@code desc}；{@code sortName} 必须命中
     * {@link SwProposalItem} 的字段名（含父类），命中后转成 {@code t.UPPER_SNAKE}，
     * 不命中即拒绝。非法排序参数一律返回失败态，<b>绝不透传到 Mapper</b>。</p>
     *
     * @param request 查询条件 + 分页参数 + 排序参数，可为 {@code null}
     * @return {@code BwResult<PageResp<ProposalItemVO>>}，失败时返回失败态
     */
    @Override
    @PostMapping("/load.do")
    @OperateLog(type = "query", code = "swProposalLoad", name = "工作量条目查询",
            desc = "分页查询项目建议书工作量条目", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult load(@RequestBody SwProposalItem request) {
        try {
            // 先净化排序参数，再取数：补齐被覆盖掉的框架白名单校验，堵住 ORDER BY 注入面
            sortParamSanitizer.sanitize(request, SwProposalItem.class);
            return BwResult.success(swExtractAppService.loadProposalItems(request));
        } catch (RuntimeException e) {
            // 查询失败不下抛，转统一失败态，避免前端拿到 500
            return BwResult.fail(e.getMessage());
        }
    }
}
