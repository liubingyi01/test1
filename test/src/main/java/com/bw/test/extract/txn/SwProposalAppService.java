package com.bw.test.extract.txn;

import com.bw.biz.extract.model.SwProposalItem;
import com.bw.biz.extract.service.ISwProposalItemService;
import com.bw.core.dto.BwDicItems;
import com.bw.core.txn.BaseAppServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 工作量条目应用服务（事务层），仅供 {@code SwProposalController} 复用框架
 * {@code index / load} 通用接口使用。
 *
 * <p><b>为什么需要本类</b>：框架 {@code ExtendController<T>} 通过
 * {@code getBaseAppService()} 取得与实体同类型的 {@code IBaseAppService<T>}；
 * 主提取编排 {@link SwExtractAppService} 以 {@code SwQuotaItem} 为基类型，
 * 无法同时充当 {@code IBaseAppService<SwProposalItem>}。故按框架契约补充本类，
 * 职责仅限「把通用查询转发给 {@code ISwProposalItemService}」，
 * <b>不承载任何提取编排逻辑</b>（编排统一在 {@link SwExtractAppService}）。</p>
 *
 * <p><b>下拉数据源</b>：设计 §5.2.6 明确本场景无下拉字段，故 {@link #getDics}
 * 返回空列表——既满足前端 {@code selectUpdate} 的链路约定，也不引入多余字段。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwProposalAppService extends BaseAppServiceImpl<SwProposalItem> {

    /** 工作量条目服务。 */
    @Autowired
    private ISwProposalItemService swProposalItemService;

    /**
     * 返回基类所需的工作量条目 Service。
     *
     * @return 工作量条目 Service
     */
    @Override
    protected ISwProposalItemService getBaseService() {
        return swProposalItemService;
    }

    /**
     * 返回本场景的下拉数据源。
     *
     * <p>设计 §5.2.6 明确「本模块该场景无下拉字段，{@code dicItems} 可为空」，
     * 故恒返回空列表；前端仍按 {@code data.dicItems} 统一处理，链路一致。</p>
     *
     * @param method 调用来源方法名（add / edit / index / load），由框架传入
     * @param model  当前模型，可为 {@code null}
     * @return 空列表（非 {@code null}）
     */
    @Override
    public List<BwDicItems> getDics(String method, SwProposalItem model) {
        return new ArrayList<BwDicItems>();
    }
}
