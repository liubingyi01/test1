package com.bw.test.result.support;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * {@link ExportTaskExecutor} 单元测试，覆盖设计 06 §3.3「性能与容量」②：工程数超过同步阈值时
 * 把导出从 Web 线程剥离到独立线程池，接口立即返回 {@code taskId}。
 *
 * <p><b>覆盖点</b>：{@code submit} 之后任务确实在<b>别的线程</b>上被执行（异步语义本身，
 * 用 {@link CountDownLatch} 等待，不靠 sleep）；空闲时排队数与活跃线程数为 0（监控口径可信）；
 * 有任务正在执行时活跃数至少为 1、队列为 0（核心线程直接接活，不会先入队）；
 * 单个任务抛异常不会让线程池失去后续执行能力（导出任务内部虽已捕获异常，
 * 但执行器必须兜住「未捕获异常杀线程」的极端情况）；{@code @PreDestroy} 的 {@code shutdown()}
 * 可重复调用；已停机再提交按 {@link RejectedExecutionException} 拒绝——调用方据此把任务置 FAILED，
 * 避免任务被静默丢弃后前端永久停在 RUNNING。</p>
 *
 * <p><b>测试替身策略</b>：不打桩也不改线程池参数——只测「提交 / 计数 / 停机」三个对外契约，
 * 刻意<b>不写</b>依赖队列饱和时序（4 线程 + 50 队列）的并发用例，避免偶发失败。</p>
 *
 * @author 开发工程师
 */
public class ExportTaskExecutorTest {

    /** 等待后台任务落地的上限时间（毫秒），只用于「任务确实跑起来了」这一确定性事实。 */
    private static final long AWAIT_MILLIS = 5000L;

    /** 被测对象，每个用例新建，避免上一个用例的停机状态影响断言。 */
    private ExportTaskExecutor executor;

    /**
     * 新建执行器。
     */
    @Before
    public void setUp() {
        executor = new ExportTaskExecutor();
    }

    /**
     * 用例结束统一停机（{@code shutdown} 幂等），防止测试线程泄漏。
     */
    @After
    public void tearDown() {
        executor.shutdown();
    }

    /**
     * 提交的任务必须真的被执行且执行线程不是提交者所在线程：
     * 这是「超阈值转后台、接口立即返回 {@code taskId}」的前提。
     *
     * @throws InterruptedException 等待被中断
     */
    @Test
    public void shouldRunSubmittedTaskOnAnotherThread() throws InterruptedException {
        final CountDownLatch finished = new CountDownLatch(1);
        final AtomicInteger ranOnOtherThread = new AtomicInteger(0);
        final String callerThread = Thread.currentThread().getName();

        executor.submit(new Runnable() {
            @Override
            public void run() {
                if (!callerThread.equals(Thread.currentThread().getName())) {
                    ranOnOtherThread.incrementAndGet();
                }
                finished.countDown();
            }
        });

        assertTrue("后台任务未在超时内执行", finished.await(AWAIT_MILLIS, TimeUnit.MILLISECONDS));
        assertEquals("导出任务不应在提交线程内同步执行", 1, ranOnOtherThread.get());
    }

    /**
     * 新建执行器尚未提交任务时，排队数与活跃线程数都为 0（运维自检接口的初始口径）。
     */
    @Test
    public void shouldReportZeroQueueAndActiveWhenIdle() {
        assertEquals(0, executor.getQueuedCount());
        assertEquals(0, executor.getActiveCount());
    }

    /**
     * 有一个任务正在执行时：活跃线程数至少 1，且该任务未占用队列
     * （核心线程数为 2，首个任务由新建线程直接接走，不会先排队再执行）。
     *
     * @throws InterruptedException 等待被中断
     */
    @Test
    public void shouldCountActiveThreadWhileTaskRunning() throws InterruptedException {
        final CountDownLatch started = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);

        executor.submit(new Runnable() {
            @Override
            public void run() {
                started.countDown();
                try {
                    release.await(AWAIT_MILLIS, TimeUnit.MILLISECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });

        try {
            assertTrue("任务未在超时内开始执行", started.await(AWAIT_MILLIS, TimeUnit.MILLISECONDS));
            assertTrue("正在执行任务的线程应计入活跃数", executor.getActiveCount() >= 1);
            assertEquals("核心线程直接接走首个任务，队列为空", 0, executor.getQueuedCount());
        } finally {
            release.countDown();
        }
    }

    /**
     * 前一个任务抛出未捕获异常后，执行器仍能执行后续任务：
     * 不能因为一次导出崩了就永久失去后台执行能力。
     *
     * @throws InterruptedException 等待被中断
     */
    @Test
    public void shouldStillRunNextTaskAfterPreviousTaskThrows() throws InterruptedException {
        final CountDownLatch nextFinished = new CountDownLatch(1);

        executor.submit(new Runnable() {
            @Override
            public void run() {
                throw new IllegalStateException("导出写文件失败");
            }
        });
        executor.submit(new Runnable() {
            @Override
            public void run() {
                nextFinished.countDown();
            }
        });

        assertTrue("线程池在任务抛异常后应继续接受并执行后续任务",
                nextFinished.await(AWAIT_MILLIS, TimeUnit.MILLISECONDS));
    }

    /**
     * 容器关闭时重复触发的优雅停机必须幂等（Spring 销毁回调 + 手工调用叠加不能抛异常）。
     */
    @Test
    public void shouldShutdownIdempotently() {
        executor.shutdown();
        executor.shutdown();

        assertEquals(0, executor.getQueuedCount());
    }

    /**
     * 停机后不再接收新任务，按拒绝异常抛出——调用方据此把任务置 FAILED 并提示稍后重试，
     * 而不是让任务静默丢失导致前端永久轮询到 RUNNING。
     */
    @Test
    public void shouldRejectSubmitAfterShutdown() {
        executor.shutdown();

        try {
            executor.submit(new Runnable() {
                @Override
                public void run() {
                    // 停机后不应被执行
                }
            });
            fail("停机后提交任务应抛 RejectedExecutionException");
        } catch (RejectedExecutionException e) {
            assertTrue("拒绝原因应说明任务被拒绝", String.valueOf(e.getMessage()).contains("rejected"));
        }
    }
}
