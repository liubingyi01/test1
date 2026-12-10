package com.bw.test.submission.support;

import com.bw.attachment.dto.UploadAttachFileInfo;
import com.bw.attachment.dto.UploadInfo;
import com.bw.attachment.service.IAttachFileInfoService;
import com.bw.test.extract.support.AttachmentFileStore;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;

/**
 * 送审文件的附件持久化支撑类——把解析阶段的物理文件写入框架附件表
 * {@code bw_attr_file}，并回传 {@code att_id} 供下游模块再次取流。
 *
 * <p><b>为什么需要它（设计 01 §6.3「附件补充契约」）</b>：设计对
 * {@code t_sw_project_file.att_id} 的字段注释原文是「附件ID（bw-attachment 上传后返回，
 * 关联 bw_attr_file）」，即文件本体归框架附件表管，业务表只存外键。本期实现补齐这条既定契约。</p>
 *
 * <p><b>为什么不能沿用临时目录</b>：批量导入的解析临时目录在批次结束即被
 * {@code cleanTempDir} 整目录删除；而 {@code /reprocess} 重跑失败工程需要<b>再次读取原始文件</b>。
 * 只把临时目录留住的方案会让 reprocess 永久失效，因此文件必须持久化。</p>
 *
 * <p><b>输入输出语义</b>：输入是磁盘上已解压/已转存的文件；输出是该文件在
 * {@code bw_attr_file} 中的附件 ID。上传失败返回 {@code null}（<b>不抛异常</b>）——
 * 附件化是「尽力而为」的增强，失败时该文件退化为「无附件」，
 * 不应让整批导入失败（设计 01 §3.3 可用性：逐工程 try-catch）。</p>
 *
 * <p><b>附件业务类型</b>：取 {@link #ATTACH_TYPE}，格式遵循
 * {@code bw-attachment} 命名规范「{实体名}-{场景名}」，长度小于 50。</p>
 *
 * <p><b>幂等</b>：同一物理文件重复上传会产生<b>不同</b>的 attId（附件表不按内容去重）。
 * 调用方须保证同一工程只落一次；重跑工程时由 {@code /reprocess} 复用已有 attId。</p>
 *
 * @author 开发工程师
 */
@Component
public class SwAttachmentStore implements AttachmentFileStore {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(SwAttachmentStore.class);

    /** 附件业务类型：送审资料（{实体名}-{场景名}，规范上限 50 字符）。 */
    public static final String ATTACH_TYPE = "SwProjectFile-submission";

    /** 附件描述上限，避免超长值写库失败。 */
    private static final int MAX_DESC_LEN = 200;

    /** 框架附件服务。 */
    @Autowired
    private IAttachFileInfoService attachFileInfoService;

    /**
     * 把一个物理文件写入框架附件表，返回附件 ID。
     *
     * <p><b>作用</b>：{@code bw_attr_file} 落库的唯一入口，供 01 的解析任务体在
     * 「工程落库后、提取调用前」调用。</p>
     *
     * <p><b>入参语义</b>：{@code file} 为磁盘上的真实文件（压缩包已解压或散装上传已转存）；
     * {@code mainId} 用于把附件挂到业务主键上（本期传工程 ID），可为 {@code null}；
     * {@code displayName} 为展示名（压缩包内相对路径的最后一段），可为 {@code null}。</p>
     *
     * <p><b>关键边界</b>：<br>
     * ① {@code file} 为 {@code null}、不存在或不是普通文件 → 直接返回 {@code null}，不抛异常；<br>
     * ② 上传过程中任何 {@link IOException} / {@link RuntimeException} 一律被捕获并降级为
     * {@code null}，只记 WARN 日志——附件化失败不能让整批导入失败；<br>
     * ③ 流在本方法内用 try-with-resources 关闭，调用方无需负责。</p>
     *
     * @param file        物理文件，可为 {@code null}
     * @param mainId      业务主键（工程 ID），可为 {@code null}
     * @param displayName 展示文件名，可为 {@code null}
     * @return 附件 ID；无法持久化时返回 {@code null}
     */
    public String persist(File file, String mainId, String displayName) {
        if (file == null || !file.exists() || !file.isFile()) {
            return null;
        }
        String fileName = resolveDisplayName(displayName, file);

        UploadInfo info = new UploadInfo();
        info.setMainId(mainId);
        info.setFileName(fileName);
        info.setFileType(ATTACH_TYPE);
        info.setDesc(truncate(fileName, MAX_DESC_LEN));
        info.setFileSize(BigDecimal.valueOf(file.length()));
        info.setUploaderId(ATTACH_TYPE);

        InputStream in = null;
        try {
            in = new FileInputStream(file);
            String attId = attachFileInfoService.upload(in, info);
            if (attId == null || attId.trim().isEmpty()) {
                LOG.warn("送审文件附件化未返回附件ID file=" + fileName);
                return null;
            }
            return attId;
        } catch (IOException e) {
            LOG.warn("送审文件附件化失败 file=" + fileName + "，原因=" + e.getMessage());
            return null;
        } catch (RuntimeException e) {
            // 框架附件服务在未配置存储策略等场景会抛运行时异常，同样降级处理
            LOG.warn("送审文件附件化异常 file=" + fileName + "，原因=" + e.getMessage());
            return null;
        } finally {
            closeQuietly(in);
        }
    }

