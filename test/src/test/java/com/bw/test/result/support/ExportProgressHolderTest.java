package com.bw.test.result.support;

import com.bw.test.result.dto.ExportProgressVO;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * {@link ExportProgressHolder} 单元测试，覆盖设计 06 §5.2.4 轮询接口与 §3.3「缓存键」的进度口径。
 *
 * <p><b>覆盖点</b>：{@code init} 后快照存在且状态为进行中（前端拿到 {@code taskId} 立刻轮询不能读空）；
 * {@code updateDone} 线性推进且百分比按 {@code done*100/total} 取整；{@code total=0} 不除零；
 * {@code done} 超过 {@code total} 时百分比封顶 100；{@code markDone} 写入文件名 / 附件 ID / 文案并置完成
 * （前端凭 {@code attId} 走 {@code /sys/att/download.do} 取流）；{@code markFailed} 置失败并保留原因文案；
 * 未知任务 ID 的读取返回 null、写操作静默忽略（进程重启后旧 {@code taskId} 轮询不应 500）；
 * 同 ID 重复 {@code init} 覆盖旧快照。</p>
 *
 * <p><b>测试替身策略</b>：不打桩——被测类是进程内 {@code ConcurrentHashMap} 缓存，
 * 纯状态机逻辑，直接断言公开读写方法与百分比计算的真实结果。</p>
 *
 * @author 开发工程师
 */
public class ExportProgressHolderTest {

    /** 被测对象。 */
    private final ExportProgressHolder holder = new ExportProgressHolder();

    /**
     * 登记任务后立即可读，状态为进行中、完成数为 0、百分比 0：
     * 对应「接口先返回 {@code taskId}，后台任务尚未写出任何工程」的初始态。
     */
    @Test
    public void shouldStartTaskAsRunningWithZeroProgress() {
        holder.init("t1", 10);

        ExportProgressHolder.Task task = holder.get("t1");
        assertNotNull(task);
        assertEquals("t1", task.getTaskId());
        assertEquals(10, task.getTotal());
        assertEquals(0, task.getDone());
        assertEquals(ExportProgressVO.STATUS_RUNNING, task.getStatus());
        assertEquals(0, task.getPercent());
        assertNull("进行中不应有结果文件名", task.getFileName());
        assertNull("进行中不应有附件 ID", task.getAttId());
    }

    /**
     * 完成数推进后百分比按 {@code done*100/total} 线性反映（UC-002 轮询进度条口径）。
     */
    @Test
    public void shouldAdvanceDoneAndPercentLinearly() {
        holder.init("t2", 10);

        holder.updateDone("t2", 3);
        assertEquals(3, holder.get("t2").getDone());
        assertEquals(30, holder.get("t2").getPercent());

        holder.updateDone("t2", 10);
        assertEquals(100, holder.get("t2").getPercent());
        assertEquals(ExportProgressVO.STATUS_RUNNING, holder.get("t2").getStatus());
    }

    /**
     * 百分比向下取整：3 个工程完成 1 个显示 33%，不出现 33.33 或向上取整到 34。
     */
    @Test
    public void shouldFloorPercent() {
        holder.init("t3", 3);
        holder.updateDone("t3", 1);

        assertEquals(33, holder.get("t3").getPercent());
    }

    /**
     * {@code total=0}（候选工程为空的极端批次）不得除零：未推进时百分比 0；
     * 一旦有完成数按「已完成」显示 100，避免前端进度条永久停在 0。
     */
    @Test
    public void shouldAvoidDivideByZeroWhenTotalIsZero() {
        holder.init("t4", 0);
        assertEquals(0, holder.get("t4").getPercent());

        holder.updateDone("t4", 5);
        assertEquals(100, holder.get("t4").getPercent());
    }

    /**
     * 完成数超过总数时百分比封顶 100，防止进度条越界（后台分节写入与总数统计偶发不一致时）。
     */
    @Test
    public void shouldCapPercentAtHundred() {
        holder.init("t5", 2);
        holder.updateDone("t5", 9);

        assertEquals(100, holder.get("t5").getPercent());
    }

