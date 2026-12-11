package com.bw.biz.material.service;

import com.bw.biz.material.model.SwMaterialItem;
import com.bw.core.service.IBaseService;

import java.math.BigDecimal;
import java.util.List;

/**
 * 装置性材料明细业务接口（设计 04 §7.1 Service 层）。
 *
 * <p><b>作用</b>：在通用 CRUD 之上补充本模块特有的「按工程清理」「未匹配清单」
 * 「匹配汇总」「批量插入」四类语义，供 {@code SwMaterialAppService} 与 Controller 调用。</p>
 *
 * <p><b>输入输出语义</b>：所有 {@code projectId} 入参均要求非空；返回列表无数据时为空集合，
 * 不返回 {@code null}；计数类方法无数据返回 0，合计类方法无数据返回 {@link BigDecimal#ZERO}。</p>
 *
 * @author 开发工程师
 */
public interface ISwMaterialItemService extends IBaseService<SwMaterialItem> {

    /**
     * 按工程 ID 删除该工程的全部材料明细，用于重跑识别与匹配前的清理。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    int deleteByProjectId(String projectId);

    /**
     * 统计该工程的材料明细总行数（含已匹配与未匹配）。
     *
     * @param projectId 工程 ID，非空
     * @return 明细行数；无数据返回 0
     */
    int countByProjectId(String projectId);

    /**
     * 统计该工程指定匹配状态的行数（设计 §5.2.5 匹配汇总）。
     *
     * @param projectId   工程 ID，非空
     * @param matchStatus 匹配状态，字典 {@code SW_MATERIAL_MATCH_STATUS}
     * @return 命中行数；无数据返回 0
     */
    int countByMatchStatus(String projectId, String matchStatus);

    /**
     * 统计该工程指定匹配级别的行数（设计 §5.2.5 二级降级匹配行数）。
     *
     * @param projectId  工程 ID，非空
     * @param matchLevel 匹配级别，字典 {@code SW_MATCH_LEVEL}
     * @return 命中行数；无数据返回 0
     */
    int countByMatchLevel(String projectId, String matchLevel);

    /**
     * 查询该工程的未匹配材料清单（设计 §5.2.4）。
     *
     * @param projectId 工程 ID，非空
     * @return 未匹配明细列表；无数据返回空集合
     */
    List<SwMaterialItem> queryUnmatched(String projectId);

    /**
     * 汇总该工程的工程侧合价合计（设计 §5.2.5）。
     *
     * @param projectId 工程 ID，非空
     * @return 合计金额；无数据返回 {@link BigDecimal#ZERO}
     */
    BigDecimal sumTotalPrice(String projectId);

    /**
     * 汇总该工程的标准侧合价合计（设计 §5.2.5）。
     *
     * @param projectId 工程 ID，非空
     * @return 合计金额；无数据返回 {@link BigDecimal#ZERO}
     */
    BigDecimal sumStdTotalPrice(String projectId);

    /**
     * 汇总该工程的价差合计（设计 §5.2.5）。
     *
     * @param projectId 工程 ID，非空
     * @return 合计金额；无数据返回 {@link BigDecimal#ZERO}
     */
    BigDecimal sumPriceDiff(String projectId);

    /**
     * 批量插入材料明细（每批 500 行，设计 §3.3 性能要求）。
     *
     * @param items 待插入明细列表，可为 {@code null} 或空集（此时不触发 SQL）
     */
    void batchAdd(List<SwMaterialItem> items);
}
