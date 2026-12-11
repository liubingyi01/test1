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
 * {@link QuotaCodeMatcher} 单元测试，覆盖设计 03 BR-001 / BR-002 / BR-004 的全部分支。
 *
 * <p><b>覆盖点</b>：编码合法性判定（空/空白/超长/正常）；无候选 → 全库无命中；
 * 单候选 → 直接命中；多候选三级取舍（电压等级优先 / 设备类型次之 / 名称相似度第三 /
 * priority 兜底）；<b>BR-004 缺电压等级不过滤</b>；过滤筛空退回上一级；
 * 候选 ID 截断；候选计数与数据标注。</p>
 *
 * @author 开发工程师
 */
public class QuotaCodeMatcherTest {

    /** 被测对象。 */
    private QuotaCodeMatcher matcher;

    /**
     * 构造被测对象（无状态，可直接 new）。
     */
    @Before
    public void setUp() {
        matcher = new QuotaCodeMatcher();
    }

    /**
     * 构造一个标准作业条目。
     *
     * @param id           条目 ID
     * @param name         条目名称
     * @param voltageLevel 电压等级，可为 {@code null}
     * @param deviceType   设备类型，可为 {@code null}
     * @param priority     排序号，可为 {@code null}
     * @return 条目对象
     */
    private StdJob job(String id, String name, String voltageLevel, String deviceType, Integer priority) {
        StdJob job = new StdJob();
        job.setId(id);
        job.setJobCode("CODE-" + id);
        job.setJobName(name);
        job.setVoltageLevel(voltageLevel);
        job.setDeviceType(deviceType);
        job.setPriority(priority);
        job.setLaborQuota(new BigDecimal("1.5"));
        job.setMaterialQuota(new BigDecimal("2.5"));
        job.setMachineQuota(new BigDecimal("0.5"));
        job.setTotalQuota(new BigDecimal("4.5"));
        return job;
    }

    // ---------- BR-001 编码合法性 ----------

    /**
     * {@code null} 编码：判格式异常，不查库。
     */
    @Test
    public void nullCodeShouldBeBadFormat() {
        QuotaCodeMatcher.MatchResult result = matcher.match(
                null, "项目名称", "110kV", null, Collections.singletonList(job("1", "条目", "110kV", "开关", 1)));
        assertFalse(result.isMatched());
        assertEquals(QuotaCodeMatcher.REASON_BAD_CODE, result.getUnmatchReason());
        assertEquals(0, result.getCandidateCount());
    }

    /**
     * 空白编码（含全角空格）：判格式异常。
     */
    @Test
    public void blankCodeShouldBeBadFormat() {
        QuotaCodeMatcher.MatchResult result = matcher.match(
                "   ", "项目名称", null, null, Collections.singletonList(job("1", "条目", null, null, 1)));
        assertFalse(result.isMatched());
        assertEquals(QuotaCodeMatcher.REASON_BAD_CODE, result.getUnmatchReason());
    }

    /**
     * 超长编码（&gt;100）：判格式异常，避免写库时被列长度拒绝。
     */
    @Test
    public void tooLongCodeShouldBeBadFormat() {
        StringBuilder longCode = new StringBuilder();
        for (int i = 0; i < 101; i++) {
            longCode.append('A');
        }
        QuotaCodeMatcher.MatchResult result = matcher.match(
                longCode.toString(), "项目名称", null, null,
                Collections.singletonList(job("1", "条目", null, null, 1)));
        assertFalse(result.isMatched());
        assertEquals(QuotaCodeMatcher.REASON_BAD_CODE, result.getUnmatchReason());
    }

    /**
     * 正常编码：判定合法。
     */
    @Test
    public void validCodeShouldPass() {
        assertTrue(matcher.isValidCode("Q-GLK-110"));
        assertTrue(matcher.isValidCode("  QT001  "));
        assertFalse(matcher.isValidCode(null));
        assertFalse(matcher.isValidCode(""));
    }

    // ---------- 无候选 ----------

    /**
     * 候选为 {@code null}：判「全库无命中」（不是格式异常，区分原因对用户有意义）。
     */
    @Test
    public void nullCandidatesShouldBeNotFound() {
        QuotaCodeMatcher.MatchResult result = matcher.match("Q-1", "名称", null, null, null);
        assertFalse(result.isMatched());
        assertEquals(QuotaCodeMatcher.REASON_NOT_FOUND, result.getUnmatchReason());
    }

