package com.bw.test.compare.support;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link DiffCalculator} 单元测试，覆盖设计 05 BR-003 / BR-004 与 §7.2 步骤 5。
 *
 * <p><b>覆盖点</b>：口径 {@code (作业-定额)/作业×100} 的分母是作业；四类不可计算
 * （作业缺失 / 作业为 0 / 定额缺失）各自返回 {@code null} 与专属标注；保留 4 位小数；
 * 合计一致性校验的容差边界（0.01 内视为一致）。</p>
 *
 * <p><b>为什么这些断言重要</b>：「缺失不写 0」是需求反复强调的红线——
 * 若把不可计算写成 0，审核人员会把「数据缺失」误读为「无差异」，
 * 导致该发现的问题被静默放过。</p>
 *
 * @author 开发工程师
 */
public class DiffCalculatorTest {

    /** 被测对象（无状态，可直接 new）。 */
    private final DiffCalculator calculator = new DiffCalculator();

    /**
     * BR-003 正向口径：作业 100、定额 80 → 20.00%（分母是作业）。
     *
     * <p>对应需求 UC-001 验收标准 2。</p>
     */
    @Test
    public void shouldComputeDifferenceWithJobAsDenominator() {
        DiffCalculator.DiffOutcome outcome = calculator.calculate(
                new BigDecimal("100"), new BigDecimal("80"));

        assertTrue("应可计算", outcome.isComputable());
        assertEquals("(100-80)/100*100 = 20", 0,
                new BigDecimal("20.0000").compareTo(outcome.getValue()));
        assertNull("可计算时不应带标注", outcome.getIssue());
    }

    /**
     * BR-003 负差异：作业 100、定额 120 → -20.00%（符号如实保留，取绝对值只在标记阶段做）。
     */
    @Test
    public void shouldKeepNegativeSign() {
        DiffCalculator.DiffOutcome outcome = calculator.calculate(
                new BigDecimal("100"), new BigDecimal("120"));

        assertEquals("-20", 0, new BigDecimal("-20.0000").compareTo(outcome.getValue()));
    }

    /**
     * BR-003 精度：结果保留 4 位小数 {@code HALF_UP}，与 {@code DECIMAL(12,4)} 对齐。
     */
    @Test
    public void shouldRoundToFourDecimals() {
        // (3-2)/3*100 = 33.33333... → 33.3333
        DiffCalculator.DiffOutcome outcome = calculator.calculate(
                new BigDecimal("3"), new BigDecimal("2"));

        assertEquals("应为 33.3333", new BigDecimal("33.3333"), outcome.getValue());
    }

    /**
     * BR-004 红线：作业值为 0 时<b>不可计算</b>，返回 {@code null} 而非 0 / 无穷大。
     *
     * <p>对应需求 UC-001 验收标准 3「不显示 0% 也不显示无穷大」。</p>
     */
    @Test
    public void shouldNotComputeWhenJobValueIsZero() {
        DiffCalculator.DiffOutcome outcome = calculator.calculate(
                BigDecimal.ZERO, new BigDecimal("80"));

        assertFalse("作业为 0 时应不可计算", outcome.isComputable());
        assertNull("差异必须为 null，不能写成 0", outcome.getValue());
        assertEquals("标注文案应与需求一致", DiffCalculator.ISSUE_JOB_ZERO, outcome.getIssue());
    }

    /**
     * BR-004 红线：定额值缺失时<b>不可计算</b>，标注「定额数据缺失」。
     *
     * <p>断言 {@code getValue()} 为 {@code null} 是关键——它证明代码没有偷偷把缺失当 0。</p>
     */
    @Test
    public void shouldNotComputeWhenQuotaValueMissing() {
        DiffCalculator.DiffOutcome outcome = calculator.calculate(new BigDecimal("100"), null);

        assertFalse("定额缺失时应不可计算", outcome.isComputable());
        assertNull("不得用 0 代替缺失值", outcome.getValue());
        assertEquals("标注文案应与需求一致", DiffCalculator.ISSUE_QUOTA_MISSING, outcome.getIssue());
    }

