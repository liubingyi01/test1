package com.bw.test.material.dto;

import java.math.BigDecimal;

/**
 * 未匹配材料清单行视图对象（设计 04 §5.2.4 返回体 {@code MaterialUnmatchedVO}）。
 *
 * <p><b>作用</b>：承载 BR-008「未匹配留痕」——未命中价格库的材料行必须进清单并写明原因，
 * <b>不得按经验估价、不得用同类材料价格替代</b>。清单与明细页共享同一批落库数据，
 * 只是投影更窄（页面弹窗只需名称 / 单位 / 数量 / 原因 / 标注）。</p>
 *
 * <p><b>原因文案（逐字对齐设计 §5.2.4）</b>：
 * {@code 三级名称在价格库中无命中} / {@code 数量缺失，无法计算} / {@code 单位不一致}。</p>
 *
 * @author 开发工程师
 */
public class MaterialUnmatchedVO {

    /** 工程侧材料名称。 */
    private String materialName;

    /** 单位。 */
    private String unit;

    /** 数量；缺失为 {@code null}。 */
    private BigDecimal quantity;

    /** 未匹配原因，逐字对齐设计 §5.2.4。 */
    private String reason;

    /** 数据标注原文。 */
    private String dataIssue;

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
     * 返回未匹配原因。
     *
     * @return 未匹配原因
     */
    public String getReason() {
        return reason;
    }

    /**
     * 设置未匹配原因。
     *
     * @param reason 未匹配原因
     */
    public void setReason(String reason) {
        this.reason = reason;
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