    /**
     * 候选为空集：判「全库无命中」。
     */
    @Test
    public void emptyCandidatesShouldBeNotFound() {
        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-1", "名称", null, null, new ArrayList<StdJob>());
        assertFalse(result.isMatched());
        assertEquals(QuotaCodeMatcher.REASON_NOT_FOUND, result.getUnmatchReason());
    }

    // ---------- 单候选 ----------

    /**
     * 唯一候选：直接命中，候选数为 1，无数据标注。
     */
    @Test
    public void singleCandidateShouldMatchDirectly() {
        StdJob only = job("J1", "更换隔离开关", "110kV", "隔离开关", 1);
        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-GLK-110", "更换隔离开关", "110kV", null, Collections.singletonList(only));

        assertTrue(result.isMatched());
        assertEquals("J1", result.getSelected().getId());
        assertEquals(1, result.getCandidateCount());
        assertEquals("J1", result.getCandidateIds());
        assertNull(result.getDataIssue());
        assertNull(result.getUnmatchReason());
    }

    // ---------- BR-002 三级取舍 ----------

    /**
     * 第一级：电压等级一致者优先（即使其它候选名称更相似）。
     */
    @Test
    public void voltageLevelShouldWinFirst() {
        StdJob match110 = job("J110", "隔离开关检修", "110kV", "隔离开关", 1);
        StdJob match35 = job("J35", "更换隔离开关", "35kV", "隔离开关", 2);

        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-GLK", "更换隔离开关", "110kV", null, Arrays.asList(match35, match110));

        assertTrue(result.isMatched());
        assertEquals("J110", result.getSelected().getId());
        assertEquals(2, result.getCandidateCount());
        assertEquals(QuotaCodeMatcher.ISSUE_MULTI_CANDIDATE, result.getDataIssue());
    }

    /**
     * 第二级：电压等级都不可判时，设备类型一致者胜出。
     */
    @Test
    public void deviceTypeShouldWinSecond() {
        StdJob rightDevice = job("JD", "隔离开关检修", null, "隔离开关", 1);
        StdJob wrongDevice = job("JW", "隔离开关检修", null, "断路器", 2);

        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-GLK", "隔离开关检修", null, "隔离开关", Arrays.asList(wrongDevice, rightDevice));

        assertTrue(result.isMatched());
        assertEquals("JD", result.getSelected().getId());
    }

    /**
     * 第三级：前两级都不可判时，名称最长公共子串更长者胜出。
     */
    @Test
    public void nameSimilarityShouldWinThird() {
        // 与来源「更换隔离开关」相比：A 的公共子串是「更换隔离开关」（6 字），B 只有「隔离开关」
        StdJob highSimilarity = job("JA", "更换隔离开关作业", null, null, 5);
        StdJob lowSimilarity = job("JB", "隔离开关检修", null, null, 1);

        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-GLK", "更换隔离开关", null, null, Arrays.asList(lowSimilarity, highSimilarity));

        assertTrue(result.isMatched());
        assertEquals("JA", result.getSelected().getId());
    }

    /**
     * 第四级：三级都不可判时，取 priority 最前（此处 provider 顺序为 B 在前，验证按名称相似度
     * 后仍能稳定选出并标注多候选）。
     */
    @Test
    public void shouldStillPickOneAndFlagMultiCandidate() {
        StdJob first = job("J1", "同名条目", null, null, 2);
        StdJob second = job("J2", "同名条目", null, null, 1);

        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-X", "同名条目", null, null, Arrays.asList(first, second));

        assertTrue(result.isMatched());
        assertNotNull(result.getSelected());
        assertEquals(2, result.getCandidateCount());
        assertEquals(QuotaCodeMatcher.ISSUE_MULTI_CANDIDATE, result.getDataIssue());
        // 全部候选 ID 必须记录，供候选弹窗展示
        assertTrue(result.getCandidateIds().contains("J1"));
        assertTrue(result.getCandidateIds().contains("J2"));
    }

    // ---------- BR-004 缺电压等级不过滤 ----------

