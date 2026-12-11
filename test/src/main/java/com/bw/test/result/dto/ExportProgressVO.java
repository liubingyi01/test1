package com.bw.test.result.dto;

/**
 * 导出任务进度视图对象（设计 06 §5.2.4 {@code POST /result/exportProgress.do} 返回体，
 * 同时作为 {@code exportBatch} 转后台时的提交回执）。
 *
 * <p><b>作用</b>：工程数超过同步阈值（默认 50）时，{@code exportBatch} 立即返回本对象
 * （{@code status=RUNNING}），前端按 {@code taskId} 轮询进度；任务完成后
 * {@code status=DONE} 并带回 {@code attId} / {@code fileName}，前端凭 {@code attId}
 * 走框架附件接口 {@code /sys/att/download.do} 取文件。</p>
 *
 * <p><b>状态机</b>：{@code RUNNING → DONE | FAILED}，单向不可逆；进度缓存在进程内
 * （{@code ExportProgressHolder}，单节点语义，设计 §3.3），进程重启后任务记录丢失，
 * 前端轮询读不到时按「任务已失效，请重新导出」提示（见 {@code SwResultAppService}）。</p>
 *
 * <p><b>{@code downloadUrl} 与 {@code attId} 的取舍</b>：设计 §5.2.4 只给了
 * {@code downloadUrl}。框架附件下载实际要求以 {@code POST /sys/att/download.do}
 * 携带附件 ID（前端 {@code BwUpload} 的既有 idiom），裸 URL 直连取不到流，
 * 故<b>新增</b> {@code attId} 作为取流凭据，{@code downloadUrl} 仍按设计返回下载地址
 * 常量，两者并存以兼容设计的字面契约。</p>
 *
 * @author 开发工程师
 */
public class ExportProgressVO {

    /** 任务状态：进行中。 */
    public static final String STATUS_RUNNING = "RUNNING";

    /** 任务状态：已完成，文件已落附件表。 */
    public static final String STATUS_DONE = "DONE";

    /** 任务状态：失败，原因见 {@code message}。 */
    public static final String STATUS_FAILED = "FAILED";

    /** 框架附件下载地址（依据 {@code authConfig.xml:31} 放行；取流需带 {@code attId}）。 */
    public static final String DOWNLOAD_URL = "/sys/att/download.do";

    /** 导出任务 ID（轮询与防重的键）。 */
    private String taskId;

    /** 任务状态：{@code RUNNING} / {@code DONE} / {@code FAILED}。 */
    private String status;

    /** 待导出工程总数。 */
    private int total;

    /** 已完成的工程数（分节写入完成的工程数）。 */
    private int done;

    /** 进度百分比（0~100，由 {@code done / total} 计算，分母为 0 时取 0）。 */
    private int percent;

    /** 完成后的文件名；进行中为 {@code null}。 */
    private String fileName;

    /** 完成后的下载地址（框架附件接口地址常量）。 */
    private String downloadUrl;

    /** 完成后的附件 ID（前端凭此调 {@code /sys/att/download.do} 取文件流）。 */
    private String attId;

    /** 提示文案：进行中为「导出任务已提交，完成后可在下载中心获取」，失败为失败原因。 */
    private String message;

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getDone() {
        return done;
    }

    public void setDone(int done) {
        this.done = done;
    }

    public int getPercent() {
        return percent;
    }

    public void setPercent(int percent) {
        this.percent = percent;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public void setDownloadUrl(String downloadUrl) {
        this.downloadUrl = downloadUrl;
    }

    public String getAttId() {
        return attId;
    }

    public void setAttId(String attId) {
        this.attId = attId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
