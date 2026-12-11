package com.bw.biz.result.dto;

/**
 * 装置性材料明细查询参数（设计 06 §5.2.2 / §5.2.5 导出行级筛选）。
 *
 * <p><b>作用</b>：承载「06 只读查询 {@code t_sw_material_item}」的条件与分页参数。
 * 本模块只读展示 04 册落库结果，不含任何重算入参（BR-002）。</p>
 *
 * <p><b>分页语义</b>：{@code beginNum} 为行偏移量；导出取数时留 {@code null} 即不分页。</p>
 *
 * @author 开发工程师
 */
public class MaterialQueryParam {

    /** 工程 ID，必填。 */
    private String projectId;

    /** 匹配状态（字典 {@code SW_MATERIAL_MATCH_STATUS}），精确匹配；为空不限制。 */
    private String matchStatus;

    /** 材料名称，模糊匹配；为空不限制。 */
    private String materialName;

    /** 行偏移量；{@code null} 表示不分页。 */
    private Integer beginNum;

    /** 每页行数；{@code null} 表示不分页。 */
    private Integer pageSize;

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
     * 取匹配状态。
     *
     * @return 匹配状态编码
     */
    public String getMatchStatus() {
        return matchStatus;
    }

    /**
     * 设置匹配状态。
     *
     * @param matchStatus 匹配状态编码
     */
    public void setMatchStatus(String matchStatus) {
        this.matchStatus = matchStatus;
    }

    /**
     * 取材料名称模糊词。
     *
     * @return 材料名称
     */
    public String getMaterialName() {
        return materialName;
    }

    /**
     * 设置材料名称模糊词。
     *
     * @param materialName 材料名称
     */
    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    /**
     * 取行偏移量。
     *
     * @return 行偏移量；{@code null} 表示不分页
     */
    public Integer getBeginNum() {
        return beginNum;
    }

    /**
     * 设置行偏移量。
     *
     * @param beginNum 行偏移量
     */
    public void setBeginNum(Integer beginNum) {
        this.beginNum = beginNum;
    }

    /**
     * 取每页行数。
     *
     * @return 每页行数；{@code null} 表示不分页
     */
    public Integer getPageSize() {
        return pageSize;
    }

    /**
     * 设置每页行数。
     *
     * @param pageSize 每页行数
     */
    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}
