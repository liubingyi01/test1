package com.bw.test.submission.support;

import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 导入解析专用线程池执行器（设计 §3.3「性能与容量」①、§7.1「异步执行器」）。
 *
 * <p><b>作用</b>：把耗时的解压 / 识别 / 聚合 / 落库从 Web 线程剥离，接口拿到
 * 批次 ID 后立即返回，前端轮询 {@code batchProgress.do} 获取进度。</p>
 *
 * <p><b>容量参数</b>：核心 4 / 最大 8 / 队列 200，与设计 §3.3 一致；
 * 队列满时采用 {@link ThreadPoolExecutor.AbortPolicy}，由调用方捕获
 * {@link java.util.concurrent.RejectedExecutionException} 并把批次置 FAILED，
 * 避免任务被静默丢弃后前端永久停在 RUNNING。</p>
 *
 * <p><b>不使用 Quartz</b>：依据设计 §3.3「定时任务 / 消息监听」——本模块无周期性任务需求，
 * 且工程未集成 {@code bw-quartz}，引入会带来未启用组件依赖。</p>
 *
 * <p><b>生命周期</b>：容器关闭时 {@code @PreDestroy} 优雅停机，等待在途任务 30s。</p>
 *
 * @author 开发工程师
 */
@Component
public class SwImportTaskExecutor {

    /** 核心线程数。 */
    private static final int CORE_POOL_SIZE = 4;

    /** 最大线程数。 */
    private static final int MAX_POOL_SIZE = 8;

    /** 队列容量。 */
    private static final int QUEUE_CAPACITY = 200;

    /** 空闲线程存活时间（秒）。 */
    private static final long KEEP_ALIVE_SECONDS = 60L;

    /** 优雅停机等待时长（秒）。 */
    private static final long SHUTDOWN_AWAIT_SECONDS = 30L;

    /** 底层的 Spring 无关线程池，便于单元测试注入与断言。 */
    private final ThreadPoolExecutor executor;

    /**
     * 构造执行器，按设计参数初始化线程池。
     *
     * <p>线程命名为 {@code sw-import-N}，便于日志与线程快照定位。</p>
     */
    public SwImportTaskExecutor() {
        final AtomicInteger seq = new AtomicInteger(1);
        ThreadFactory factory = new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "sw-import-" + seq.getAndIncrement());
                t.setDaemon(true);
                return t;
            }
        };
        this.executor = new ThreadPoolExecutor(
                CORE_POOL_SIZE, MAX_POOL_SIZE, KEEP_ALIVE_SECONDS, TimeUnit.SECONDS,
                new ArrayBlockingQueue<Runnable>(QUEUE_CAPACITY),
                factory,
                new ThreadPoolExecutor.AbortPolicy());
    }

    /**
     * 提交一个解析任务。
     *
     * @param task 待执行任务，非空
     * @throws java.util.concurrent.RejectedExecutionException 线程池已满或已关闭
     */
    public void submit(Runnable task) {
        executor.execute(task);
    }

    /**
     * 当前队列中等待执行的任务数，供监控与自检使用。
     *
     * @return 队列长度
     */
    public int getQueuedCount() {
        return executor.getQueue().size();
    }

    /**
     * 当前活跃线程数，供监控与自检使用。
     *
     * @return 活跃线程数
     */
    public int getActiveCount() {
        return executor.getActiveCount();
    }

    /**
     * 容器关闭时优雅停机：停止接收新任务，等待在途任务至多 30 秒，
     * 超时则强制中断，防止进程退出被长时间阻塞。
     */
    @PreDestroy
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(SHUTDOWN_AWAIT_SECONDS, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
