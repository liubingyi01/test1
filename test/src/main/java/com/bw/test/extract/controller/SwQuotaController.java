package com.bw.test.extract.controller;

import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.core.controller.ExtendController;
import com.bw.core.dto.PageResp;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.extract.dto.QuotaItemVO;
import com.bw.test.extract.dto.UnmatchedCodeVO;
import com.bw.test.extract.txn.SwExtractAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 定额条目 REST 接口层（设计 02 §5.1 接口 2、3、4 / §7.1 {@code SwQuotaController}）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load} 接口形态
 * （路径、入参、鉴权、日志注解），并按设计 §5.2.2 的逐接口契约把 {@code load} 覆盖为
 * 返回视图对象投影；另补充 {@code unmatchedCode}（未取到定额编码清单）一个自定义接口。</p>
 *
 * <p><b>为什么覆盖 {@code load} 而不是改 {@code findPage}</b>：父类
 * {@code BaseAppServiceImpl#findPage} 的返回类型 {@code ResponseModel<T>} 中 T 为实体
 * （泛型已固定），在该签名下拿不到 VO；而 {@code ExtendController#load} 是
 * {@code public} 非 {@code final}，覆盖它既不用改框架、也不用改前端。此做法与切片 S1
 * 的 {@code SwProjectController#load} 保持一致。</p>
 *
 * <p><b>路径约定</b>：类级 {@code /extract/quota}，与设计 §5.1 一致。</p>
 *
 * <p><b>权限</b>：菜单权限由 {@code sw_extract} 承载（§6.4）；按钮权限需求未要求，
 * 故本类<b>不加</b>按钮级权限注解。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/extract/quota")
public class SwQuotaController extends ExtendController<SwQuotaItem> {

    /** 提取应用服务（事务层）。 */
    @Autowired
    private SwExtractAppService swExtractAppService;

    /** 排序参数净化器，补齐被覆盖掉的框架 {@code checkOrderBySelf} 白名单校验。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

    /**
     * 返回框架通用接口所需的 AppService。
     *
     * @return 提取应用服务
     */
    @Override
    protected IBaseAppService<SwQuotaItem> getBaseAppService() {
        return swExtractAppService;
    }

    /**
     * 定额条目分页查询（设计 §5.2.2，覆盖框架 {@code ExtendController#load}）。
     *
     * <p><b>作用</b>：把框架直出实体的行为改为返回 §5.2.2 约定的视图对象投影——
     * 只上送 {@code id / sourceTable / quotaCode / itemName / unit / quantity /
     * repairFee / laborFee / machineFee / dataIssue}，<b>不再上送</b>
     * {@code projectId / materialFee / totalFee / repairUnitPrice / rowNo / keyword} 与
     * 审计字段（设计 §6.2「明确不进入前端的字段」）。</p>
     *
     * <p><b>入参契约不变</b>：沿用 {@code @RequestBody SwQuotaItem}，前端 URL 与入参不受影响；
     * {@code projectId} 精确、{@code sourceTable} 精确、{@code quotaCode} 精确、
     * {@code itemName} 模糊，分页参数 {@code pageOffset}（页码）/ {@code pageSize} 语义与覆盖前一致。</p>
     *
     * <p><b>边界</b>：{@code pageSize} 上限 100、{@code pageOffset} 小于 1 归一第 1 页后折算行偏移，由
     * {@code SwExtractAppService#loadQuotaItems} 统一夹逼；请求体为 {@code null} 时
     * 按无条件分页返回。</p>
     *
     * <p><b>🔴 排序参数边界（覆盖框架方法必须显式补齐的契约）</b>：Mapper 的排序段是
     * {@code ORDER BY ${sortName} ${sortOrder}}，{@code ${}} 为原样拼接。框架原本在
     * {@code load()} 取数前经 {@code checkOrderBySelf} 做白名单校验，覆盖后该链路不再执行，
     * 故此处<b>必须</b>先经 {@link SortParamSanitizer#sanitize} 净化：
     * {@code sortOrder} 仅允许 {@code asc} / {@code desc}；{@code sortName} 必须命中
     * {@link SwQuotaItem} 的字段名（含父类），命中后转成 {@code t.UPPER_SNAKE}，
     * 不命中即拒绝。非法排序参数一律返回失败态，<b>绝不透传到 Mapper</b>。</p>
     *
     * @param request 查询条件 + 分页参数 + 排序参数，可为 {@code null}
     * @return {@code BwResult<PageResp<QuotaItemVO>>}，失败时返回失败态
     */
    @Override
    @PostMapping("/load.do")
    @OperateLog(type = "query", code = "swQuotaLoad", name = "定额条目查询",
            desc = "分页查询工程造价定额条目", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult load(@RequestBody SwQuotaItem request) {
        try {
            // 先净化排序参数，再取数：补齐被覆盖掉的框架白名单校验，堵住 ORDER BY 注入面
            sortParamSanitizer.sanitize(request, SwQuotaItem.class);
            return BwResult.success(swExtractAppService.loadQuotaItems(request));
        } catch (RuntimeException e) {
            // 查询失败不下抛，转统一失败态，避免前端拿到 500
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 未取到定额编码的行清单（设计 §5.2.4 接口 4 / BR-004）。
     *
     * <p><b>作用</b>：返回该工程中 {@code quota_code IS NULL} 的行，供结果页
     * 「未取到定额编码清单」弹窗展示。清单是 BR-004「汇总行严格排除、不静默丢弃」
     * 的承载点。</p>
     *
     * <p><b>返回</b>：{@code BwResult<List<UnmatchedCodeVO>>}，无数据时为空列表（非 null）。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 统一结果包装
     */
    @PostMapping("/unmatchedCode.do")
    public BwResult<List<UnmatchedCodeVO>> unmatchedCode(@RequestParam("projectId") String projectId) {
        try {
            return BwResult.success(swExtractAppService.unmatchedCode(projectId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }
}

