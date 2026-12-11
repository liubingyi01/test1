package com.bw.biz.result.dto;

/**
 * 可导出工程行——{@code t_sw_project} 与「该工程已匹配作业数」的组合投影。
 *
 * <p><b>作用</b>：设计 06 §5.2.7 的「可导出工程清单」与 BR-003 导出门禁共用同一份投影：
 * 工程状态来自 01 册的 {@code t_sw_project}，已匹配作业数来自 05 册的
 * {@code t_sw_compare_detail}（按 {@code project_id} 计数）。</p>
 *
 * <p><b>为什么不是 Model</b>：本模块无自建表（设计 §4.1 / §7.1「无 Model」），
 * 该投影跨两张既有表，无法由任何单一实体承载，故按 DTO 落在此处，
 * 供 Mapper 以 {@code resultType} 全限定名直接映射。</p>
 *
 * <p><b>{@code matchedJobCount} 口径</b>：等于 {@code t_sw_compare_detail} 中该工程的明细行数
 * ——05 册对每个「已匹配作业」写一行明细（05 §3.3 ①），因此该计数即需求所称
 * 「已匹配作业数」，也让门禁语义精确落在<b>「有对比结果可导出」</b>上。</p>
 *
 * @author 开发工程师
 */
public class ExportableProjectRow {

    /** 工程 ID（{@code t_sw_project.id}）。 */
    private String projectId;

    /** 工程名称。 */
    private String projectName;

    /** 造价文件类型，字典 {@code SW_COST_FILE_TYPE}；用于批量导出的工程级筛选。 */
    private String costFileType;

    /** 处理状态，字典 {@code SW_PROJECT_STATUS}（PENDING / RUNNING / DONE / FAILED）。 */
    private String processStatus;

    /** 已匹配作业数（= 该工程在 {@code t_sw_compare_detail} 的行数）。 */
    private int matchedJobCount;

    /**
     * 取工程 ID。
     *
     * @return 工程 ID
     */
    public String getProjectId() {
        return projectId;
    }

    /**
     * 设置工程 ID。
     *
     * @param projectId 工程 ID
     */
    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    /**
     * 取工程名称。
     *
     * @return 工程名称
     */
    public String getProjectName() {
        return projectName;
    }

    /**
     * 设置工程名称。
     *
     * @param projectName 工程名称
     */
    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    /**
     * 取造价文件类型。
     *
     * @return 造价文件类型编码
     */
    public String getCostFileType() {
        return costFileType;
    }

    /**
     * 设置造价文件类型。
     *
     * @param costFileType 造价文件类型编码
     */
    public void setCostFileType(String costFileType) {
        this.costFileType = costFileType;
    }

    /**
     * 取处理状态。
     *
     * @return 处理状态编码
     */
    public String getProcessStatus() {
        return processStatus;
    }

    /**
     * 设置处理状态。
     *
     * @param processStatus 处理状态编码
     */
    public void setProcessStatus(String processStatus) {
        this.processStatus = processStatus;
    }

    /**
     * 取已匹配作业数。
     *
     * @return 已匹配作业数；无对比结果时为 0
     */
    public int getMatchedJobCount() {
        return matchedJobCount;
    }

    /**
     * 设置已匹配作业数。
     *
     * @param matchedJobCount 已匹配作业数
     */
    public void setMatchedJobCount(int matchedJobCount) {
        this.matchedJobCount = matchedJobCount;
    }
}
