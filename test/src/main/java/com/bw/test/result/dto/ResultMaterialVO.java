package com.bw.test.result.dto;

import java.math.BigDecimal;

/**
 * 装置性材料明细列表行视图对象（设计 06 §5.2.2 {@code POST /result/material/load.do} 返回体，
 * 字段对齐需求 UC-001「装置性材料明细」列表字段）。
 *
 * <p><b>作用</b>：承载成果页「装置性材料明细」Tab 的一行材料对比结论——工程侧数量单价与
 * 标准库侧价格的对照展示。与汇总表同口径遵守 BR-002「只读落库值、不重算不改判」。</p>
 *
 * <p><b>空值语义（前端统一显示「—」）</b>：{@code matchStatus} 为 UNMATCHED 时，
 * {@code matchedName} / {@code stdPrice} / {@code stdTotalPrice} / {@code priceDiff}
 * 一律为 {@code null}——「未匹配」与「价差恰好为 0」严格区分，不得用 0 代替缺失值（BR-004）。</p>
 *
 * <p><b>刻意不含的字段（设计 §6.2「明确不进入前端的字段」）</b>：
 * {@code id}（主键）/ {@code projectId}（内部关联，走路由参数）/
 * {@code sourceTable} / {@code sourceRowNo} / {@code quotaCode} / {@code priceRefId}
 * （内部关联与回溯定位）/ {@code matchLevel} / {@code candidateCount} / {@code priceDiffPct}
 * （匹配过程与价差率的中间量，需求列表字段未列）/ {@code dataIssue}（已合并进各列的「—」与提示）
 * 以及 {@code creator} / {@code creatorUserId} / {@code createTime} / {@code updateTime}
 * 等审计字段。列表展示与后续导出都不需要这些列，上送只会扩大响应面。</p>
 *
 * @author 开发工程师
 */
public class ResultMaterialVO {

    /** 材料名称（工程侧原始名称）。 */
    private String materialName;

    /** 匹配到的标准库名称；未匹配为 {@code null}（前端显示「—」）。 */
    private String matchedName;

    /** 单位。 */
    private String unit;

    /** 工程数量。 */
    private BigDecimal quantity;

    /** 工程单价。 */
    private BigDecimal unitPrice;

    /** 工程合价。 */
    private BigDecimal totalPrice;

    /** 标准单价；未匹配为 {@code null}。 */
    private BigDecimal stdPrice;

    /** 标准合价；未匹配为 {@code null}。 */
    private BigDecimal stdTotalPrice;

    /** 价差（工程合价 − 标准合价）；未匹配为 {@code null}。 */
    private BigDecimal priceDiff;

    /** 匹配状态，字典 {@code SW_MATERIAL_MATCH_STATUS}（MATCHED / UNMATCHED），前端翻中文。 */
    private String matchStatus;

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public String getMatchedName() {
        return matchedName;
    }

    public void setMatchedName(String matchedName) {
        this.matchedName = matchedName;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public BigDecimal getStdPrice() {
        return stdPrice;
    }

    public void setStdPrice(BigDecimal stdPrice) {
        this.stdPrice = stdPrice;
    }

    public BigDecimal getStdTotalPrice() {
        return stdTotalPrice;
    }

    public void setStdTotalPrice(BigDecimal stdTotalPrice) {
        this.stdTotalPrice = stdTotalPrice;
    }

    public BigDecimal getPriceDiff() {
        return priceDiff;
    }

    public void setPriceDiff(BigDecimal priceDiff) {
        this.priceDiff = priceDiff;
    }

    public String getMatchStatus() {
        return matchStatus;
    }

    public void setMatchStatus(String matchStatus) {
        this.matchStatus = matchStatus;
    }
}
