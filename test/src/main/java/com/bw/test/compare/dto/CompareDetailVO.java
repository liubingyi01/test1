package com.bw.test.compare.dto;

import java.math.BigDecimal;

/**
 * 对比明细列表行视图对象（设计 05 §5.2.2 返回体 / §6.2 「明确不进入前端的字段」）。
 *
 * <p><b>作用</b>：只上送设计 §6.2 允许的字段，<b>不上送</b>
 * {@code projectId} / {@code jobMatchId} / {@code thresholdValue} / 审计字段。</p>
 *
 * <p><b>两个由后端计算的可编辑性标志（而不是前端自己判断）</b>：</p>
 * <ul>
 *   <li>{@code reasonEditable}：{@code thresholdFlag == OVER_THRESHOLD}（BR-012）。
 *       放在后端算，是为了让「可否编辑」只有一个判定源——
 *       前端若自己判，一旦字典值调整就会出现「按钮可点但保存被拒」的错位。</li>
 *   <li>{@code reasonOnlyArchive}：已有原因但标记已非超阈值，即「原因仅留档」态
 *       （BR-012 / 需求 UC-004 扩展流程）。前端据此把输入框整体置为只读并显示标注。</li>
 * </ul>
 *
 * <p><b>空值语义</b>：定额侧与四维差异的 {@code null} 表示「—」，
 * 与「恰好为 0」严格区分（BR-004）。</p>
 *
 * @author 开发工程师
 */
public class CompareDetailVO {

    /** 主键（行内编辑的隐藏标识）。 */
    private String id;

    /** 明细作业名称。 */
    private String jobName;

    /** 设备单位。 */
    private String deviceUnit;

    /** 定额编码。 */
    private String quotaCode;

    /** 作业人工。 */
    private BigDecimal jobLabor;

    /** 作业材料。 */
    private BigDecimal jobMaterial;

    /** 作业机械。 */
    private BigDecimal jobMachine;

    /** 作业合计。 */
    private BigDecimal jobTotal;

    /** 定额人工；缺失为 {@code null}（前端显示「—」）。 */
    private BigDecimal quotaLabor;

    /** 定额材料；缺失为 {@code null}。 */
    private BigDecimal quotaMaterial;

    /** 定额机械；缺失为 {@code null}。 */
    private BigDecimal quotaMachine;

    /** 定额合计；缺失为 {@code null}。 */
    private BigDecimal quotaTotal;

    /** 人工差异（%）；不可计算为 {@code null}（前端显示「—」）。 */
    private BigDecimal diffLabor;

    /** 材料差异（%）；不可计算为 {@code null}。 */
    private BigDecimal diffMaterial;

    /** 机械差异（%）；不可计算为 {@code null}。 */
    private BigDecimal diffMachine;

    /** 合计差异（%）；不可计算为 {@code null}。 */
    private BigDecimal diffTotal;

    /** 差异标记，字典 {@code SW_DIFF_FLAG}。 */
    private String thresholdFlag;

    /** 命中维度（「、」分隔）。 */
    private String hitDimensions;

    /** 差异原因。 */
    private String diffReason;

    /** 是否可编辑差异原因（= 差异标记为超阈值，BR-012）。 */
    private Boolean reasonEditable;

    /** 是否为「原因仅留档」态（有原因但标记已非超阈值，BR-012）。 */
    private Boolean reasonOnlyArchive;

    /** 最后修改人（tooltip 展示用）。 */
    private String reasonEditor;

    /** 最后修改时间（tooltip 展示用）。 */
    private String reasonEditTime;

    /** 数据标注。 */
    private String dataIssue;

    /** 乐观锁版本（保存原因时回传）。 */
    private Integer version;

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
     * 返回明细作业名称。
     *
     * @return 明细作业名称
     */
    public String getJobName() {
        return jobName;
    }

    /**
     * 设置明细作业名称。
     *
     * @param jobName 明细作业名称
     */
    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    /**
     * 返回设备单位。
     *
     * @return 设备单位
     */
    public String getDeviceUnit() {
        return deviceUnit;
    }

