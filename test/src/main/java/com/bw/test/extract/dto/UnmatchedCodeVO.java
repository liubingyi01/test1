package com.bw.test.extract.dto;

import java.io.Serializable;

/**
 * 「未取到定额编码」清单行视图对象（设计 02 §5.2.4 / §6.2 场景 2 弹窗）。
 *
 * <p><b>作用</b>：承载弹窗的 4 个展示列（行号 / 来源表 / 项目名称 / 原因）。
 * 该清单来自 {@code t_sw_quota_item} 中 {@code quota_code IS NULL} 的行
 * （设计 §5.2.4 实现要点：排除行也落库，用 {@code data_issue} 标注原因）。</p>
 *
 * <p><b>原因取值</b>：{@code 汇总行}（命中小计/合计/总计）、{@code 无定额编码}
 * （有名称但编码为空）。BR-004「汇总行严格排除、不静默丢弃」由此清单承载。</p>
 *
 * @author 开发工程师
 */
public class UnmatchedCodeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 原表行号。 */
    private Integer rowNo;

    /** 来源表，字典 {@code SW_QUOTA_SOURCE}。 */
    private String sourceTable;

    /** 项目名称（有名称无编码的行）。 */
    private String itemName;

    /** 单位，可能为空。 */
    private String unit;

    /** 数量，可能为空（数值格式异常时为 {@code null}）。 */
    private java.math.BigDecimal quantity;

    /** 原因：无定额编码 / 汇总行。 */
    private String reason;

    public Integer getRowNo() {
        return rowNo;
    }

    public void setRowNo(Integer rowNo) {
        this.rowNo = rowNo;
    }

    public String getSourceTable() {
        return sourceTable;
    }

    public void setSourceTable(String sourceTable) {
        this.sourceTable = sourceTable;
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

    public java.math.BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(java.math.BigDecimal quantity) {
        this.quantity = quantity;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
