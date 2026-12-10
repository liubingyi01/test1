package com.bw.biz.matchjob.service.impl;

import com.bw.biz.matchjob.dao.SwJobMatchDaoImpl;
import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.biz.matchjob.service.ISwJobMatchService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 作业匹配结果业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把匹配结果维度的清理、统计与清单查询委托给 {@link SwJobMatchDaoImpl}，
 * 供上层 {@code SwJobMatchAppService} 编排匹配与汇总。</p>
 *
 * <p><b>边界</b>：{@code projectId} 为空时各方法按空集合 / 0 返回，不抛异常；
 * 批量插入入参为空时直接返回，不触发 SQL。</p>
 *
 * <p><b>幂等</b>：{@link #deleteByProjectId} 只做删除，事务边界由调用方
 * （{@code SwJobMatchAppService#matchAll}）保证。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwJobMatchServiceImpl extends BaseServiceImpl<SwJobMatch> implements ISwJobMatchService {

    /** 匹配结果数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwJobMatchDaoImpl swJobMatchDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 匹配结果 DAO
     */
    @Override
    protected IBaseDao<SwJobMatch> getBaseDao() {
        return swJobMatchDao;
    }

    /**
     * 按工程 ID 删除该工程的全部匹配结果。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    @Override
    public int deleteByProjectId(String projectId) {
        if (isBlank(projectId)) {
            return 0;
        }
        return swJobMatchDao.deleteByProjectId(projectId);
    }

    /**
     * 统计该工程的匹配结果总数。
     *
     * @param projectId 工程 ID，非空
     * @return 行数；{@code projectId} 为空时返回 0
     */
    @Override
    public int countByProjectId(String projectId) {
        if (isBlank(projectId)) {
            return 0;
        }
        return swJobMatchDao.countByProjectId(projectId);
    }

    /**
     * 按来源类型与匹配状态统计条数。
     *
     * @param projectId   工程 ID，非空
     * @param sourceType  来源类型（QUOTA / PROPOSAL），非空
     * @param matchStatus 匹配状态（MATCHED / UNMATCHED），非空
     * @return 命中条数；入参不完整返回 0
     */
    @Override
    public int countByTypeAndStatus(String projectId, String sourceType, String matchStatus) {
        if (isBlank(projectId) || isBlank(sourceType) || isBlank(matchStatus)) {
            return 0;
        }
        return swJobMatchDao.countByTypeAndStatus(projectId, sourceType, matchStatus);
    }

    /**
     * 统计该工程的多候选条数。
     *
     * @param projectId 工程 ID，非空
     * @return 多候选条数；{@code projectId} 为空时返回 0
     */
    @Override
    public int countMultiCandidate(String projectId) {
        if (isBlank(projectId)) {
            return 0;
        }
        return swJobMatchDao.countMultiCandidate(projectId);
    }

    /**
     * 查询该工程的未匹配清单。
     *
     * @param projectId  工程 ID，非空
     * @param sourceType 来源类型过滤，可为 {@code null} 表示不过滤
     * @return 未匹配清单；{@code projectId} 为空时返回空集合
     */
    @Override
    public List<SwJobMatch> queryUnmatched(String projectId, String sourceType) {
        if (isBlank(projectId)) {
            return Collections.emptyList();
        }
        return swJobMatchDao.selectUnmatched(projectId, sourceType);
    }

    /**
     * 按主键查询单条匹配结果。
     *
     * @param id 主键，非空
     * @return 匹配结果；入参为空或不存在时返回 {@code null}
     */
    @Override
    public SwJobMatch findMatchById(String id) {
        if (isBlank(id)) {
            return null;
        }
        return swJobMatchDao.selectMatchById(id);
    }

    /**
     * 批量插入匹配结果（每批 500 行，设计 §3.3 性能要求③）。
     *
     * <p><b>边界</b>：入参为空或空集时直接返回，不触发 SQL；调用方须自行保证
     * 「先删后插」的顺序与事务边界。</p>
     *
     * @param items 待插入列表，可为 {@code null}
     */
    @Override
    public void batchAdd(List<SwJobMatch> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        swJobMatchDao.batchCreatePlus(items);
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