    /**
     * 设置设备单位。
     *
     * @param deviceUnit 设备单位
     */
    public void setDeviceUnit(String deviceUnit) {
        this.deviceUnit = deviceUnit;
    }

    /**
     * 返回定额编码。
     *
     * @return 定额编码
     */
    public String getQuotaCode() {
        return quotaCode;
    }

    /**
     * 设置定额编码。
     *
     * @param quotaCode 定额编码
     */
    public void setQuotaCode(String quotaCode) {
        this.quotaCode = quotaCode;
    }

    /**
     * 返回作业人工。
     *
     * @return 作业人工
     */
    public BigDecimal getJobLabor() {
        return jobLabor;
    }

    /**
     * 设置作业人工。
     *
     * @param jobLabor 作业人工
     */
    public void setJobLabor(BigDecimal jobLabor) {
        this.jobLabor = jobLabor;
    }

    /**
     * 返回作业材料。
     *
     * @return 作业材料
     */
    public BigDecimal getJobMaterial() {
        return jobMaterial;
    }

    /**
     * 设置作业材料。
     *
     * @param jobMaterial 作业材料
     */
    public void setJobMaterial(BigDecimal jobMaterial) {
        this.jobMaterial = jobMaterial;
    }

    /**
     * 返回作业机械。
     *
     * @return 作业机械
     */
    public BigDecimal getJobMachine() {
        return jobMachine;
    }

    /**
     * 设置作业机械。
     *
     * @param jobMachine 作业机械
     */
    public void setJobMachine(BigDecimal jobMachine) {
        this.jobMachine = jobMachine;
    }

    /**
     * 返回作业合计。
     *
     * @return 作业合计
     */
    public BigDecimal getJobTotal() {
        return jobTotal;
    }

    /**
     * 设置作业合计。
     *
     * @param jobTotal 作业合计
     */
    public void setJobTotal(BigDecimal jobTotal) {
        this.jobTotal = jobTotal;
    }

    /**
     * 返回定额人工。
     *
     * @return 定额人工
     */
    public BigDecimal getQuotaLabor() {
        return quotaLabor;
    }

    /**
     * 设置定额人工。
     *
     * @param quotaLabor 定额人工
     */
    public void setQuotaLabor(BigDecimal quotaLabor) {
        this.quotaLabor = quotaLabor;
    }

    /**
     * 返回定额材料。
     *
     * @return 定额材料
     */
    public BigDecimal getQuotaMaterial() {
        return quotaMaterial;
    }

    /**
     * 设置定额材料。
     *
     * @param quotaMaterial 定额材料
     */
    public void setQuotaMaterial(BigDecimal quotaMaterial) {
        this.quotaMaterial = quotaMaterial;
    }

    /**
     * 返回定额机械。
     *
     * @return 定额机械
     */
    public BigDecimal getQuotaMachine() {
        return quotaMachine;
    }

    /**
     * 设置定额机械。
     *
     * @param quotaMachine 定额机械
     */
    public void setQuotaMachine(BigDecimal quotaMachine) {
        this.quotaMachine = quotaMachine;
    }

    /**
     * 返回定额合计。
     *
     * @return 定额合计
     */
    public BigDecimal getQuotaTotal() {
        return quotaTotal;
    }

    /**
     * 设置定额合计。
     *
     * @param quotaTotal 定额合计
     */
    public void setQuotaTotal(BigDecimal quotaTotal) {
        this.quotaTotal = quotaTotal;
    }

    /**
     * 返回人工差异。
     *
     * @return 人工差异（%）
     */
    public BigDecimal getDiffLabor() {
        return diffLabor;
    }

    /**
     * 设置人工差异。
     *
     * @param diffLabor 人工差异（%）
     */
    public void setDiffLabor(BigDecimal diffLabor) {
        this.diffLabor = diffLabor;
    }

    /**
     * 返回材料差异。
     *
     * @return 材料差异（%）
     */
    public BigDecimal getDiffMaterial() {
        return diffMaterial;
    }

