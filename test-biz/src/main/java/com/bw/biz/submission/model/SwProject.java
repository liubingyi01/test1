package com.bw.biz.submission.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

/**
 * 送审工程实体，映射数据库表 {@code t_sw_project}。
 *
 * <p><b>作用</b>：承载一个「最小层级文件夹」聚合出的工程。既是落库实体，
 * 也直接承载工程列表的查询条件（{@code projectName} / {@code voltageLevel} /
 * {@code costFileType} / {@code processStatus} / {@code batchNo}），
 * 因此复用 {@code ExtendController.load} 时无需额外的请求 DTO。</p>
 *
 * <p><b>幂等约束</b>：{@code batch_no + folder_path} 上有唯一索引 {@code uk_batch_folder}，
 * 同一批次内同一文件夹路径只会建一条工程；重跑时按该唯一键判重（设计 §3.3 ⑤）。</p>
 *
 * <p><b>边界</b>：{@code folderPath} 为相对路径且不上送前端（含服务器目录结构语义，安全考虑）；
 * {@code processStatus} 受字典 {@code SW_PROJECT_STATUS} 约束。</p>
 *
 * @author 开发工程师
 */
public class SwProject extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 所属批次 ID，对应 {@code t_sw_import_batch.id}。 */
    private String batchId;

    /** 批次号（冗余自批次表，便于按批次筛选，且是幂等键首列）。 */
    private String batchNo;

    /** 工程名称，取自最小层级文件夹名（或单工程导入的文件名 / 用户填写值），长度上限 200。 */
    private String projectName;

    /** 最小层级文件夹相对路径，长度上限 500；幂等键次列，不上送前端。 */
    private String folderPath;

    /** 电压等级，统一格式 {@code {数值}kV}（如 110kV），未提取到为 {@code null}。 */
    private String voltageLevel;

    /** 造价文件类型，字典 {@code SW_COST_FILE_TYPE}：ESTIMATE / BUDGET / SETTLEMENT。 */
    private String costFileType;

    /** 保留的送审文件数（已扣除被择一排除的文件）。 */
    private Integer fileCount;

    /** 处理状态，字典 {@code SW_PROJECT_STATUS}：PENDING / RUNNING / DONE / FAILED。 */
    private String processStatus;

    /** 处理进度百分比 0-100，仅 {@code RUNNING} 时有意义。 */
    private Integer processProgress;

    /** 失败原因，仅 {@code processStatus=FAILED} 时有值，列表页以 tooltip 展示。 */
    private String failReason;

    /** 创建人（登录名）。 */
    private String creator;

    /** 创建人 ID。 */
    private String creatorUserId;

    /** 创建时间（列表页「导入时间」列）。 */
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

    public String getBatchId() {
        return batchId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getFolderPath() {
        return folderPath;
    }

    public void setFolderPath(String folderPath) {
        this.folderPath = folderPath;
    }

    public String getVoltageLevel() {
        return voltageLevel;
    }

    public void setVoltageLevel(String voltageLevel) {
        this.voltageLevel = voltageLevel;
    }

    public String getCostFileType() {
        return costFileType;
    }

    public void setCostFileType(String costFileType) {
        this.costFileType = costFileType;
    }

    public Integer getFileCount() {
        return fileCount;
    }

    public void setFileCount(Integer fileCount) {
        this.fileCount = fileCount;
    }

    public String getProcessStatus() {
        return processStatus;
    }

    public void setProcessStatus(String processStatus) {
        this.processStatus = processStatus;
    }

    public Integer getProcessProgress() {
        return processProgress;
    }

    public void setProcessProgress(Integer processProgress) {
        this.processProgress = processProgress;
    }

    public String getFailReason() {
        return failReason;
    }

    public void setFailReason(String failReason) {
        this.failReason = failReason;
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
