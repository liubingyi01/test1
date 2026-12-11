package com.bw.test.result.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.ArrayList;
import java.util.List;

/**
 * 单工程导出请求对象（设计 06 §5.2.5 / §5.3 {@code POST /result/exportOne.do} 入参）。
 *
 * <p><b>作用</b>：承载 UC-003 的「导出本工程」表单——工程 ID + 导出内容多选 +
 * 页面当前筛选态。与批量导出同为跨实体组合参数，故同样定义 Request DTO。</p>
 *
 * <p><b>取值语义</b>：{@code exportContents} 取值 {@code COMPARE} / {@code MATERIAL}，
 * 决定生成哪些 Sheet（BR-006：取消勾选的项<b>不生成</b>该 Sheet；勾选的 Sheet 即使
 * 0 行也只写表头）。{@code filterThresholdFlag} / {@code filterHitDimension} 作用于
 * 汇总表，{@code filterMatchStatus} 作用于材料明细表；三者同时写入 Sheet 第二行的
 * 「筛选条件说明」（BR-009），使导出件与页面所见一致。</p>
 *
 * <p><b>校验边界</b>：工程状态门禁与「至少选一项导出内容」在 {@code SwResultAppService}
 * 判定（设计 §7.2 {@code exportOne} 步骤 1/2），本类不承载校验规则。</p>
 *
 * @author 开发工程师
 */
public class ExportOneRequest {

    /** 导出内容：作业对比汇总表。 */
    public static final String CONTENT_COMPARE = "COMPARE";

    /** 导出内容：装置性材料明细。 */
    public static final String CONTENT_MATERIAL = "MATERIAL";

    /** 工程 ID，必填（UC-003）。 */
    private String projectId;

    /** 导出内容多选（{@code COMPARE} / {@code MATERIAL}），必填，前端默认全选。 */
    private List<String> exportContents = new ArrayList<String>();

    /** 筛选条件：差异标记，字典 {@code SW_DIFF_FLAG}（作用于汇总表）。 */
    private String filterThresholdFlag;

    /**
     * 筛选条件：命中维度，字典 {@code SW_DIFF_DIMENSION}（作用于汇总表，可多值）。
     *
     * <p>前端命中维度是多选控件，上送的是 JSON 数组，故用
     * {@link MultiValueTextDeserializer} 兼容「数组 / 单串」两种形态。</p>
     */
    @JsonDeserialize(using = MultiValueTextDeserializer.class)
    private String filterHitDimension;

    /** 筛选条件：材料匹配状态，字典 {@code SW_MATERIAL_MATCH_STATUS}（作用于材料明细表）。 */
    private String filterMatchStatus;

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public List<String> getExportContents() {
        return exportContents;
    }

    public void setExportContents(List<String> exportContents) {
        this.exportContents = exportContents;
    }

    public String getFilterThresholdFlag() {
        return filterThresholdFlag;
    }

    public void setFilterThresholdFlag(String filterThresholdFlag) {
        this.filterThresholdFlag = filterThresholdFlag;
    }

    public String getFilterHitDimension() {
        return filterHitDimension;
    }

    public void setFilterHitDimension(String filterHitDimension) {
        this.filterHitDimension = filterHitDimension;
    }

    public String getFilterMatchStatus() {
        return filterMatchStatus;
    }

    public void setFilterMatchStatus(String filterMatchStatus) {
        this.filterMatchStatus = filterMatchStatus;
    }
}
