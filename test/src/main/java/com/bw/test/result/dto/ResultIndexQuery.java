package com.bw.test.result.dto;

import java.io.Serializable;

/**
 * 成果页初始化请求 DTO（设计 06 §5.2.6 {@code POST /result/index.do} 入参）。
 *
 * <p><b>作用</b>：只承载路由带入的 {@code projectId}。初始化要返回字典选项与工程状态，
 * 二者都由这一个 ID 决定，故本类不带分页/排序字段。</p>
 *
 * <p><b>为什么不复用查询 DTO</b>：{@link ResultCompareQuery} 与
 * {@link ResultMaterialQuery} 都带分页、排序与筛选字段，用它们承载初始化入参会让
 * 「一个字段都不用到」的多余属性出现在接口契约里，前端误传也无人校验。
 * 初始化只有一个必填项，独立成类反而最省。</p>
 *
 * <p><b>不继承 {@code BaseModel}</b>：本接口无分页与排序语义，
 * 继承只会凭空多出一批被忽略的字段（{@code pageOffset} / {@code sortName} 等）。</p>
 *
 * @author 开发工程师
 */
public class ResultIndexQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 工程 ID，必填；缺失或工程不存在时由 txn 层抛参数异常，Controller 转失败态。 */
    private String projectId;

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }
}
