package com.bw.biz.extract.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

import java.math.BigDecimal;

/**
 * 工程造价定额条目实体，映射数据库表 {@code t_sw_quota_item}（设计 02 §4.2 / §5.3）。
 *
 * <p><b>作用</b>：承载 UC-001 从估（概、结）算书「表三甲 / 表三乙」逐行提取的结果，
 * 一行一条定额条目。既是落库实体，也直接承载定额条目列表的查询条件
 * （{@code projectId} / {@code sourceTable} / {@code quotaCode} / {@code itemName} / {@code rowNo}），
 * 因此复用 {@code ExtendController.load} 时无需额外的请求 DTO。</p>
 *
 * <p><b>「未取到定额编码」行的承载方式</b>：按设计 §5.2.4 的实现要点，被排除的汇总行
 * 与无编码行<b>也落本表</b>——{@code quotaCode} 为 {@code null}，{@code dataIssue} 标注
 * {@code 汇总行} 或 {@code 无定额编码}，查询时按 {@code quotaCode IS NULL} 过滤即可得到
 * 未取到清单。这样无需为清单单开一张表，代价是表可能偏大（设计 §12.1 风险 6）。</p>
 *
 * <p><b>幂等约束</b>：本表<b>不设唯一键</b>——BR-003 要求同一 {@code quotaCode} 可多行并存；
 * 重复提取的幂等靠「按 {@code projectId} 先删后插 + 同一事务」保证（设计 §3.3 ①）。</p>
 *
 * <p><b>边界</b>：{@code quantity} / {@code repairFee} / 各分项费用在数值解析失败时置
 * {@code null} 且行保留（{@code dataIssue=数值格式异常}），前端显示「—」；
 * {@code repairUnitPrice} 仅表三乙有值，且<b>不参与</b> 05 模块的成本对比合计。</p>
 *
 * @author 开发工程师
 */
public class SwQuotaItem extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 所属工程 ID，对应 {@code t_sw_project.id}。 */
    private String projectId;

    /** 来源表，字典 {@code SW_QUOTA_SOURCE}：TABLE_3A-表三甲 / TABLE_3B-表三乙。 */
    private String sourceTable;

    /** 定额编码（编制依据）；未取到或汇总行为 {@code null}。 */
    private String quotaCode;

    /** 项目名称，长度上限 500。 */
    private String itemName;

    /** 单位，长度上限 50。 */
    private String unit;

    /** 数量，精度 6 位小数以容纳工程量小数；解析失败为 {@code null}。 */
    private BigDecimal quantity;

    /** 合价-检修费-费用金额（需求列表字段「合价-费用金额」）。 */
    private BigDecimal repairFee;

    /** 人工（合价分项）。 */
    private BigDecimal laborFee;

    /** 材料（合价分项），供 05 对比模块内部使用，不上送前端。 */
    private BigDecimal materialFee;

    /** 机械（合价分项）。 */
    private BigDecimal machineFee;

    /** 合计（合价分项），供 05 对比模块内部使用，不上送前端。 */
    private BigDecimal totalFee;

    /** 修缮单价（仅表三乙有值，参考展示，不参与成本对比合计）。 */
    private BigDecimal repairUnitPrice;

    /** 原表行号（可追溯，仅在「未取到清单」弹窗展示）。 */
    private Integer rowNo;

    /** 数据异常标注：数值格式异常 / 汇总行 / 无定额编码 / 编码已规范化 等。 */
    private String dataIssue;

    /** 创建人（登录名）。 */
    private String creator;

    /** 创建人 ID。 */
    private String creatorUserId;

    /** 创建时间。 */
    private java.util.Date createTime;

    /** 更新时间。 */
    private java.util.Date updateTime;

    public String getId() {
        return id;
    }

    @Override
    public void setId(String id) {
        this.id = id;
    }

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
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

    public BigDecimal getMaterialFee() {
        return materialFee;
    }

    public void setMaterialFee(BigDecimal materialFee) {
        this.materialFee = materialFee;
    }

    public BigDecimal getMachineFee() {
        return machineFee;
    }

    public void setMachineFee(BigDecimal machineFee) {
        this.machineFee = machineFee;
    }

    public BigDecimal getTotalFee() {
        return totalFee;
    }

    public void setTotalFee(BigDecimal totalFee) {
        this.totalFee = totalFee;
    }

    public BigDecimal getRepairUnitPrice() {
        return repairUnitPrice;
    }

    public void setRepairUnitPrice(BigDecimal repairUnitPrice) {
        this.repairUnitPrice = repairUnitPrice;
    }

    public Integer getRowNo() {
        return rowNo;
    }

    public void setRowNo(Integer rowNo) {
        this.rowNo = rowNo;
    }

    public String getDataIssue() {
        return dataIssue;
    }

    public void setDataIssue(String dataIssue) {
        this.dataIssue = dataIssue;
    }

    public String getCreator() {
        return creator;
    }

    public void setCreator(String creator) {
        this.creator = creator;
    }

    public String getCreatorUserId() {
        return creatorUserId;
    }

    public void setCreatorUserId(String creatorUserId) {
        this.creatorUserId = creatorUserId;
    }

    public java.util.Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(java.util.Date createTime) {
        this.createTime = createTime;
    }

    public java.util.Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(java.util.Date updateTime) {
        this.updateTime = updateTime;
    }
}
