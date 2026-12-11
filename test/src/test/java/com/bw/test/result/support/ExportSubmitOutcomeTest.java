package com.bw.test.result.support;

import com.bw.test.result.dto.ExportProgressVO;
import org.junit.Test;

import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * {@link ExportSubmitOutcome} 单元测试，固化设计 06 §5.2.3 / §5.2.5 的「同一导出入口三种结局」契约，
 * Controller 只按状态分支写响应，因此三态判定必须<b>互斥</b>。
 *
 * <p><b>覆盖点</b>：{@code reject} → 只回拒绝文案、无文件无进度；{@code file} → 带临时文件与下载名
 * （可含「_无对比数据」标记），{@code message} 可空；{@code task} → 带进度对象且提示文案取自进度对象的
 * {@code message}（提交回执与轮询文案同源，不出现两套话术）；{@code task(null)} 不抛空指针；
 * 三种工厂方法产出的 {@code mode} 与三个 {@code isXxx()} 判定一一对应且互斥。</p>
 *
 * <p><b>测试替身策略</b>：不打桩——被测类是不可变值对象，用真实 {@link File} 与真实
 * {@link ExportProgressVO} 断言工厂方法与状态判定。</p>
 *
 * @author 开发工程师
 */
public class ExportSubmitOutcomeTest {

    /**
     * 校验不通过：只携带拒绝文案，文件与进度均为空，三个判定中只有 {@code isRejected()} 为真。
     */
    @Test
    public void shouldCarryOnlyMessageWhenRejected() {
        ExportSubmitOutcome outcome = ExportSubmitOutcome.reject("请先完成至少一个工程的对比");

        assertEquals(ExportSubmitOutcome.MODE_REJECT, outcome.getMode());
        assertTrue(outcome.isRejected());
        assertFalse(outcome.isFile());
        assertFalse(outcome.isTask());
        assertNull(outcome.getFile());
        assertNull(outcome.getFileName());
        assertNull(outcome.getProgress());
        assertEquals("请先完成至少一个工程的对比", outcome.getMessage());
    }

    /**
     * 已出同步文件：文件与下载名可用（Controller 据此写响应流并在写完后删除），
     * 进度恒为空——否则前端会误以为转了后台。
     */
    @Test
    public void shouldCarryFileAndDownloadNameWhenFileSync() {
        File file = new File("C:/tmp/评审差异分析表_20240501123045.xlsx");

        ExportSubmitOutcome outcome = ExportSubmitOutcome.file(file, file.getName(), null);

        assertEquals(ExportSubmitOutcome.MODE_FILE, outcome.getMode());
        assertTrue(outcome.isFile());
        assertFalse(outcome.isRejected());
        assertFalse(outcome.isTask());
        assertSame(file, outcome.getFile());
        assertEquals("评审差异分析表_20240501123045.xlsx", outcome.getFileName());
        assertNull(outcome.getProgress());
        assertNull("同步导出无附加提示时文案为空", outcome.getMessage());
    }

    /**
     * 单工程导出空表转同步文件时，下载名保留「_无对比数据」标记且可带空表提示文案。
     */
    @Test
    public void shouldKeepEmptyContentFileNameAndHint() {
        File file = new File("XX工程_对比成果表_20240501123045_无对比数据.xlsx");

        ExportSubmitOutcome outcome = ExportSubmitOutcome.file(file, file.getName(), "本工程无对比数据，已导出空表");

        assertTrue(ExportFileStore.isEmptyMarked(outcome.getFileName()));
        assertEquals("本工程无对比数据，已导出空表", outcome.getMessage());
    }

    /**
     * 已转后台任务：进度对象原样带出（含 {@code taskId} 供前端轮询），
     * 且提示文案取自进度对象，保证提交回执与轮询读到的是同一句话。
     */
    @Test
    public void shouldReuseProgressMessageWhenSubmittedAsTask() {
        ExportProgressVO progress = new ExportProgressVO();
        progress.setTaskId("TASK-1");
        progress.setStatus(ExportProgressVO.STATUS_RUNNING);
        progress.setTotal(60);
        progress.setMessage("导出任务已提交，完成后可在下载中心获取");

        ExportSubmitOutcome outcome = ExportSubmitOutcome.task(progress);

        assertEquals(ExportSubmitOutcome.MODE_TASK, outcome.getMode());
        assertTrue(outcome.isTask());
        assertFalse(outcome.isRejected());
        assertFalse(outcome.isFile());
        assertSame(progress, outcome.getProgress());
        assertEquals("导出任务已提交，完成后可在下载中心获取", outcome.getMessage());
        assertNull("转后台时响应体里没有文件", outcome.getFile());
        assertNull("转后台时不落下载名", outcome.getFileName());
    }

    /**
     * 进度对象为空时不抛空指针（防御式构造），文案同样为空——Controller 分支不会因此 500。
     */
    @Test
    public void shouldTolerateNullProgressWhenSubmittedAsTask() {
        ExportSubmitOutcome outcome = ExportSubmitOutcome.task(null);

        assertTrue(outcome.isTask());
        assertNull(outcome.getProgress());
        assertNull(outcome.getMessage());
    }

    /**
     * 三种结局标识互不相同，且各工厂方法的 {@code isXxx()} 有且只有一个为真
     * （Controller 的响应分支依赖这一互斥性，不能出现既算文件又算任务的中间态）。
     */
    @Test
    public void shouldKeepThreeModesMutuallyExclusive() {
        ExportSubmitOutcome reject = ExportSubmitOutcome.reject("x");
        ExportSubmitOutcome file = ExportSubmitOutcome.file(new File("a.xlsx"), "a.xlsx", null);
        ExportSubmitOutcome task = ExportSubmitOutcome.task(new ExportProgressVO());

        assertFalse(ExportSubmitOutcome.MODE_REJECT.equals(ExportSubmitOutcome.MODE_FILE));
        assertFalse(ExportSubmitOutcome.MODE_FILE.equals(ExportSubmitOutcome.MODE_TASK));
        assertFalse(ExportSubmitOutcome.MODE_REJECT.equals(ExportSubmitOutcome.MODE_TASK));

        assertEquals(1, trueFlags(reject));
        assertEquals(1, trueFlags(file));
        assertEquals(1, trueFlags(task));
    }

    /**
     * 统计一个结局对象上有几个状态判定为真，用于断言三态互斥。
     *
     * @param outcome 结局对象
     * @return 为真的判定个数
     */
    private int trueFlags(ExportSubmitOutcome outcome) {
        int count = 0;
        if (outcome.isRejected()) {
            count++;
        }
        if (outcome.isFile()) {
            count++;
        }
        if (outcome.isTask()) {
            count++;
        }
        return count;
    }
}
