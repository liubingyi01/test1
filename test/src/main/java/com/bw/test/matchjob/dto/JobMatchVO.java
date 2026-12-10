package com.bw.test.matchjob.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 匹配结果列表行视图对象（设计 03 §5.2.2「返回」表 / §6.2 两个页签）。
 *
 * <p><b>作用</b>：只承载列表需要的展示列，两个页签（定额匹配 / 工作量匹配）共用本 VO。
 * 与实体 {@code SwJobMatch} 分离，因为 {@code projectId} / {@code sourceId} / {@code jobId} /
 * {@code candidateIds} / 四维基准 / 审计字段<b>不上送前端</b>
 * （设计 §6.2「明确不进入前端的字段」）。</p>
 *
 * <p><b>空值语义</b>：未匹配时 {@code jobName} 为 {@code null}（前端显示「—」）；
 * 工作量未取到时 {@code sourceQty} / {@code sourceUnit} 为 {@code null}（同显示「—」）。</p>
 *
 * @author 开发工程师
 */
public class JobMatchVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（前端行标识，不单独成列；候选弹窗需要用它查询）。 */
    private String id;

    /** 来源类型，字典 {@code SW_MATCH_SOURCE}：QUOTA / PROPOSAL。 */
    private String sourceType;

    /** 定额编码（PROPOSAL 时为空）。 */
    private String sourceCode;

    /** 项目名称 / 工作事项。 */
    private String sourceName;

    /** 数量 / 工作量数值；未取到为 {@code null}。 */
    private BigDecimal sourceQty;

    /** 单位；未取到为 {@code null}。 */
    private String sourceUnit;

    /** 匹配状态，字典 {@code SW_MATCH_STATUS}：MATCHED / UNMATCHED。 */
    private String matchStatus;

    /** 标准作业条目名称；未匹配为 {@code null}（前端显示「—」）。 */
    private String jobName;

    /** 候选数；&gt;1 时前端高亮并标注「存在多条候选」。 */
    private Integer candidateCount;

    /** 命中关键字（PROPOSAL 时）。 */
    private String matchedKeyword;

    /** 未匹配原因。 */
    private String unmatchReason;

    /** 数据标注。 */
    private String dataIssue;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public BigDecimal getSourceQty() {
        return sourceQty;
    }

    public void setSourceQty(BigDecimal sourceQty) {
        this.sourceQty = sourceQty;
    }

    public String getSourceUnit() {
        return sourceUnit;
    }

    public void setSourceUnit(String sourceUnit) {
        this.sourceUnit = sourceUnit;
    }

    public String getMatchStatus() {
        return matchStatus;
    }

    public void setMatchStatus(String matchStatus) {
        this.matchStatus = matchStatus;
    }

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    public Integer getCandidateCount() {
        return candidateCount;
    }

    public void setCandidateCount(Integer candidateCount) {
        this.candidateCount = candidateCount;
    }

    public String getMatchedKeyword() {
        return matchedKeyword;
    }

    public void setMatchedKeyword(String matchedKeyword) {
        this.matchedKeyword = matchedKeyword;
    }

    public String getUnmatchReason() {
        return unmatchReason;
    }

    public void setUnmatchReason(String unmatchReason) {
        this.unmatchReason = unmatchReason;
    }

    public String getDataIssue() {
        return dataIssue;
    }

    public void setDataIssue(String dataIssue) {
        this.dataIssue = dataIssue;
    }
}
