package com.bw.biz.extract.service.impl;

import com.bw.biz.extract.dao.SwQuotaItemDaoImpl;
import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.biz.extract.service.ISwQuotaItemService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 工程造价定额条目业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把定额条目维度的清理、统计与清单查询委托给
 * {@link SwQuotaItemDaoImpl}，供上层 {@code SwExtractAppService} 编排提取与概览。</p>
 *
 * <p><b>边界</b>：{@code projectId} 为空时各方法按空集合 / 0 返回，不抛异常，
 * 便于调用方在工程未建时安全调用。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwQuotaItemServiceImpl extends BaseServiceImpl<SwQuotaItem> implements ISwQuotaItemService {

    /** 定额条目数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwQuotaItemDaoImpl swQuotaItemDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 定额条目 DAO
     */
    @Override
    protected IBaseDao<SwQuotaItem> getBaseDao() {
        return swQuotaItemDao;
    }

    /**
     * 按工程 ID 删除该工程的全部定额条目。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    @Override
    public int deleteByProjectId(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return 0;
        }
        return swQuotaItemDao.deleteByProjectId(projectId);
    }

    /**
     * 统计该工程的定额条目总数（含未取到编码的被排除行）。
     *
     * @param projectId 工程 ID，非空
     * @return 条目数；{@code projectId} 为空时返回 0
     */
    @Override
    public int countByProjectId(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return 0;
        }
        return swQuotaItemDao.countByProjectId(projectId);
    }

    /**
     * 统计该工程「未取到定额编码」的行数。
     *
     * @param projectId 工程 ID，非空
     * @return 未取到编码的行数；{@code projectId} 为空时返回 0
     */
    @Override
    public int countUnmatchedCode(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return 0;
        }
        return swQuotaItemDao.countUnmatchedCode(projectId);
    }

    /**
     * 统计该工程「有定额编码」的正常条目数。
     *
     * @param projectId 工程 ID，非空
     * @return 有编码的条目数；{@code projectId} 为空时返回 0
     */
    @Override
    public int countMatchedCode(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return 0;
        }
        return swQuotaItemDao.countMatchedCode(projectId);
    }

    /**
     * 查询该工程「未取到定额编码」的行清单。
     *
     * @param projectId 工程 ID，非空
     * @return 未取到编码的条目列表；{@code projectId} 为空时返回空集合
     */
    @Override
    public List<SwQuotaItem> queryUnmatchedCode(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return swQuotaItemDao.selectUnmatchedCode(projectId);
    }

    /**
     * 批量插入定额条目（设计 §3.3 性能要求②：每 500 行一批）。
     *
     * <p><b>边界</b>：入参为空或空集时直接返回，不触发 SQL；调用方须自行保证
     * 「先删后插」的顺序与事务边界。批量语句走基类 {@code batchCreatePlus}，
     * 由其在同一会话内提交，避免逐行 {@code insert} 的往返开销。</p>
     *
     * @param items 待插入条目列表，可为 {@code null}
     */
    @Override
    public void batchAdd(List<SwQuotaItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        swQuotaItemDao.batchCreatePlus(items);
    }
}
