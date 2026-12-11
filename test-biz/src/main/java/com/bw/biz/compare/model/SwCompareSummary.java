package com.bw.biz.compare.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 成本对比汇总实体，映射数据库表 {@code t_sw_compare_summary}
 * （设计 05 §4.2 {@code t_sw_compare_summary} 逐列 / §5.3）。
 *
 * <p><b>作用</b>：承载 UC-003「汇总输出成本对比」的产出——一行 = 某一汇总维度下
 * 一个对象（作业条目 / 项目 / 设备或材料 / 资产分类）的工程侧合计、标准侧合计与差额。
 * 四类汇总（{@code JOB} / {@code PROJECT} / {@code DEVICE} / {@code ASSET}）
 * <b>并列落表、按 {@code summary_type} 区分</b>，对应 BR-010「不得只输出一个总数」。</p>
 *
 * <p><b>汇总规模（设计 §3.3 性能与容量）</b>：单工程四类各自汇总，行数远小于明细，
 * 故不分页落库；查询入口 {@code /compare/summary/load.do} 才分页。</p>
 *
 * <p><b>空值语义</b>：{@code diffPct} 在工程侧合计为 0 时置 {@code null}
 * （需求 UC-003「工程侧为 0 时留空」），<b>不写 0</b>；
 * 设备成本在材料匹配未完成时整行金额置 {@code null}，由 {@code dataIssue}
 * 标注「材料匹配未完成」承载可解释性。</p>
 *
 * <p><b>幂等约束</b>：同对比明细，按 {@code project_id} 先删后插 + 同一事务。</p>
 *
 * @author 开发工程师
 */
