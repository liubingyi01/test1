package com.bw.test.matchjob.dto;

import java.io.Serializable;

/**
 * 匹配汇总视图对象（设计 03 §5.2.6「返回」表 / UC-001 汇总展示）。
 *
 * <p><b>作用</b>：把两类匹配的「总数 / 已匹配 / 未匹配」与多候选数汇总成一个对象，
 * 供结果页概览区块展示。分类口径与 {@code /matchjob/getMatchSummary.do} 的
 * 六项计数一一对应，便于与列表分页的总数对账。</p>
 *
 * <p><b>口径约束</b>：{@code quotaTotal = quotaMatched + quotaUnmatched}，
 * {@code proposalTotal = proposalMatched + proposalUnmatched}——因为未匹配条目<b>同样落库</b>
 * （BR-003 未匹配零静默），所以三项必然自洽。若出现不自洽说明存在脏数据。</p>
 *
 * @author 开发工程师
 */
public class MatchSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 定额条目总数。 */
    private int quotaTotal;

    /** 定额类已匹配。 */
    private int quotaMatched;

    /** 定额类未匹配。 */
    private int quotaUnmatched;

    /** 工作量条目总数。 */
    private int proposalTotal;

    /** 工作量类已匹配。 */
    private int proposalMatched;

    /** 工作量类未匹配。 */
    private int proposalUnmatched;

    /** 多候选总条数。 */
    private int multiCandidateCount;

    public int getQuotaTotal() {
        return quotaTotal;
    }

    public void setQuotaTotal(int quotaTotal) {
        this.quotaTotal = quotaTotal;
    }

    public int getQuotaMatched() {
        return quotaMatched;
    }

    public void setQuotaMatched(int quotaMatched) {
        this.quotaMatched = quotaMatched;
    }

    public int getQuotaUnmatched() {
        return quotaUnmatched;
    }

    public void setQuotaUnmatched(int quotaUnmatched) {
        this.quotaUnmatched = quotaUnmatched;
    }

    public int getProposalTotal() {
        return proposalTotal;
    }

    public void setProposalTotal(int proposalTotal) {
        this.proposalTotal = proposalTotal;
    }

    public int getProposalMatched() {
        return proposalMatched;
    }

    public void setProposalMatched(int proposalMatched) {
        this.proposalMatched = proposalMatched;
    }

    public int getProposalUnmatched() {
        return proposalUnmatched;
    }

    public void setProposalUnmatched(int proposalUnmatched) {
        this.proposalUnmatched = proposalUnmatched;
    }

    public int getMultiCandidateCount() {
        return multiCandidateCount;
    }

    public void setMultiCandidateCount(int multiCandidateCount) {
        this.multiCandidateCount = multiCandidateCount;
    }
}
