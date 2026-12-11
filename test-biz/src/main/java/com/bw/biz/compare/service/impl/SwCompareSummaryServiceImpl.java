package com.bw.biz.compare.service.impl;

import com.bw.biz.compare.dao.SwCompareSummaryDaoImpl;
import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.biz.compare.service.ISwCompareSummaryService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 成本对比汇总业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把汇总维度的清理、全量查询与批量插入委托给
 * {@link SwCompareSummaryDaoImpl}，供上层 {@code SwCompareAppService} 编排。</p>
 *
 * <p><b>边界</b>：{@code projectId} 为空时各方法按空集合 / 0 返回，不抛异常。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwCompareSummaryServiceImpl extends BaseServiceImpl<SwCompareSummary>
        implements ISwCompareSummaryService {

    /** 成本汇总数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwCompareSummaryDaoImpl swCompareSummaryDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 成本汇总 DAO
     */
    @Override
    protected IBaseDao<SwCompareSummary> getBaseDao() {
        return swCompareSummaryDao;
    }

    /**
     * 按工程 ID 删除该工程的全部成本汇总行。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    @Override
    public int deleteByProjectId(String projectId) {
        if (isBlank(projectId)) {
            return 0;
        }
        return swCompareSummaryDao.deleteByProjectId(projectId);
    }

    /**
     * 查询该工程的全部成本汇总行。
     *
     * @param projectId 工程 ID，非空
     * @return 汇总行列表；{@code projectId} 为空或无数据时返回空集合
     */
    @Override
    public List<SwCompareSummary> queryByProjectId(String projectId) {
        if (isBlank(projectId)) {
            return Collections.emptyList();
        }
        List<SwCompareSummary> rows = swCompareSummaryDao.selectByProjectId(projectId);
        return rows == null ? Collections.<SwCompareSummary>emptyList() : rows;
    }

    /**
     * 批量插入成本汇总行。
     *
     * <p><b>边界</b>：入参为空或空集时直接返回，不触发 SQL；调用方须自行保证
     * 「先删后插」的顺序与事务边界。</p>
     *
     * @param items 待插入汇总行列表，可为 {@code null}
     */
    @Override
    public void batchAdd(List<SwCompareSummary> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        swCompareSummaryDao.batchCreatePlus(items);
    }

    /**
     * 判定文本为空白。
     *
     * @param text 文本，可为 {@code null}
     * @return {@code true} 表示 {@code null} 或纯空白
     */
    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
