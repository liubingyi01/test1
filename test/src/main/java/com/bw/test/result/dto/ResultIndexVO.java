package com.bw.test.result.dto;

import com.bw.core.dto.BwDicItems;

import java.util.ArrayList;
import java.util.List;

/**
 * 成果页初始化视图对象（设计 06 §5.2.6 {@code POST /result/index.do} 返回体）。
 *
 * <p><b>作用</b>：一次性把「两个页签的下拉数据源 + 工程处理状态 + 两个门禁开关」交给前端，
 * 前端据此决定<b>是否请求报表数据</b>（需求 UC-001 异常处理：处理中/失败不展示报表）
 * 与<b>导出按钮是否可用</b>（需求 UC-003 校验：未完成处理禁止导出）。</p>
 *
 * <p><b>{@code dicItems} 的形态（沿用仓库四处一致性契约）</b>：设计 §5.2.6 把它写成
 * 「Map」，但本仓库前端组件（{@code BwSearch} 的 {@code :selectUpdate}）与 05 模块
 * 的既有链路都按 <b>数组</b> 消费——每项 {@code {name, values}}，且
 * {@code name} 必须逐字等于前端字段 {@code prop}。故此处按
 * {@code List<BwDicItems>} 实现，{@code name} 依次为
 * {@code thresholdFlag} / {@code hitDimension} / {@code costFileType} /
 * {@code matchStatus} / {@code processStatus}（最后一项超出设计 §5.2.6 的四项清单，
 * 是 §6.3 与 §5.2.7 状态列翻中文所必需，已记入自检偏差清单）。
 * 字典编码（{@code SW_*}）只出现在后端，不写入前端配置。</p>
 *
 * <p><b>门禁口径</b>：{@code canViewReport} 与 {@code canExport} 都等于
 * {@code processStatus == DONE}，但<b>仍是两个字段</b>——设计把它们分成两条需求口径
 * （UC-001 展示 / UC-003 导出），将来放开「处理中可看已完成部分」时只改一处判定。</p>
 *
 * <p><b>空值语义</b>：工程不存在时由 {@code SwResultAppService} 抛
 * {@link IllegalArgumentException} 转失败态，不会返回本对象；{@code failReason}
 * 仅 {@code FAILED} 有值，{@code progress} 仅 {@code RUNNING} 有意义。</p>
 *
 * @author 开发工程师
 */
public class ResultIndexVO {

    /** 两个页签搜索项与状态列的下拉数据源（数组形态，{@code name} = 前端字段 prop）。 */
    private List<BwDicItems> dicItems = new ArrayList<BwDicItems>();

    /** 工程处理状态，字典 {@code SW_PROJECT_STATUS} 编码（字段名逐字对齐设计 §5.2.6）。 */
    private String projectStatus;

    /** 工程处理状态中文名（后端用字典翻好，避免前端再判一次）。 */
    private String projectStatusName;

    /** 失败原因（{@code FAILED} 时有值，直接展示给用户）。 */
    private String failReason;

    /** 处理进度（0~100，来自工程表 {@code process_progress}，{@code RUNNING} 时有意义）。 */
    private int progress;

    /** 是否可展示报表（= {@code processStatus == DONE}，需求 UC-001 异常处理）。 */
    private boolean canViewReport;

    /** 是否可导出（= {@code processStatus == DONE}，需求 UC-003「未完成禁止导出」）。 */
    private boolean canExport;

    public List<BwDicItems> getDicItems() {
        return dicItems;
    }

    public void setDicItems(List<BwDicItems> dicItems) {
        this.dicItems = dicItems;
    }

    public String getProjectStatus() {
        return projectStatus;
    }

    public void setProjectStatus(String projectStatus) {
        this.projectStatus = projectStatus;
    }

    public String getProjectStatusName() {
        return projectStatusName;
    }

    public void setProjectStatusName(String projectStatusName) {
        this.projectStatusName = projectStatusName;
    }

    public String getFailReason() {
        return failReason;
    }

    public void setFailReason(String failReason) {
        this.failReason = failReason;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public boolean isCanViewReport() {
        return canViewReport;
    }

    public void setCanViewReport(boolean canViewReport) {
        this.canViewReport = canViewReport;
    }

    public boolean isCanExport() {
        return canExport;
    }

    public void setCanExport(boolean canExport) {
        this.canExport = canExport;
    }
}
