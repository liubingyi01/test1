package com.bw.test.result.dto;

import com.bw.core.model.BaseModel;

/**
 * 装置性材料明细查询请求 DTO（设计 06 §5.2.2 {@code POST /result/material/load.do} 入参）。
 *
 * <p><b>作用</b>：承载成果页「装置性材料明细」Tab 查询区原样上送的过滤条件——匹配状态与
 * 材料名称模糊词，配合必填的 {@code projectId} 定位材料对比数据。本类只做参数承载，
 * <b>不做</b>任何校验与口径折算，校验在 txn / Controller 层统一收口。</p>
 *
 * <p><b>分页：沿用 {@link BaseModel} 的公共字段</b>——{@code pageOffset}
 * （<b>页码</b>，从 1 起，bw-table 的默认入参名；同时兼容前端上送 {@code pageNo}，
 * 映射在 txn 层收敛）/ {@code pageSize}（默认 20、上限 100，上限夹紧由服务端完成）。
 * 本表<b>不接排序入参</b>：设计 §5.2.2 未提供排序列，Mapper 固定按
 * {@code source_table, source_row_no, id} 排序，与 04 册材料列表同序。</p>
 *
 * <p><b>关键边界</b>：{@code materialName} 为模糊匹配（LIKE 前后加 %），空串按不限制处理；
 * {@code projectId} 缺失即拒绝查询，不返回全量数据。</p>
 *
 * <p><b>为什么不实现 {@code IBaseModel}</b>：本类是<b>查询入参</b>而非实体，
 * 不参与框架 CRUD（无主键、不进任何 {@code IBaseService}），只复用
 * {@link BaseModel} 的分页字段。</p>
 *
 * @author 开发工程师
 */
public class ResultMaterialQuery extends BaseModel {

    private static final long serialVersionUID = 1L;

    /** 工程 ID，必填（路由参数带入；缺失即拒绝查询，不返回全量）。 */
    private String projectId;

    /** 匹配状态筛选，字典 {@code SW_MATERIAL_MATCH_STATUS}；为空不限制。 */
    private String matchStatus;

    /** 材料名称，模糊匹配；为空按不限制处理。 */
    private String materialName;

    /**
     * 页码（从 1 起）。bw-table 默认上送 {@code pageOffset}，本字段用于兼容前端 / 接口用例
     * 直接上送 {@code pageNo} 的场景；两者同时存在时以 {@code pageOffset} 为准，收敛逻辑在 txn 层。
     */
    private Integer pageNo;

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

    public String getMatchStatus() {
        return matchStatus;
    }

    public void setMatchStatus(String matchStatus) {
        this.matchStatus = matchStatus;
    }

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }
}
