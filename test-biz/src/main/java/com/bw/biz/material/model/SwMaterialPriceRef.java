package com.bw.biz.material.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 设备材料价格库只读映射实体，映射数据库表 {@code t_sw_material_price_ref}
 * （设计 04 §4.2 {@code t_sw_material_price_ref} 逐列 / §5.3）。
 *
 * <p><b>作用</b>：在设备材料价格库 / 标准作业装置性材料库两个真实库接入前，
 * 作为它们的**本地只读载体**。业务层通过 {@code MaterialPriceProvider} 接口访问，
 * 本实体只承载数据，不含匹配算法（算法在 {@code ThreeLevelFuzzyMatcher}）。</p>
 *
 * <p><b>只读约束（BR-009）</b>：本系统不向两库写入。本表仅由 {@code 03-init-data.sql}
 * 装载样例数据、后续由两库同步任务写入；本模块的业务链路<b>只读不写</b>。</p>
 *
 * <p><b>展示串口径</b>：{@code materialName} 是 {@code categoryL1 + categoryL2 + specModel}
 * 的展示串（设计 §4.2 该列注释），冗余存储以便单列检索；匹配时按三级分别判断，
 * 不直接对展示串做整串等值比较。</p>
 *
 * <p><b>唯一性</b>：{@code materialCode} 有唯一索引 {@code uk_material_code}，
 * 是价格库侧的业务主键。</p>
 *
 * @author 开发工程师
 */
public class SwMaterialPriceRef extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 材料编码（价格库业务主键，唯一索引 {@code uk_material_code}）。 */
    private String materialCode;

    /** 大类（BR-005 三级匹配的第一级）。 */
    private String categoryL1;

    /** 小类（BR-005 三级匹配的第二级）。 */
    private String categoryL2;

    /** 规格型号（BR-005 三级匹配的第三级）。 */
    private String specModel;

    /** 材料全称（大类+小类+规格型号的展示串），长度上限 500，非空。 */
    private String materialName;

    /** 计量单位，用于 BR-006 单位一致性校验。 */
    private String unit;

    /** 标准单价，精度 4 位小数。 */
    private BigDecimal stdPrice;

    /** 价格口径，字典 {@code SW_PRICE_TYPE}：TAX_IN-含税 / TAX_EX-不含税。 */
    private String priceType;

    /** 来源库标识：DEVICE_PRICE-设备材料价格库 / STD_MATERIAL-标准作业装置性材料库。 */
    private String sourceLib;

    /** 同步时间（两库接入后增量同步用）。 */
    private Date syncTime;

    /** 创建人（登录名）。 */
    private String creator;

    /** 创建人 ID。 */
    private String creatorUserId;

    /** 创建时间。 */
    private Date createTime;

    /** 更新时间。 */
    private Date updateTime;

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
    @Override
    public void setId(String id) {
        this.id = id;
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
     * 返回材料全称展示串。
     *
     * @return 材料全称
     */
    public String getMaterialName() {
        return materialName;
    }

    /**
     * 设置材料全称展示串。
     *
     * @param materialName 材料全称
     */
    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    /**
     * 返回计量单位。
     *
     * @return 单位
     */
    public String getUnit() {
        return unit;
    }

    /**
     * 设置计量单位。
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
     * 返回价格口径（字典 {@code SW_PRICE_TYPE}）。
     *
     * @return 价格口径
     */
    public String getPriceType() {
        return priceType;
    }

    /**
     * 设置价格口径。
     *
     * @param priceType 价格口径
     */
    public void setPriceType(String priceType) {
        this.priceType = priceType;
    }

    /**
     * 返回来源库标识。
     *
     * @return 来源库标识
     */
    public String getSourceLib() {
        return sourceLib;
    }

    /**
     * 设置来源库标识。
     *
     * @param sourceLib 来源库标识
     */
    public void setSourceLib(String sourceLib) {
        this.sourceLib = sourceLib;
    }

    /**
     * 返回同步时间。
     *
     * @return 同步时间
     */
    public Date getSyncTime() {
        return syncTime;
    }

    /**
     * 设置同步时间。
     *
     * @param syncTime 同步时间
     */
    public void setSyncTime(Date syncTime) {
        this.syncTime = syncTime;
    }

    /**
     * 返回创建人。
     *
     * @return 创建人
     */
    public String getCreator() {
        return creator;
    }

    /**
     * 设置创建人。
     *
     * @param creator 创建人
     */
    public void setCreator(String creator) {
        this.creator = creator;
    }

    /**
     * 返回创建人 ID。
     *
     * @return 创建人 ID
     */
    public String getCreatorUserId() {
        return creatorUserId;
    }

    /**
     * 设置创建人 ID。
     *
     * @param creatorUserId 创建人 ID
     */
    public void setCreatorUserId(String creatorUserId) {
        this.creatorUserId = creatorUserId;
    }

    /**
     * 返回创建时间。
     *
     * @return 创建时间
     */
    public Date getCreateTime() {
        return createTime;
    }

    /**
     * 设置创建时间。
     *
     * @param createTime 创建时间
     */
    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    /**
     * 返回更新时间。
     *
     * @return 更新时间
     */
    public Date getUpdateTime() {
        return updateTime;
    }

    /**
     * 设置更新时间。
     *
     * @param updateTime 更新时间
     */
    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
