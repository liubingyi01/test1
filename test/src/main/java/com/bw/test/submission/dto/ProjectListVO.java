package com.bw.test.submission.dto;

import java.io.Serializable;

/**
 * 工程列表行视图对象（设计 §5.2.4）。
 *
 * <p><b>作用</b>：工程列表页的展示行。与实体 {@code SwProject} 分离，因为列表只需
 * 6 个展示列，{@code folder_path} / {@code creator} 等内部字段<b>不上送前端</b>
 * （设计 §6.2「明确不进入前端的字段」）。</p>
 *
 * <p><b>空值语义</b>：{@code voltageLevel} / {@code costFileType} 为 {@code null} 时
 * 前端显示「—」；{@code processProgress} 仅 {@code RUNNING} 时有意义，
 * 前端合并进「处理状态」列展示。</p>
 *
 * @author 开发工程师
 */
public class ProjectListVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 工程 ID（「查看 / 删除 / 重新处理」按钮的操作对象）。 */
    private String id;

    /** 工程名称。 */
    private String projectName;

    /** 电压等级，未提取到为 {@code null}。 */
    private String voltageLevel;

    /** 造价文件类型，无则为 {@code null}。 */
    private String costFileType;

    /** 送审文件数。 */
    private Integer fileCount;

    /** 处理状态，字典 {@code SW_PROJECT_STATUS}。 */
    private String processStatus;

    /** 处理进度百分比，仅 RUNNING 时有意义。 */
    private Integer processProgress;

    /** 失败原因，仅在 FAILED 时以 tooltip 展示。 */
    private String failReason;

    /** 导入批次号。 */
    private String batchNo;

    /** 导入时间，格式 {@code yyyy-MM-dd HH:mm:ss}（全局 Jackson 配置）。 */
    private String createTime;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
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

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }
}
