package com.bw.test.matchjob.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 候选作业条目视图对象（设计 03 §5.2.5「返回」表 / §6.1 场景 3 候选弹窗）。
 *
 * <p><b>作用</b>：展示同一来源条目命中的全部候选，让用户看清 BR-002 三级取舍
 * 究竟在哪些条之间做选择、最终选了哪条。</p>
 *
 * <p><b>{@code selected} 的语义</b>：{@code true} 表示这是最终选中的一条。
 * 前端据此高亮，并说明「其余候选因电压等级/设备类型/名称相似度较低或 priority 靠后被排除」。</p>
 *
 * @author 开发工程师
 */
public class CandidateVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 候选作业条目 ID。 */
    private String jobId;

    /** 候选作业条目编码。 */
    private String jobCode;

    /** 候选作业条目名称。 */
    private String jobName;

    /** 适用电压等级（BR-002 一级取舍依据展示）。 */
    private String voltageLevel;

    /** 设备类型（BR-002 二级取舍依据展示）。 */
    private String deviceType;

    /** 人工消耗量基准。 */
    private BigDecimal laborQuota;

    /** 材料消耗量基准。 */
    private BigDecimal materialQuota;

    /** 机械消耗量基准。 */
    private BigDecimal machineQuota;

    /** 合计消耗量基准。 */
    private BigDecimal totalQuota;

    /** 是否为最终选中的一条。 */
    private boolean selected;

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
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

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}