    /**
     * <b>BR-004 核心边界</b>：工程电压等级为空时，一级取舍<b>跳过</b>，
     * <b>不得</b>因缺电压等级判未匹配，且不得把候选全部丢掉。
     */
    @Test
    public void missingVoltageLevelMustNotFilterOut() {
        StdJob a = job("J1", "更换隔离开关", "110kV", "隔离开关", 1);
        StdJob b = job("J2", "更换隔离开关", "35kV", "隔离开关", 2);

        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-GLK", "更换隔离开关", null, null, Arrays.asList(a, b));

        assertTrue("缺电压等级不得判未匹配（BR-004）", result.isMatched());
        assertNotNull(result.getSelected());
        assertEquals(2, result.getCandidateCount());
    }

    /**
     * 工程电压等级非空但全部候选电压等级为空：本级全部不可判，
     * 应保留全部候选继续后续取舍，而非筛空判未匹配。
     */
    @Test
    public void allCandidatesWithoutVoltageShouldKeepAll() {
        StdJob a = job("J1", "更换隔离开关", null, "隔离开关", 1);
        StdJob b = job("J2", "更换隔离开关", null, "隔离开关", 2);

        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-GLK", "更换隔离开关", "110kV", null, Arrays.asList(a, b));

        assertTrue(result.isMatched());
        assertEquals(2, result.getCandidateCount());
    }

    /**
     * 一级过滤后为空（无候选匹配该电压等级）时，<b>退回上一级</b>结果继续，
     * 不得判未匹配——否则会与「全库无命中」的原因自相矛盾。
     */
    @Test
    public void emptyFilterResultShouldFallBackToPreviousLevel() {
        StdJob a = job("J1", "更换隔离开关", "35kV", "隔离开关", 1);
        StdJob b = job("J2", "更换隔离开关", "10kV", "隔离开关", 2);

        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-GLK", "更换隔离开关", "220kV", null, Arrays.asList(a, b));

        assertTrue("过滤筛空应退回上一级而非判未匹配", result.isMatched());
        assertEquals(2, result.getCandidateCount());
    }

    // ---------- 候选 ID 截断 ----------

    /**
     * 候选 ID 拼接超 1000 字符时只保留完整 ID，不产生半个 ID（设计 §14 第 6 项）。
     */
    @Test
    public void candidateIdsShouldBeTruncatedOnLimit() {
        List<StdJob> many = new ArrayList<StdJob>();
        for (int i = 0; i < 40; i++) {
            // 每个 ID 40 字符，40 个共约 1640 字符，必然触发截断
            StringBuilder id = new StringBuilder();
            while (id.length() < 40) {
                id.append(i);
            }
            many.add(job(id.substring(0, 40), "同名条目", null, null, i));
        }

        QuotaCodeMatcher.MatchResult result = matcher.match(
                "Q-X", "同名条目", null, null, many);

        assertTrue(result.isMatched());
        assertEquals(40, result.getCandidateCount());
        assertNotNull(result.getCandidateIds());
        assertTrue("截断后长度不得超过 1000",
                result.getCandidateIds().length() <= QuotaCodeMatcher.MAX_CANDIDATE_IDS_LENGTH);
        // 每个保留的 ID 必须是完整 40 字符
        for (String id : result.getCandidateIds().split(",")) {
            assertEquals(40, id.length());
        }
    }

    // ---------- 最长公共子串算法 ----------

    /**
     * 最长公共子串：基本用例。
     */
    @Test
    public void longestCommonSubstringShouldWork() {
        assertEquals(4, matcher.longestCommonSubstring("abcdef", "zabcd"));
        assertEquals(0, matcher.longestCommonSubstring("abc", "xyz"));
        assertEquals(0, matcher.longestCommonSubstring("", "abc"));
        // 「隔离开关」与「更换隔离开关」的公共部分是「隔离开关」，长度 4
        assertEquals(4, matcher.longestCommonSubstring("隔离开关", "更换隔离开关"));
    }

    /**
     * 最长公共子串：连续调用结果一致（验证内部数组复用未残留上一轮状态）。
     */
    @Test
    public void longestCommonSubstringShouldBeReentrant() {
        int first = matcher.longestCommonSubstring("abcde", "cde");
        int second = matcher.longestCommonSubstring("xyz", "z");
        int third = matcher.longestCommonSubstring("abcde", "cde");
        assertEquals(3, first);
        assertEquals(1, second);
        assertEquals(first, third);
    }
}
