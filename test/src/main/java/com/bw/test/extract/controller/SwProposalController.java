package com.bw.test.extract.controller;

import com.bw.biz.extract.model.SwProposalItem;
import com.bw.core.controller.ExtendController;
import com.bw.core.txn.IBaseAppService;
import com.bw.test.extract.txn.SwProposalAppService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工作量条目 REST 接口层（设计 02 §5.1 接口 5、6 / §7.1 {@code SwProposalController}）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load} 两个通用接口
 * （工作量条目下拉初始化、分页查询）。本模块该场景<b>无下拉字段</b>
 * （设计 §5.2.6：{@code dicItems} 可为空），故不额外提供自定义接口。</p>
 *
 * <p><b>返回</b>：{@code load} 返回 {@code BwResult<PageResp<SwProposalItem>>}；
 * {@code keyword} / {@code projectId} 等内部列前端不绑定即不展示（设计 §6.2）。</p>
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
}
