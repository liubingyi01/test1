package com.bw.test.submission.support;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * {@link CostFileSelector} 单元测试，覆盖设计 §7.2 BR-004 造价文件三档择一。
 *
 * <p>核心断言：结算 &gt; 概算 &gt; 估算；被排除的文件<b>仍出现在结论列表中</b>
 * （对应「择一规则不丢数据」，设计 §3.2）。</p>
 *
 * @author 开发工程师
 */
public class CostFileSelectorTest {

    /** 被测对象。 */
    private final CostFileSelector selector = new CostFileSelector();

    /**
     * 同时存在结算与概算时保留结算，概算被排除并给出原因。
     */
    @Test
    public void shouldKeepSettlementAndExcludeBudget() {
        java.util.List<CostFileSelector.Candidate> candidates =
                new java.util.ArrayList<CostFileSelector.Candidate>();
        candidates.add(new CostFileSelector.Candidate("a.xlsx", "BUDGET"));
        candidates.add(new CostFileSelector.Candidate("b.xlsx", "SETTLEMENT"));

        java.util.List<CostFileSelector.Selection> result = selector.select(candidates);

        assertEquals(2, result.size());
        assertEquals("a.xlsx", result.get(0).getFileName());
        assertEquals(Boolean.TRUE, Boolean.valueOf(result.get(0).isExcluded()));
        assertEquals(Boolean.FALSE, Boolean.valueOf(result.get(1).isExcluded()));
        assertEquals("b.xlsx", result.get(1).getFileName());
    }

    /**
     * 同类型多份时只保留第一份，其余标记排除（避免同一工程重复计取）。
     */
    @Test
    public void shouldKeepOnlyFirstWhenSameType() {
        java.util.List<CostFileSelector.Candidate> candidates =
                new java.util.ArrayList<CostFileSelector.Candidate>();
        candidates.add(new CostFileSelector.Candidate("a.xlsx", "ESTIMATE"));
        candidates.add(new CostFileSelector.Candidate("b.xlsx", "ESTIMATE"));

        java.util.List<CostFileSelector.Selection> result = selector.select(candidates);

        assertEquals(2, result.size());
        assertEquals(Boolean.FALSE, Boolean.valueOf(result.get(0).isExcluded()));
        assertEquals(Boolean.TRUE, Boolean.valueOf(result.get(1).isExcluded()));
    }

    /**
     * 无造价文件时返回空结论，由调用方走「未识别出可处理文件」分支。
     */
    @Test
    public void shouldReturnEmptyWhenNoCostFile() {
        java.util.List<CostFileSelector.Candidate> candidates =
                new java.util.ArrayList<CostFileSelector.Candidate>();
        candidates.add(new CostFileSelector.Candidate("a.pdf", "OTHER"));

        assertEquals(0, selector.select(candidates).size());
    }

    /**
     * 入参为 null 时返回空列表而非 null，避免调用方 NPE。
     */
    @Test
    public void shouldReturnEmptyOnNullInput() {
        assertEquals(0, selector.select(null).size());
    }

    /**
     * 排除原因应包含保留类型的说明，便于人工核对。
     */
    @Test
    public void shouldProvideExcludeReason() {
        java.util.List<CostFileSelector.Candidate> candidates =
                new java.util.ArrayList<CostFileSelector.Candidate>();
        candidates.add(new CostFileSelector.Candidate("a.xlsx", "ESTIMATE"));
        candidates.add(new CostFileSelector.Candidate("b.xlsx", "SETTLEMENT"));

        java.util.List<CostFileSelector.Selection> result = selector.select(candidates);

        assertEquals(Boolean.TRUE, Boolean.valueOf(result.get(0).isExcluded()));
        org.junit.Assert.assertNotNull(result.get(0).getReason());
        assertNull(result.get(1).getReason());
    }
}
