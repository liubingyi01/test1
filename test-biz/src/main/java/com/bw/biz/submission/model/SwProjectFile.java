package com.bw.biz.submission.model;

import com.bw.core.model.BaseModel;
import com.bw.core.model.IBaseModel;

/**
 * 送审文件实体，映射数据库表 {@code t_sw_project_file}。
 *
 * <p><b>作用</b>：记录一个送审文件的识别结果与择一排除状态。每个文件一条记录，
 * 与被排除与否无关——被择一排除的文件<b>保留在清单中</b>并置 {@code isExcluded=1}，
 * 不物理删除（设计 §3.2「择一规则不丢数据」）。</p>
 *
 * <p><b>附件契约</b>：附件本体由框架 {@code bw_attr_file} 管理，本表仅存
 * {@code att_id} 外键，下载走框架公共接口 {@code /sys/att/download.do}。</p>
 *
 * <p><b>边界</b>：{@code multiTypeHit} 为空串或 {@code null} 表示仅命中一种类型；
 * {@code fileTypeSource} 取值 NAME / CONTENT / NONE，用于排查识别来源。</p>
 *
 * @author 开发工程师
 */
public class SwProjectFile extends BaseModel implements IBaseModel {

    private static final long serialVersionUID = 1L;

    /** 主键。 */
    private String id;

    /** 所属工程 ID，对应 {@code t_sw_project.id}。 */
    private String projectId;

    /** 附件 ID，关联框架附件表 {@code bw_attr_file}；未走附件上传时为 {@code null}。 */
    private String attId;

    /** 原始文件名（不含路径），长度上限 255。 */
    private String fileName;

    /** 文件相对路径（含层级），长度上限 500。 */
    private String folderPath;

    /** 扩展名（统一小写，不含点）。 */
    private String fileExt;

    /** 文件大小（字节）。 */
    private Long fileSize;

    /** 识别出的文件类型，字典 {@code SW_FILE_TYPE}。 */
    private String fileType;

    /** 类型识别来源：NAME-文件名命中 / CONTENT-首个内容页命中 / NONE-未识别。 */
    private String fileTypeSource;

    /** 多类型命中备注，命中多种类型时写入，供人工核对。 */
    private String multiTypeHit;

    /** 是否被造价文件择一规则排除：0-否（保留） 1-是（已排除）。 */
    private Integer isExcluded;

    /** 排除原因，仅 {@code isExcluded=1} 时有值。 */
    private String excludeReason;

    /** 排序号，表示压缩包展开后的顺序。 */
    private Integer sortNo;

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

    public String getAttId() {
        return attId;
    }

    public void setAttId(String attId) {
        this.attId = attId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFolderPath() {
        return folderPath;
    }

    public void setFolderPath(String folderPath) {
        this.folderPath = folderPath;
    }

    public String getFileExt() {
        return fileExt;
    }

    public void setFileExt(String fileExt) {
        this.fileExt = fileExt;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public String getFileTypeSource() {
        return fileTypeSource;
    }

    public void setFileTypeSource(String fileTypeSource) {
        this.fileTypeSource = fileTypeSource;
    }

    public String getMultiTypeHit() {
        return multiTypeHit;
    }

    public void setMultiTypeHit(String multiTypeHit) {
        this.multiTypeHit = multiTypeHit;
    }

    public Integer getIsExcluded() {
        return isExcluded;
    }

    public void setIsExcluded(Integer isExcluded) {
        this.isExcluded = isExcluded;
    }

    public String getExcludeReason() {
        return excludeReason;
    }

    public void setExcludeReason(String excludeReason) {
        this.excludeReason = excludeReason;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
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
