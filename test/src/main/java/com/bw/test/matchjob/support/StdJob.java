package com.bw.test.matchjob.support;

import java.math.BigDecimal;

/**
 * 标准作业条目值对象（{@code StandardJobProvider} 的统一出参契约，设计 03 §7.1 / §7.2）。
 *
 * <p><b>作用</b>：把「标准作业条目」从具体数据源中抽象出来。业务层只依赖本类与
 * {@link StandardJobProvider}，<b>不知道</b>数据来自本地映射表还是未来的三库直连。
 * 这是本模块对「三库字段口径未定义」风险的核心应对（设计 §3.2 / §14 第 1 项）：
 * 三库口径确认后新增一个 {@code RemoteStdJobProvider} 实现即可切换，业务代码零改动。</p>
 *
 * <p><b>为什么不用 {@code SwStdJobRef} 直接传递</b>：Model 绑定数据库列（含审计字段、
 * {@code syncTime} 等内部元数据）。若业务层直接消费 Model，则换数据源时新实现必须
 * 伪造这些列才能满足既有调用方，抽象就失效了。本 VO 只保留匹配真正需要的业务属性。</p>
 *
 * <p><b>字段边界</b>：{@code id} 用于回写 {@code t_sw_job_match.job_id} 与候选 ID 列表；
 * 四维基准为 {@code null} 表示该条目未提供基准（前端显示「—」，05 模块按不可计算处理）。</p>
 *
 * @author 开发工程师
 */
public class StdJob {

    /** 标准作业条目 ID（{@code t_sw_std_job_ref.id}，供候选与回写使用）。 */
    private String id;

    /** 标准作业条目编码。 */
    private String jobCode;

    /** 标准作业条目名称。 */
    private String jobName;

    /** 关联定额编码（BR-001 匹配键）。 */
    private String quotaCode;

    /** 适用电压等级（BR-002 一级取舍条件）；为空表示不可判。 */
    private String voltageLevel;

    /** 设备类型（BR-002 二级取舍条件）。 */
    private String deviceType;

    /** 设备/项目单位。 */
    private String jobUnit;

    /** 人工消耗量基准。 */
    private BigDecimal laborQuota;

    /** 材料消耗量基准。 */
    private BigDecimal materialQuota;

    /** 机械消耗量基准。 */
    private BigDecimal machineQuota;

    /** 合计消耗量基准。 */
    private BigDecimal totalQuota;

    /** 同长度关键字的排序号（BR-005 同长度时比较，越小越优先）。 */
    private Integer priority;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getJobCode() {
        return jobCode;
    }

    public void setJobCode(String jobCode) {
        this.jobCode = jobCode;
    }

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    public String getQuotaCode() {
        return quotaCode;
    }

    public void setQuotaCode(String quotaCode) {
        this.quotaCode = quotaCode;
    }

    public String getVoltageLevel() {
        return voltageLevel;
    }

    public void setVoltageLevel(String voltageLevel) {
        this.voltageLevel = voltageLevel;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public String getJobUnit() {
        return jobUnit;
    }

    public void setJobUnit(String jobUnit) {
        this.jobUnit = jobUnit;
    }

    public BigDecimal getLaborQuota() {
        return laborQuota;
    }

    public void setLaborQuota(BigDecimal laborQuota) {
        this.laborQuota = laborQuota;
    }

    public BigDecimal getMaterialQuota() {
        return materialQuota;
    }

    public void setMaterialQuota(BigDecimal materialQuota) {
        this.materialQuota = materialQuota;
    }

    public BigDecimal getMachineQuota() {
        return machineQuota;
    }

    public void setMachineQuota(BigDecimal machineQuota) {
        this.machineQuota = machineQuota;
    }

    public BigDecimal getTotalQuota() {
        return totalQuota;
    }

    public void setTotalQuota(BigDecimal totalQuota) {
        this.totalQuota = totalQuota;
    }

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer priority) {
        this.priority = priority;
    }
}
