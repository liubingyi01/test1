package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareDetail;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link ReasonPreserver} 单元测试，覆盖设计 05 BR-011 / §7.2 步骤 2、7 / §12.1 风险 1。
 *
 * <p><b>为什么这组用例是硬要求</b>：设计 §12.1 风险 1 明确「单测必须覆盖『重算前后原因不丢』」。
 * 重算走「按工程先删后插」，若不做快照回填，用户填过的原因每次「重新对比」都会丢一次，
 * 而这属于**数据丢失**级缺陷，不会报错、只会静默消失。</p>
 *
 * @author 开发工程师
 */
public class ReasonPreserverTest {

    /** 被测对象（请求级实例）。 */
    private final ReasonPreserver preserver = new ReasonPreserver();

    /**
     * 核心场景：重算后按 {@code job_match_id} 回填原因，且修改人 / 时间一并带回（BR-011）。
     */
    @Test
    public void shouldRestoreReasonWithEditorAndTime() {
        Date editTime = new Date(1700000000000L);
        List<SwCompareDetail> old = new ArrayList<SwCompareDetail>();
        old.add(detail("m1", "设备型号变更", "u1", "张三", editTime));
        preserver.snapshot(old);

        SwCompareDetail fresh = detail("m1", null, null, null, null);
        assertTrue("应命中快照并回填", preserver.restore(fresh));
        assertEquals("原因应保留", "设备型号变更", fresh.getDiffReason());
        assertEquals("修改人 ID 应保留", "u1", fresh.getReasonEditorId());
        assertEquals("修改人姓名应保留", "张三", fresh.getReasonEditor());
        assertEquals("修改时间应保留", editTime, fresh.getReasonEditTime());
    }

    /**
     * 未命中快照时返回 {@code false} 且不改动新行——由调用方暴露回填失败，
     * 而不是假装成功（设计 §12.2 第 4 项：不保留历史版本，无法恢复就必须可见）。
     */
    @Test
    public void shouldReturnFalseWhenNoSnapshot() {
        List<SwCompareDetail> old = new ArrayList<SwCompareDetail>();
        old.add(detail("m1", "原因A", "u1", "张三", new Date()));
        preserver.snapshot(old);

        SwCompareDetail fresh = detail("m2", null, null, null, null);
        assertFalse("不同 jobMatchId 不应回填", preserver.restore(fresh));
        assertNull("未命中时原因应保持为空", fresh.getDiffReason());
    }

    /**
     * 空原因不进快照（无内容无需保留），因此也不会被回填。
     */
    @Test
    public void shouldSkipBlankReason() {
        List<SwCompareDetail> old = new ArrayList<SwCompareDetail>();
        old.add(detail("m1", "   ", null, null, null));
        preserver.snapshot(old);

        assertEquals("空白原因不计入快照", 0, preserver.size());
    }

    /**
     * 入参为 {@code null} 时不报错且清空快照（防御性边界）。
     */
    @Test
    public void shouldTolerateNullSnapshot() {
        preserver.snapshot(null);

        assertEquals(0, preserver.size());
    }

    /**
     * 快照是「替换」而非「累加」：第二个工程开始前不会带上上一个工程的数据。
     */
    @Test
    public void shouldReplaceSnapshotBetweenRuns() {
        List<SwCompareDetail> first = new ArrayList<SwCompareDetail>();
        first.add(detail("m1", "原因A", null, null, null));
        preserver.snapshot(first);
        assertEquals(1, preserver.size());

        List<SwCompareDetail> second = new ArrayList<SwCompareDetail>();
        second.add(detail("m2", "原因B", null, null, null));
        preserver.snapshot(second);

        assertEquals("快照应被替换而非累加", 1, preserver.size());
        assertFalse("上一个工程的原因不应回填到本工程", preserver.restore(detail("m1", null, null, null, null)));
        assertTrue("本工程的原因应可回填", preserver.restore(detail("m2", null, null, null, null)));
    }

    /**
     * {@code clear()} 后不再回填（幂等重算前的显式清理）。
     */
    @Test
    public void shouldNotRestoreAfterClear() {
        List<SwCompareDetail> old = new ArrayList<SwCompareDetail>();
        old.add(detail("m1", "原因A", null, null, null));
        preserver.snapshot(old);
        preserver.clear();

        assertFalse(preserver.restore(detail("m1", null, null, null, null)));
    }

    /**
     * 边界：明细行缺少 {@code jobMatchId} 时跳过（无法建键），不抛异常。
     */
    @Test
    public void shouldSkipDetailWithoutJobMatchId() {
        List<SwCompareDetail> old = new ArrayList<SwCompareDetail>();
        old.add(detail(null, "原因A", null, null, null));
        preserver.snapshot(old);

        assertEquals(0, preserver.size());
    }

    /**
     * 边界：{@code restore(null)} 安全返回 {@code false}。
     */
    @Test
    public void shouldTolerateNullRestoreTarget() {
        assertFalse(preserver.restore(null));
        assertNotNull(preserver);
    }

    /**
     * 构造一条对比明细。
     *
     * @param jobMatchId 匹配结果 ID
     * @param reason     差异原因
     * @param editorId   修改人 ID
     * @param editorName 修改人姓名
     * @param editTime   修改时间
     * @return 明细实体
     */
    private SwCompareDetail detail(String jobMatchId, String reason, String editorId,
                                   String editorName, Date editTime) {
        SwCompareDetail detail = new SwCompareDetail();
        detail.setId("d-" + jobMatchId);
        detail.setJobMatchId(jobMatchId);
        detail.setDiffReason(reason);
        detail.setReasonEditorId(editorId);
        detail.setReasonEditor(editorName);
        detail.setReasonEditTime(editTime);
        return detail;
    }
}
