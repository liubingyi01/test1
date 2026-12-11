package com.bw.biz.compare.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 作业对比明细实体，映射数据库表 {@code t_sw_compare_detail}
 * （设计 05 §4.2 {@code t_sw_compare_detail} 逐列 / §5.3）。
 *
 * <p><b>作用</b>：承载 UC-001「计算四维度差异」、UC-002「标记超阈值」与
 * UC-004「维护差异原因」的全部产出——一行 = 一条已匹配作业的四维度对比结论。
 * 既是落库实体，也直接承载对比明细列表的查询条件（{@code projectId} /
 * {@code thresholdFlag} / {@code jobName} / {@code quotaCode}），因此复用
 * {@code ExtendController.load} 时无需额外的请求 DTO（设计 §5.3）。</p>
 *
 * <p><b>设计 §5.3 明确要求「{@code saveReason} 入参复用本 Model」</b>：
 * 该接口只需 {@code id} / {@code diffReason} / {@code version} 三个属性，
 * 本类三者齐备，故<b>不额外定义</b> {@code SaveReasonRequest}。</p>
 *
 * <p><b>空值语义（前端统一显示「—」）</b>：{@code diffLabor} / {@code diffMaterial} /
 * {@code diffMachine} / {@code diffTotal} 在「作业值为 0 或缺失」「定额值缺失」时
 * 一律置 {@code null}，并在 {@code dataIssue} 写明原因（BR-004：<b>不得用 0 代替缺失值</b>）。</p>
 *
 * <p><b>并发控制（设计 §3.3 ⑥）</b>：{@code version} 为乐观锁版本号，
 * 差异原因保存时以 {@code update ... where version = ?} 落地；
 * 冲突不静默覆盖，返回专属错误码 + 最新行数据（§5.2.6）。</p>
 *
 * <p><b>幂等约束</b>：本表<b>不设业务唯一键</b>——重算按 {@code project_id} 先删后插，
 * 与插入同处一个事务（设计 §3.3 ①）。</p>
 *
 * @author 开发工程师
 */
