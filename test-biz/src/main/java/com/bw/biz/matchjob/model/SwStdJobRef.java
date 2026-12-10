package com.bw.biz.matchjob.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 标准作业条目只读映射实体，映射数据库表 {@code t_sw_std_job_ref}（设计 03 §4.2 / §5.3）。
 *
 * <p><b>作用</b>：承载「三库未接入」期间的标准作业条目本地副本，是
 * {@code LocalRefTableProvider} 的唯一数据来源。一行 = 一个标准作业条目，
 * 通过 {@code quota_code} 参与 UC-001 的精确匹配（BR-001），
 * 通过 {@code voltage_level} / {@code device_type} 参与 UC-001 的多候选三级取舍（BR-002）。</p>
 *
 * <p><b>同时承载查询条件</b>：{@code jobCode} 精确、{@code jobName} 模糊、
 * {@code quotaCode} 精确、{@code voltageLevel} / {@code deviceType} 精确，
 * 供 {@code SwStdJobRefController#load} 复用 {@code ExtendController.load} 时直接作为请求体，
 * 因此无需额外的请求 DTO（设计 §5.3「请求侧全部复用 Model，无 Request DTO」）。</p>
 *
 * <p><b>只读约束</b>：本表在业务上只读（三库同步时才写）。本模块<b>不提供</b>新增/修改/删除接口，
 * 表结构预留 {@code syncTime} / {@code sourceLib} 供三库接入后的增量同步使用（设计 §12.2 第 5 项）。</p>
 *
 * <p><b>唯一键</b>：{@code job_code} 唯一（{@code uk_job_code}）；但 {@code quota_code}
 * <b>刻意不建唯一键</b>——同一定额编码可对应多个作业条目，正是 BR-002 的多候选场景。</p>
 *
 * @author 开发工程师
 */
public class SwStdJobRef extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 标准作业条目编码，唯一（{@code uk_job_code}），长度上限 100。 */
    private String jobCode;

    /** 标准作业条目名称，长度上限 500。 */
    private String jobName;

    /** 关联定额编码（BR-001 精确匹配键）；可为空。 */
    private String quotaCode;

    /** 适用电压等级，如 {@code 110kV}（BR-002 一级取舍条件）；可为空。 */
    private String voltageLevel;

    /** 设备类型（BR-002 二级取舍条件）；可为空。 */
    private String deviceType;

    /** 设备/项目单位，长度上限 50。 */
    private String jobUnit;

    /** 人工消耗量基准，精度 6 位小数。 */
    private BigDecimal laborQuota;

    /** 材料消耗量基准，精度 6 位小数。 */
    private BigDecimal materialQuota;

    /** 机械消耗量基准，精度 6 位小数。 */
    private BigDecimal machineQuota;

    /** 合计消耗量基准，精度 6 位小数。 */
    private BigDecimal totalQuota;

    /** 来源库标识：STD_JOB_PRICE / STD_MATERIAL / DEVICE_PRICE；本期样例为 SAMPLE。 */
    private String sourceLib;

    /** 同步时间（三库接入后用于增量同步）。 */
    private Date syncTime;

    /** 创建人（登录名）。 */
    private String creator;

    /** 创建人 ID。 */
    private String creatorUserId;

    /** 创建时间。 */
    private Date createTime;

    /** 更新时间。 */
    private Date updateTime;

    public String getId() {
        return id;
    }

    @Override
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

    public String getSourceLib() {
        return sourceLib;
    }

    public void setSourceLib(String sourceLib) {
        this.sourceLib = sourceLib;
    }

    public Date getSyncTime() {
        return syncTime;
    }

    public void setSyncTime(Date syncTime) {
        this.syncTime = syncTime;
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

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
