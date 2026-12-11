package com.bw.test.extract.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 工作量条目列表行视图对象（设计 02 §5.2.5 / §6.2 场景 1 工作量条目页签）。
 *
 * <p><b>作用</b>：只承载列表需要的 6 个展示列。与实体 {@code SwProposalItem} 分离，因为
 * {@code projectId} / {@code sourceFileId} / {@code keyword} 与审计字段<b>不上送前端</b>
 * （设计 §6.2「明确不进入前端的字段」：{@code keyword} 在「来源位置」中隐含）。</p>
 *
 * <p><b>空值语义</b>：{@code workQty} / {@code workUnit} 未取到时为 {@code null}，
 * 前端显示「—」，同时 {@code dataIssue} 标注「工作量缺失」。</p>
 *
 * @author 开发工程师
 */
public class ProposalItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（前端行标识，不单独成列）。 */
    private String id;

    /** 工作事项。 */
    private String workItem;

    /** 命中关键字（不单独成列，随「来源位置」隐含）。 */
    private String keyword;

    /** 工作量数值，缺失为 {@code null}。 */
    private BigDecimal workQty;

    /** 单位，缺失为 {@code null}。 */
    private String workUnit;

    /** 来源位置（原文片段）。 */
    private String sourceText;

    /** 备注（如「工作量缺失」）。 */
    private String dataIssue;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getWorkItem() {
        return workItem;
    }

    public void setWorkItem(String workItem) {
        this.workItem = workItem;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public BigDecimal getWorkQty() {
        return workQty;
    }

    public void setWorkQty(BigDecimal workQty) {
        this.workQty = workQty;
    }

    public String getWorkUnit() {
        return workUnit;
    }

    public void setWorkUnit(String workUnit) {
        this.workUnit = workUnit;
    }

    public String getSourceText() {
        return sourceText;
    }

    public void setSourceText(String sourceText) {
        this.sourceText = sourceText;
    }

    public String getDataIssue() {
        return dataIssue;
    }

    public void setDataIssue(String dataIssue) {
        this.dataIssue = dataIssue;
    }
}