    /**
     * 设置材料差异。
     *
     * @param diffMaterial 材料差异（%）
     */
    public void setDiffMaterial(BigDecimal diffMaterial) {
        this.diffMaterial = diffMaterial;
    }

    /**
     * 返回机械差异。
     *
     * @return 机械差异（%）
     */
    public BigDecimal getDiffMachine() {
        return diffMachine;
    }

    /**
     * 设置机械差异。
     *
     * @param diffMachine 机械差异（%）
     */
    public void setDiffMachine(BigDecimal diffMachine) {
        this.diffMachine = diffMachine;
    }

    /**
     * 返回合计差异。
     *
     * @return 合计差异（%）
     */
    public BigDecimal getDiffTotal() {
        return diffTotal;
    }

    /**
     * 设置合计差异。
     *
     * @param diffTotal 合计差异（%）
     */
    public void setDiffTotal(BigDecimal diffTotal) {
        this.diffTotal = diffTotal;
    }

    /**
     * 返回差异标记。
     *
     * @return 差异标记
     */
    public String getThresholdFlag() {
        return thresholdFlag;
    }

    /**
     * 设置差异标记。
     *
     * @param thresholdFlag 差异标记
     */
    public void setThresholdFlag(String thresholdFlag) {
        this.thresholdFlag = thresholdFlag;
    }

    /**
     * 返回命中维度。
     *
     * @return 命中维度（「、」分隔）
     */
    public String getHitDimensions() {
        return hitDimensions;
    }

    /**
     * 设置命中维度。
     *
     * @param hitDimensions 命中维度
     */
    public void setHitDimensions(String hitDimensions) {
        this.hitDimensions = hitDimensions;
    }

    /**
     * 返回差异原因。
     *
     * @return 差异原因
     */
    public String getDiffReason() {
        return diffReason;
    }

    /**
     * 设置差异原因。
     *
     * @param diffReason 差异原因
     */
    public void setDiffReason(String diffReason) {
        this.diffReason = diffReason;
    }

    /**
     * 返回是否可编辑差异原因。
     *
     * @return {@code true} 表示该行可填写差异原因
     */
    public Boolean getReasonEditable() {
        return reasonEditable;
    }

    /**
     * 设置是否可编辑差异原因。
     *
     * @param reasonEditable 是否可编辑
     */
    public void setReasonEditable(Boolean reasonEditable) {
        this.reasonEditable = reasonEditable;
    }

    /**
     * 返回是否为「原因仅留档」态。
     *
     * @return {@code true} 表示有原因但标记已非超阈值
     */
    public Boolean getReasonOnlyArchive() {
        return reasonOnlyArchive;
    }

    /**
     * 设置是否为「原因仅留档」态。
     *
     * @param reasonOnlyArchive 是否仅留档
     */
    public void setReasonOnlyArchive(Boolean reasonOnlyArchive) {
        this.reasonOnlyArchive = reasonOnlyArchive;
    }

    /**
     * 返回最后修改人。
     *
     * @return 最后修改人
     */
    public String getReasonEditor() {
        return reasonEditor;
    }

    /**
     * 设置最后修改人。
     *
     * @param reasonEditor 最后修改人
     */
    public void setReasonEditor(String reasonEditor) {
        this.reasonEditor = reasonEditor;
    }

    /**
     * 返回最后修改时间。
     *
     * @return 最后修改时间
     */
    public String getReasonEditTime() {
        return reasonEditTime;
    }

    /**
     * 设置最后修改时间。
     *
     * @param reasonEditTime 最后修改时间
     */
    public void setReasonEditTime(String reasonEditTime) {
        this.reasonEditTime = reasonEditTime;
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
     * 返回乐观锁版本。
     *
     * @return 乐观锁版本
     */
    public Integer getVersion() {
        return version;
    }

    /**
     * 设置乐观锁版本。
     *
     * @param version 乐观锁版本
     */
    public void setVersion(Integer version) {
        this.version = version;
    }
}
