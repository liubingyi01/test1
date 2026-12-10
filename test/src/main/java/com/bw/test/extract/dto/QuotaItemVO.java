package com.bw.test.extract.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 定额条目列表行视图对象（设计 02 §5.2.2 / §6.2 场景 1 定额条目页签）。
 *
 * <p><b>作用</b>：只承载列表需要的 9 个展示列。与实体 {@code SwQuotaItem} 分离，因为
 * {@code projectId} / {@code materialFee} / {@code totalFee} / {@code repairUnitPrice} /
 * 审计字段<b>不上送前端</b>（设计 §6.2「明确不进入前端的字段」）。</p>
 *
 * <p><b>空值语义</b>：{@code quantity} / {@code repairFee} / {@code laborFee} /
 * {@code machineFee} 在数值解析失败或源表为空时为 {@code null}，前端显示「—」。</p>
 *
 * @author 开发工程师
 */
public class QuotaItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（前端行标识，不单独成列）。 */
    private String id;

    /** 来源表，字典 {@code SW_QUOTA_SOURCE}：TABLE_3A / TABLE_3B。 */
    private String sourceTable;

    /** 编制依据（定额编码）；未取到为 {@code null}。 */
    private String quotaCode;

    /** 项目名称。 */
    private String itemName;

    /** 单位。 */
    private String unit;

    /** 数量，异常时为 {@code null}。 */
    private BigDecimal quantity;

    /** 合价-费用金额。 */
    private BigDecimal repairFee;

    /** 人工，无则为 {@code null}。 */
    private BigDecimal laborFee;

    /** 机械，无则为 {@code null}。 */
    private BigDecimal machineFee;

    /** 备注（承载「数值格式异常」等标注）。 */
    private String dataIssue;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSourceTable() {
        return sourceTable;
    }

    public void setSourceTable(String sourceTable) {
        this.sourceTable = sourceTable;
    }

    public String getQuotaCode() {
        return quotaCode;
    }

    public void setQuotaCode(String quotaCode) {
        this.quotaCode = quotaCode;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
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

    public BigDecimal getRepairFee() {
        return repairFee;
    }

    public void setRepairFee(BigDecimal repairFee) {
        this.repairFee = repairFee;
    }

    public BigDecimal getLaborFee() {
        return laborFee;
    }

    public void setLaborFee(BigDecimal laborFee) {
        this.laborFee = laborFee;
    }

    public BigDecimal getMachineFee() {
        return machineFee;
    }

    public void setMachineFee(BigDecimal machineFee) {
        this.machineFee = machineFee;
    }

    public String getDataIssue() {
        return dataIssue;
    }

    public void setDataIssue(String dataIssue) {
        this.dataIssue = dataIssue;
    }
}
