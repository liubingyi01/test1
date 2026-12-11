package com.bw.biz.matchjob.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 作业匹配结果实体，映射数据库表 {@code t_sw_job_match}（设计 03 §4.2 / §5.3）。
 *
 * <p><b>作用</b>：承载 UC-001（定额编码精确匹配）与 UC-002（关键字模糊匹配）的逐条产出，
 * 一行 = 一条源条目的匹配结论。既是落库实体，也直接承载匹配结果列表的查询条件
 * （{@code projectId} / {@code sourceType} / {@code matchStatus} / {@code sourceCode} /
 * {@code sourceName} / 候选数 &gt;1 过滤），复用 {@code ExtendController.load} 时无需额外请求 DTO。</p>
 *
 * <p><b>「未匹配零静默」的承载（BR-003）</b>：未命中的源条目<b>同样落本表</b>，
 * {@code matchStatus = UNMATCHED} 且 {@code unmatchReason} 写明原因（逐字对齐设计 §5.2.4：
 * 「定额编码在全库无命中」/「定额编码格式异常」/「关键字无命中」/「标准作业价库不可用」/
 * 「标准作业库不可用」）。<b>不丢弃、不补占位</b>，这样未匹配清单无需另开一张表。</p>
 *
 * <p><b>四维基准冗余（设计 §4.2 冗余设计说明）</b>：{@code laborQuota} 等四列冗余自
 * {@code t_sw_std_job_ref}，目的是让 05 模块<b>不依赖</b>标准作业表（该表在三库接入后可能被替换或停用）。</p>
 *
 * <p><b>幂等约束</b>：本表<b>不设唯一键</b>。{@code (project_id, source_type, source_id)}
 * 表达「一条源条目一条匹配结果」，但源条目本身可重算，故靠「按 {@code projectId} 先删后插 +
 * 同一事务」保证幂等（设计 §3.3 ①/②）。</p>
 *
 * <p><b>候选字段边界（设计 §12.1 风险 6 / §14 第 6 项）</b>：{@code candidateIds} 上限 1000 字符
 * （约容纳 25 个 40 位 ID）。候选超过上限时<b>只记 {@code candidateCount} 不记全部 ID</b>，
 * 候选弹窗按 {@code quota_code} 实时重查（{@code SwJobMatchAppService#candidates} 的分支）。</p>
 *
 * @author 开发工程师
 */
public class SwJobMatch extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 所属工程 ID，对应 {@code t_sw_project.id}。 */
    private String projectId;

    /** 来源类型，字典 {@code SW_MATCH_SOURCE}：QUOTA-定额条目 / PROPOSAL-技术实施方案。 */
    private String sourceType;

    /** 来源条目 ID（{@code t_sw_quota_item.id} 或 {@code t_sw_proposal_item.id}）。 */
    private String sourceId;

    /** 来源条目名称（项目名称 / 工作事项），长度上限 500。 */
    private String sourceName;

    /** 来源编码（定额编码）；PROPOSAL 时为空。 */
    private String sourceCode;

    /** 来源数量（定额数量 / 工作量数值）；未取到时为空。 */
    private BigDecimal sourceQty;

    /** 来源单位，长度上限 50。 */
    private String sourceUnit;

    /** 命中的标准作业条目 ID；未匹配为空。 */
    private String jobId;

    /** 命中的标准作业条目名称；未匹配为空（前端显示「—」）。 */
    private String jobName;

    /** 作业条目的设备/项目单位。 */
    private String jobUnit;

    /** 作业侧人工消耗量基准（冗余，供 05 直接读，避免 join）。 */
    private BigDecimal laborQuota;

    /** 作业侧材料消耗量基准（冗余）。 */
    private BigDecimal materialQuota;

    /** 作业侧机械消耗量基准（冗余）。 */
    private BigDecimal machineQuota;

    /** 作业侧合计消耗量基准（冗余）。 */
    private BigDecimal totalQuota;

    /** 匹配状态，字典 {@code SW_MATCH_STATUS}：MATCHED-已匹配 / UNMATCHED-未匹配。 */
    private String matchStatus;

    /** 候选条数；&gt;1 表示存在多条候选（前端高亮并标注「存在多条候选」）。 */
    private Integer candidateCount;

    /** 候选作业条目 ID 列表（逗号分隔，上限 1000 字符）；超限时只留 {@code candidateCount}。 */
    private String candidateIds;

    /** 命中的关键字（PROPOSAL 时）；QUOTA 时为空。 */
    private String matchedKeyword;

    /** 未匹配原因，长度上限 300；已匹配时为空。 */
    private String unmatchReason;

    /** 数据标注：工作量缺失 / 存在多条候选 等，长度上限 300。 */
    private String dataIssue;

    /**
     * 查询辅助条件：仅看多候选行（设计 §5.2.2 {@code candidateMoreThanOne}）。
     *
     * <p><b>不落库</b>——本字段仅用于承载 {@code load} 请求的过滤条件，Mapper 据此追加
     * {@code candidate_count > 1}；因不参与 insert/update，故不写入结果集。</p>
     */
    private Boolean candidateMoreThanOne;

    /** 创建人（登录名）。 */
    private String creator;

    /** 创建人 ID。 */
    private String creatorUserId;

    /** 创建时间。 */
    private Date createTime;

    /** 更新时间。 */
    private Date updateTime;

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

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getSourceId() {
        return sourceId;
    }

    public void setSourceId(String sourceId) {
        this.sourceId = sourceId;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }

    public BigDecimal getSourceQty() {
        return sourceQty;
    }

    public void setSourceQty(BigDecimal sourceQty) {
        this.sourceQty = sourceQty;
    }

    public String getSourceUnit() {
        return sourceUnit;
    }

    public void setSourceUnit(String sourceUnit) {
        this.sourceUnit = sourceUnit;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    public String getJobUnit() {
        return jobUnit;
    }

    public void setJobUnit(String jobUnit) {
        this.jobUnit = jobUnit;
    }

    public BigDecimal getLaborQuota() {
        return laborQuota;
    }

    public void setLaborQuota(BigDecimal laborQuota) {
        this.laborQuota = laborQuota;
    }

    public BigDecimal getMaterialQuota() {
        return materialQuota;
    }

    public void setMaterialQuota(BigDecimal materialQuota) {
        this.materialQuota = materialQuota;
    }

    public BigDecimal getMachineQuota() {
        return machineQuota;
    }

    public void setMachineQuota(BigDecimal machineQuota) {
        this.machineQuota = machineQuota;
    }

    public BigDecimal getTotalQuota() {
        return totalQuota;
    }

    public void setTotalQuota(BigDecimal totalQuota) {
        this.totalQuota = totalQuota;
    }

    public String getMatchStatus() {
        return matchStatus;
    }

    public void setMatchStatus(String matchStatus) {
        this.matchStatus = matchStatus;
    }

    public Integer getCandidateCount() {
        return candidateCount;
    }

    public void setCandidateCount(Integer candidateCount) {
        this.candidateCount = candidateCount;
    }

    public String getCandidateIds() {
        return candidateIds;
    }

    public void setCandidateIds(String candidateIds) {
        this.candidateIds = candidateIds;
    }

    public String getMatchedKeyword() {
        return matchedKeyword;
    }

    public void setMatchedKeyword(String matchedKeyword) {
        this.matchedKeyword = matchedKeyword;
    }

    public String getUnmatchReason() {
        return unmatchReason;
    }

    public void setUnmatchReason(String unmatchReason) {
        this.unmatchReason = unmatchReason;
    }

    public String getDataIssue() {
        return dataIssue;
    }

    public void setDataIssue(String dataIssue) {
        this.dataIssue = dataIssue;
    }

    public Boolean getCandidateMoreThanOne() {
        return candidateMoreThanOne;
    }

    public void setCandidateMoreThanOne(Boolean candidateMoreThanOne) {
        this.candidateMoreThanOne = candidateMoreThanOne;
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

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
