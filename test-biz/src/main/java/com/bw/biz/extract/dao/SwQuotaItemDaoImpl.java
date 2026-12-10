package com.bw.biz.extract.dao;

import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 工程造价定额条目数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwQuotaItem}。
 *
 * <p><b>作用</b>：为 {@link SwQuotaItem} 提供单表 CRUD 与分页条件查询，并补充本模块专用的
 * 「按工程统计行数」「未取到定额编码清单」两类查询。基类 {@link BaseDaoImpl} 已提供
 * {@code selectByPage / countByExample / insert / batchInsert / deleteByExample} 等标准入口。</p>
 *
 * <p><b>输入输出语义</b>：查询条件通过实体属性传递；返回列表无命中时为空集合，不返回
 * {@code null}；计数返回 {@code int}（无行时为 0）。</p>
 *
 * <p><b>关键约束</b>：重复提取时按 {@code projectId} 先删后插（{@link #deleteByProjectId}），
 * 与插入同处一个事务（由 {@code SwExtractAppService} 保证），是本模块幂等的唯一手段——
 * 本表无唯一键（BR-003 允许同编码多行）。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwQuotaItemDaoImpl extends BaseDaoImpl<SwQuotaItem> {

    /**
     * 按工程 ID 物理删除该工程的全部定额条目，用于重跑提取前的清理（设计 §3.3 ①）。
     *
     * <p><b>边界</b>：{@code projectId} 为空时返回 0，不做无条件的全表删除；
     * 本方法必须与后续插入同处一个事务，否则中途失败会留下空表工程。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数
     */
    public int deleteByProjectId(String projectId) {
        return getSqlMapClientTemplate().delete(getNamespace() + "deleteByProjectId", projectId);
    }

    /**
     * 统计该工程的定额条目总数（含未取到编码的被排除行），供提取概览使用（设计 §5.2.7）。
     *
     * @param projectId 工程 ID，非空
     * @return 条目数；无数据返回 0
     */
    public int countByProjectId(String projectId) {
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countByProjectId", projectId);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 统计该工程「未取到定额编码」的行数（{@code quota_code IS NULL}），
     * 供 50% 黄条警示与概览使用（设计 §5.2.7）。
     *
     * @param projectId 工程 ID，非空
     * @return 未取到编码的行数；无数据返回 0
     */
    public int countUnmatchedCode(String projectId) {
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countUnmatchedCode", projectId);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 查询该工程「未取到定额编码」的行清单，按原表行号升序
     * （设计 §5.2.4「未取到定额编码清单」）。
     *
     * <p><b>边界</b>：条件固定为 {@code project_id = ? AND quota_code IS NULL}，
     * 与 {@link #countUnmatchedCode} 口径一致，保证清单条数与概览数字可对账。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 未取到编码的条目列表；无数据返回空集合
     */
    public List<SwQuotaItem> selectUnmatchedCode(String projectId) {
        return getSqlMapClientTemplate()
                .selectList(getNamespace() + "selectUnmatchedCode", projectId);
    }

    /**
     * 统计该工程中「有定额编码」的正常条目数，供提取结果回执使用（设计 §5.2.1）。
     *
     * @param projectId 工程 ID，非空
     * @return 有编码的条目数；无数据返回 0
     */
    public int countMatchedCode(String projectId) {
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countMatchedCode", projectId);
        return count == null ? 0 : count.intValue();
    }
}
