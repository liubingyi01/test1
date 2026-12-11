package com.bw.test.material.dto;

import java.math.BigDecimal;

/**
 * 材料候选行视图对象（设计 04 §5.2.6 返回体 {@code MaterialCandidateVO}）。
 *
 * <p><b>作用</b>：承载「材料候选弹窗」的一行候选价格库记录。UC-002 扩展流程要求
 * 「同名材料在库中有多条不同规格时，取规格型号完全一致者，仍不唯一取第一条」，
 * 本 VO 让人工能看到被舍弃的其它候选，从而复核自动裁决是否符合预期。</p>
 *
 * <p><b>边界</b>：{@code selected} 标识该候选项是否即最终选中的那条
 * （比对 {@code t_sw_material_item.price_ref_id}），仅一条为 {@code true}。</p>
 *
 * @author 开发工程师
 */
public class MaterialCandidateVO {

    /** 价格库记录 ID。 */
    private String priceRefId;

    /** 材料编码。 */
    private String materialCode;

    /** 候选名称（大类+小类+规格型号展示串）。 */
    private String matchedName;

    /** 规格型号。 */
    private String specModel;

    /** 单位。 */
    private String unit;

    /** 标准单价。 */
    private BigDecimal stdPrice;

    /** 是否最终选中。 */
    private boolean selected;

    /**
     * 返回价格库记录 ID。
     *
     * @return 价格库记录 ID
     */
    public String getPriceRefId() {
        return priceRefId;
    }

    /**
     * 设置价格库记录 ID。
     *
     * @param priceRefId 价格库记录 ID
     */
    public void setPriceRefId(String priceRefId) {
        this.priceRefId = priceRefId;
    }

    /**
     * 返回材料编码。
     *
     * @return 材料编码
     */
    public String getMaterialCode() {
        return materialCode;
    }

    /**
     * 设置材料编码。
     *
     * @param materialCode 材料编码
     */
    public void setMaterialCode(String materialCode) {
        this.materialCode = materialCode;
    }

    /**
     * 返回候选名称。
     *
     * @return 候选名称
     */
    public String getMatchedName() {
        return matchedName;
    }

    /**
     * 设置候选名称。
     *
     * @param matchedName 候选名称
     */
    public void setMatchedName(String matchedName) {
        this.matchedName = matchedName;
    }

    /**
     * 返回规格型号。
     *
     * @return 规格型号
     */
    public String getSpecModel() {
        return specModel;
    }

    /**
     * 设置规格型号。
     *
     * @param specModel 规格型号
     */
    public void setSpecModel(String specModel) {
        this.specModel = specModel;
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
     * 返回是否最终选中。
     *
     * @return {@code true} 表示该候选即最终选中项
     */
    public boolean isSelected() {
        return selected;
    }

    /**
     * 设置是否最终选中。
     *
     * @param selected 是否最终选中
     */
    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}
