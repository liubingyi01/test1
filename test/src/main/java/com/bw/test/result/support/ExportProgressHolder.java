package com.bw.test.result.support;

import com.bw.test.result.dto.ExportProgressVO;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 导出任务进度进程内缓存（设计 06 §3.3「缓存键」、§7.1 {@code ExportProgressHolder}）。
 *
 * <p><b>作用</b>：后台导出任务把「已完成工程数 / 总数 / 状态 / 结果文件」写入
 * {@link ConcurrentHashMap}，前端按 {@code taskId} 轮询 {@code /result/exportProgress.do}
 * 读取，避免每次轮询都查库或重建文件。</p>
 *
 * <p><b>单节点语义</b>：不落 Redis、不跨节点共享。多节点部署时前端轮询可能命中另一节点而
 * 读不到进度——该已知缺陷由设计 §14 第 2 项承接，首版按单节点部署推进（与 01 的批次进度同源问题）。</p>
 *
 * <p><b>为什么不 {@code remove}</b>：01 的批次缓存在批次结束即清理，本缓存<b>保留</b>——
 * 导出任务完成后前端还要凭 {@code attId} 再查一次才能取文件，过早清理会让「已完成」的
 * 任务在轮询里变成查无此单。设计 §14 第 6 项确认首版不引入 TTL 清理任务，
 * 单条记录只有几十字节、任务量受人工点击频率约束，内存可控（已记入自检说明）。</p>
 *
 * @author 开发工程师
 */
@Component
public class ExportProgressHolder {

    /** 任务 ID → 进度快照。 */
    private final Map<String, Task> taskMap = new ConcurrentHashMap<String, Task>();

    /**
     * 登记一个新任务，初始状态 {@code RUNNING}。
     *
     * @param taskId 任务 ID，非空
     * @param total  待导出工程总数
     */
    public void init(String taskId, int total) {
        if (taskId == null) {
            return;
        }
        taskMap.put(taskId, new Task(taskId, total));
    }

    /**
     * 推进已完成工程数（后台任务每写完一个工程分节调用一次）。
     *
     * @param taskId 任务 ID，可为 {@code null}
     * @param done   已完成工程数
     */
    public void updateDone(String taskId, int done) {
        Task task = get(taskId);
        if (task != null) {
            task.setDone(done);
        }
    }

    /**
     * 标记任务完成并写入结果文件信息。
     *
     * @param taskId   任务 ID，可为 {@code null}
     * @param fileName 结果文件名
     * @param attId    框架附件 ID（前端凭此取流）
     * @param message  完成提示文案
     */
    public void markDone(String taskId, String fileName, String attId, String message) {
        Task task = get(taskId);
        if (task == null) {
            return;
        }
        task.setFileName(fileName);
        task.setAttId(attId);
        task.setMessage(message);
        task.setStatus(ExportProgressVO.STATUS_DONE);
        task.setDone(task.getTotal());
    }

    /**
     * 标记任务失败并记录失败原因（前端直接展示 {@code message}）。
     *
     * @param taskId  任务 ID，可为 {@code null}
     * @param message 失败原因
     */
    public void markFailed(String taskId, String message) {
        Task task = get(taskId);
        if (task == null) {
            return;
        }
        task.setMessage(message);
        task.setStatus(ExportProgressVO.STATUS_FAILED);
    }

    /**
     * 读取任务快照。
     *
     * @param taskId 任务 ID，可为 {@code null}
     * @return 任务快照；不存在（含进程重启后）返回 {@code null}，调用方按「任务已失效」处理
     */
    public Task get(String taskId) {
        if (taskId == null) {
            return null;
        }
        return taskMap.get(taskId);
    }

    /**
     * 导出任务进度快照：写线程后台更新，读线程轮询读取，故字段用 {@code volatile}。
     *
     * @author 开发工程师
     */
    public static class Task {

        /** 任务 ID。 */
        private final String taskId;

        /** 待导出工程总数（不变）。 */
        private final int total;

        /** 已完成工程数。 */
        private volatile int done;

        /** 任务状态，取值见 {@link ExportProgressVO}。 */
        private volatile String status = ExportProgressVO.STATUS_RUNNING;

        /** 结果文件名，进行中为 {@code null}。 */
        private volatile String fileName;

        /** 结果附件 ID，进行中为 {@code null}。 */
        private volatile String attId;

        /** 提示文案（提交回执 / 失败原因 / 完成提示）。 */
        private volatile String message;

        /**
         * 构造任务快照。
         *
         * @param taskId 任务 ID
         * @param total  待导出工程总数
         */
        public Task(String taskId, int total) {
            this.taskId = taskId;
            this.total = total;
        }

        /**
         * 计算进度百分比：分母为 0 时按「已完成即 100，否则 0」处理，结果夹在 0~100。
         *
         * @return 0~100 的百分比
         */
        public int getPercent() {
            if (ExportProgressVO.STATUS_DONE.equals(status)) {
                return 100;
            }
            if (total <= 0) {
                return done > 0 ? 100 : 0;
            }
            int percent = (int) (done * 100L / total);
            return percent < 0 ? 0 : (percent > 100 ? 100 : percent);
        }

        public String getTaskId() {
            return taskId;
        }

        public int getTotal() {
            return total;
        }

        public int getDone() {
            return done;
        }

        void setDone(int done) {
            this.done = done;
        }

        public String getStatus() {
            return status;
        }

        void setStatus(String status) {
            this.status = status;
        }

        public String getFileName() {
            return fileName;
        }

        void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getAttId() {
            return attId;
        }

        void setAttId(String attId) {
            this.attId = attId;
        }

        public String getMessage() {
            return message;
        }

        void setMessage(String message) {
            this.message = message;
        }
    }
}
