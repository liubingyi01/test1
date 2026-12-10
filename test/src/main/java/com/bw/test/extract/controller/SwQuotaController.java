package com.bw.test.extract.controller;

import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.core.controller.ExtendController;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.test.extract.dto.UnmatchedCodeVO;
import com.bw.test.extract.txn.SwExtractAppService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 定额条目 REST 接口层（设计 02 §5.1 接口 2、3、4 / §7.1 {@code SwQuotaController}）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load} 两个通用接口
 * （定额条目下拉初始化、分页查询），并在其上补充 {@code unmatchedCode}
 * （未取到定额编码清单）一个自定义接口。</p>
 *
 * <p><b>复用而非重写</b>：{@code load} 返回 {@code BwResult<PageResp<SwQuotaItem>>}；
 * 前端按字段名取展示列，多出的内部列（{@code projectId} / {@code materialFee} /
 * {@code totalFee} / 审计字段）由前端不绑定即不展示——这是设计 §5.2.2
 * 「复用 {@code ExtendController.load}」的直接结果。需要投影时走
 * {@code QuotaItemVO} 的独立查询路径。</p>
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
