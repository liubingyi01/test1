package com.bw.test.submission.support;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 批次进度进程内缓存（设计 §3.3「缓存键」与「并发与幂等」⑥）。
 *
 * <p><b>作用</b>：异步导入任务把「已处理工程数 / 总数」写入进程内
 * {@link ConcurrentHashMap}，前端按批次 ID 轮询 {@code /submission/batchProgress.do}
 * 读取，避免每次轮询都查库。</p>
 *
 * <p><b>关键约束（单节点语义）</b>：本缓存不落 Redis、不跨节点共享。多节点部署时
 * 前端轮询可能命中另一节点而读不到进度——该已知缺陷已登记设计 §14 待确认第 1 项，
 * 首版按单节点部署推进。</p>
 *
 * <p><b>内存边界</b>：批次完成后调用 {@link #remove(String)} 及时清理，
 * 避免缓存无界增长；调用方在 {@code finally} 中清理。</p>
 *
 * @author 开发工程师
 */
@Component
public class BatchProgressHolder {

    /** 批次 ID → 进度快照。 */
    private final Map<String, Progress> progressMap = new ConcurrentHashMap<String, Progress>();

    /**
     * 新建或重置一个批次的进度。
     *
     * @param batchId   批次 ID，非空
     * @param total     待处理工程总数
     */
    public void init(String batchId, int total) {
        if (batchId == null) {
            return;
        }
        progressMap.put(batchId, new Progress(total));
    }

    /**
     * 推进已处理工程数并刷新百分比。
     *
     * @param batchId 批次 ID，非空
     * @param done    已处理工程数
     */
    public void updateDone(String batchId, int done) {
        if (batchId == null) {
            return;
        }
        Progress p = progressMap.get(batchId);
        if (p != null) {
            p.setDone(done);
        }
    }

    /**
     * 读取批次进度快照。
     *
     * @param batchId 批次 ID，非空
     * @return 进度快照；不存在时返回 {@code null}（调用方需回退到查库）
     */
    public Progress get(String batchId) {
        if (batchId == null) {
            return null;
        }
        return progressMap.get(batchId);
    }

    /**
     * 移除批次进度缓存，批次结束后调用，控制内存占用。
     *
     * @param batchId 批次 ID，可为 {@code null}
     */
    public void remove(String batchId) {
        if (batchId == null) {
            return;
        }
        progressMap.remove(batchId);
    }

    /**
     * 批次进度快照。
     *
     * @author 开发工程师
     */
    public static class Progress {

        /** 待处理工程总数。 */
        private final int total;

        /** 已处理工程数。 */
        private volatile int done;

        /**
         * 构造进度快照。
         *
         * @param total 待处理工程总数
         */
        public Progress(int total) {
            this.total = total;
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

        /**
         * 计算进度百分比，分母为 0 时返回 0，避免除零。
         *
         * @return 0~100 的百分比
         */
        public int getPercent() {
            if (total <= 0) {
                return done > 0 ? 100 : 0;
            }
            int percent = (int) (done * 100L / total);
            if (percent > 100) {
                percent = 100;
            }
            return percent < 0 ? 0 : percent;
        }
    }
}
