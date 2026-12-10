package com.bw.biz.extract.service.impl;

import com.bw.biz.extract.dao.SwProposalItemDaoImpl;
import com.bw.biz.extract.model.SwProposalItem;
import com.bw.biz.extract.service.ISwProposalItemService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 项目建议书工作量条目业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把工作量条目维度的清理与查询委托给 {@link SwProposalItemDaoImpl}，
 * 供上层 {@code SwExtractAppService} 编排提取与概览。</p>
 *
 * <p><b>边界</b>：{@code projectId} 为空时各方法按空集合 / 0 返回，不抛异常。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwProposalItemServiceImpl extends BaseServiceImpl<SwProposalItem>
        implements ISwProposalItemService {

    /** 工作量条目数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwProposalItemDaoImpl swProposalItemDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 工作量条目 DAO
     */
    @Override
    protected IBaseDao<SwProposalItem> getBaseDao() {
        return swProposalItemDao;
    }

    /**
     * 按工程 ID 删除该工程的全部工作量条目。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    @Override
    public int deleteByProjectId(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return 0;
        }
        return swProposalItemDao.deleteByProjectId(projectId);
    }

    /**
     * 统计该工程的工作量条目数。
     *
     * @param projectId 工程 ID，非空
     * @return 条目数；{@code projectId} 为空时返回 0
     */
    @Override
    public int countByProjectId(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return 0;
        }
        return swProposalItemDao.countByProjectId(projectId);
    }

    /**
     * 查询该工程的工作量条目清单。
     *
     * @param projectId 工程 ID，非空
     * @return 条目列表；{@code projectId} 为空时返回空集合
     */
    @Override
    public List<SwProposalItem> queryByProjectId(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return swProposalItemDao.selectByProjectId(projectId);
    }

    /**
     * 批量插入工作量条目。
     *
     * <p><b>边界</b>：入参为空或空集时直接返回，不触发 SQL。批量语句走基类
     * {@code batchCreatePlus}，避免逐行 {@code insert} 的往返开销。</p>
     *
     * @param items 待插入条目列表，可为 {@code null}
     */
    @Override
    public void batchAdd(List<SwProposalItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        swProposalItemDao.batchCreatePlus(items);
    }
}
