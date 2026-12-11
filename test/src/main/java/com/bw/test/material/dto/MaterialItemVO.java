package com.bw.test.material.dto;

import java.math.BigDecimal;

/**
 * 装置性材料明细列表行视图对象（设计 04 §5.2.2 返回体 {@code MaterialItemVO}）。
 *
 * <p><b>作用</b>：材料明细页的列表投影。只承载设计 §6.2 允许上送前端的字段——
 * <b>不含</b> {@code projectId} / {@code sourceRowNo} / {@code priceRefId} / {@code stdUnit} /
 * {@code priceDiffPct} / {@code matchLevel} 与审计字段（设计 §6.2「明确不进入前端的字段」表）。</p>
 *
 * <p><b>空值语义</b>：{@code quantity} / {@code totalPrice} 缺失、
 * {@code matchedName} / {@code stdPrice} / {@code stdTotalPrice} / {@code priceDiff} 未匹配时
 * 为 {@code null}，前端统一渲染为「—」，具体原因读 {@code dataIssue}。</p>
 *
 * @author 开发工程师
 */
public class MaterialItemVO {

    /** 主键。 */
    private String id;

    /** 来源表，字典 {@code SW_QUOTA_SOURCE}。 */
    private String sourceTable;

    /** 编制依据。 */
    private String quotaCode;

    /** 材料名称。 */
    private String materialName;

    /** 单位。 */
    private String unit;

    /** 数量；格式异常或缺失为 {@code null}（「—」）。 */
    private BigDecimal quantity;

    /** 工程单价。 */
    private BigDecimal unitPrice;

    /** 工程合价；缺失为 {@code null}（「—」）。 */
    private BigDecimal totalPrice;

    /** 匹配到的库名称；未匹配为 {@code null}（「—」）。 */
    private String matchedName;

    /** 标准单价；未匹配为 {@code null}。 */
    private BigDecimal stdPrice;

    /** 标准合价；未匹配或数量缺失为 {@code null}。 */
    private BigDecimal stdTotalPrice;

    /** 价差；未匹配或单位不一致为 {@code null}。 */
    private BigDecimal priceDiff;

    /** 匹配状态，字典 {@code SW_MATERIAL_MATCH_STATUS}。 */
    private String matchStatus;

    /** 候选数（>1 时页面在匹配到的库名称旁显示徽标）。 */
    private Integer candidateCount;

    /** 数据标注（承载多列有值 / 合价缺失 / 数量格式异常 / 单位不一致 / 按二级名称匹配 / 数量缺失无法计算）。 */
    private String dataIssue;

    /**
     * 返回主键。
     *
     * @return 主键
     */
    public String getId() {
        return id;
    }

    /**
     * 设置主键。
     *
     * @param id 主键
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 返回来源表。
     *
     * @return 来源表
     */
    public String getSourceTable() {
        return sourceTable;
    }

    /**
     * 设置来源表。
     *
     * @param sourceTable 来源表
     */
    public void setSourceTable(String sourceTable) {
        this.sourceTable = sourceTable;
    }

    /**
     * 返回编制依据。
     *
     * @return 编制依据
     */
    public String getQuotaCode() {
        return quotaCode;
    }

    /**
     * 设置编制依据。
     *
     * @param quotaCode 编制依据
     */
    public void setQuotaCode(String quotaCode) {
        this.quotaCode = quotaCode;
    }

    /**
     * 返回材料名称。
     *
     * @return 材料名称
     */
    public String getMaterialName() {
        return materialName;
    }

    /**
     * 设置材料名称。
     *
     * @param materialName 材料名称
     */
    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    /**
     * 返回单位。
     *
     * @return 单位
     */
    public String getUnit() {
        return unit;
    }

    /**
     * 设置单位。
     *
     * @param unit 单位
     */
    public void setUnit(String unit) {
        this.unit = unit;
    }

    /**
     * 返回数量。
     *
     * @return 数量
     */
    public BigDecimal getQuantity() {
        return quantity;
    }

    /**
     * 设置数量。
     *
     * @param quantity 数量
     */
    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    /**
     * 返回工程单价。
     *
     * @return 工程单价
     */
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    /**
     * 设置工程单价。
     *
     * @param unitPrice 工程单价
     */
    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    /**
     * 返回工程合价。
     *
     * @return 工程合价
     */
    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    /**
     * 设置工程合价。
     *
     * @param totalPrice 工程合价
     */
    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    /**
     * 返回匹配到的库名称。
     *
     * @return 匹配到的库名称
     */
    public String getMatchedName() {
        return matchedName;
    }

    /**
     * 设置匹配到的库名称。
     *
     * @param matchedName 匹配到的库名称
     */
    public void setMatchedName(String matchedName) {
        this.matchedName = matchedName;
    }

    /**
     * 返回标准单价。
     *
     * @return 标准单价
     */
    public BigDecimal getStdPrice() {
        return stdPrice;
    }

    /**
     * 设置标准单价。
     *
     * @param stdPrice 标准单价
     */
    public void setStdPrice(BigDecimal stdPrice) {
        this.stdPrice = stdPrice;
    }

    /**
     * 返回标准合价。
     *
     * @return 标准合价
     */
    public BigDecimal getStdTotalPrice() {
        return stdTotalPrice;
    }

    /**
     * 设置标准合价。
     *
     * @param stdTotalPrice 标准合价
     */
    public void setStdTotalPrice(BigDecimal stdTotalPrice) {
        this.stdTotalPrice = stdTotalPrice;
    }

    /**
     * 返回价差。
     *
     * @return 价差
     */
    public BigDecimal getPriceDiff() {
        return priceDiff;
    }

    /**
     * 设置价差。
     *
     * @param priceDiff 价差
     */
    public void setPriceDiff(BigDecimal priceDiff) {
        this.priceDiff = priceDiff;
    }

    /**
     * 返回匹配状态。
     *
     * @return 匹配状态
     */
    public String getMatchStatus() {
        return matchStatus;
    }

    /**
     * 设置匹配状态。
     *
     * @param matchStatus 匹配状态
     */
    public void setMatchStatus(String matchStatus) {
        this.matchStatus = matchStatus;
    }

    /**
     * 返回候选数。
     *
     * @return 候选数
     */
    public Integer getCandidateCount() {
        return candidateCount;
    }

    /**
     * 设置候选数。
     *
     * @param candidateCount 候选数
     */
    public void setCandidateCount(Integer candidateCount) {
        this.candidateCount = candidateCount;
    }

    /**
     * 返回数据标注。
     *
     * @return 数据标注
     */
    public String getDataIssue() {
        return dataIssue;
    }

    /**
     * 设置数据标注。
     *
     * @param dataIssue 数据标注
     */
    public void setDataIssue(String dataIssue) {
        this.dataIssue = dataIssue;
    }
}
