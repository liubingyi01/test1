package com.bw.test.submission.dto;

import java.io.Serializable;
import java.util.List;

/**
 * 单工程导入响应 DTO（设计 §5.2.2）。
 *
 * <p><b>作用</b>：单工程导入同步完成，直接返回建档结果，供前端弹出「导入结果」提示，
 * 无需再轮询进度。</p>
 *
 * <p><b>字段语义</b>：{@code duplicated=true} 表示同名工程已存在并已按 BR-007 新建
 * （重名<b>不拒绝</b>，以批次区分）；{@code excludedFiles} 为被三档择一规则排除的文件名，
 * 这些文件仍保留在工程文件清单中（{@code is_excluded=1}）。</p>
 *
 * @author 开发工程师
 */
public class SingleImportResp implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 批次 ID（单工程导入同样建批次，便于统一追踪）。 */
    private String batchId;

    /** 批次号。 */
    private String batchNo;

    /** 新建的工程 ID。 */
    private String projectId;

    /** 最终工程名称（用户填写或按 BR-005 从文件夹名推导）。 */
    private String projectName;

    /** 提取到的电压等级，未提取到为 {@code null}。 */
    private String voltageLevel;

    /** 造价文件类型，字典 {@code SW_COST_FILE_TYPE}。 */
    private String costFileType;

    /** 是否同名工程已存在并新建。 */
    private boolean duplicated;

    /** 被择一排除的文件名清单。 */
    private List<String> excludedFiles;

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

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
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

    public boolean isDuplicated() {
        return duplicated;
    }

    public void setDuplicated(boolean duplicated) {
        this.duplicated = duplicated;
    }

    public List<String> getExcludedFiles() {
        return excludedFiles;
    }

    public void setExcludedFiles(List<String> excludedFiles) {
        this.excludedFiles = excludedFiles;
    }
}
