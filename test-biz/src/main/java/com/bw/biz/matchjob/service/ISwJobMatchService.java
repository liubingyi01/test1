package com.bw.biz.matchjob.service;

import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 作业匹配结果业务接口（设计 03 §7.1）。
 *
 * <p><b>作用</b>：在通用 CRUD 之上补充本模块特有的「按工程清理」「按来源类型/状态计数」
 * 「多候选计数」「未匹配清单」「单条查询」五类语义，供 {@code SwJobMatchAppService}
 * 编排匹配与汇总、供 {@code SwJobMatchController} 提供清单接口。</p>
 *
 * <p><b>输入输出语义</b>：{@code projectId} 为空的查询一律返回空集合 / 0，
 * 不抛异常、不发起无条件查询；{@code sourceType} 为 {@code null} 表示不过滤。</p>
 *
 * <p><b>幂等约束</b>：{@link #deleteByProjectId} 是本模块「先删后插」的删除侧，
 * 调用方须保证与后续插入同处一个事务（设计 §3.3 ①）。</p>
 *
 * @author 开发工程师
 */
public interface ISwJobMatchService extends IBaseService<SwJobMatch> {

    /**
     * 按工程 ID 删除该工程的全部匹配结果，用于重跑匹配前的清理。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    int deleteByProjectId(String projectId);

    /**
     * 统计该工程的匹配结果总数。
     *
     * @param projectId 工程 ID，非空
     * @return 行数；无数据返回 0
     */
    int countByProjectId(String projectId);

    /**
     * 按来源类型与匹配状态统计条数，供匹配汇总使用。
     *
     * @param projectId   工程 ID，非空
     * @param sourceType  来源类型（QUOTA / PROPOSAL），非空
     * @param matchStatus 匹配状态（MATCHED / UNMATCHED），非空
     * @return 命中条数；入参不完整或无数据返回 0
     */
    int countByTypeAndStatus(String projectId, String sourceType, String matchStatus);

    /**
     * 统计该工程的多候选条数（{@code candidate_count > 1}）。
     *
     * @param projectId 工程 ID，非空
     * @return 多候选条数；无数据返回 0
     */
    int countMultiCandidate(String projectId);

    /**
     * 查询该工程的未匹配清单。
     *
     * @param projectId  工程 ID，非空
     * @param sourceType 来源类型过滤，可为 {@code null} 表示不过滤
     * @return 未匹配清单；无数据返回空集合
     */
    List<SwJobMatch> queryUnmatched(String projectId, String sourceType);

    /**
     * 按主键查询单条匹配结果。
     *
     * @param id 主键，非空
     * @return 匹配结果；不存在或入参为空时返回 {@code null}
     */
    SwJobMatch findMatchById(String id);

    /**
     * 批量插入匹配结果（每批 500 行，设计 §3.3 性能要求③）。
     *
     * @param items 待插入列表，可为 {@code null}
     */
    void batchAdd(List<SwJobMatch> items);
}
