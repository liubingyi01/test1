package com.bw.biz.matchjob.dao;

import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业匹配结果数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwJobMatch}。
 *
 * <p><b>作用</b>：为 {@link SwJobMatch} 提供单表 CRUD 与分页条件查询，并补充本模块专用的
 * 「按工程清理」「按工程/状态/来源类型聚合计数」「未匹配清单」「候选重查」四类查询，
 * 服务于 {@code matchAll} 的先删后插、{@code summary} 的汇总计数与 {@code unmatched} /
 * {@code candidates} 两个清单接口。</p>
 *
 * <p><b>输入输出语义</b>：查询条件通过实体属性传递；返回列表无命中时为空集合，
 * 不返回 {@code null}；计数返回 {@code int}（无行时为 0）。</p>
 *
 * <p><b>关键约束</b>：{@link #deleteByProjectId} 是本表幂等的唯一手段——
 * 本表不设唯一键（源条目可重算），靠「按工程先删后插 + 同一事务」保证（设计 §3.3 ①）。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwJobMatchDaoImpl extends BaseDaoImpl<SwJobMatch> {

    /**
     * 按工程 ID 物理删除该工程的全部匹配结果，用于重跑匹配前的清理（设计 §3.3 ①）。
     *
     * <p><b>边界</b>：{@code projectId} 为空时返回 0，<b>不做</b>无条件全表删除；
     * 本方法必须与后续插入同处一个事务，否则中途失败会留下「工程无匹配结果」的中间态。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    public int deleteByProjectId(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return 0;
        }
        return getSqlMapClientTemplate().delete(getNamespace() + "deleteByProjectId", projectId);
    }

    /**
     * 统计该工程的匹配结果总数（含已匹配与未匹配）。
     *
     * @param projectId 工程 ID，非空
     * @return 匹配结果行数；无数据返回 0
     */
    public int countByProjectId(String projectId) {
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countByProjectId", projectId);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 按来源类型与匹配状态统计条数，供 {@code summary} 汇总（设计 §5.2.6）。
     *
     * <p><b>边界</b>：任一入参为空时返回 0，不做无条件统计，保证口径与
     * {@code countByProjectId} 一致可对账。</p>
     *
     * @param projectId   工程 ID，非空
     * @param sourceType  来源类型（QUOTA / PROPOSAL），非空
     * @param matchStatus 匹配状态（MATCHED / UNMATCHED），非空
     * @return 命中条数；无数据或入参不完整返回 0
     */
    public int countByTypeAndStatus(String projectId, String sourceType, String matchStatus) {
        if (isBlank(projectId) || isBlank(sourceType) || isBlank(matchStatus)) {
            return 0;
        }
        java.util.Map<String, Object> param = new java.util.LinkedHashMap<String, Object>();
        param.put("projectId", projectId);
        param.put("sourceType", sourceType);
        param.put("matchStatus", matchStatus);
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countByTypeAndStatus", param);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 统计该工程的多候选行数（{@code candidate_count > 1}），供 {@code summary} 与
     * 概览展示（设计 §5.2.6 {@code multiCandidateCount}）。
     *
     * @param projectId 工程 ID，非空
     * @return 多候选条数；无数据返回 0
     */
    public int countMultiCandidate(String projectId) {
        if (isBlank(projectId)) {
            return 0;
        }
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countMultiCandidate", projectId);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 查询该工程的未匹配清单（{@code match_status = 'UNMATCHED'}），可按来源类型过滤
     * （设计 §5.2.4 / UC-003）。
     *
     * <p><b>排序</b>：按 {@code source_type} 升序 + {@code source_name} 升序，
     * 保证同名条目的相对顺序稳定，便于人工逐条核对。</p>
     *
     * @param projectId  工程 ID，非空
     * @param sourceType 来源类型过滤，可为 {@code null} 表示不过滤
     * @return 未匹配清单；无数据返回空集合
     */
    public List<SwJobMatch> selectUnmatched(String projectId, String sourceType) {
        if (isBlank(projectId)) {
            return new java.util.ArrayList<SwJobMatch>();
        }
        java.util.Map<String, Object> param = new java.util.LinkedHashMap<String, Object>();
        param.put("projectId", projectId);
        param.put("sourceType", sourceType);
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectUnmatched", param);
    }

    /**
     * 按主键查询单条匹配结果，供候选查看定位其 {@code source_code} 与 {@code candidate_ids}
     * （设计 §5.2.5）。
     *
     * @param id 匹配结果主键，非空
     * @return 匹配结果；不存在时返回 {@code null}
     */
    public SwJobMatch selectMatchById(String id) {
        if (isBlank(id)) {
            return null;
        }
        return (SwJobMatch) getSqlMapClientTemplate().selectOne(getNamespace() + "selectMatchById", id);
    }

    /**
     * 判定文本为空白。
     *
     * @param text 文本，可为 {@code null}
     * @return {@code true} 表示 {@code null} 或全空白
     */
    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
