package com.bw.test.extract.support;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link ProposalTextResolver} 单元测试，覆盖设计 02 §7.2 {@code extractProposal}
 * 关键步骤 3~6 与 BR-005~BR-007。
 *
 * <p>覆盖点：技术实施方案章节定位与结束判定、最长关键字优先、数字+单位提取、
 * 关键字前置数字回退、只有数字时标注「工作量缺失」、同一事项多次出现逐次成条（不去重）、
 * 无技术实施方案段落时返回空列表且不抛异常。</p>
 *
 * @author 开发工程师
 */
public class ProposalTextResolverTest {

    /** 被测对象。 */
    private final ProposalTextResolver resolver = new ProposalTextResolver();

    /**
     * 应正确定位技术实施方案章节，并在遇到「投资估算」时结束收集。
     */
    @Test
    public void shouldExtractTechPlanSectionOnly() {
        List<String> paragraphs = Arrays.asList(
                "工程概况",
                "技术实施方案",
                "更换变压器 2 台",
                "投资估算",
                "更换断路器 5 台");
        List<String> section = resolver.extractTechPlanSection(paragraphs);
        assertEquals(1, section.size());
        assertEquals("更换变压器 2 台", section.get(0));

        assertTrue(resolver.hasTechPlan(paragraphs));
    }

    /**
     * 无技术实施方案段落时 {@code hasTechPlan=false} 且解析返回空列表（不抛异常）。
     */
    @Test
    public void shouldReturnEmptyWhenNoTechPlan() {
        List<String> paragraphs = Arrays.asList("工程概况", "投资估算");
        assertFalse(resolver.hasTechPlan(paragraphs));
        assertTrue(resolver.resolve(paragraphs).isEmpty());
        assertTrue(resolver.resolve(null).isEmpty());
        assertFalse(resolver.hasTechPlan(null));
    }

    /**
     * 命中关键字后应取到「数字 + 单位」组合。
     */
    @Test
    public void shouldExtractQuantityAndUnitAfterKeyword() {
        List<String> paragraphs = Arrays.asList(
                "技术实施方案",
                "本工程需更换变压器3台，另更换断路器5台。");
        List<ProposalTextResolver.ProposalEntry> entries = resolver.resolve(paragraphs);
        assertEquals(1, entries.size());

        ProposalTextResolver.ProposalEntry entry = entries.get(0);
        assertEquals("更换变压器", entry.getWorkItem());
        assertEquals("更换变压器", entry.getKeyword());
        assertEquals(new BigDecimal("3.000000"), entry.getWorkQty());
        assertEquals("台", entry.getWorkUnit());
        assertEquals(Integer.valueOf(1), entry.getRowNo());
        assertNull(entry.getDataIssue());
    }

    /**
     * 数字写在关键字之前时，应回退取关键字前最近的「数字 + 单位」组合。
     */
    @Test
    public void shouldFallbackToQuantityBeforeKeyword() {
        List<String> paragraphs = Arrays.asList(
                "技术实施方案",
                "3 台 更换断路器 属本次施工范围");
        List<ProposalTextResolver.ProposalEntry> entries = resolver.resolve(paragraphs);
        assertEquals(1, entries.size());
        assertEquals(new BigDecimal("3.000000"), entries.get(0).getWorkQty());
        assertEquals("台", entries.get(0).getWorkUnit());
    }

    /**
     * 只有数字没有单位时，工作量单位置空并标注「工作量缺失」，行仍保留。
     */
    @Test
    public void shouldMarkIssueWhenUnitMissing() {
        List<String> paragraphs = Arrays.asList(
                "技术实施方案",
                "更换避雷器 12");
        List<ProposalTextResolver.ProposalEntry> entries = resolver.resolve(paragraphs);
        assertEquals(1, entries.size());
        assertEquals(new BigDecimal("12.000000"), entries.get(0).getWorkQty());
        assertNull(entries.get(0).getWorkUnit());
        assertEquals("工作量缺失", entries.get(0).getDataIssue());
    }

    /**
     * 完全取不到数值时，条目保留但标注「工作量缺失」。
     */
    @Test
    public void shouldKeepEntryWhenQuantityMissing() {
        List<String> paragraphs = Arrays.asList(
                "技术实施方案",
                "屏柜安装工作另行计列");
        List<ProposalTextResolver.ProposalEntry> entries = resolver.resolve(paragraphs);
        assertEquals(1, entries.size());
        assertNull(entries.get(0).getWorkQty());
        assertEquals("工作量缺失", entries.get(0).getDataIssue());
    }

    /**
     * 同一事项在正文多次出现时逐次成条、不去重，{@code rowNo} 递增（需求 UC-002 扩展流程）。
     */
    @Test
    public void shouldKeepDuplicatesWithIncreasingRowNo() {
        List<String> paragraphs = Arrays.asList(
                "技术实施方案",
                "更换断路器 5 台",
                "更换断路器 3 台");
        List<ProposalTextResolver.ProposalEntry> entries = resolver.resolve(paragraphs);
        assertEquals(2, entries.size());
        assertEquals(Integer.valueOf(1), entries.get(0).getRowNo());
        assertEquals(Integer.valueOf(2), entries.get(1).getRowNo());
        assertEquals(new BigDecimal("5.000000"), entries.get(0).getWorkQty());
        assertEquals(new BigDecimal("3.000000"), entries.get(1).getWorkQty());
    }

    /**
     * 最长关键字优先：同段同时含「变压器」与「更换变压器」时取更长的那个。
     */
    @Test
    public void shouldPreferLongestKeyword() {
        List<String> keywords = new ArrayList<String>(Arrays.asList("变压器", "更换变压器"));
        String hit = resolver.matchLongestKeyword("本工程更换变压器 1 台", keywords);
        assertEquals("更换变压器", hit);

        assertNull(resolver.matchLongestKeyword("无关文本", keywords));
    }

    /**
     * 关键字表默认使用内置兜底清单（无外部配置时）。
     */
    @Test
    public void shouldFallbackToBuiltinKeywords() {
        List<String> keywords = resolver.loadKeywords();
        assertFalse(keywords.isEmpty());
        assertTrue(keywords.contains("更换变压器"));
    }

    /**
     * 未匹配到任何关键字时不产生条目。
     */
    @Test
    public void shouldReturnEmptyWhenNoKeywordHit() {
        List<String> paragraphs = Arrays.asList(
                "技术实施方案",
                "本文与作业无关");
        assertTrue(resolver.resolve(paragraphs).isEmpty());
    }
}
