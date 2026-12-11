package com.bw.test.matchjob.dto;

import java.io.Serializable;

/**
 * 未匹配条目清单行视图对象（设计 03 §5.2.4「返回」表 / §6.2 场景 2）。
 *
 * <p><b>作用</b>：承载 UC-003「可查看未匹配条目及其原因」的清单行。
 * {@code unmatchReason} 的取值逐字对齐设计 §5.2.4 的原因枚举：
 * 「定额编码在全库无命中」/「定额编码格式异常」/「关键字无命中」/
 * 「标准作业价库不可用」/「标准作业库不可用」。</p>
 *
 * <p><b>{@code dataIssue} 与 {@code unmatchReason} 的区别</b>：前者是数据质量标注
 * （如「工作量缺失」「存在多条候选」），后者是「为什么没匹配上」。
 * 两者独立：一条条目可以「未匹配」同时「工作量缺失」。</p>
 *
 * @author 开发工程师
 */
public class UnmatchedVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 来源类型，字典 {@code SW_MATCH_SOURCE}。 */
    private String sourceType;

    /** 定额编码 / 来源编码。 */
    private String sourceCode;

    /** 定额编码 / 名称。 */
    private String sourceName;

    /** 未匹配原因（逐字对齐需求文案）。 */
    private String unmatchReason;

    /** 数据标注（如「工作量缺失」）。 */
    private String dataIssue;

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
