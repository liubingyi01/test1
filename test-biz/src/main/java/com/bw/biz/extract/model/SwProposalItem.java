package com.bw.biz.extract.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

import java.math.BigDecimal;

/**
 * 项目建议书工作量条目实体，映射数据库表 {@code t_sw_proposal_item}（设计 02 §4.2 / §5.3）。
 *
 * <p><b>作用</b>：承载 UC-002 从项目建议书 / 可行性研究报告正文提取的「技术实施方案」
 * 工作量条目。一行一条命中记录；同一工作事项在正文中多次出现时<b>逐次成条、不去重</b>
 * （需求 UC-002 扩展流程），由 {@code rowNo} 区分。</p>
 *
 * <p><b>输入输出语义</b>：既是落库实体，也直接承载工作量条目列表的查询条件
 * （{@code projectId} 精确、{@code workItem} 模糊 / 精确），复用
 * {@code ExtendController.load} 时无需额外请求 DTO。</p>
 *
 * <p><b>边界</b>：{@code workQty} / {@code workUnit} 在正文只取到数字或只取到单位时为
 * {@code null}，同时 {@code dataIssue=工作量缺失}，前端显示「—」；行仍然保留，
 * 不因数据不全而丢弃（需求异常处理「工作事项缺数字或单位」不阻断）。
 * {@code keyword} 为内部匹配依据，不上送前端（在「来源位置」{@code sourceText} 中隐含）。</p>
 *
 * <p><b>幂等约束</b>：无唯一键，重复提取靠「按 {@code projectId} 先删后插 + 同一事务」保证
 * （设计 §3.3 ①）。</p>
 *
 * @author 开发工程师
 */
public class SwProposalItem extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 所属工程 ID，对应 {@code t_sw_project.id}。 */
    private String projectId;

    /** 来源文件 ID，对应 {@code t_sw_project_file.id}。 */
    private String sourceFileId;

    /** 工作事项（命中的关键字对应的标准作业事项），长度上限 500。 */
    private String workItem;

    /** 命中的关键字，长度上限 200；不上送前端。 */
    private String keyword;

    /** 工作量数值，精度 6 位小数；未取到为 {@code null}。 */
    private BigDecimal workQty;

    /** 单位；未取到为 {@code null}。 */
    private String workUnit;

    /** 来源原文片段（需求列表字段「来源位置」），长度上限 1000。 */
    private String sourceText;

    /** 数据异常标注：工作量缺失 等。 */
    private String dataIssue;

    /** 原文序号（同一事项多次出现时区分），从 1 开始。 */
    private Integer rowNo;

    /** 创建人（登录名）。 */
    private String creator;

    /** 创建人 ID。 */
    private String creatorUserId;

    /** 创建时间。 */
    private java.util.Date createTime;

    /** 更新时间。 */
    private java.util.Date updateTime;

    public String getId() {
        return id;
    }

    @Override
    public void setId(String id) {
        this.id = id;
    }

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public String getSourceFileId() {
        return sourceFileId;
    }

    public void setSourceFileId(String sourceFileId) {
        this.sourceFileId = sourceFileId;
    }

    public String getWorkItem() {
        return workItem;
    }

    public void setWorkItem(String workItem) {
        this.workItem = workItem;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public BigDecimal getWorkQty() {
        return workQty;
    }

    public void setWorkQty(BigDecimal workQty) {
        this.workQty = workQty;
    }

    public String getWorkUnit() {
        return workUnit;
    }

    public void setWorkUnit(String workUnit) {
        this.workUnit = workUnit;
    }

    public String getSourceText() {
        return sourceText;
    }

    public void setSourceText(String sourceText) {
        this.sourceText = sourceText;
    }

    public String getDataIssue() {
        return dataIssue;
    }

    public void setDataIssue(String dataIssue) {
        this.dataIssue = dataIssue;
    }

    public Integer getRowNo() {
        return rowNo;
    }

    public void setRowNo(Integer rowNo) {
        this.rowNo = rowNo;
    }

    public String getCreator() {
        return creator;
    }

    public void setCreator(String creator) {
        this.creator = creator;
    }

    public String getCreatorUserId() {
        return creatorUserId;
    }

    public void setCreatorUserId(String creatorUserId) {
        this.creatorUserId = creatorUserId;
    }

    public java.util.Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(java.util.Date createTime) {
        this.createTime = createTime;
    }

    public java.util.Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(java.util.Date updateTime) {
        this.updateTime = updateTime;
    }
}
