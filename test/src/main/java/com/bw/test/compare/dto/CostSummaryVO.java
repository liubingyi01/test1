package com.bw.test.compare.dto;

import java.math.BigDecimal;

/**
 * 成本对比汇总列表行视图对象（设计 05 §5.2.4 返回体 / §6.2 场景 3 列表列）。
 *
 * <p><b>作用</b>：只上送设计 §6.2 允许的字段，<b>不上送</b>
 * {@code id} / {@code projectId} / {@code objectKey} / 审计字段。</p>
 *
 * <p><b>空值语义</b>：{@code engineerTotal} / {@code standardTotal} / {@code costDiff}
 * 为 {@code null} 表示该对象金额不可得（如设备成本在材料匹配未完成时整行置空）；
 * {@code diffPct} 为 {@code null} 表示工程侧合计为 0（需求 UC-003「留空」）。
 * 前端一律显示「—」，<b>不显示 0</b>。</p>
 *
 * <p><b>{@code itemCount}</b> 按设计 §6.2 不在列表中单独成列，
 * 但保留在返回体供汇总页脚注展示（「参与条目数」）。</p>
 *
 * @author 开发工程师
 */
public class CostSummaryVO {

    /** 汇总维度，字典 {@code SW_COST_SUMMARY_TYPE}。 */
    private String summaryType;

    /** 对象标识（内部用，前端用 {@code objectName}）。 */
    private String objectKey;

    /** 对象名称。 */
    private String objectName;

    /** 工程侧合计。 */
    private BigDecimal engineerTotal;

    /** 标准侧合计。 */
    private BigDecimal standardTotal;

    /** 差额 = 工程侧 - 标准侧。 */
    private BigDecimal costDiff;

    /** 差额占比；工程侧为 0 时为 {@code null}。 */
    private BigDecimal diffPct;

    /** 参与汇集的条目数（汇总页脚注展示）。 */
    private Integer itemCount;

    /** 数据标注：材料匹配未完成 / 按工程汇总 / 未分类。 */
    private String dataIssue;

    /**
     * 返回汇总维度。
     *
     * @return 汇总维度
     */
    public String getSummaryType() {
        return summaryType;
    }

    /**
     * 设置汇总维度。
     *
     * @param summaryType 汇总维度
     */
    public void setSummaryType(String summaryType) {
        this.summaryType = summaryType;
    }

    /**
     * 返回对象标识。
     *
     * @return 对象标识
     */
    public String getObjectKey() {
        return objectKey;
    }

    /**
     * 设置对象标识。
     *
     * @param objectKey 对象标识
     */
    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    /**
     * 返回对象名称。
     *
     * @return 对象名称
     */
    public String getObjectName() {
        return objectName;
    }

    /**
     * 设置对象名称。
     *
     * @param objectName 对象名称
     */
    public void setObjectName(String objectName) {
        this.objectName = objectName;
    }

    /**
     * 返回工程侧合计。
     *
     * @return 工程侧合计
     */
    public BigDecimal getEngineerTotal() {
        return engineerTotal;
    }

    /**
     * 设置工程侧合计。
     *
     * @param engineerTotal 工程侧合计
     */
    public void setEngineerTotal(BigDecimal engineerTotal) {
        this.engineerTotal = engineerTotal;
    }

    /**
     * 返回标准侧合计。
     *
     * @return 标准侧合计
     */
    public BigDecimal getStandardTotal() {
        return standardTotal;
    }

    /**
     * 设置标准侧合计。
     *
     * @param standardTotal 标准侧合计
     */
    public void setStandardTotal(BigDecimal standardTotal) {
        this.standardTotal = standardTotal;
    }

    /**
     * 返回差额。
     *
     * @return 差额
     */
    public BigDecimal getCostDiff() {
        return costDiff;
    }

    /**
     * 设置差额。
     *
     * @param costDiff 差额
     */
    public void setCostDiff(BigDecimal costDiff) {
        this.costDiff = costDiff;
    }

    /**
     * 返回差额占比。
     *
     * @return 差额占比；工程侧为 0 时为 {@code null}
     */
    public BigDecimal getDiffPct() {
        return diffPct;
    }

    /**
     * 设置差额占比。
     *
     * @param diffPct 差额占比
     */
    public void setDiffPct(BigDecimal diffPct) {
        this.diffPct = diffPct;
    }

    /**
     * 返回参与条目数。
     *
     * @return 参与条目数
     */
    public Integer getItemCount() {
        return itemCount;
    }

    /**
     * 设置参与条目数。
     *
     * @param itemCount 参与条目数
     */
    public void setItemCount(Integer itemCount) {
        this.itemCount = itemCount;
    }

    /**
     * 返回数据标注。
     *
     * @return 数据标注
     */
    public String getDataIssue() {
        return dataIssue;
    }

    /**
     * 设置数据标注。
     *
     * @param dataIssue 数据标注
     */
    public void setDataIssue(String dataIssue) {
        this.dataIssue = dataIssue;
    }
}
