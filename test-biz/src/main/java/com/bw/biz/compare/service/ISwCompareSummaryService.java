package com.bw.biz.compare.service;

import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 成本对比汇总业务接口（设计 05 §7.1 Service 层）。
 *
 * <p><b>作用</b>：在通用 CRUD 之上补充本模块特有的「按工程清理」
 * 「按工程全量查询」「批量插入」三类语义，供 {@code SwCompareAppService} 调用。</p>
 *
 * <p><b>输入输出语义</b>：所有 {@code projectId} 入参均要求非空；
 * 返回列表无数据时为空集合，不返回 {@code null}。</p>
 *
 * @author 开发工程师
 */
public interface ISwCompareSummaryService extends IBaseService<SwCompareSummary> {

    /**
     * 按工程 ID 删除该工程的全部成本汇总行，用于重算前的清理（设计 §3.3 ①）。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    int deleteByProjectId(String projectId);

    /**
     * 查询该工程的全部成本汇总行（重算回执统计用）。
     *
     * @param projectId 工程 ID，非空
     * @return 汇总行列表；无数据时返回空集合
     */
    List<SwCompareSummary> queryByProjectId(String projectId);

    /**
     * 批量插入成本汇总行（设计 §3.3 性能要求）。
     *
     * @param items 待插入汇总行列表，可为 {@code null} 或空集（此时不触发 SQL）
     */
    void batchAdd(List<SwCompareSummary> items);
}
