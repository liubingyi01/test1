package com.bw.biz.matchjob.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

import java.util.Date;

/**
 * 标准作业关键字实体，映射数据库表 {@code t_sw_std_job_keyword}（设计 03 §4.2 / §5.3）。
 *
 * <p><b>作用</b>：承载「关键字 → 标准作业条目」的多对一映射，供 UC-002 技术实施方案
 * 工作量匹配使用（BR-005）。匹配算法取<b>最长命中关键字</b>：因为关键字越长，
 * 语义越具体，误匹配概率越低（例如「更换隔离开关」优先于「隔离开关」）。</p>
 *
 * <p><b>{@code priority} 的语义</b>：仅用于<b>同长度</b>关键字的排序（设计 §4.2 逐列说明
 * 「同长度排序号」）。设计 §7.2 步骤 4 的「仍不唯一取 priority 最前」即指此，
 * 长度不同时长度优先，长度相同时才比较本列。</p>
 *
 * <p><b>唯一性约束</b>：{@code idx_keyword} 与 {@code idx_job_id} 均为<b>普通索引非唯一</b>
 * ——同一关键字可指向多个作业条目（多候选），同一作业条目也可配置多个关键字。</p>
 *
 * <p><b>只读约束</b>：与 {@link SwStdJobRef} 同为只读映射表，关键字增量导入走
 * {@code docs/sql/03-init-data.sql}，本模块不提供维护接口（设计 §12.1 风险 4）。</p>
 *
 * @author 开发工程师
 */
public class SwStdJobKeyword extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 关键字，长度上限 200；长度即匹配优先级依据（BR-005 取最长）。 */
    private String keyword;

    /** 关联的标准作业条目 ID（{@code t_sw_std_job_ref.id}），长度上限 40。 */
    private String jobId;

    /** 同长度关键字的排序号，越小越优先。 */
    private Integer priority;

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

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer priority) {
        this.priority = priority;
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
