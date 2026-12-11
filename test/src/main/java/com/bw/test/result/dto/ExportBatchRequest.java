package com.bw.test.result.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量导出请求对象（设计 06 §5.2.3 / §5.3 {@code POST /result/exportBatch.do} 入参）。
 *
 * <p><b>为什么必须定义 Request DTO（设计 §5.3）</b>：本模块不落库，没有可复用的实体
 * Model 承载入参；且入参是「导出范围 + 工程列表 + 筛选条件」的跨实体组合参数并含数组，
 * 属 {@code module-design-3-1-0} 规定的 {@code {业务名}{动作}Request} 场景，
 * {@code SwProject} 无法承载。</p>
 *
 * <p><b>取值语义</b>：{@code exportScope} 决定候选工程怎么收集——
 * {@code ALL} 全部已完成工程、{@code FILTERED} 按三个 filter 字段筛选、
 * {@code MANUAL} 按 {@code projectIds} 手工勾选。三个 filter 字段仅在
 * {@code FILTERED} 时参与候选收集，且无论何种范围都会写入导出文件的「筛选条件说明行」
 * （BR-009），让导出件可追溯到当时的页面筛选态。</p>
 *
 * <p><b>校验边界</b>：本类只承载数据、不做校验；范围合法性、状态与已匹配数门禁一律在
 * {@code ExportGateChecker} 判定，避免「DTO 里藏业务规则」导致导出门禁出现两个判定源。
 * 空值按「未填筛选条件」处理（不过滤），而非按空串过滤。</p>
 *
 * @author 开发工程师
 */
public class ExportBatchRequest {

    /** 导出范围：全部已完成工程。 */
    public static final String SCOPE_ALL = "ALL";

    /** 导出范围：当前筛选结果。 */
    public static final String SCOPE_FILTERED = "FILTERED";

    /** 导出范围：手工勾选。 */
    public static final String SCOPE_MANUAL = "MANUAL";

    /** 导出范围（{@code ALL} / {@code FILTERED} / {@code MANUAL}），必填（UC-002 平铺单选）。 */
    private String exportScope;

    /** 手工勾选的工程 ID 列表，仅 {@code MANUAL} 生效（UC-002「工程勾选 多选」）。 */
    private List<String> projectIds = new ArrayList<String>();

    /** 筛选条件：差异标记，字典 {@code SW_DIFF_FLAG}；同时写入表头说明行（BR-009）。 */
    private String filterThresholdFlag;

    /**
     * 筛选条件：命中维度，字典 {@code SW_DIFF_DIMENSION}；可携带「、」分隔的多值。
     *
     * <p>前端命中维度是多选控件，上送的是 JSON 数组，故用
     * {@link MultiValueTextDeserializer} 兼容「数组 / 单串」两种形态（详见该类的说明）。</p>
     */
    @JsonDeserialize(using = MultiValueTextDeserializer.class)
    private String filterHitDimension;

    /** 筛选条件：造价文件类型，字典 {@code SW_COST_FILE_TYPE}（作用于工程维度）。 */
    private String filterCostFileType;

    public String getExportScope() {
        return exportScope;
    }

    public void setExportScope(String exportScope) {
        this.exportScope = exportScope;
    }

    public List<String> getProjectIds() {
        return projectIds;
    }

    public void setProjectIds(List<String> projectIds) {
        this.projectIds = projectIds;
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

    public String getFilterCostFileType() {
        return filterCostFileType;
    }

    public void setFilterCostFileType(String filterCostFileType) {
        this.filterCostFileType = filterCostFileType;
    }
}
