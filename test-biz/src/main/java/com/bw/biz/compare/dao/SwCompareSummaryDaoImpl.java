package com.bw.biz.compare.dao;

import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 成本对比汇总数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwCompareSummary}。
 *
 * <p><b>作用</b>：为 {@link SwCompareSummary} 提供单表 CRUD、分页条件查询，并补充本模块专用的
 * 「按工程清理」「按工程全量查询」两类语义。基类 {@link BaseDaoImpl} 已提供
 * {@code findById / findByCriteria / countByCriteria / findByCriteriaPage /
 * batchCreatePlus / deleteByExample} 等标准入口。</p>
 *
 * <p><b>输入输出语义</b>：查询条件通过实体属性传递；返回列表无命中时为空集合，
 * 不返回 {@code null}。</p>
 *
 * <p><b>关键约束</b>：重复对比时按 {@code projectId} 先删后插
 * （{@link #deleteByProjectId}），与插入同处一个事务（由 {@code SwCompareAppService} 保证）。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwCompareSummaryDaoImpl extends BaseDaoImpl<SwCompareSummary> {

    /**
     * 按工程 ID 物理删除该工程的全部成本汇总行，用于重算前的清理
     * （设计 05 §3.3 ①）。
     *
     * <p><b>边界</b>：{@code projectId} 为空时返回 0，不做无条件的全表删除；
     * 必须与后续插入同处一个事务。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数
     */
    public int deleteByProjectId(String projectId) {
        return getSqlMapClientTemplate().delete(getNamespace() + "deleteByProjectId", projectId);
    }

    /**
     * 查询该工程的全部成本汇总行（重算回执中统计「四类汇总行数」用）。
     *
     * @param projectId 工程 ID，非空
     * @return 汇总行列表；无数据时为空集合
     */
    public List<SwCompareSummary> selectByProjectId(String projectId) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectByProjectId", projectId);
    }
}
