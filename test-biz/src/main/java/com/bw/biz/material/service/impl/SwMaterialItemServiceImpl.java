package com.bw.biz.material.service.impl;

import com.bw.biz.material.dao.SwMaterialItemDaoImpl;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.material.service.ISwMaterialItemService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * 装置性材料明细业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把材料明细维度的清理、统计、清单与合计查询委托给
 * {@link SwMaterialItemDaoImpl}，供上层 {@code SwMaterialAppService} 编排识别与匹配。</p>
 *
 * <p><b>边界</b>：{@code projectId} 为空时各方法按空集合 / 0 / {@link BigDecimal#ZERO}
 * 返回，不抛异常，便于调用方在工程未建时安全调用；合计类方法把 DAO 返回的
 * {@code null} 统一兜底为 {@link BigDecimal#ZERO}，避免前端收到 {@code null} 后
 * 无法与「—」区分。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwMaterialItemServiceImpl extends BaseServiceImpl<SwMaterialItem>
        implements ISwMaterialItemService {

    /** 材料明细数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwMaterialItemDaoImpl swMaterialItemDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 材料明细 DAO
     */
    @Override
    protected IBaseDao<SwMaterialItem> getBaseDao() {
        return swMaterialItemDao;
    }

    /**
     * 按工程 ID 删除该工程的全部材料明细。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    @Override
    public int deleteByProjectId(String projectId) {
        if (isBlank(projectId)) {
            return 0;
        }
        return swMaterialItemDao.deleteByProjectId(projectId);
    }

    /**
     * 统计该工程的材料明细总行数。
     *
     * @param projectId 工程 ID，非空
     * @return 明细行数；{@code projectId} 为空时返回 0
     */
    @Override
    public int countByProjectId(String projectId) {
        if (isBlank(projectId)) {
            return 0;
        }
        return swMaterialItemDao.countByProjectId(projectId);
    }

    /**
     * 统计该工程指定匹配状态的行数（设计 §5.2.5）。
     *
     * @param projectId   工程 ID，非空
     * @param matchStatus 匹配状态
     * @return 命中行数；入参为空时返回 0
     */
    @Override
    public int countByMatchStatus(String projectId, String matchStatus) {
        if (isBlank(projectId) || isBlank(matchStatus)) {
            return 0;
        }
        return swMaterialItemDao.countByMatchStatus(projectId, matchStatus);
    }

    /**
     * 统计该工程指定匹配级别的行数（设计 §5.2.5）。
     *
     * @param projectId  工程 ID，非空
     * @param matchLevel 匹配级别
     * @return 命中行数；入参为空时返回 0
     */
    @Override
    public int countByMatchLevel(String projectId, String matchLevel) {
        if (isBlank(projectId) || isBlank(matchLevel)) {
            return 0;
        }
        return swMaterialItemDao.countByMatchLevel(projectId, matchLevel);
    }

    /**
     * 查询该工程的未匹配材料清单（设计 §5.2.4）。
     *
     * @param projectId 工程 ID，非空
     * @return 未匹配明细列表；{@code projectId} 为空时返回空集合
     */
    @Override
    public List<SwMaterialItem> queryUnmatched(String projectId) {
        if (isBlank(projectId)) {
            return Collections.emptyList();
        }
        List<SwMaterialItem> rows = swMaterialItemDao.selectUnmatched(projectId);
        return rows == null ? Collections.<SwMaterialItem>emptyList() : rows;
    }

    /**
     * 汇总该工程的工程侧合价合计（设计 §5.2.5）。
     *
     * @param projectId 工程 ID，非空
     * @return 合计金额；无数据或入参为空时返回 {@link BigDecimal#ZERO}
     */
    @Override
    public BigDecimal sumTotalPrice(String projectId) {
        if (isBlank(projectId)) {
            return BigDecimal.ZERO;
        }
        return nullToZero(swMaterialItemDao.sumTotalPrice(projectId));
    }

    /**
     * 汇总该工程的标准侧合价合计（设计 §5.2.5）。
     *
     * @param projectId 工程 ID，非空
     * @return 合计金额；无数据或入参为空时返回 {@link BigDecimal#ZERO}
     */
    @Override
    public BigDecimal sumStdTotalPrice(String projectId) {
        if (isBlank(projectId)) {
            return BigDecimal.ZERO;
        }
        return nullToZero(swMaterialItemDao.sumStdTotalPrice(projectId));
    }

    /**
     * 汇总该工程的价差合计（设计 §5.2.5）。
     *
     * @param projectId 工程 ID，非空
     * @return 合计金额；无数据或入参为空时返回 {@link BigDecimal#ZERO}
     */
    @Override
    public BigDecimal sumPriceDiff(String projectId) {
        if (isBlank(projectId)) {
            return BigDecimal.ZERO;
        }
        return nullToZero(swMaterialItemDao.sumPriceDiff(projectId));
    }

    /**
     * 批量插入材料明细（每 500 行一批，由调用方分批）。
     *
     * <p><b>边界</b>：入参为空或空集时直接返回，不触发 SQL；调用方须自行保证
     * 「先删后插」的顺序与事务边界。</p>
     *
     * @param items 待插入明细列表，可为 {@code null}
     */
    @Override
    public void batchAdd(List<SwMaterialItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        swMaterialItemDao.batchCreatePlus(items);
    }

    /**
     * 把 DAO 返回的 {@code null} 合计兜底为 {@link BigDecimal#ZERO}。
     *
     * @param value 合计值，可能为 {@code null}
     * @return 非空合计值
     */
    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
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
