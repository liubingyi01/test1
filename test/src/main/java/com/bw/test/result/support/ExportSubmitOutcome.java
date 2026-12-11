package com.bw.test.result.support;

import com.bw.test.result.dto.ExportProgressVO;

import java.io.File;

/**
 * 导出提交的三态结果（{@code SwResultAppService.exportBatch / exportOne} 的返回）。
 *
 * <p><b>为什么需要三态</b>：设计 §5.2.3 / §5.2.5 的两个导出接口都写文件流，
 * 但同一入口有三种结局——① 校验不通过（返回 {@code BwResult.fail} 的 JSON，不出文件）；
 * ② 同步出文件（写 response 流）；③ 超阈值转后台（返回 {@code ExportProgressVO} 的 JSON）。
 * 用一个返回对象表达三态，Controller 只需按状态分支写响应，
 * 校验/门禁/阈值判断全部留在事务层，Controller 不掺业务。</p>
 *
 * <p><b>为什么 {@code File} 出现在这里而不是 DTO 里</b>：临时文件是服务端内部产物，
 * 绝不上送前端，故本类落在 {@code support} 包（{@code dto} 包按
 * {@code com.bw.test.package-info} 约定只放请求/响应对象）。
 * 文件的生命周期归调用方：写完响应后必须 {@link ExportFileStore#quietDelete(File)}。</p>
 *
 * @author 开发工程师
 */
public class ExportSubmitOutcome {

    /** 结局：校验不通过，只回失败文案。 */
    public static final String MODE_REJECT = "REJECT";

    /** 结局：已生成文件，调用方把文件写进响应流。 */
    public static final String MODE_FILE = "FILE";

    /** 结局：已转后台任务，调用方回进度对象。 */
    public static final String MODE_TASK = "TASK";

    /** 结局类型。 */
    private final String mode;

    /** 同步文件（仅 {@link #MODE_FILE}）。 */
    private final File file;

    /** 文件名（{@link #MODE_FILE} 为下载名；{@link #MODE_TASK} 为预期名）。 */
    private final String fileName;

    /** 后台任务进度（仅 {@link #MODE_TASK}）。 */
    private final ExportProgressVO progress;

    /** 提示文案（{@link #MODE_REJECT} 为拒绝原因；{@link #MODE_FILE} 可为空表提示）。 */
    private final String message;

    /**
     * 构造结局。
     *
     * @param mode     结局类型
     * @param file     同步文件，可为 {@code null}
     * @param fileName 文件名，可为 {@code null}
     * @param progress 进度对象，可为 {@code null}
     * @param message  文案，可为 {@code null}
     */
    private ExportSubmitOutcome(String mode, File file, String fileName,
                                ExportProgressVO progress, String message) {
        this.mode = mode;
        this.file = file;
        this.fileName = fileName;
        this.progress = progress;
        this.message = message;
    }

    /**
     * 构造「校验不通过」结局。
     *
     * @param message 拒绝文案（逐字取设计 §5.2.3 / §5.2.5 的约定文案）
     * @return 结局
     */
    public static ExportSubmitOutcome reject(String message) {
        return new ExportSubmitOutcome(MODE_REJECT, null, null, null, message);
    }

    /**
     * 构造「已出文件」结局。
     *
     * @param file     已生成的临时文件（调用方负责写流后删除）
     * @param fileName 下载文件名（可含空表标记）
     * @param message  附加提示，可为 {@code null}
     * @return 结局
     */
    public static ExportSubmitOutcome file(File file, String fileName, String message) {
        return new ExportSubmitOutcome(MODE_FILE, file, fileName, null, message);
    }

    /**
     * 构造「已转后台」结局。
     *
     * @param progress 任务进度（含 {@code taskId}）
     * @return 结局
     */
    public static ExportSubmitOutcome task(ExportProgressVO progress) {
        return new ExportSubmitOutcome(MODE_TASK, null, null, progress,
                progress == null ? null : progress.getMessage());
    }

    /**
     * 是否校验不通过。
     *
     * @return 是返回 {@code true}
     */
    public boolean isRejected() {
        return MODE_REJECT.equals(mode);
    }

    /**
     * 是否已转后台任务。
     *
     * @return 是返回 {@code true}
     */
    public boolean isTask() {
        return MODE_TASK.equals(mode);
    }

    /**
     * 是否已生成同步文件。
     *
     * @return 是返回 {@code true}
     */
    public boolean isFile() {
        return MODE_FILE.equals(mode);
    }

    public String getMode() {
        return mode;
    }

    public File getFile() {
        return file;
    }

    public String getFileName() {
        return fileName;
    }

    public ExportProgressVO getProgress() {
        return progress;
    }

    public String getMessage() {
        return message;
    }
}