public class SwCompareSummary extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 所属工程 ID，对应 {@code t_sw_project.id}。 */
    private String projectId;

    /** 汇总维度，字典 {@code SW_COST_SUMMARY_TYPE}：JOB / PROJECT / DEVICE / ASSET。 */
    private String summaryType;

    /** 对象标识（作业条目编码 / 项目标识 / 材料编码 / 资产分类编码），长度上限 200。 */
    private String objectKey;

    /** 对象名称，长度上限 500。 */
    private String objectName;

    /** 工程侧合计。 */
    private BigDecimal engineerTotal;

    /** 标准侧合计。 */
    private BigDecimal standardTotal;

    /** 差额 = 工程侧 - 标准侧。 */
    private BigDecimal costDiff;

    /** 差额占比 = 差额 / 工程侧 × 100；工程侧为 0 时留空（{@code null}）。 */
    private BigDecimal diffPct;

    /** 参与汇集的条目数（BR-008「标注被排除的条数」的对照口径）。 */
    private Integer itemCount;

    /** 数据标注：材料匹配未完成 / 按工程汇总 / 未分类。 */
    private String dataIssue;

    /** 创建人（登录名）。 */
    private String creator;

    /** 创建人 ID。 */
    private String creatorUserId;

    /** 创建时间。 */
    private Date createTime;

    /** 更新时间。 */
    private Date updateTime;

    /**
     * 查询辅助条件：工程名称模糊筛选（设计 §5.2.4 {@code projectName}）。
     *
     * <p><b>不落库</b>——本表不存工程名称，Mapper 通过 join {@code t_sw_project}
     * 实现模糊匹配；该字段仅承载 {@code load} 请求的过滤条件。</p>
     */
    private String projectName;

    /**
     * 返回主键。
     *
     * @return 主键
     */
    public String getId() {
        return id;
    }

    /**
     * 设置主键。
     *
     * @param id 主键
     */
    @Override
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 返回所属工程 ID。
     *
     * @return 工程 ID
     */
    public String getProjectId() {
        return projectId;
    }

    /**
     * 设置所属工程 ID。
     *
     * @param projectId 工程 ID
     */
    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    /**
     * 返回汇总维度。
     *
     * @return 汇总维度，字典 {@code SW_COST_SUMMARY_TYPE}
     */
    public String getSummaryType() {
        return summaryType;
    }

    /**
     * 设置汇总维度。
     *
     * @param summaryType 汇总维度
     */
    public void setSummaryType(String summaryType) {
        this.summaryType = summaryType;
    }

    /**
     * 返回对象标识。
     *
     * @return 对象标识
     */
    public String getObjectKey() {
        return objectKey;
    }

    /**
     * 设置对象标识。
     *
     * @param objectKey 对象标识
     */
    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    /**
     * 返回对象名称。
     *
     * @return 对象名称
     */
    public String getObjectName() {
        return objectName;
    }

    /**
     * 设置对象名称。
     *
     * @param objectName 对象名称
     */
    public void setObjectName(String objectName) {
        this.objectName = objectName;
    }

    /**
     * 返回工程侧合计。
     *
     * @return 工程侧合计
     */
    public BigDecimal getEngineerTotal() {
        return engineerTotal;
    }

    /**
     * 设置工程侧合计。
     *
     * @param engineerTotal 工程侧合计
     */
    public void setEngineerTotal(BigDecimal engineerTotal) {
        this.engineerTotal = engineerTotal;
    }

    /**
     * 返回标准侧合计。
     *
     * @return 标准侧合计
     */
    public BigDecimal getStandardTotal() {
        return standardTotal;
    }

    /**
     * 设置标准侧合计。
     *
     * @param standardTotal 标准侧合计
     */
    public void setStandardTotal(BigDecimal standardTotal) {
        this.standardTotal = standardTotal;
    }

    /**
     * 返回差额。
     *
     * @return 差额 = 工程侧 - 标准侧
     */
    public BigDecimal getCostDiff() {
        return costDiff;
    }

    /**
     * 设置差额。
     *
     * @param costDiff 差额
     */
    public void setCostDiff(BigDecimal costDiff) {
        this.costDiff = costDiff;
    }

    /**
     * 返回差额占比。
     *
     * @return 差额占比；工程侧为 0 时为 {@code null}
     */
    public BigDecimal getDiffPct() {
        return diffPct;
    }

    /**
     * 设置差额占比。
     *
     * @param diffPct 差额占比
     */
    public void setDiffPct(BigDecimal diffPct) {
        this.diffPct = diffPct;
    }

    /**
     * 返回参与汇集的条目数。
     *
     * @return 条目数
     */
    public Integer getItemCount() {
        return itemCount;
    }

    /**
     * 设置参与汇集的条目数。
     *
     * @param itemCount 条目数
     */
    public void setItemCount(Integer itemCount) {
        this.itemCount = itemCount;
    }

    /**
     * 返回数据标注。
     *
     * @return 数据标注
     */
    public String getDataIssue() {
        return dataIssue;
    }

    /**
     * 设置数据标注。
     *
     * @param dataIssue 数据标注
     */
    public void setDataIssue(String dataIssue) {
        this.dataIssue = dataIssue;
    }

    /**
     * 返回创建人。
     *
     * @return 创建人
     */
    public String getCreator() {
        return creator;
    }

    /**
     * 设置创建人。
     *
     * @param creator 创建人
     */
    public void setCreator(String creator) {
        this.creator = creator;
    }

    /**
     * 返回创建人 ID。
     *
     * @return 创建人 ID
     */
    public String getCreatorUserId() {
        return creatorUserId;
    }

    /**
     * 设置创建人 ID。
     *
     * @param creatorUserId 创建人 ID
     */
    public void setCreatorUserId(String creatorUserId) {
        this.creatorUserId = creatorUserId;
    }

    /**
     * 返回创建时间。
     *
     * @return 创建时间
     */
    public Date getCreateTime() {
        return createTime;
    }

    /**
     * 设置创建时间。
     *
     * @param createTime 创建时间
     */
    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    /**
     * 返回更新时间。
     *
     * @return 更新时间
     */
    public Date getUpdateTime() {
        return updateTime;
    }

    /**
     * 设置更新时间。
     *
     * @param updateTime 更新时间
     */
    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    /**
     * 返回工程名称模糊筛选条件（不落库）。
     *
     * @return 工程名称筛选值，可为 {@code null}
     */
    public String getProjectName() {
        return projectName;
    }

    /**
     * 设置工程名称模糊筛选条件（不落库）。
     *
     * @param projectName 工程名称筛选值
     */
    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }
}
