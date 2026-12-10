package com.bw.biz.material.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 装置性材料明细与匹配结果实体，映射数据库表 {@code t_sw_material_item}
 * （设计 04 §4.2 {@code t_sw_material_item} 逐列 / §5.3）。
 *
 * <p><b>作用</b>：承载 UC-001「识别装置性材料行」与 UC-002「匹配材料标准价格」的
 * 全部产出——前半段列（{@code sourceTable} ~ {@code totalPrice}）来自 02 模块已解析的
 * 表三甲 / 表三乙原始行，后半段列（{@code matchedName} ~ {@code dataIssue}）是本模块
 * 匹配结果。既是落库实体，也直接承载材料明细列表的查询条件，因此复用
 * {@code ExtendController.load} 时无需额外的请求 DTO（设计 §5.3）。</p>
 *
 * <p><b>幂等约束</b>：本表<b>不设业务唯一键</b>——同一 {@code materialName} 在同一工程内
 * 可多行（如不同编制依据），重复执行的幂等靠「按 {@code projectId} 先删后插 + 同一事务」
 * 保证（设计 §3.3 ①）。</p>
 *
 * <p><b>空值语义（前端统一显示「—」）</b>：{@code quantity} / {@code totalPrice} 缺失、
 * {@code stdPrice} / {@code stdTotalPrice} / {@code priceDiff} 未匹配、{@code matchedName}
 * 未匹配时一律置 {@code null}，并在 {@code dataIssue} 写明原因（BR-004 / BR-006 / BR-008）。</p>
 *
 * <p><b>价差百分比</b>：{@code priceDiffPct} 仅供 05/06 模块内部与导出使用，
 * 前端列表按设计 §6.2 不展示。</p>
 *
 * @author 开发工程师
 */
public class SwMaterialItem extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 所属工程 ID，对应 {@code t_sw_project.id}。 */
    private String projectId;

    /** 来源表，字典 {@code SW_QUOTA_SOURCE}：TABLE_3A-表三甲 / TABLE_3B-表三乙（与 02 共用）。 */
    private String sourceTable;

    /** 来源表行号（Excel 行号，从 1 开始，便于人工在源表中对照）。 */
    private Integer sourceRowNo;

    /** 编制依据（定额编码）。 */
    private String quotaCode;

    /** 项目名称（材料名称），长度上限 500。 */
    private String materialName;

    /** 单位，长度上限 50。 */
    private String unit;

    /** 数量，精度 6 位小数；解析失败或缺失为 {@code null}。 */
    private BigDecimal quantity;

    /** 工程单价（按 BR-003 的优先级取数）。 */
    private BigDecimal unitPrice;

    /** 工程合价（按 BR-004 取数，**不补算**）；缺失为 {@code null}。 */
    private BigDecimal totalPrice;

    /** 匹配到的库名称（大类+小类+规格型号）；未匹配为 {@code null}。 */
    private String matchedName;

    /** 库中单位，用于 BR-006 单位一致性校验。 */
    private String stdUnit;

    /** 标准单价；未匹配为 {@code null}。 */
    private BigDecimal stdPrice;

    /** 标准合价 = 标准单价 × 工程数量；未匹配或数量缺失为 {@code null}。 */
    private BigDecimal stdTotalPrice;

    /** 价差 = 工程合价 - 标准合价；未匹配或单位不一致为 {@code null}。 */
    private BigDecimal priceDiff;

    /** 价差百分比 =（工程合价-标准合价）/ 工程合价 × 100；工程合价为 0 时为 {@code null}。 */
    private BigDecimal priceDiffPct;

    /** 匹配到的价格库记录 ID，回溯匹配源。 */
    private String priceRefId;

    /** 匹配状态，字典 {@code SW_MATERIAL_MATCH_STATUS}：MATCHED-已匹配 / UNMATCHED-未匹配。 */
    private String matchStatus;

    /** 匹配级别，字典 {@code SW_MATCH_LEVEL}：L3-三级 / L2-二级降级 / NONE-未匹配。 */
    private String matchLevel;

    /** 候选条数（>1 表示价格库中存在多条候选）。 */
    private Integer candidateCount;

    /** 数据标注：多列有值 / 合价缺失 / 数量格式异常 / 单位不一致 / 按二级名称匹配 / 数量缺失无法计算 / 存在多条候选。 */
    private String dataIssue;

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
     * 返回所属工程 ID。
     *
     * @return 工程 ID
     */
    public String getProjectId() {
        return projectId;
    }

    /**
     * 设置所属工程 ID。
     *
     * @param projectId 工程 ID
     */
    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    /**
     * 返回来源表（字典 {@code SW_QUOTA_SOURCE}）。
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
     * 返回来源表行号。
     *
     * @return 来源表行号
     */
    public Integer getSourceRowNo() {
        return sourceRowNo;
    }

    /**
     * 设置来源表行号。
     *
     * @param sourceRowNo 来源表行号
     */
    public void setSourceRowNo(Integer sourceRowNo) {
        this.sourceRowNo = sourceRowNo;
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
     * 返回库中单位。
     *
     * @return 库中单位
     */
    public String getStdUnit() {
        return stdUnit;
    }

    /**
     * 设置库中单位。
     *
     * @param stdUnit 库中单位
     */
    public void setStdUnit(String stdUnit) {
        this.stdUnit = stdUnit;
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
     * 返回价差百分比。
     *
     * @return 价差百分比
     */
    public BigDecimal getPriceDiffPct() {
        return priceDiffPct;
    }

    /**
     * 设置价差百分比。
     *
     * @param priceDiffPct 价差百分比
     */
    public void setPriceDiffPct(BigDecimal priceDiffPct) {
        this.priceDiffPct = priceDiffPct;
    }

    /**
     * 返回匹配到的价格库记录 ID。
     *
     * @return 价格库记录 ID
     */
    public String getPriceRefId() {
        return priceRefId;
    }

    /**
     * 设置匹配到的价格库记录 ID。
     *
     * @param priceRefId 价格库记录 ID
     */
    public void setPriceRefId(String priceRefId) {
        this.priceRefId = priceRefId;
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
     * 返回匹配级别。
     *
     * @return 匹配级别
     */
    public String getMatchLevel() {
        return matchLevel;
    }

    /**
     * 设置匹配级别。
     *
     * @param matchLevel 匹配级别
     */
    public void setMatchLevel(String matchLevel) {
        this.matchLevel = matchLevel;
    }

    /**
     * 返回候选条数。
     *
     * @return 候选条数
     */
    public Integer getCandidateCount() {
        return candidateCount;
    }

    /**
     * 设置候选条数。
     *
     * @param candidateCount 候选条数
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
