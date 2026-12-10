package com.bw.test.matchjob.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 标准作业条目查看页行视图对象（设计 03 §5.2.7 / §6.2 场景 4，只读核对用）。
 *
 * <p><b>作用</b>：把 {@code t_sw_std_job_ref} 的业务列投影给前端的「标准作业条目查看页」。
 * 与实体分离是为了隐藏 {@code syncTime} / {@code sourceLib} / 审计字段
 * （设计 §6.2 明列这些「不展示」）。</p>
 *
 * <p><b>为什么字段几乎与实体一致却仍单独定义</b>：一是屏蔽内部列，二是本页是
 * <b>纯只读核对</b>用途，不应随实体演进（如三库接入后新增同步字段）自动暴露给前端。</p>
 *
 * @author 开发工程师
 */
public class StdJobVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（前端行标识，不单独成列）。 */
    private String id;

    /** 条目编码。 */
    private String jobCode;

    /** 条目名称。 */
    private String jobName;

    /** 关联定额编码。 */
    private String quotaCode;

    /** 电压等级（宽松输入，非字典）。 */
    private String voltageLevel;

    /** 设备类型（宽松输入，非字典）。 */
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
}
