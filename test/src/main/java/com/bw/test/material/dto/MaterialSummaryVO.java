package com.bw.test.material.dto;

import java.math.BigDecimal;

/**
 * 材料匹配汇总（设计 04 §5.2.5 返回体）。
 *
 * <p><b>作用</b>：给页面顶部的统计区提供一组可对账的口径——明细总行数、已匹配 / 未匹配、
 * 二级降级匹配、因四列全空被排除的行数，以及工程侧 / 标准侧 / 价差三个合计。</p>
 *
 * <p><b>口径约束</b>：{@code totalRows = matchedRows + unmatchedRows}（同一工程内一行必有
 * 一个匹配状态）；{@code excludedRows} <b>不在</b> {@code totalRows} 内——被排除的行压根没落库，
 * 它是源表里被判定为无值的行数，仅用于页面文案「四列均无值，已排除」的统计口径说明。</p>
 *
 * @author 开发工程师
 */
public class MaterialSummaryVO {

    /** 材料明细总行数（= 已匹配 + 未匹配）。 */
    private int totalRows;

    /** 已匹配行数。 */
    private int matchedRows;

    /** 未匹配行数。 */
    private int unmatchedRows;

    /** 二级降级匹配行数。 */
    private int level2Rows;

    /** 因四列全空被排除的行数（不落库，仅用于统计口径说明）。 */
    private int excludedRows;

    /** 工程侧合价合计。 */
    private BigDecimal engineerTotal;

    /** 标准侧合价合计。 */
    private BigDecimal stdTotal;

    /** 价差合计。 */
    private BigDecimal priceDiffTotal;

    /**
     * 返回材料明细总行数。
     *
     * @return 明细总行数
     */
    public int getTotalRows() {
        return totalRows;
    }

    /**
     * 设置材料明细总行数。
     *
     * @param totalRows 明细总行数
     */
    public void setTotalRows(int totalRows) {
        this.totalRows = totalRows;
    }

    /**
     * 返回已匹配行数。
     *
     * @return 已匹配行数
     */
    public int getMatchedRows() {
        return matchedRows;
    }

    /**
     * 设置已匹配行数。
     *
     * @param matchedRows 已匹配行数
     */
    public void setMatchedRows(int matchedRows) {
        this.matchedRows = matchedRows;
    }

    /**
     * 返回未匹配行数。
     *
     * @return 未匹配行数
     */
    public int getUnmatchedRows() {
        return unmatchedRows;
    }

    /**
     * 设置未匹配行数。
     *
     * @param unmatchedRows 未匹配行数
     */
    public void setUnmatchedRows(int unmatchedRows) {
        this.unmatchedRows = unmatchedRows;
    }

    /**
     * 返回二级降级匹配行数。
     *
     * @return 二级降级匹配行数
     */
    public int getLevel2Rows() {
        return level2Rows;
    }

    /**
     * 设置二级降级匹配行数。
     *
     * @param level2Rows 二级降级匹配行数
     */
    public void setLevel2Rows(int level2Rows) {
        this.level2Rows = level2Rows;
    }

    /**
     * 返回被排除的行数。
     *
     * @return 被排除的行数
     */
    public int getExcludedRows() {
        return excludedRows;
    }

    /**
     * 设置被排除的行数。
     *
     * @param excludedRows 被排除的行数
     */
    public void setExcludedRows(int excludedRows) {
        this.excludedRows = excludedRows;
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

    /**
     * 返回标准侧合价合计。
     *
     * @return 标准侧合价合计
     */
    public BigDecimal getStdTotal() {
        return stdTotal;
    }

    /**
     * 设置标准侧合价合计。
     *
     * @param stdTotal 标准侧合价合计
     */
    public void setStdTotal(BigDecimal stdTotal) {
        this.stdTotal = stdTotal;
    }

    /**
     * 返回价差合计。
     *
     * @return 价差合计
     */
    public BigDecimal getPriceDiffTotal() {
        return priceDiffTotal;
    }

    /**
     * 设置价差合计。
     *
     * @param priceDiffTotal 价差合计
     */
    public void setPriceDiffTotal(BigDecimal priceDiffTotal) {
        this.priceDiffTotal = priceDiffTotal;
    }
}
