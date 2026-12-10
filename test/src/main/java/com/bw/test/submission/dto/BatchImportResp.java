package com.bw.test.submission.dto;

import java.io.Serializable;

/**
 * 批量导入响应 DTO（设计 §5.2.1）。
 *
 * <p><b>作用</b>：批量导入接口提交异步任务后立即返回，让前端拿到批次标志去轮询进度。
 * 不直接用实体承载，因为需要额外返回「接收文件数」与「提示文案」两项非表字段。</p>
 *
 * <p><b>字段语义</b>：{@code status} 恒为 {@code RUNNING}（接口返回时解析尚未开始/未完成）；
 * {@code acceptedFiles} 为通过格式与大小校验后实际接收的文件数。</p>
 *
 * @author 开发工程师
 */
public class BatchImportResp implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 批次 ID，前端据此轮询 {@code batchProgress.do}。 */
    private String batchId;

    /** 批次号（幂等键），展示在结果弹窗与工程列表的「导入批次」列。 */
    private String batchNo;

    /** 批次状态，提交成功后固定为 {@code RUNNING}。 */
    private String status;

    /** 接收成功的文件数。 */
    private int acceptedFiles;

    /** 提示文案，供前端直接展示。 */
    private String message;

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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getAcceptedFiles() {
        return acceptedFiles;
    }

    public void setAcceptedFiles(int acceptedFiles) {
        this.acceptedFiles = acceptedFiles;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
