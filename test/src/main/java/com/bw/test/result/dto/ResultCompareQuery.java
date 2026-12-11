package com.bw.test.result.dto;

import com.bw.core.model.BaseModel;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

/**
 * 作业对比汇总表查询请求 DTO（设计 06 §5.2.1 {@code POST /result/compare/load.do} 入参）。
 *
 * <p><b>作用</b>：承载前端在成果页查询区原样上送的过滤条件——差异标记、命中维度（多选）、
 * 造价文件类型，配合必填的 {@code projectId} 定位对比成果。本类只做参数承载，
 * <b>不做</b>任何校验与口径折算，校验在 txn / Controller 层统一收口。</p>
 *
 * <p><b>分页与排序：复用 {@link BaseModel} 的公共字段</b>——{@code pageOffset}
 * （<b>页码</b>，从 1 起，bw-table 的默认入参名）/ {@code pageSize}（默认 20、上限 100，
 * 上限夹紧由服务端完成）/ {@code sortName} / {@code sortOrder}。其中 {@code sortName}
 * 必须经 {@code SortParamSanitizer} 白名单净化后才允许进入 SQL
 * （Mapper 排序段是 {@code ${}} 原样拼接，未净化的值即注入面）。</p>
 *
 * <p><b>关键边界：pageNo 与 pageOffset 的双口径兼容</b>。设计 §5.2.1 入参表写的是
 * {@code pageNo}，而仓库 bw-table 实际发送的是 {@code pageOffset}（页码）。
 * 本类因此同时承载两者，口径由 txn 层统一收敛：<b>{@code pageOffset} 优先，
 * 仅当它缺失或非法时才退回 {@code pageNo}</b>；两者都不是 SQL 里的行偏移量，
 * 折算 {@code beginNum = (页码 - 1) × pageSize} 由 txn 层完成。</p>
 *
 * <p><b>为什么不实现 {@code IBaseModel}</b>：本类是<b>查询入参</b>而非实体，
 * 不参与框架 CRUD（无主键、不进任何 {@code IBaseService}），只复用
 * {@link BaseModel} 的分页/排序字段；强行实现 {@code IBaseModel} 得凭空补一个
 * 永远为空的 {@code getId()}，反而误导调用方以为可以按主键取数。</p>
 *
 * @author 开发工程师
 */
public class ResultCompareQuery extends BaseModel {

    private static final long serialVersionUID = 1L;

    /** 工程 ID，必填（路由参数带入；缺失即拒绝查询，不返回全量）。 */
    private String projectId;

    /** 页码（从 1 起）——设计 §5.2.1 的字面入参名，实际以 {@code pageOffset} 优先。 */
    private Integer pageNo;

    /** 差异标记筛选，字典 {@code SW_DIFF_FLAG}；为空不限制。 */
    private String thresholdFlag;

    /**
     * 命中维度筛选，字典 {@code SW_DIFF_DIMENSION} 多选。
     *
     * <p>设计 §5.2.1 把本字段写成 {@code String}，而需求「命中维度 <b>多选</b>」决定了
     * 前端 {@code multiple: true} 控件上送的是 <b>JSON 数组</b>；故挂
     * {@link MultiValueTextDeserializer} 同时接受两种形态（数组按顿号拼接），
     * 否则会卡在参数绑定阶段直接 400。</p>
     *
     * <p>拆分后的多值按「或」匹配（任一维度命中即返回，库中多值以「、」分隔存储）。
     * 为空不限制。</p>
     */
    @JsonDeserialize(using = MultiValueTextDeserializer.class)
    private String hitDimension;

    /** 造价文件类型筛选，字典 {@code SW_COST_FILE_TYPE}；为空不限制。 */
    private String costFileType;

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public Integer getPageNo() {
        return pageNo;
    }

    public void setPageNo(Integer pageNo) {
        this.pageNo = pageNo;
    }

    public String getThresholdFlag() {
        return thresholdFlag;
    }

    public void setThresholdFlag(String thresholdFlag) {
        this.thresholdFlag = thresholdFlag;
    }

    public String getHitDimension() {
        return hitDimension;
    }

    public void setHitDimension(String hitDimension) {
        this.hitDimension = hitDimension;
    }

    public String getCostFileType() {
        return costFileType;
    }

    public void setCostFileType(String costFileType) {
        this.costFileType = costFileType;
    }
}
