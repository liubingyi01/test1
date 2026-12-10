package com.bw.test.material.dto;

import java.math.BigDecimal;

/**
 * 触发材料识别与匹配的回执（设计 04 §5.2.1 返回体）。
 *
 * <p><b>作用</b>：承载一次 {@code POST /material/run.do} 的统计结果，供页面提示与日志取证。
 * 三个计数（识别 / 已匹配 / 未匹配）与汇总接口 {@code /material/summary.do} 的口径一致，
 * 便于对账。</p>
 *
 * <p><b>状态语义</b>：{@code status} 取 {@code SUCCESS} / {@code FAILED}；
 * 匹配失败通过工程状态表达（设计 §3.3 统一异常处理：材料匹配是链路环节，
 * 失败不抛出到前端 500，而用回执的 {@code status} + {@code failReason} 表达，
 * 失败文案逐字对齐设计 §5.2.1 的失败文案表）。</p>
 *
 * @author 开发工程师
 */
public class MaterialRunResp {

    /** 工程 ID。 */
    private String projectId;

    /** 识别出的装置性材料行数。 */
    private int identifiedCount;

    /** 已匹配行数。 */
    private int matchedCount;

    /** 未匹配行数。 */
    private int unmatchedCount;

    /** 按二级名称降级匹配的行数。 */
    private int level2MatchedCount;

    /** 因四列全空被排除的行数（页面统计口径说明「四列均无值，已排除」用）。 */
    private int excludedCount;

    /** 状态：{@code SUCCESS} / {@code FAILED}。 */
    private String status;

    /** 失败原因（逐字对齐设计 §5.2.1 失败文案）。 */
    private String failReason;

    /** 工程侧合价合计。 */
    private BigDecimal engineerTotal;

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
     * 返回识别出的装置性材料行数。
     *
     * @return 识别行数
     */
    public int getIdentifiedCount() {
        return identifiedCount;
    }

    /**
     * 设置识别出的装置性材料行数。
     *
     * @param identifiedCount 识别行数
     */
    public void setIdentifiedCount(int identifiedCount) {
        this.identifiedCount = identifiedCount;
    }

    /**
     * 返回已匹配行数。
     *
     * @return 已匹配行数
     */
    public int getMatchedCount() {
        return matchedCount;
    }

    /**
     * 设置已匹配行数。
     *
     * @param matchedCount 已匹配行数
     */
    public void setMatchedCount(int matchedCount) {
        this.matchedCount = matchedCount;
    }

    /**
     * 返回未匹配行数。
     *
     * @return 未匹配行数
     */
    public int getUnmatchedCount() {
        return unmatchedCount;
    }

    /**
     * 设置未匹配行数。
     *
     * @param unmatchedCount 未匹配行数
     */
    public void setUnmatchedCount(int unmatchedCount) {
        this.unmatchedCount = unmatchedCount;
    }

    /**
     * 返回二级降级匹配行数。
     *
     * @return 二级降级匹配行数
     */
    public int getLevel2MatchedCount() {
        return level2MatchedCount;
    }

    /**
     * 设置二级降级匹配行数。
     *
     * @param level2MatchedCount 二级降级匹配行数
     */
    public void setLevel2MatchedCount(int level2MatchedCount) {
        this.level2MatchedCount = level2MatchedCount;
    }

    /**
     * 返回被排除的行数（四列全空）。
     *
     * @return 排除行数
     */
    public int getExcludedCount() {
        return excludedCount;
    }

    /**
     * 设置被排除的行数。
     *
     * @param excludedCount 排除行数
     */
    public void setExcludedCount(int excludedCount) {
        this.excludedCount = excludedCount;
    }

    /**
     * 返回状态。
     *
     * @return {@code SUCCESS} / {@code FAILED}
     */
    public String getStatus() {
        return status;
    }

    /**
     * 设置状态。
     *
     * @param status {@code SUCCESS} / {@code FAILED}
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * 返回失败原因。
     *
     * @return 失败原因；成功时为 {@code null}
     */
    public String getFailReason() {
        return failReason;
    }

    /**
     * 设置失败原因。
     *
     * @param failReason 失败原因
     */
    public void setFailReason(String failReason) {
        this.failReason = failReason;
    }

    /**
     * 返回工程侧合价合计。
     *
     * @return 工程侧合价合计
     */
    public BigDecimal getEngineerTotal() {
        return engineerTotal;
    }

    /**
     * 设置工程侧合价合计。
     *
     * @param engineerTotal 工程侧合价合计
     */
    public void setEngineerTotal(BigDecimal engineerTotal) {
        this.engineerTotal = engineerTotal;
    }
}
