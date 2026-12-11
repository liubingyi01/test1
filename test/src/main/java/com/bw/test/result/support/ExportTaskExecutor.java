package com.bw.test.result.support;

import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 导出专用线程池执行器（设计 06 §3.3「性能与容量」②、§7.1 {@code ExportTaskExecutor}）。
 *
 * <p><b>作用</b>：批量导出的工程数超过同步阈值（默认 50）时，把「逐工程查库 + 流式写
 * xlsx + 落附件」从 Web 线程剥离，接口立即返回 {@code taskId}，前端轮询进度。</p>
 *
 * <p><b>容量参数</b>：核心 2 / 最大 4 / 队列 50。低于 01 模块导入池（4/8/200）是刻意为之——
 * 一次导出可能覆盖数百工程并持有 SXSSF 窗口与查询结果集，属于<b>内存重</b>任务，
 * 并发放大比导入更容易 OOM；队列满时 {@link ThreadPoolExecutor.AbortPolicy}
 * 直接拒绝，由调用方把任务置 FAILED 并提示稍后重试，避免任务被静默丢弃后前端永久 RUNNING。</p>
 *
 * <p><b>不与 01 的导入池共用</b>：设计 §3.3 写「与 01 的异步解析同一套执行器」，
 * 但导入任务单次可跑数分钟，共用会让导出长时间排队（用户点了「导出」却不知道在排队），
 * 反之导出也会挤占导入的解析并发。改为<b>同构但独立</b>的两个池，
 * 互不饿死；代价是多 2 个核心线程，可接受（已记入自检偏差清单）。</p>
 *
 * <p><b>不用 Quartz</b>：工程未集成 {@code bw-quartz}，且本模块无周期任务需求（§3.3）。</p>
 *
 * <p><b>生命周期</b>：容器关闭时 {@code @PreDestroy} 优雅停机，在途任务最多等 30s。</p>
 *
 * @author 开发工程师
 */
@Component
public class ExportTaskExecutor {

    /** 核心线程数（导出为内存重任务，刻意压低并发）。 */
    private static final int CORE_POOL_SIZE = 2;

    /** 最大线程数。 */
    private static final int MAX_POOL_SIZE = 4;

    /** 队列容量。 */
    private static final int QUEUE_CAPACITY = 50;

    /** 空闲线程存活时间（秒）。 */
    private static final long KEEP_ALIVE_SECONDS = 60L;

    /** 优雅停机等待时长（秒）。 */
    private static final long SHUTDOWN_AWAIT_SECONDS = 30L;

    /** 底层线程池，便于单测注入与断言。 */
    private final ThreadPoolExecutor executor;

    /**
     * 构造执行器：按设计参数初始化线程池，线程命名 {@code sw-export-N} 且为守护线程。
     */
    public ExportTaskExecutor() {
        final AtomicInteger seq = new AtomicInteger(1);
        ThreadFactory factory = new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "sw-export-" + seq.getAndIncrement());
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
     * 提交一个后台导出任务。
     *
     * @param task 待执行任务，非空
     * @throws RejectedExecutionException 线程池与队列已满，或执行器已关闭
     */
    public void submit(Runnable task) {
        executor.execute(task);
    }

    /**
     * 当前排队任务数，供监控与自检使用。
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
     * 容器关闭时优雅停机：不再接收新任务，在途任务最多等 30 秒后强制中断。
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
