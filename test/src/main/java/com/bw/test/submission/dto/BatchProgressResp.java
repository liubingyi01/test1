package com.bw.test.submission.dto;

import java.io.Serializable;

/**
 * 批次进度响应 DTO（设计 §5.2.3）。
 *
 * <p><b>作用</b>：前端按 2s 间隔轮询，用于刷新进度条与结果弹窗的汇总区。</p>
 *
 * <p><b>数据来源优先级</b>：优先读进程内 {@code BatchProgressHolder}（快，带
 * {@code total}/{@code done}）；缓存已被清理时回退查库，此时 {@code done} 以
 * {@code successProjects} 近似。</p>
 *
 * @author 开发工程师
 */
public class BatchProgressResp implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 批次号。 */
    private String batchNo;

    /** 批次状态：RUNNING / SUCCESS / PARTIAL / FAILED。 */
    private String status;

    /** 待处理工程总数。 */
    private int total;

    /** 已处理工程数。 */
    private int done;

    /** 进度百分比 0~100。 */
    private int percent;

    /** 成功建立的工程数。 */
    private int successProjects;

    /** 未识别文件数。 */
    private int unrecognizedFiles;

    /** 择一排除文件数。 */
    private int excludedFiles;

    /** 整批失败原因，仅 FAILED 时有值。 */
    private String errorMsg;

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getDone() {
        return done;
    }

    public void setDone(int done) {
        this.done = done;
    }

    public int getPercent() {
        return percent;
    }

    public void setPercent(int percent) {
        this.percent = percent;
    }

    public int getSuccessProjects() {
        return successProjects;
    }

    public void setSuccessProjects(int successProjects) {
        this.successProjects = successProjects;
    }

    public int getUnrecognizedFiles() {
        return unrecognizedFiles;
    }

    public void setUnrecognizedFiles(int unrecognizedFiles) {
        this.unrecognizedFiles = unrecognizedFiles;
    }

    public int getExcludedFiles() {
        return excludedFiles;
    }

    public void setExcludedFiles(int excludedFiles) {
        this.excludedFiles = excludedFiles;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }
}
