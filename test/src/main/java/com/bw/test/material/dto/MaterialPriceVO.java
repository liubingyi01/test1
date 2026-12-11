package com.bw.test.material.dto;

import java.math.BigDecimal;

/**
 * 价格库查询页行视图对象（设计 04 §5.2.7 返回体 {@code MaterialPriceVO}）。
 *
 * <p><b>作用</b>：只读价格库页的列表投影，字段与 {@code t_sw_material_price_ref} 的业务列一致
 * （设计 §5.2.7「字段同 {@code t_sw_material_price_ref} 业务列」）。</p>
 *
 * <p><b>不进入前端</b>：{@code materialCode} / {@code sourceLib} / {@code syncTime} /
 * {@code priceType} 属内部元数据，按设计 §6.2 不展示，故本 VO <b>不含</b>这四项。</p>
 *
 * @author 开发工程师
 */
public class MaterialPriceVO {

    /** 主键。 */
    private String id;

    /** 大类。 */
    private String categoryL1;

    /** 小类。 */
    private String categoryL2;

    /** 规格型号。 */
    private String specModel;

    /** 材料全称。 */
    private String materialName;

    /** 单位。 */
    private String unit;

    /** 标准单价。 */
    private BigDecimal stdPrice;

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
     * 返回大类。
     *
     * @return 大类
     */
    public String getCategoryL1() {
        return categoryL1;
    }

    /**
     * 设置大类。
     *
     * @param categoryL1 大类
     */
    public void setCategoryL1(String categoryL1) {
        this.categoryL1 = categoryL1;
    }

    /**
     * 返回小类。
     *
     * @return 小类
     */
    public String getCategoryL2() {
        return categoryL2;
    }

    /**
     * 设置小类。
     *
     * @param categoryL2 小类
     */
    public void setCategoryL2(String categoryL2) {
        this.categoryL2 = categoryL2;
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
     * 返回材料全称。
     *
     * @return 材料全称
     */
    public String getMaterialName() {
        return materialName;
    }

    /**
     * 设置材料全称。
     *
     * @param materialName 材料全称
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
}
