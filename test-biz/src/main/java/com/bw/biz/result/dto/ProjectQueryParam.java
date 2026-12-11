package com.bw.biz.result.dto;

/**
 * 可导出工程清单查询参数（设计 06 §5.2.7）。
 *
 * <p><b>作用</b>：为「批量导出范围弹窗」的工程列表提供工程名称模糊词与分页参数。
 * 该清单<b>不接受</b>排序入参——固定按创建时间倒序（设计 §5.2.7 未定义排序字段，
 * 与其保持口径一致，避免 {@code ${}} 拼接的排序注入面）。</p>
 *
 * @author 开发工程师
 */
public class ProjectQueryParam {

    /** 工程名称，模糊匹配；为空不限制。 */
    private String projectName;

    /** 行偏移量；{@code null} 表示不分页（门禁取全量时使用）。 */
    private Integer beginNum;

    /** 每页行数；{@code null} 表示不分页。 */
    private Integer pageSize;

    /**
     * 取工程名称模糊词。
     *
     * @return 工程名称
     */
    public String getProjectName() {
        return projectName;
    }

    /**
     * 设置工程名称模糊词。
     *
     * @param projectName 工程名称
     */
    public void setProjectName(String projectName) {
        this.projectName = projectName;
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
