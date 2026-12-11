package com.bw.biz.submission.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

/**
 * 送审资料导入批次实体，映射数据库表 {@code t_sw_import_batch}。
 *
 * <p><b>作用</b>：承载一次导入操作（批量导入 / 单工程导入）的批次主信息与汇总计数。
 * 批次是导入的幂等单元——{@code batch_no} 上有唯一索引 {@code uk_batch_no}，
 * 同一批次重复提交时以唯一键冲突返回既有批次（设计 §3.3「并发与幂等」⑤）。</p>
 *
 * <p><b>输入输出语义</b>：本类既是落库实体，也是进度查询 / 批次明细查询的数据来源；
 * {@code totalProjects} / {@code successProjects} / {@code excludedFiles} /
 * {@code unrecognizedFiles} 为解析过程中的累加计数，由异步任务每完成一个工程更新一次。</p>
 *
 * <p><b>关键边界</b>：{@code status} 取值受字典 {@code SW_BATCH_STATUS} 约束
 * （RUNNING / SUCCESS / PARTIAL / FAILED），本类不校验取值合法性，由业务层保证。</p>
 *
 * @author 开发工程师
 */
public class SwImportBatch extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 批次号，幂等键，格式 {@code yyyyMMddHHmmss} + 6 位随机数，全局唯一。 */
    private String batchNo;

    /** 导入类型，字典 {@code SW_IMPORT_TYPE}：BATCH-批量导入 / SINGLE-单工程导入。 */
    private String importType;

    /** 导入说明，需求表单字段，长度上限 100。 */
    private String remark;

    /** 识别出的工程数。 */
    private Integer totalProjects;

    /** 成功建立的工程数。 */
    private Integer successProjects;

    /** 被造价文件择一规则排除的文件数。 */
    private Integer excludedFiles;

    /** 未识别出类型的文件数。 */
    private Integer unrecognizedFiles;

    /** 批次状态，字典 {@code SW_BATCH_STATUS}。 */
    private String status;

    /** 整批失败原因，仅 {@code status=FAILED} 时有值。 */
    private String errorMsg;

    /** 批次开始时间。 */
    private java.util.Date startTime;

    /** 批次结束时间。 */
    private java.util.Date endTime;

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

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public String getImportType() {
        return importType;
    }

    public void setImportType(String importType) {
        this.importType = importType;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getTotalProjects() {
        return totalProjects;
    }

    public void setTotalProjects(Integer totalProjects) {
        this.totalProjects = totalProjects;
    }

    public Integer getSuccessProjects() {
        return successProjects;
    }

    public void setSuccessProjects(Integer successProjects) {
        this.successProjects = successProjects;
    }

    public Integer getExcludedFiles() {
        return excludedFiles;
    }

    public void setExcludedFiles(Integer excludedFiles) {
        this.excludedFiles = excludedFiles;
    }

    public Integer getUnrecognizedFiles() {
        return unrecognizedFiles;
    }

    public void setUnrecognizedFiles(Integer unrecognizedFiles) {
        this.unrecognizedFiles = unrecognizedFiles;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public java.util.Date getStartTime() {
        return startTime;
    }

    public void setStartTime(java.util.Date startTime) {
        this.startTime = startTime;
    }

    public java.util.Date getEndTime() {
        return endTime;
    }

    public void setEndTime(java.util.Date endTime) {
        this.endTime = endTime;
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