    /**
     * 按附件 ID 取回文件流，供下游模块（02 工程造价信息提取）读取原始文件。
     *
     * <p><b>作用</b>：{@link AttachmentFileStore} 契约的实现——02 侧不再依赖
     * 「相对路径 + JVM 工作目录」这种必然失效的定位方式。</p>
     *
     * <p><b>关键边界</b>：{@code attId} 为空、附件不存在或框架抛异常时返回
     * {@code null}（不抛异常），由调用方跳过该文件，不因单个文件缺失而整体失败。</p>
     *
     * @param attId 附件 ID，可为 {@code null}
     * @return 文件输入流（调用方负责关闭）；无法取得时返回 {@code null}
     */
    @Override
    public InputStream openStream(String attId) {
        if (attId == null || attId.trim().isEmpty()) {
            return null;
        }
        try {
            UploadAttachFileInfo info = attachFileInfoService.downLoad(attId);
            if (info == null || info.getData() == null) {
                LOG.warn("附件流为空 attId=" + attId);
                return null;
            }
            return info.getData();
        } catch (IOException e) {
            LOG.warn("附件取流失败 attId=" + attId + "，原因=" + e.getMessage());
            return null;
        } catch (RuntimeException e) {
            LOG.warn("附件取流异常 attId=" + attId + "，原因=" + e.getMessage());
            return null;
        }
    }

    /**
     * 按附件 ID 取回文件名，用于下游按扩展名判断文件格式。
     *
     * <p><b>边界</b>：附件不存在、记录无文件名或框架异常时返回 {@code null}，
     * 调用方应退回使用业务表里已存的 {@code file_name}。</p>
     *
     * @param attId 附件 ID，可为 {@code null}
     * @return 附件原名；无法取得时返回 {@code null}
     */
    @Override
    public String fileName(String attId) {
        if (attId == null || attId.trim().isEmpty()) {
            return null;
        }
        try {
            com.bw.attachment.model.AttachFileInfo info =
                    attachFileInfoService.queryAttachFileById(attId);
            return info == null ? null : info.getFileName();
        } catch (RuntimeException e) {
            LOG.warn("附件信息查询失败 attId=" + attId + "，原因=" + e.getMessage());
            return null;
        }
    }

    /**
     * 决定落库的展示文件名：优先用调用方给的展示名，其次退回物理文件名。
     *
     * @param displayName 调用方给的展示名，可为 {@code null} / 空
     * @param file        物理文件，非空
     * @return 非空的展示文件名
     */
    private String resolveDisplayName(String displayName, File file) {
        if (displayName != null && !displayName.trim().isEmpty()) {
            return displayName.trim();
        }
        return file.getName();
    }

    /**
     * 按字符数截断。
     *
     * @param value 原值，可为 {@code null}
     * @param max   最大长度
     * @return 截断后的值；{@code null} 转为空串
     */
    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    /**
     * 静默关闭流，关闭失败不抛出（清理动作属尽力而为）。
     *
     * @param in 待关闭的流，可为 {@code null}
     */
    private void closeQuietly(InputStream in) {
        if (in == null) {
            return;
        }
        try {
            in.close();
        } catch (IOException ignored) {
            // 关闭失败不影响业务结果
        }
    }
}