    /**
     * 边界：作业值本身缺失时同样不可计算，且使用区别于「为 0」的标注，
     * 便于数据质量排查时区分两种成因。
     */
    @Test
    public void shouldNotComputeWhenJobValueMissing() {
        DiffCalculator.DiffOutcome outcome = calculator.calculate(null, new BigDecimal("80"));

        assertFalse(outcome.isComputable());
        assertEquals(DiffCalculator.ISSUE_JOB_MISSING, outcome.getIssue());
    }

    /**
     * 判定顺序：作业缺失优先于定额缺失报出（作业是分母，先失即无意义）。
     */
    @Test
    public void shouldReportJobIssueBeforeQuotaIssue() {
        DiffCalculator.DiffOutcome outcome = calculator.calculate(null, null);

        assertEquals("作业侧问题应优先报出", DiffCalculator.ISSUE_JOB_MISSING, outcome.getIssue());
    }

    /**
     * 边界：作业与定额相等 → 0.0000，这是<b>合法的 0</b>（与不可计算的 null 严格区分）。
     */
    @Test
    public void shouldProduceZeroWhenValuesEqual() {
        DiffCalculator.DiffOutcome outcome = calculator.calculate(
                new BigDecimal("50"), new BigDecimal("50"));

        assertTrue("相等应可计算", outcome.isComputable());
        assertEquals("合法的 0 差异", new BigDecimal("0.0000"), outcome.getValue());
    }

    /**
     * 合计一致性：分项之和与合计一致时不重算，原样返回。
     */
    @Test
    public void shouldKeepTotalWhenConsistent() {
        DiffCalculator.TotalOutcome outcome = calculator.verifyTotal(
                new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("30"), new BigDecimal("60"));

        assertFalse("一致时不应重算", outcome.isRecalculated());
        assertEquals("原合计应保留", new BigDecimal("60"), outcome.getTotal());
    }

    /**
     * 合计一致性：超差时按分项之和重算，并标记 {@code recalculated=true}。
     *
     * <p>对应需求 UC-001 扩展流程「作业侧合计与分项之和不一致：按分项之和重算合计并标注」。</p>
     */
    @Test
    public void shouldRecalculateWhenTotalInconsistent() {
        DiffCalculator.TotalOutcome outcome = calculator.verifyTotal(
                new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("30"), new BigDecimal("99"));

        assertTrue("超差应重算", outcome.isRecalculated());
        assertEquals("应等于分项之和", new BigDecimal("60"), outcome.getTotal());
    }

    /**
     * 容差边界：差值恰好 0.01 时<b>不</b>算不一致（设计 §12.1 风险 2「容差 0.01」）。
     */
    @Test
    public void shouldTolerateDifferenceUpTo001() {
        DiffCalculator.TotalOutcome outcome = calculator.verifyTotal(
                new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("30"), new BigDecimal("60.01"));

        assertFalse("0.01 以内视为一致", outcome.isRecalculated());
    }

    /**
     * 合计缺失：按分项之和补出并标记重算（避免合计列空白无解释）。
     */
    @Test
    public void shouldFillTotalWhenTotalMissing() {
        DiffCalculator.TotalOutcome outcome = calculator.verifyTotal(
                new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("30"), null);

        assertTrue("合计缺失应标记为需补出", outcome.isRecalculated());
        assertEquals(new BigDecimal("60"), outcome.getTotal());
    }

    /**
     * 常量口径：三类标注文案必须与需求 UC-001 异常处理表逐字一致。
     */
    @Test
    public void shouldKeepIssueTextsAlignedWithRequirement() {
        assertEquals("作业值为0未计算差异", DiffCalculator.ISSUE_JOB_ZERO);
        assertEquals("定额数据缺失", DiffCalculator.ISSUE_QUOTA_MISSING);
        assertEquals("作业值缺失未计算差异", DiffCalculator.ISSUE_JOB_MISSING);
        assertEquals(4, DiffCalculator.CALC_SCALE);
        assertNotNull(DiffCalculator.DiffOutcome.notComputable("x"));
    }
}
