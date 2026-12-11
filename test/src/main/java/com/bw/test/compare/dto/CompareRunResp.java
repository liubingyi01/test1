package com.bw.test.compare.dto;

import java.math.BigDecimal;

/**
 * 触发对比分析的回执（设计 05 §5.2.1 返回体 / §7.2 核心方法 {@code run}）。
 *
 * <p><b>作用</b>：把一次「重新对比」的结果以可核对的计数与状态回给前端，
 * 让用户能判断「有没有算出来」「有多少行需要关注」「阈值是不是被回退了」，
 * 而不用自己去翻列表数行数。</p>
 *
 * <p><b>状态语义（{@code status}）</b>：</p>
 * <ul>
 *   <li>{@code SUCCESS}：正常产出明细（可能含超阈值 / 数据不足行）；</li>
 *   <li>{@code EMPTY}：本工程无任何已匹配作业，<b>不生成明细</b>但工程状态仍为成功
 *       （需求 UC-001 异常处理「工程无任何已匹配作业」）；</li>
 *   <li>{@code FAILED}：计算过程抛异常（事务已回滚，不落部分结果）。</li>
 * </ul>
 *
 * <p><b>本接口不改工程状态</b>：状态由链路编排统一判定（设计 §5.2.1 注）。</p>
 *
 * @author 开发工程师
 */
public class CompareRunResp {

    /** 工程 ID。 */
    private String projectId;

    /** 生成的对比明细行数。 */
    private Integer detailCount;

    /** 超阈值行数。 */
    private Integer overThresholdCount;

    /** 数据不足行数。 */
    private Integer insufficientCount;

    /** 四类汇总行数。 */
    private Integer summaryRows;

    /** 本次实际使用阈值（快照，百分数）。 */
    private BigDecimal thresholdUsed;

    /** 是否因配置非法回退到默认 10%。 */
    private Boolean thresholdFallback;

    /** 状态：{@code SUCCESS} / {@code EMPTY} / {@code FAILED}。 */
    private String status;

    /** 说明文案，如「本工程无已匹配作业，无法生成对比」。 */
    private String message;

    /**
     * 返回工程 ID。
     *
     * @return 工程 ID
     */
    public String getProjectId() {
        return projectId;
    }

    /**
     * 设置工程 ID。
     *
     * @param projectId 工程 ID
     */
    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    /**
     * 返回明细行数。
     *
     * @return 明细行数
     */
    public Integer getDetailCount() {
        return detailCount;
    }

    /**
     * 设置明细行数。
     *
     * @param detailCount 明细行数
     */
    public void setDetailCount(Integer detailCount) {
        this.detailCount = detailCount;
    }

    /**
     * 返回超阈值行数。
     *
     * @return 超阈值行数
     */
    public Integer getOverThresholdCount() {
        return overThresholdCount;
    }

    /**
     * 设置超阈值行数。
     *
     * @param overThresholdCount 超阈值行数
     */
    public void setOverThresholdCount(Integer overThresholdCount) {
        this.overThresholdCount = overThresholdCount;
    }

    /**
     * 返回数据不足行数。
     *
     * @return 数据不足行数
     */
    public Integer getInsufficientCount() {
        return insufficientCount;
    }

    /**
     * 设置数据不足行数。
     *
     * @param insufficientCount 数据不足行数
     */
    public void setInsufficientCount(Integer insufficientCount) {
        this.insufficientCount = insufficientCount;
    }

    /**
     * 返回四类汇总行数。
     *
     * @return 汇总行数
     */
    public Integer getSummaryRows() {
        return summaryRows;
    }

    /**
     * 设置四类汇总行数。
     *
     * @param summaryRows 汇总行数
     */
    public void setSummaryRows(Integer summaryRows) {
        this.summaryRows = summaryRows;
    }

    /**
     * 返回本次使用阈值。
     *
     * @return 阈值（百分数）
     */
    public BigDecimal getThresholdUsed() {
        return thresholdUsed;
    }

    /**
     * 设置本次使用阈值。
     *
     * @param thresholdUsed 阈值（百分数）
     */
    public void setThresholdUsed(BigDecimal thresholdUsed) {
        this.thresholdUsed = thresholdUsed;
    }

    /**
     * 返回是否回退到默认阈值。
     *
     * @return {@code true} 表示已回退
     */
    public Boolean getThresholdFallback() {
        return thresholdFallback;
    }

    /**
     * 设置是否回退到默认阈值。
     *
     * @param thresholdFallback 是否回退
     */
    public void setThresholdFallback(Boolean thresholdFallback) {
        this.thresholdFallback = thresholdFallback;
    }

    /**
     * 返回状态。
     *
     * @return {@code SUCCESS} / {@code EMPTY} / {@code FAILED}
     */
    public String getStatus() {
        return status;
    }

    /**
     * 设置状态。
     *
     * @param status 状态
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * 返回说明文案。
     *
     * @return 说明文案
     */
    public String getMessage() {
        return message;
    }

    /**
     * 设置说明文案。
     *
     * @param message 说明文案
     */
    public void setMessage(String message) {
        this.message = message;
    }
}
