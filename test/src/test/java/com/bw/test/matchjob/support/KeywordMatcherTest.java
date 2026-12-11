package com.bw.test.matchjob.support;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link KeywordMatcher} 单元测试，覆盖设计 03 BR-005 / BR-006 的全部分支。
 *
 * <p><b>覆盖点</b>：工作事项为空；无候选 → 关键字无命中；单候选直接命中；
 * 多候选取最长 / priority 兜底；{@link BigDecimal} 工作量缺失标注；
 * 单位缺失标注；候选 ID 截断；多条标注合并顺序。</p>
 *
 * @author 开发工程师
 */
public class KeywordMatcherTest {

    /** 被测对象。 */
    private KeywordMatcher matcher;

    /**
     * 构造被测对象（无状态，可直接 new）。
     */
    @Before
    public void setUp() {
        matcher = new KeywordMatcher();
    }

    /**
     * 构造一个标准作业条目。
     *
     * @param id       条目 ID
     * @param name     条目名称
     * @param priority 命中关键字的排序号，可为 {@code null}
     * @return 条目对象
     */
    private StdJob job(String id, String name, Integer priority) {
        StdJob job = new StdJob();
        job.setId(id);
        job.setJobCode("CODE-" + id);
        job.setJobName(name);
        job.setJobUnit("台");
        job.setPriority(priority);
        job.setLaborQuota(new BigDecimal("2.0"));
        job.setTotalQuota(new BigDecimal("2.0"));
        return job;
    }

    // ---------- 入参边界 ----------

