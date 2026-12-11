package com.bw.test.submission.dto;

import com.bw.biz.submission.model.SwProject;

import java.io.Serializable;
import java.util.List;

/**
 * 批次结果明细响应 DTO（设计 §5.2.9）。
 *
 * <p><b>作用</b>：导入结果弹窗的「主从」数据源——主区为批次汇总，
 * 三个 Tab 分别取 {@code projects}（建立的工程）、{@code excludedFiles}（择一排除清单）、
 * {@code unrecognizedFiles}（未识别清单）。</p>
 *
 * @author 开发工程师
 */
public class BatchDetailResp implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 批次主信息，字段语义同 {@link BatchProgressResp}。 */
    private BatchProgressResp batch;

    /** 本批次建立的工程列表。 */
    private List<SwProject> projects;

    /** 择一排除清单。 */
    private List<ExcludedFile> excludedFiles;

    /** 未识别清单。 */
    private List<UnrecognizedFile> unrecognizedFiles;

    public BatchProgressResp getBatch() {
        return batch;
    }

    public void setBatch(BatchProgressResp batch) {
        this.batch = batch;
    }

    public List<SwProject> getProjects() {
        return projects;
    }

    public void setProjects(List<SwProject> projects) {
        this.projects = projects;
    }

    public List<ExcludedFile> getExcludedFiles() {
        return excludedFiles;
    }

    public void setExcludedFiles(List<ExcludedFile> excludedFiles) {
        this.excludedFiles = excludedFiles;
    }

    public List<UnrecognizedFile> getUnrecognizedFiles() {
        return unrecognizedFiles;
    }

    public void setUnrecognizedFiles(List<UnrecognizedFile> unrecognizedFiles) {
        this.unrecognizedFiles = unrecognizedFiles;
    }

    /**
     * 择一排除清单条目（{@code is_excluded=1} 的文件）。
     *
     * @author 开发工程师
     */
    public static class ExcludedFile implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 文件名。 */
        private String fileName;

        /** 所属工程名称。 */
        private String projectName;

        /** 排除原因。 */
        private String excludeReason;

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getProjectName() {
            return projectName;
        }

        public void setProjectName(String projectName) {
            this.projectName = projectName;
        }

        public String getExcludeReason() {
            return excludeReason;
        }

        public void setExcludeReason(String excludeReason) {
            this.excludeReason = excludeReason;
        }
    }

    /**
     * 未识别清单条目（类型为 OTHER 或识别来源为 NONE 的文件／被忽略的压缩包条目）。
     *
     * @author 开发工程师
     */
    public static class UnrecognizedFile implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 文件名。 */
        private String fileName;

        /** 未识别原因（如「不支持的格式」「存在非法路径，已忽略」）。 */
        private String reason;

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
