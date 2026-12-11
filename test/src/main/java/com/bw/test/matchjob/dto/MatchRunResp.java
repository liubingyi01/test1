package com.bw.test.matchjob.dto;

import java.io.Serializable;

/**
 * 触发匹配的回执视图对象（设计 03 §5.2.1「返回」表）。
 *
 * <p><b>作用</b>：承载一次 {@code /matchjob/run.do} 的执行结论，供前端提示与
 * 工程状态展示。除计数外还给出 {@code status} / {@code failReason}，
 * 因为匹配是异步链路的一环，失败通过工程状态 + 原因表达，不靠 HTTP 错误码
 * （设计 §3.3 统一异常处理）。</p>
 *
 * <p><b>{@code failReason} 的取值</b>逐字对齐需求异常处理表：</p>
 * <ul>
 *   <li>「标准作业价库不可用，匹配未执行」（UC-001 侧不可用）；</li>
 *   <li>「标准作业库不可用，工作量匹配未执行」（UC-002 侧不可用）。</li>
 * </ul>
 *
 * @author 开发工程师
 */
public class MatchRunResp implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 工程 ID。 */
    private String projectId;

    /** 已匹配条数。 */
    private int matchedCount;

    /** 未匹配条数。 */
    private int unmatchedCount;

    /** 多候选条数。 */
    private int multiCandidateCount;

    /** 执行状态：SUCCESS / FAILED。 */
    private String status;

    /** 失败原因；成功时为 {@code null}。 */
    private String failReason;

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public int getMatchedCount() {
        return matchedCount;
    }

    public void setMatchedCount(int matchedCount) {
        this.matchedCount = matchedCount;
    }

    public int getUnmatchedCount() {
        return unmatchedCount;
    }

    public void setUnmatchedCount(int unmatchedCount) {
        this.unmatchedCount = unmatchedCount;
    }

    public int getMultiCandidateCount() {
        return multiCandidateCount;
    }

    public void setMultiCandidateCount(int multiCandidateCount) {
        this.multiCandidateCount = multiCandidateCount;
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
