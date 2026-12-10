package com.bw.test.extract.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 提取概览视图对象（设计 02 §5.2.7 / §6.1 场景 3「提取概览与警示」）。
 *
 * <p><b>作用</b>：结果页顶部的概览区块与 50% 黄条警示的唯一数据源。前端据
 * {@code showYellowWarning} 决定是否渲染黄条，直接用 {@code warningText} 作为文案，
 * 不在前端拼字符串，保证文案与需求逐字一致。</p>
 *
 * <p><b>50% 阈值口径（需求异常处理「定额编码为空的行过多」）</b>：
 * {@code unmatchedRatio = unmatchedCodeCount / quotaRowCount * 100}，保留两位小数；
 * 占比 <b>≥ 50%</b> 时 {@code showYellowWarning = true}。
 * 分母为 0（该工程无定额行）时占比按 0 处理且不告警——无数据不等于数据异常。</p>
 *
 * <p><b>边界</b>：{@code hasTechPlan=false} 表示未找到「技术实施方案」段落，
 * 前端显示「未找到技术实施方案描述」，此时 {@code proposalRowCount} 为 0，
 * 但<b>不视为失败</b>（需求 UC-002「不阻断」）。</p>
 *
 * @author 开发工程师
 */
public class ExtractOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 定额条目总数（含未取到编码的被排除行）。 */
    private int quotaRowCount;

    /** 未取到编码的行数。 */
    private int unmatchedCodeCount;

    /** 未取到占比（百分数，两位小数）；分母为 0 时为 0。 */
    private BigDecimal unmatchedRatio;

    /** 是否触发 50% 黄条警示。 */
    private boolean showYellowWarning;

    /** 警示文案：「本次有 N 行未取到定额编码，请核对表格结构」；不告警时为 {@code null}。 */
    private String warningText;

    /** 工作量条目数。 */
    private int proposalRowCount;

    /** 是否找到技术实施方案段落。 */
    private boolean hasTechPlan;

    public int getQuotaRowCount() {
        return quotaRowCount;
    }

    public void setQuotaRowCount(int quotaRowCount) {
        this.quotaRowCount = quotaRowCount;
    }

    public int getUnmatchedCodeCount() {
        return unmatchedCodeCount;
    }

    public void setUnmatchedCodeCount(int unmatchedCodeCount) {
        this.unmatchedCodeCount = unmatchedCodeCount;
    }

    public BigDecimal getUnmatchedRatio() {
        return unmatchedRatio;
    }

    public void setUnmatchedRatio(BigDecimal unmatchedRatio) {
        this.unmatchedRatio = unmatchedRatio;
    }

    public boolean isShowYellowWarning() {
        return showYellowWarning;
    }

    public void setShowYellowWarning(boolean showYellowWarning) {
        this.showYellowWarning = showYellowWarning;
    }

    public String getWarningText() {
        return warningText;
    }

    public void setWarningText(String warningText) {
        this.warningText = warningText;
    }

    public int getProposalRowCount() {
        return proposalRowCount;
    }

    public void setProposalRowCount(int proposalRowCount) {
        this.proposalRowCount = proposalRowCount;
    }

    public boolean isHasTechPlan() {
        return hasTechPlan;
    }

    public void setHasTechPlan(boolean hasTechPlan) {
        this.hasTechPlan = hasTechPlan;
    }
}
