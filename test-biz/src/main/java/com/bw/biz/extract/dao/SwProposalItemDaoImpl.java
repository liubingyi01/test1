package com.bw.biz.extract.dao;

import com.bw.biz.extract.model.SwProposalItem;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 项目建议书工作量条目数据访问对象，绑定 Mapper 命名空间
 * {@code nameSpace_SwProposalItem}。
 *
 * <p><b>作用</b>：为 {@link SwProposalItem} 提供单表 CRUD 与分页条件查询，并补充本模块专用的
 * 「按工程删除」「按工程统计行数」两类查询。</p>
 *
 * <p><b>输入输出语义</b>：查询条件通过实体属性传递；返回列表无命中时为空集合，不返回
 * {@code null}；计数无行时为 0。</p>
 *
 * <p><b>关键约束</b>：重复提取时按 {@code projectId} 先删后插（{@link #deleteByProjectId}），
 * 与插入同处一个事务（由 {@code SwExtractAppService} 保证）。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwProposalItemDaoImpl extends BaseDaoImpl<SwProposalItem> {

    /**
     * 按工程 ID 物理删除该工程的全部工作量条目，用于重跑提取前的清理（设计 §3.3 ①）。
     *
     * <p><b>边界</b>：{@code projectId} 为空时返回 0，不做无条件的全表删除；
     * 本方法必须与后续插入同处一个事务。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数
     */
    public int deleteByProjectId(String projectId) {
        return getSqlMapClientTemplate().delete(getNamespace() + "deleteByProjectId", projectId);
    }

    /**
     * 统计该工程的工作量条目数，供提取概览使用（设计 §5.2.7）。
     *
     * @param projectId 工程 ID，非空
     * @return 条目数；无数据返回 0
     */
    public int countByProjectId(String projectId) {
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countByProjectId", projectId);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 查询该工程的工作量条目全量清单，供 05 模块读取技术方案工作量口径
     * （本模块自身仅在概览汇总时使用）。
     *
     * @param projectId 工程 ID，非空
     * @return 条目列表；无数据返回空集合
     */
    public List<SwProposalItem> selectByProjectId(String projectId) {
        return getSqlMapClientTemplate()
                .selectList(getNamespace() + "selectByProjectId", projectId);
    }
}
