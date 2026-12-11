package com.bw.test.result.dto;

/**
 * 批量导出弹窗「工程勾选」列表行视图对象（设计 06 §5.2.7
 * {@code POST /result/exportableProjects.do} 返回体）。
 *
 * <p><b>作用</b>：承载 UC-002 批量导出前置的导出范围选择——列出候选工程及其处理状态、
 * 已匹配作业数，并给出后端算好的可勾选标志，供前端渲染勾选列表与置灰逻辑。</p>
 *
 * <p><b>关键边界：可勾选性只有一个判定源</b>。{@code selectable} =
 * {@code processStatus == DONE && matchedJobCount > 0}，由<b>后端</b>计算上送；
 * 前端不得自行用状态与计数再判一次——否则前端判断与 {@code exportBatch} 的导出门禁
 * 可能出现「按钮可勾但提交被拒」的口径错位。</p>
 *
 * <p><b>口径说明</b>：{@code matchedJobCount} = 该工程在 {@code t_sw_compare_detail} 中的
 * 行数；为 0 时前端提示「无可导出内容」并禁止勾选（BR-003）。{@code processStatus} 上送
 * 字典 {@code SW_PROJECT_STATUS} 编码，前端用 {@code dicItems.processStatus} 翻中文，
 * 并把未完成（非 DONE）行置灰。</p>
 *
 * <p><b>空值语义</b>：本 VO 各字段均为非空展示字段；{@code projectId} 是勾选主键
 * （提交导出时回传），不在列表中展示。</p>
 *
 * @author 开发工程师
 */
public class ExportableProjectVO {

    /** 工程 ID（勾选主键，提交导出时回传；不在列表展示）。 */
    private String projectId;

    /** 工程名称。 */
    private String projectName;

    /** 处理状态，字典 {@code SW_PROJECT_STATUS}（前端经 {@code dicItems.processStatus} 翻中文）。 */
    private String processStatus;

    /** 已匹配作业数（= 该工程在 {@code t_sw_compare_detail} 的行数；为 0 提示无内容，BR-003）。 */
    private int matchedJobCount;

    /** 是否可勾选（= {@code DONE && matchedJobCount > 0}，后端计算，避免与导出门禁不一致）。 */
    private boolean selectable;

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

    public String getProcessStatus() {
        return processStatus;
    }

    public void setProcessStatus(String processStatus) {
        this.processStatus = processStatus;
    }

    public int getMatchedJobCount() {
        return matchedJobCount;
    }

    public void setMatchedJobCount(int matchedJobCount) {
        this.matchedJobCount = matchedJobCount;
    }

    public boolean isSelectable() {
        return selectable;
    }

    public void setSelectable(boolean selectable) {
        this.selectable = selectable;
    }
}