    /**
     * 标记完成时写入文件名 / 附件 ID / 提示文案并置完成状态，同时把完成数补齐到总数——
     * 设计 §5.2.4 要求完成后 {@code percent=100} 且带回取流凭据。
     */
    @Test
    public void shouldMarkDoneWithResultFileInfo() {
        holder.init("t6", 4);
        holder.updateDone("t6", 2);

        holder.markDone("t6", "评审差异分析表_20240501123045.xlsx", "ATT-001", "导出完成");

        ExportProgressHolder.Task task = holder.get("t6");
        assertEquals(ExportProgressVO.STATUS_DONE, task.getStatus());
        assertEquals("评审差异分析表_20240501123045.xlsx", task.getFileName());
        assertEquals("ATT-001", task.getAttId());
        assertEquals("导出完成", task.getMessage());
        assertEquals(4, task.getDone());
        assertEquals(100, task.getPercent());
    }

    /**
     * 总数为 0 的任务完成后百分比仍为 100（完成状态优先于分母判断）。
     */
    @Test
    public void shouldReportFullPercentAfterDoneWhenTotalZero() {
        holder.init("t7", 0);

        holder.markDone("t7", "f.xlsx", "ATT-002", "无对比数据");

        assertEquals(ExportProgressVO.STATUS_DONE, holder.get("t7").getStatus());
        assertEquals(100, holder.get("t7").getPercent());
    }

    /**
     * 标记失败置失败状态并逐字保留失败原因（前端直接展示 {@code message}，不得改写文案），
     * 同时保留已推进的完成数与百分比，便于用户知道卡在哪一步。
     */
    @Test
    public void shouldMarkFailedWithReasonAndKeepProgress() {
        holder.init("t8", 10);
        holder.updateDone("t8", 5);

        holder.markFailed("t8", "导出失败，请稍后重试");

        ExportProgressHolder.Task task = holder.get("t8");
        assertEquals(ExportProgressVO.STATUS_FAILED, task.getStatus());
        assertEquals("导出失败，请稍后重试", task.getMessage());
        assertEquals(5, task.getDone());
        assertEquals(50, task.getPercent());
    }

    /**
     * 未知任务 ID 读取返回 null（进程重启或跨节点轮询场景），调用方按「任务已失效」提示。
     */
    @Test
    public void shouldReturnNullForUnknownTaskId() {
        assertNull(holder.get("not-exist"));
    }

    /**
     * 任务 ID 为 null 的读取返回 null，不抛异常（请求体缺 {@code taskId} 时接口仍返回业务失败而非 500）。
     */
    @Test
    public void shouldReturnNullForNullTaskId() {
        assertNull(holder.get(null));
    }

    /**
     * 对未知 / null 任务 ID 的写操作静默忽略且不凭空创建快照：
     * 后台任务若在 {@code init} 之前异常退出，轮询侧必须仍是「查无此单」而不是半截状态。
     */
    @Test
    public void shouldIgnoreWritesForUnknownTaskId() {
        holder.updateDone("ghost", 3);
        holder.markDone("ghost", "f.xlsx", "ATT-X", "完成");
        holder.markFailed("ghost", "失败");
        holder.updateDone(null, 1);
        holder.markFailed(null, "失败");
        holder.init(null, 5);

        assertNull(holder.get("ghost"));
        assertNull(holder.get(null));
    }

    /**
     * 同一任务 ID 重复登记时覆盖旧快照（回到进行中、完成数清零），
     * 防止防重复用旧 ID 时读到上一轮任务的完成态。
     */
    @Test
    public void shouldOverwriteSnapshotOnReInit() {
        holder.init("t9", 5);
        holder.updateDone("t9", 5);
        holder.markDone("t9", "old.xlsx", "ATT-OLD", "上一轮完成");

        holder.init("t9", 8);

        ExportProgressHolder.Task task = holder.get("t9");
        assertEquals(8, task.getTotal());
        assertEquals(0, task.getDone());
        assertEquals(ExportProgressVO.STATUS_RUNNING, task.getStatus());
        assertNull(task.getFileName());
        assertEquals(0, task.getPercent());
    }

    /**
     * {@code get} 返回的是缓存内同一快照对象（非拷贝），后台线程写、轮询线程读才可能实时可见。
     */
    @Test
    public void shouldReturnSameSnapshotInstance() {
        holder.init("t10", 1);

        ExportProgressHolder.Task first = holder.get("t10");
        holder.updateDone("t10", 1);

        assertSame(first, holder.get("t10"));
        assertEquals(1, first.getDone());
    }
}
