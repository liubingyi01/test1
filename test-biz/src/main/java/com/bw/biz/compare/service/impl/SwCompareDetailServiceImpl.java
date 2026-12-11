package com.bw.biz.compare.service.impl;

import com.bw.biz.compare.dao.SwCompareDetailDaoImpl;
import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.compare.service.ISwCompareDetailService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 作业对比明细业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把明细维度的清理、全量取、超阈值清单、乐观锁原因保存与批量插入
 * 委托给 {@link SwCompareDetailDaoImpl}，供上层 {@code SwCompareAppService} 编排。</p>
 *
 * <p><b>边界</b>：{@code projectId} 为空时各方法按空集合 / 0 返回，不抛异常，
 * 便于调用方在工程未建时安全调用；{@code saveReason} 的入参合法性
 * （长度、空白、行状态）由 AppService 前置校验，本层只做透传。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwCompareDetailServiceImpl extends BaseServiceImpl<SwCompareDetail>
        implements ISwCompareDetailService {

    /** 对比明细数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwCompareDetailDaoImpl swCompareDetailDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 对比明细 DAO
     */
    @Override
    protected IBaseDao<SwCompareDetail> getBaseDao() {
        return swCompareDetailDao;
    }

    /**
     * 按工程 ID 删除该工程的全部对比明细。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    @Override
    public int deleteByProjectId(String projectId) {
        if (isBlank(projectId)) {
            return 0;
        }
        return swCompareDetailDao.deleteByProjectId(projectId);
    }

    /**
     * 查询该工程的全部对比明细（重算前快照差异原因用）。
     *
     * @param projectId 工程 ID，非空
     * @return 明细列表；{@code projectId} 为空或无数据时返回空集合
     */
    @Override
    public List<SwCompareDetail> queryByProjectId(String projectId) {
        if (isBlank(projectId)) {
            return Collections.emptyList();
        }
        List<SwCompareDetail> rows = swCompareDetailDao.selectByProjectId(projectId);
        return rows == null ? Collections.<SwCompareDetail>emptyList() : rows;
    }

    /**
     * 查询该工程的全部超阈值明细（设计 §5.2.8）。
     *
     * @param projectId 工程 ID，非空
     * @return 超阈值明细列表；{@code projectId} 为空或无数据时返回空集合
     */
    @Override
    public List<SwCompareDetail> queryOverThreshold(String projectId) {
        if (isBlank(projectId)) {
            return Collections.emptyList();
        }
        List<SwCompareDetail> rows = swCompareDetailDao.selectOverThreshold(projectId);
        return rows == null ? Collections.<SwCompareDetail>emptyList() : rows;
    }

    /**
     * 以乐观锁方式保存差异原因（设计 §5.2.6）。
     *
     * <p><b>边界</b>：{@code detailId} 或 {@code version} 为空时返回 0（视同未命中），
     * 由调用方转成对应的业务错误——本层不抛异常，避免与「行不存在」「版本冲突」
     * 两种语义混淆。</p>
     *
     * @param detailId   明细行 ID，非空
     * @param diffReason 差异原因（空串表示清空）
     * @param editorId   修改人 ID，可为 {@code null}
     * @param editorName 修改人姓名，可为 {@code null}
     * @param editTime   修改时间，非空
     * @param version    前端回传的旧版本号，非空
     * @return 受影响行数；1 成功，0 表示入参缺失 / 行不存在 / 版本冲突
     */
    @Override
    public int saveReason(String detailId, String diffReason, String editorId,
                          String editorName, Date editTime, Integer version) {
        if (isBlank(detailId) || version == null) {
            return 0;
        }
        return swCompareDetailDao.updateReason(detailId, diffReason, editorId, editorName,
                editTime == null ? new Date() : editTime, version);
    }

    /**
     * 批量插入对比明细（每 500 行一批，由调用方分批）。
     *
     * <p><b>边界</b>：入参为空或空集时直接返回，不触发 SQL；调用方须自行保证
     * 「先删后插」的顺序与事务边界。</p>
     *
     * @param items 待插入明细列表，可为 {@code null}
     */
    @Override
    public void batchAdd(List<SwCompareDetail> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        swCompareDetailDao.batchCreatePlus(items);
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
