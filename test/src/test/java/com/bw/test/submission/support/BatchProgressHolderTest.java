package com.bw.test.submission.support;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * {@link BatchProgressHolder} 单元测试，覆盖设计 §5.2.3 的进度百分比口径。
 *
 * <p>断言重点：百分比计算不得除零；{@code done} 超 {@code total} 时封顶 100；
 * 批次结束后可移除，避免进程内 Map 无界增长。</p>
 *
 * @author 开发工程师
 */
public class BatchProgressHolderTest {

    /** 被测对象。 */
    private final BatchProgressHolder holder = new BatchProgressHolder();

    /**
     * 正常推进时应线性反映到百分比。
     */
    @Test
    public void shouldComputePercentLinearly() {
        holder.init("b1", 10);
        holder.updateDone("b1", 3);

        BatchProgressHolder.Progress p = holder.get("b1");
        assertEquals(10, p.getTotal());
        assertEquals(3, p.getDone());
        assertEquals(30, p.getPercent());
    }

    /**
     * total 为 0 时不得除零：未开始返回 0，已全部完成返回 100。
     */
    @Test
    public void shouldAvoidDivideByZero() {
        holder.init("b2", 0);
        assertEquals(0, holder.get("b2").getPercent());

        holder.updateDone("b2", 5);
        assertEquals(100, holder.get("b2").getPercent());
    }

    /**
     * done 超过 total 时封顶 100，避免进度条越界。
     */
    @Test
    public void shouldCapPercentAtHundred() {
        holder.init("b3", 2);
        holder.updateDone("b3", 9);

        assertEquals(100, holder.get("b3").getPercent());
    }

    /**
     * 移除后应查不到，供批次结束后释放内存。
     */
    @Test
    public void shouldRemoveAfterFinish() {
        holder.init("b4", 1);
        holder.remove("b4");

        org.junit.Assert.assertNull(holder.get("b4"));
    }

    /**
     * 未初始化的批次返回 null，调用方需回退查库。
     */
    @Test
    public void shouldReturnNullForUnknownBatch() {
        org.junit.Assert.assertNull(holder.get("unknown"));
    }
}