    /**
     * 工作事项为空：判「关键字无命中」并标注工作量缺失（保留信息量）。
     */
    @Test
    public void nullWorkItemShouldBeNoKeyword() {
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                null, new BigDecimal("10"), "台", Collections.singletonList(job("J1", "条目", 1)));
        assertFalse(result.isMatched());
        assertEquals(KeywordMatcher.REASON_NO_KEYWORD, result.getUnmatchReason());
        assertEquals(KeywordMatcher.ISSUE_QTY_MISSING, result.getDataIssue());
    }

    /**
     * 工作事项为空白：同上。
     */
    @Test
    public void blankWorkItemShouldBeNoKeyword() {
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "   ", new BigDecimal("10"), "台", Collections.singletonList(job("J1", "条目", 1)));
        assertFalse(result.isMatched());
        assertEquals(KeywordMatcher.REASON_NO_KEYWORD, result.getUnmatchReason());
    }

    /**
     * 无候选：判「关键字无命中」；工作量齐全时无数据标注。
     */
    @Test
    public void emptyCandidatesShouldBeNoKeyword() {
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", new BigDecimal("10"), "台", new ArrayList<StdJob>());
        assertFalse(result.isMatched());
        assertEquals(KeywordMatcher.REASON_NO_KEYWORD, result.getUnmatchReason());
        assertNull(result.getDataIssue());
    }

    /**
     * 无候选且工作量缺失：判未匹配同时标注工作量缺失（两类信息都要留）。
     */
    @Test
    public void emptyCandidatesWithMissingQtyShouldFlagIssue() {
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", null, null, new ArrayList<StdJob>());
        assertFalse(result.isMatched());
        assertEquals(KeywordMatcher.REASON_NO_KEYWORD, result.getUnmatchReason());
        assertEquals(KeywordMatcher.ISSUE_QTY_MISSING, result.getDataIssue());
    }

    // ---------- 单候选 ----------

    /**
     * 唯一候选且工作量齐全：命中，无数据标注。
     */
    @Test
    public void singleCandidateWithQtyShouldMatch() {
        StdJob only = job("J1", "更换隔离开关", 1);
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", new BigDecimal("10"), "台", Collections.singletonList(only));

        assertTrue(result.isMatched());
        assertEquals("J1", result.getSelected().getId());
        assertEquals(1, result.getCandidateCount());
        assertNull(result.getDataIssue());
    }

    /**
     * 唯一候选但工作量缺失：<b>仍判已匹配</b>，只标注「工作量缺失」（BR-006）。
     */
    @Test
    public void singleCandidateWithoutQtyShouldStillMatch() {
        StdJob only = job("J1", "更换隔离开关", 1);
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", null, "台", Collections.singletonList(only));

        assertTrue("工作量缺失不影响匹配结论（BR-006）", result.isMatched());
        assertEquals(KeywordMatcher.ISSUE_QTY_MISSING, result.getDataIssue());
    }

    /**
     * 数量有值但单位缺失：同样视为工作量缺失。
     */
    @Test
    public void missingUnitShouldBeQtyMissing() {
        StdJob only = job("J1", "更换隔离开关", 1);
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", new BigDecimal("10"), null, Collections.singletonList(only));

        assertTrue(result.isMatched());
        assertEquals(KeywordMatcher.ISSUE_QTY_MISSING, result.getDataIssue());
    }

    // ---------- BR-005 最长关键字 / priority ----------

    /**
     * 多候选：按 provider 已排好的顺序取首个（最长关键字解）。
     */
    @Test
    public void shouldPickFirstWhenAlreadySortedByLength() {
        // provider 保证长度降序：第一个是最长关键字命中的条目
        StdJob longest = job("J1", "更换隔离开关", 1);
        StdJob shorter = job("J2", "隔离开关", 3);
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", new BigDecimal("5"), "台", Arrays.asList(longest, shorter));

        assertTrue(result.isMatched());
        assertEquals("J1", result.getSelected().getId());
        assertEquals(2, result.getCandidateCount());
        assertTrue(result.getDataIssue().contains(KeywordMatcher.ISSUE_MULTI_CANDIDATE));
    }

    /**
     * 多候选且首项 priority 更大：应选出 priority 更小者（同长度时 BR-005 的排序依据）。
     */
    @Test
    public void shouldPreferSmallerPriority() {
        StdJob highPriority = job("J1", "条目甲", 5);
        StdJob lowPriority = job("J2", "条目乙", 1);
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", new BigDecimal("5"), "台", Arrays.asList(highPriority, lowPriority));

        assertTrue(result.isMatched());
        assertEquals("J2", result.getSelected().getId());
    }

    /**
     * priority 为 {@code null} 视为最大：有值者优先。
     */
    @Test
    public void nullPriorityShouldBeLast() {
        StdJob nullPriority = job("J1", "条目甲", null);
        StdJob hasPriority = job("J2", "条目乙", 3);
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", new BigDecimal("5"), "台", Arrays.asList(nullPriority, hasPriority));

        assertEquals("J2", result.getSelected().getId());
    }

    /**
     * 多候选且工作量也缺失：两条标注都保留，多候选在前。
     */
    @Test
    public void shouldMergeBothIssues() {
        StdJob first = job("J1", "条目甲", 1);
        StdJob second = job("J2", "条目乙", 2);
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", null, null, Arrays.asList(first, second));

        assertTrue(result.isMatched());
        assertNotNull(result.getDataIssue());
        assertTrue(result.getDataIssue().contains(KeywordMatcher.ISSUE_MULTI_CANDIDATE));
        assertTrue(result.getDataIssue().contains(KeywordMatcher.ISSUE_QTY_MISSING));
        // 多候选标注在前：它是「为什么选中这条」的解释，优先级更高
        assertTrue(result.getDataIssue().indexOf(KeywordMatcher.ISSUE_MULTI_CANDIDATE)
                < result.getDataIssue().indexOf(KeywordMatcher.ISSUE_QTY_MISSING));
    }

    // ---------- 候选 ID 截断 ----------

    /**
     * 候选 ID 超 1000 字符时只保留完整 ID（设计 §14 第 6 项）。
     */
    @Test
    public void candidateIdsShouldBeTruncatedOnLimit() {
        List<StdJob> many = new ArrayList<StdJob>();
        for (int i = 0; i < 40; i++) {
            StringBuilder id = new StringBuilder();
            while (id.length() < 40) {
                id.append(i);
            }
            many.add(job(id.substring(0, 40), "条目" + i, i));
        }

        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", new BigDecimal("1"), "台", many);

        assertTrue(result.isMatched());
        assertEquals(40, result.getCandidateCount());
        assertTrue(result.getCandidateIds().length() <= KeywordMatcher.MAX_CANDIDATE_IDS_LENGTH);
        for (String id : result.getCandidateIds().split(",")) {
            assertEquals(40, id.length());
        }
    }

    /**
     * 候选全部缺 ID：候选串为 {@code null}（避免写入空串落库）。
     */
    @Test
    public void noCandidateIdShouldYieldNull() {
        StdJob noId = new StdJob();
        noId.setJobName("条目");
        KeywordMatcher.KeywordMatchResult result = matcher.match(
                "更换隔离开关", new BigDecimal("1"), "台", Collections.singletonList(noId));

        assertTrue(result.isMatched());
        assertNull(result.getCandidateIds());
    }
}
