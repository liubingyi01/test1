package com.bw.test.result.dto;

import com.bw.core.model.BaseModel;

/**
 * 可导出工程清单查询请求 DTO（设计 06 §5.2.7 {@code POST /result/exportableProjects.do} 入参）。
 *
 * <p><b>作用</b>：批量导出弹窗「手工勾选」页签的列表条件——只有工程名称模糊一项，
 * 加上 bw-table 透传的分页参数。清单口径（{@code process_status=DONE} 且已匹配作业数 &gt; 0）
 * 由 txn 层与 Mapper 固定，<b>不接受</b>前端传状态条件，避免绕过 BR-003。</p>
 *
 * <p><b>分页字段复用 {@link BaseModel}</b>：{@code pageOffset}（页码，从 1 起，
 * bw-table 实际发送的键名）与 {@code pageSize}（默认 20、上限 100），
 * 口径与 {@link ResultCompareQuery} 完全一致；本类的 {@code pageNo}
 * 仅为兼容设计 §5.2.7 的字面入参名，服务端按「{@code pageOffset} 优先」收敛。</p>
 *
 * <p><b>不用 {@code SwProject} 实体承载</b>：本接口不落库、不写库，
 * 用实体做入参会把批量/创建人等十余个无效字段暴露进接口契约，
 * 也与本模块其余查询接口「入参一律走 dto 包查询对象」的做法保持一致。</p>
 *
 * @author 开发工程师
 */
public class ExportableProjectQuery extends BaseModel {

    private static final long serialVersionUID = 1L;

    /** 工程名称模糊条件；为空不限制。 */
    private String projectName;

    /** 页码（从 1 起）——设计 §5.2.7 的字面入参名，实际以 {@code pageOffset} 优先。 */
    private Integer pageNo;

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Integer getPageNo() {
        return pageNo;
    }

    public void setPageNo(Integer pageNo) {
        this.pageNo = pageNo;
    }
}
