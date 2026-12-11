package com.bw.biz.result.dto;

import java.util.List;

/**
 * 作业对比汇总表查询参数（设计 06 §5.2.1 / §5.2.3 导出行级筛选）。
 *
 * <p><b>作用</b>：承载「06 只读查询 {@code t_sw_compare_detail}」所需的全部条件与分页 / 排序参数。
 * 分页与排序在 Mapper 中分别以 {@code LIMIT #{beginNum},#{pageSize}} 与
 * {@code ORDER BY ${sortName} ${sortOrder}} 生效。</p>
 *
 * <p><b>🔴 排序参数边界</b>：{@code sortName} / {@code sortOrder} 在 Mapper 中是
 * {@code ${}} 原样拼接，<b>必须</b>由调用方（Controller 层的
 * {@code SortParamSanitizer}）先按实体字段白名单净化为 {@code t.UPPER_SNAKE} 形式；
 * 本类只做承载，<b>不做</b>任何校验，避免校验口径分散。</p>
 *
 * <p><b>分页语义</b>：{@code beginNum} 是<b>行偏移量</b>（非页码），与框架
 * {@code BaseAppServiceImpl#findPage} 折算出来的口径一致；不分页的取数（导出场景）
 * 把 {@code beginNum} / {@code pageSize} 留 {@code null} 即可，Mapper 会跳过 LIMIT 段。</p>
 *
 * @author 开发工程师
 */
public class CompareQueryParam {

    /** 工程 ID，必填。 */
    private String projectId;

    /** 差异标记（字典 {@code SW_DIFF_FLAG}），精确匹配；为空不限制。 */
    private String thresholdFlag;

    /**
     * 命中维度（字典 {@code SW_DIFF_DIMENSION}）多选值。
     *
     * <p>库中 {@code hit_dimensions} 以「、」分隔存多值，故多值之间是<b>或</b>关系，
     * 逐值做包含匹配；为空不限制。</p>
     */
    private List<String> hitDimensions;

    /** 造价文件类型（字典 {@code SW_COST_FILE_TYPE}），经工程表 join 过滤；为空不限制。 */
    private String costFileType;

    /** 排序列（已净化的 {@code t.XXX} 形式），为空走默认排序。 */
    private String sortName;

    /** 排序方向（asc / desc）。 */
    private String sortOrder;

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
     * 取差异标记。
     *
     * @return 差异标记编码
     */
    public String getThresholdFlag() {
        return thresholdFlag;
    }

    /**
     * 设置差异标记。
     *
     * @param thresholdFlag 差异标记编码
     */
    public void setThresholdFlag(String thresholdFlag) {
        this.thresholdFlag = thresholdFlag;
    }

    /**
     * 取命中维度多选值。
     *
     * @return 命中维度编码列表，可为 {@code null}
     */
    public List<String> getHitDimensions() {
        return hitDimensions;
    }

    /**
     * 设置命中维度多选值。
     *
     * @param hitDimensions 命中维度编码列表
     */
    public void setHitDimensions(List<String> hitDimensions) {
        this.hitDimensions = hitDimensions;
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
     * 取排序列。
     *
     * @return 排序列（{@code t.XXX} 形式）
     */
    public String getSortName() {
        return sortName;
    }

    /**
     * 设置排序列。
     *
     * @param sortName 排序列
     */
    public void setSortName(String sortName) {
        this.sortName = sortName;
    }

    /**
     * 取排序方向。
     *
     * @return asc / desc
     */
    public String getSortOrder() {
        return sortOrder;
    }

    /**
     * 设置排序方向。
     *
     * @param sortOrder asc / desc
     */
    public void setSortOrder(String sortOrder) {
        this.sortOrder = sortOrder;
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