public class SwCompareDetail extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 所属工程 ID，对应 {@code t_sw_project.id}。 */
    private String projectId;

    /** 来源匹配结果 ID，对应 {@code t_sw_job_match.id}（重算后按它回填差异原因）。 */
    private String jobMatchId;

    /** 明细作业名称（标准作业条目名称），长度上限 500。 */
    private String jobName;

    /** 设备单位，长度上限 50。 */
    private String deviceUnit;

    /** 对应定额编码，长度上限 100。 */
    private String quotaCode;

    /** 作业人工。 */
    private BigDecimal jobLabor;

    /** 作业材料。 */
    private BigDecimal jobMaterial;

    /** 作业机械。 */
    private BigDecimal jobMachine;

    /** 作业合计（合计与分项不一致时按分项之和重算，并写 {@code dataIssue}）。 */
    private BigDecimal jobTotal;

    /** 定额人工；缺失为 {@code null}。 */
    private BigDecimal quotaLabor;

    /** 定额材料；缺失为 {@code null}。 */
    private BigDecimal quotaMaterial;

    /** 定额机械；缺失为 {@code null}。 */
    private BigDecimal quotaMachine;

    /** 定额合计；缺失为 {@code null}。 */
    private BigDecimal quotaTotal;

    /** 人工差异(%)；不可计算为 {@code null}。 */
    private BigDecimal diffLabor;

    /** 材料差异(%)；不可计算为 {@code null}。 */
    private BigDecimal diffMaterial;

    /** 机械差异(%)；不可计算为 {@code null}。 */
    private BigDecimal diffMachine;

    /** 合计差异(%)；不可计算为 {@code null}。 */
    private BigDecimal diffTotal;

    /** 差异标记，字典 {@code SW_DIFF_FLAG}：NORMAL / OVER_THRESHOLD / INSUFFICIENT。 */
    private String thresholdFlag;

    /** 命中维度，字典 {@code SW_DIFF_DIMENSION} 多值，用「、」分隔（如「人工、合计」）。 */
    private String hitDimensions;

    /** 本次判定所用阈值快照（百分数），便于复现（设计 §5.2.7 第 3 条）。 */
    private BigDecimal thresholdValue;

    /** 差异原因（人工填写，允许留空；≤500 字）。 */
    private String diffReason;

    /** 差异原因最后修改人 ID。 */
    private String reasonEditorId;

    /** 差异原因最后修改人姓名。 */
    private String reasonEditor;

    /** 差异原因最后修改时间。 */
    private Date reasonEditTime;

    /** 数据标注：作业值为0未计算差异 / 定额数据缺失 / 合计与分项不一致已按分项重算 / 原因仅留档。 */
    private String dataIssue;

    /** 乐观锁版本号（并发修改差异原因用）。 */
    private Integer version;

    /** 创建人（登录名）。 */
    private String creator;

    /** 创建人 ID。 */
    private String creatorUserId;

    /** 创建时间。 */
    private Date createTime;

    /** 更新时间。 */
    private Date updateTime;

    /**
     * 查询辅助条件：命中维度筛选（设计 §5.2.2 {@code hitDimension}，多选任一命中即返回）。
     *
     * <p><b>不落库</b>——仅用于承载 {@code load} 请求的过滤条件，Mapper 据此追加
     * {@code hit_dimensions LIKE}；因不参与 insert / update，故不写入结果集。</p>
     */
    private String hitDimension;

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
     * 返回来源匹配结果 ID。
     *
     * @return 来源匹配结果 ID
     */
    public String getJobMatchId() {
        return jobMatchId;
    }

    /**
     * 设置来源匹配结果 ID。
     *
     * @param jobMatchId 来源匹配结果 ID
     */
    public void setJobMatchId(String jobMatchId) {
        this.jobMatchId = jobMatchId;
    }

    /**
     * 返回明细作业名称。
     *
     * @return 明细作业名称
     */
    public String getJobName() {
        return jobName;
    }

    /**
     * 设置明细作业名称。
     *
     * @param jobName 明细作业名称
     */
    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    /**
     * 返回设备单位。
     *
     * @return 设备单位
     */
    public String getDeviceUnit() {
        return deviceUnit;
    }

    /**
     * 设置设备单位。
     *
     * @param deviceUnit 设备单位
     */
    public void setDeviceUnit(String deviceUnit) {
        this.deviceUnit = deviceUnit;
    }

    /**
     * 返回定额编码。
     *
     * @return 定额编码
     */
    public String getQuotaCode() {
        return quotaCode;
    }

    /**
     * 设置定额编码。
     *
     * @param quotaCode 定额编码
     */
    public void setQuotaCode(String quotaCode) {
        this.quotaCode = quotaCode;
    }

    /**
     * 返回作业人工。
     *
     * @return 作业人工
     */
    public BigDecimal getJobLabor() {
        return jobLabor;
    }

    /**
     * 设置作业人工。
     *
     * @param jobLabor 作业人工
     */
    public void setJobLabor(BigDecimal jobLabor) {
        this.jobLabor = jobLabor;
    }

    /**
     * 返回作业材料。
     *
     * @return 作业材料
     */
    public BigDecimal getJobMaterial() {
        return jobMaterial;
    }

    /**
     * 设置作业材料。
     *
     * @param jobMaterial 作业材料
     */
    public void setJobMaterial(BigDecimal jobMaterial) {
        this.jobMaterial = jobMaterial;
    }

    /**
     * 返回作业机械。
     *
     * @return 作业机械
     */
    public BigDecimal getJobMachine() {
        return jobMachine;
    }

    /**
     * 设置作业机械。
     *
     * @param jobMachine 作业机械
     */
    public void setJobMachine(BigDecimal jobMachine) {
        this.jobMachine = jobMachine;
    }

    /**
     * 返回作业合计。
     *
     * @return 作业合计
     */
    public BigDecimal getJobTotal() {
        return jobTotal;
    }

    /**
     * 设置作业合计。
     *
     * @param jobTotal 作业合计
     */
    public void setJobTotal(BigDecimal jobTotal) {
        this.jobTotal = jobTotal;
    }

    /**
     * 返回定额人工。
     *
     * @return 定额人工
     */
    public BigDecimal getQuotaLabor() {
        return quotaLabor;
    }

    /**
     * 设置定额人工。
     *
     * @param quotaLabor 定额人工
     */
    public void setQuotaLabor(BigDecimal quotaLabor) {
        this.quotaLabor = quotaLabor;
    }

    /**
     * 返回定额材料。
     *
     * @return 定额材料
     */
    public BigDecimal getQuotaMaterial() {
        return quotaMaterial;
    }

    /**
     * 设置定额材料。
     *
     * @param quotaMaterial 定额材料
     */
    public void setQuotaMaterial(BigDecimal quotaMaterial) {
        this.quotaMaterial = quotaMaterial;
    }

    /**
     * 返回定额机械。
     *
     * @return 定额机械
     */
    public BigDecimal getQuotaMachine() {
        return quotaMachine;
    }

    /**
     * 设置定额机械。
     *
     * @param quotaMachine 定额机械
     */
    public void setQuotaMachine(BigDecimal quotaMachine) {
        this.quotaMachine = quotaMachine;
    }

    /**
     * 返回定额合计。
     *
     * @return 定额合计
     */
    public BigDecimal getQuotaTotal() {
        return quotaTotal;
    }

    /**
     * 设置定额合计。
     *
     * @param quotaTotal 定额合计
     */
    public void setQuotaTotal(BigDecimal quotaTotal) {
        this.quotaTotal = quotaTotal;
    }

    /**
     * 返回人工差异（%）。
     *
     * @return 人工差异，不可计算时为 {@code null}
     */
    public BigDecimal getDiffLabor() {
        return diffLabor;
    }

    /**
     * 设置人工差异（%）。
     *
     * @param diffLabor 人工差异
     */
    public void setDiffLabor(BigDecimal diffLabor) {
        this.diffLabor = diffLabor;
    }

    /**
     * 返回材料差异（%）。
     *
     * @return 材料差异，不可计算时为 {@code null}
     */
    public BigDecimal getDiffMaterial() {
        return diffMaterial;
    }

    /**
     * 设置材料差异（%）。
     *
     * @param diffMaterial 材料差异
     */
    public void setDiffMaterial(BigDecimal diffMaterial) {
        this.diffMaterial = diffMaterial;
    }

    /**
     * 返回机械差异（%）。
     *
     * @return 机械差异，不可计算时为 {@code null}
     */
    public BigDecimal getDiffMachine() {
        return diffMachine;
    }

    /**
     * 设置机械差异（%）。
     *
     * @param diffMachine 机械差异
     */
    public void setDiffMachine(BigDecimal diffMachine) {
        this.diffMachine = diffMachine;
    }

    /**
     * 返回合计差异（%）。
     *
     * @return 合计差异，不可计算时为 {@code null}
     */
    public BigDecimal getDiffTotal() {
        return diffTotal;
    }

    /**
     * 设置合计差异（%）。
     *
     * @param diffTotal 合计差异
     */
    public void setDiffTotal(BigDecimal diffTotal) {
        this.diffTotal = diffTotal;
    }

    /**
     * 返回差异标记。
     *
     * @return 差异标记，字典 {@code SW_DIFF_FLAG}
     */
    public String getThresholdFlag() {
        return thresholdFlag;
    }

    /**
     * 设置差异标记。
     *
     * @param thresholdFlag 差异标记
     */
    public void setThresholdFlag(String thresholdFlag) {
        this.thresholdFlag = thresholdFlag;
    }

    /**
     * 返回命中维度。
     *
     * @return 命中维度（「、」分隔）
     */
    public String getHitDimensions() {
        return hitDimensions;
    }

    /**
     * 设置命中维度。
     *
     * @param hitDimensions 命中维度
     */
    public void setHitDimensions(String hitDimensions) {
        this.hitDimensions = hitDimensions;
    }

    /**
     * 返回阈值快照。
     *
     * @return 本次判定所用阈值
     */
    public BigDecimal getThresholdValue() {
        return thresholdValue;
    }

    /**
     * 设置阈值快照。
     *
     * @param thresholdValue 阈值
     */
    public void setThresholdValue(BigDecimal thresholdValue) {
        this.thresholdValue = thresholdValue;
    }

    /**
     * 返回差异原因。
     *
     * @return 差异原因，可为 {@code null}
     */
    public String getDiffReason() {
        return diffReason;
    }

    /**
     * 设置差异原因。
     *
     * @param diffReason 差异原因
     */
    public void setDiffReason(String diffReason) {
        this.diffReason = diffReason;
    }

    /**
     * 返回差异原因最后修改人 ID。
     *
     * @return 修改人 ID
     */
    public String getReasonEditorId() {
        return reasonEditorId;
    }

    /**
     * 设置差异原因最后修改人 ID。
     *
     * @param reasonEditorId 修改人 ID
     */
    public void setReasonEditorId(String reasonEditorId) {
        this.reasonEditorId = reasonEditorId;
    }

    /**
     * 返回差异原因最后修改人姓名。
     *
     * @return 修改人姓名
     */
    public String getReasonEditor() {
        return reasonEditor;
    }

    /**
     * 设置差异原因最后修改人姓名。
     *
     * @param reasonEditor 修改人姓名
     */
    public void setReasonEditor(String reasonEditor) {
        this.reasonEditor = reasonEditor;
    }

    /**
     * 返回差异原因最后修改时间。
     *
     * @return 修改时间
     */
    public Date getReasonEditTime() {
        return reasonEditTime;
    }

    /**
     * 设置差异原因最后修改时间。
     *
     * @param reasonEditTime 修改时间
     */
    public void setReasonEditTime(Date reasonEditTime) {
        this.reasonEditTime = reasonEditTime;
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
     * 返回乐观锁版本号。
     *
     * @return 版本号
     */
    public Integer getVersion() {
        return version;
    }

    /**
     * 设置乐观锁版本号。
     *
     * @param version 版本号
     */
    public void setVersion(Integer version) {
        this.version = version;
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
     * 返回命中维度筛选条件（不落库）。
     *
     * @return 命中维度筛选值，可为 {@code null}
     */
    public String getHitDimension() {
        return hitDimension;
    }

    /**
     * 设置命中维度筛选条件（不落库）。
     *
     * @param hitDimension 命中维度筛选值
     */
    public void setHitDimension(String hitDimension) {
        this.hitDimension = hitDimension;
    }
}
