package com.bw.test.result.dto;

import java.math.BigDecimal;

/**
 * 作业对比汇总表列表行视图对象（设计 06 §5.2.1 {@code POST /result/compare/load.do} 返回体，
 * 字段严格对齐需求 UC-001「作业对比汇总表」列表字段）。
 *
 * <p><b>作用</b>：承载成果页「作业对比汇总表」Tab 的一行对比结论。数据全部来自 05 模块落库的
 * {@code t_sw_compare_detail}，本 VO 只做展示投影——落实 BR-002「<b>只读 05 落库值、不重算不改判</b>」：
 * 查询链路 SELECT 直出落库值，不在本模块重算差异或重判阈值。</p>
 *
 * <p><b>刻意不含的字段（设计 §6.2「明确不进入前端的字段」）</b>：
 * {@code id} / {@code projectId} / {@code thresholdValue} / {@code version} /
 * {@code reasonEditorId} / {@code reasonEditor} / {@code reasonEditTime} /
 * {@code dataIssue} 以及 {@code creator} / {@code creatorUserId} / {@code createTime} /
 * {@code updateTime} 等审计字段。理由：主键与工程 ID 是内部关联（工程 ID 走路由参数）、
 * 阈值快照与乐观锁版本是内部字段、差异原因的编辑入口归 05 册 UC-004——本页对
 * {@code diffReason} 是<b>只读展示</b>，不参与保存，故连 {@code id} 与 {@code version}
 * 都不需要上送；数据标注已合并进各列的「—」与提示，需求 06 列表未设备注列。</p>
 *
 * <p><b>空值语义（前端统一显示「—」，BR-004：不得用 0 代替缺失值）</b>：
 * 定额侧四列（{@code quotaLabor} 等）缺失为 {@code null}；四维度差异
 * （{@code diffLabor} 等）在作业值为 0 或缺失、定额值缺失等不可计算场景为 {@code null}，
 * 与「恰好为 0」严格区分。</p>
 *
 * <p><b>关键边界</b>：差异字段是<b>百分数数值本身</b>（如 {@code 12.34} 表示 12.34%），
 * 两位小数由前端与导出侧格式化，后端不做百分号拼接；{@code thresholdFlag} /
 * {@code hitDimensions} 上送字典编码，由前端经 {@code dicItems} 翻中文。</p>
 *
 * @author 开发工程师
 */
public class ResultCompareVO {

    /** 明细作业名称。 */
    private String jobName;

    /** 设备单位。 */
    private String deviceUnit;

    /** 作业人工。 */
    private BigDecimal jobLabor;

    /** 作业材料。 */
    private BigDecimal jobMaterial;

    /** 作业机械。 */
    private BigDecimal jobMachine;

    /** 作业合计。 */
    private BigDecimal jobTotal;

    /** 定额编码。 */
    private String quotaCode;

    /** 定额人工；缺失为 {@code null}（前端显示「—」）。 */
    private BigDecimal quotaLabor;

    /** 定额材料；缺失为 {@code null}。 */
    private BigDecimal quotaMaterial;

    /** 定额机械；缺失为 {@code null}。 */
    private BigDecimal quotaMachine;

    /** 定额合计；缺失为 {@code null}。 */
    private BigDecimal quotaTotal;

    /** 人工差异(%)，百分数数值本身；不可计算为 {@code null}（前端显示「—」，不得以 0 代替）。 */
    private BigDecimal diffLabor;

    /** 材料差异(%)，百分数数值本身；不可计算为 {@code null}。 */
    private BigDecimal diffMaterial;

    /** 机械差异(%)，百分数数值本身；不可计算为 {@code null}。 */
    private BigDecimal diffMachine;

    /** 合计差异(%)，百分数数值本身；不可计算为 {@code null}。 */
    private BigDecimal diffTotal;

    /** 差异标记，字典 {@code SW_DIFF_FLAG}（NORMAL / OVER_THRESHOLD / INSUFFICIENT），前端翻中文。 */
    private String thresholdFlag;

    /** 命中维度，库中以顿号「、」分隔的多值串，字典 {@code SW_DIFF_DIMENSION}（LABOR / MATERIAL / MACHINE / TOTAL）。 */
    private String hitDimensions;

    /** 差异原因（只读展示；编辑入口归 05 册 UC-004，本页不提供保存能力）。 */
    private String diffReason;

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    public String getDeviceUnit() {
        return deviceUnit;
    }

    public void setDeviceUnit(String deviceUnit) {
        this.deviceUnit = deviceUnit;
    }

    public BigDecimal getJobLabor() {
        return jobLabor;
    }

    public void setJobLabor(BigDecimal jobLabor) {
        this.jobLabor = jobLabor;
    }

    public BigDecimal getJobMaterial() {
        return jobMaterial;
    }

    public void setJobMaterial(BigDecimal jobMaterial) {
        this.jobMaterial = jobMaterial;
    }

    public BigDecimal getJobMachine() {
        return jobMachine;
    }

    public void setJobMachine(BigDecimal jobMachine) {
        this.jobMachine = jobMachine;
    }

    public BigDecimal getJobTotal() {
        return jobTotal;
    }

    public void setJobTotal(BigDecimal jobTotal) {
        this.jobTotal = jobTotal;
    }

    public String getQuotaCode() {
        return quotaCode;
    }

    public void setQuotaCode(String quotaCode) {
        this.quotaCode = quotaCode;
    }

    public BigDecimal getQuotaLabor() {
        return quotaLabor;
    }

    public void setQuotaLabor(BigDecimal quotaLabor) {
        this.quotaLabor = quotaLabor;
    }

    public BigDecimal getQuotaMaterial() {
        return quotaMaterial;
    }

    public void setQuotaMaterial(BigDecimal quotaMaterial) {
        this.quotaMaterial = quotaMaterial;
    }

    public BigDecimal getQuotaMachine() {
        return quotaMachine;
    }

    public void setQuotaMachine(BigDecimal quotaMachine) {
        this.quotaMachine = quotaMachine;
    }

    public BigDecimal getQuotaTotal() {
        return quotaTotal;
    }

    public void setQuotaTotal(BigDecimal quotaTotal) {
        this.quotaTotal = quotaTotal;
    }

    public BigDecimal getDiffLabor() {
        return diffLabor;
    }

    public void setDiffLabor(BigDecimal diffLabor) {
        this.diffLabor = diffLabor;
    }

    public BigDecimal getDiffMaterial() {
        return diffMaterial;
    }

    public void setDiffMaterial(BigDecimal diffMaterial) {
        this.diffMaterial = diffMaterial;
    }

    public BigDecimal getDiffMachine() {
        return diffMachine;
    }

    public void setDiffMachine(BigDecimal diffMachine) {
        this.diffMachine = diffMachine;
    }

    public BigDecimal getDiffTotal() {
        return diffTotal;
    }

    public void setDiffTotal(BigDecimal diffTotal) {
        this.diffTotal = diffTotal;
    }

    public String getThresholdFlag() {
        return thresholdFlag;
    }

    public void setThresholdFlag(String thresholdFlag) {
        this.thresholdFlag = thresholdFlag;
    }

    public String getHitDimensions() {
        return hitDimensions;
    }

    public void setHitDimensions(String hitDimensions) {
        this.hitDimensions = hitDimensions;
    }

    public String getDiffReason() {
        return diffReason;
    }

    public void setDiffReason(String diffReason) {
        this.diffReason = diffReason;
    }
}
