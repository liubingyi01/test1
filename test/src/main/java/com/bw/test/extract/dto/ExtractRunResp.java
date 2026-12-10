package com.bw.test.extract.dto;

import java.io.Serializable;

/**
 * 触发提取的返回体（设计 02 §5.2.1）。
 *
 * <p><b>作用</b>：回执一次 {@code POST /extract/run.do} 的提取结果，包含两类条目的行数、
 * 未取到编码行数与整体状态，供前端提示与状态刷新。</p>
 *
 * <p><b>状态语义</b>：{@code SUCCESS} 两类都成功；{@code PARTIAL} 一类成功一类失败
 * （两类提取互不阻断，设计 §3.2）；{@code FAILED} 两类都失败。</p>
 *
 * <p><b>空值语义</b>：{@code failReason} 仅在非 {@code SUCCESS} 时有值，文案逐字对齐
 * 需求异常处理表（设计 §5.2.1「失败文案」）；成功时为 {@code null}，前端不展示。</p>
 *
 * @author 开发工程师
 */
public class ExtractRunResp implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 工程 ID。 */
    private String projectId;

    /** 提取到的定额条目数（含未取到编码的被排除行）。 */
    private int quotaRowCount;

    /** 提取到的工作量条目数。 */
    private int proposalRowCount;

    /** 未取到定额编码的行数。 */
    private int unmatchedCodeCount;

    /** 整体状态：SUCCESS / PARTIAL / FAILED。 */
    private String status;

    /** 失败原因（按需求文案），仅在非 SUCCESS 时有值。 */
    private String failReason;

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public int getQuotaRowCount() {
        return quotaRowCount;
    }

    public void setQuotaRowCount(int quotaRowCount) {
        this.quotaRowCount = quotaRowCount;
    }

    public int getProposalRowCount() {
        return proposalRowCount;
    }

    public void setProposalRowCount(int proposalRowCount) {
        this.proposalRowCount = proposalRowCount;
    }

    public int getUnmatchedCodeCount() {
        return unmatchedCodeCount;
    }

    public void setUnmatchedCodeCount(int unmatchedCodeCount) {
        this.unmatchedCodeCount = unmatchedCodeCount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getFailReason() {
        return failReason;
    }

    public void setFailReason(String failReason) {
        this.failReason = failReason;
    }
}
