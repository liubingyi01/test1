package com.bw.test.result.support;

import com.bw.attachment.dto.UploadInfo;
import com.bw.attachment.service.IAttachFileInfoService;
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
 * 导出文件的附件持久化（设计 06 §7.2 步骤 4「完成后落库为附件，
 * 以便通过 {@code /sys/att/download.do} 下载」）。
 *
 * <p><b>只服务异步导出</b>：同步路径直接把临时文件写进 response，不落附件表——
 * 落附件只用于「用户稍后从下载中心取件」，同步件当场就下完了，落库只会堆垃圾附件。
 * （设计 §14 第 6 项确认首版不做清理任务，因此更要少落库。）</p>
 *
 * <p><b>失败语义</b>：与 01 的 {@code SwAttachmentStore} 一致——上传失败返回
 * {@code null} 并记 WARN，<b>不抛异常</b>；由调用方把任务标记为 FAILED 并给出
 * 「导出文件保存失败，请重试」的提示，避免任务永久停在 RUNNING。</p>
 *
 * <p><b>附件业务类型</b>：{@link #ATTACH_TYPE}，遵循 {@code bw-attachment}
 * 的「{实体名}-{场景名}」命名规范（长度 &lt; 50）。</p>
 *
 * @author 开发工程师
 */
@Component
public class ExportAttachmentStore {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(ExportAttachmentStore.class);

    /** 附件业务类型：对比成果导出（{实体名}-{场景名}，规范上限 50 字符）。 */
    public static final String ATTACH_TYPE = "SwResult-export";

    /** 附件描述长度上限，避免超长值写库失败。 */
    private static final int MAX_DESC_LEN = 200;

    /** 框架附件服务。 */
    @Autowired
    private IAttachFileInfoService attachFileInfoService;

    /**
     * 把导出生成的 xlsx 写入框架附件表。
     *
     * @param file        磁盘上的导出文件，非空
     * @param fileName    展示文件名（含中文与时间戳），非空
     * @param mainId      业务主键（批量导出传 {@code null}，单工程导出可传工程 ID）
     * @param uploaderId  上传人 ID，可为 {@code null}（异步线程取不到用户时回填业务类型常量）
     * @return 附件 ID；无法持久化时返回 {@code null}（调用方须把任务置 FAILED）
     */
    public String persist(File file, String fileName, String mainId, String uploaderId) {
        if (file == null || !file.exists() || !file.isFile()) {
            return null;
        }
        UploadInfo info = new UploadInfo();
        info.setMainId(mainId);
        info.setFileName(fileName);
        info.setFileType(ATTACH_TYPE);
        info.setDesc(truncate(fileName, MAX_DESC_LEN));
        info.setFileSize(BigDecimal.valueOf(file.length()));
        /*
         * 上传人：异步导出跑在线程池里，取不到 Web 上下文用户，此时按 01 模块
         * SwAttachmentStore 的既有约定回填业务类型常量，不伪造用户 ID 也不留空
         * （框架附件表该列参与列表检索，留空会写出不可检索的附件行）。
         */
        info.setUploaderId(uploaderId == null || uploaderId.trim().isEmpty() ? ATTACH_TYPE : uploaderId.trim());

        InputStream in = null;
        try {
            in = new FileInputStream(file);
            String attId = attachFileInfoService.upload(in, info);
            if (attId == null || attId.trim().isEmpty()) {
                LOG.warn("导出文件附件化未返回附件ID file=" + fileName);
                return null;
            }
            return attId;
        } catch (IOException e) {
            LOG.warn("导出文件附件化失败 file=" + fileName + "，原因=" + e.getMessage());
            return null;
        } catch (RuntimeException e) {
            // 未配置存储策略等场景框架抛运行时异常，同样降级，不影响调用方的状态机
            LOG.warn("导出文件附件化异常 file=" + fileName + "，原因=" + e.getMessage());
            return null;
        } finally {
            // 必须关流：调用方在任务收尾时要删临时文件，Windows 下句柄未释放会删不掉
            closeQuietly(in);
        }
    }

    /**
     * 静默关闭上传流。
     *
     * <p><b>作用</b>：保证导出临时文件在任何分支（正常返回、IO 异常、框架运行时异常）
     * 都不被本进程占用，调用方随后删除临时文件才能成功。</p>
     *
     * @param in 待关闭的输入流，可为 {@code null}
     */
    private void closeQuietly(InputStream in) {
        if (in == null) {
            return;
        }
        try {
            in.close();
        } catch (IOException e) {
            LOG.warn("导出文件上传流关闭失败，原因=" + e.getMessage());
        }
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
}
