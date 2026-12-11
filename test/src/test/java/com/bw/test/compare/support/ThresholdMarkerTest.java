package com.bw.test.compare.support;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link ThresholdMarker} 单元测试，覆盖设计 05 BR-005 / BR-006 与 §7.2 步骤 6。
 *
 * <p><b>覆盖点</b>：阈值判定取绝对值（负差异同样能触发）；任何单一维度达标即整行超阈值；
 * 多维度同时命中时<b>全部</b>记录（BR-006 不只记第一个）；阈值 0 的特例；
 * 四维度全不可计算时标「数据不足」且不进入超阈值筛选。</p>
 *
 * @author 开发工程师
 */
public class ThresholdMarkerTest {

    /** 被测对象（无状态，可直接 new）。 */
    private final ThresholdMarker marker = new ThresholdMarker();

    /** 默认阈值 10%（需求 00-全局 §8）。 */
    private static final BigDecimal TEN = new BigDecimal("10");

    /**
     * BR-005：合计差异 12.5% &gt; 10% → 超阈值，命中维度仅「合计」。
     *
     * <p>对应需求 UC-002 验收标准 1。</p>
     */
    @Test
    public void shouldMarkOverThresholdWhenTotalExceeds() {
        ThresholdMarker.MarkerOutcome outcome = marker.mark(
                null, null, null, new BigDecimal("12.5"), TEN);

        assertEquals(ThresholdMarker.FLAG_OVER_THRESHOLD, outcome.getFlag());
        assertEquals("TOTAL", outcome.getHitDimensions());
        assertTrue(outcome.isOverThreshold());
    }

    /**
     * BR-005 取绝对值：人工 -15%（绝对值 15% &gt; 10%）应触发，命中维度「人工」。
     *
     * <p>对应需求 UC-002 验收标准 2「某行人工差异 -15%、材料差异 8% → 标记超阈值，命中维度显示人工」。</p>
     */
    @Test
    public void shouldUseAbsoluteValueForComparison() {
        ThresholdMarker.MarkerOutcome outcome = marker.mark(
                new BigDecimal("-15"), new BigDecimal("8"), null, null, TEN);

        assertEquals(ThresholdMarker.FLAG_OVER_THRESHOLD, outcome.getFlag());
        assertEquals("只应命中人工", "LABOR", outcome.getHitDimensions());
    }

    /**
     * BR-006 标记粒度：人工与合计同时超阈值时必须<b>都</b>记录。
     */
    @Test
    public void shouldRecordAllHitDimensions() {
        ThresholdMarker.MarkerOutcome outcome = marker.mark(
                new BigDecimal("20"), null, new BigDecimal("-30"), new BigDecimal("11"), TEN);

        assertEquals(ThresholdMarker.FLAG_OVER_THRESHOLD, outcome.getFlag());
        assertEquals("多维度应全部记录且按四维顺序", "LABOR、MACHINE、TOTAL", outcome.getHitDimensions());
    }

    /**
     * BR-005 边界：差异恰好等于阈值时必须判为超阈值（需求原文为「≥」）。
     */
    @Test
    public void shouldMarkWhenExactlyEqualToThreshold() {
        ThresholdMarker.MarkerOutcome outcome = marker.mark(
                null, null, null, new BigDecimal("10"), TEN);

        assertEquals("等于阈值即超阈值", ThresholdMarker.FLAG_OVER_THRESHOLD, outcome.getFlag());
    }

    /**
     * 全部低于阈值 → 正常，且不产生命中维度。
     */
    @Test
    public void shouldMarkNormalWhenAllBelowThreshold() {
        ThresholdMarker.MarkerOutcome outcome = marker.mark(
                new BigDecimal("1"), new BigDecimal("-2"), new BigDecimal("3"), new BigDecimal("9.99"), TEN);

        assertEquals(ThresholdMarker.FLAG_NORMAL, outcome.getFlag());
        assertNull("正常行不应有命中维度", outcome.getHitDimensions());
        assertFalse(outcome.isOverThreshold());
    }

    /**
     * 需求 UC-002 扩展流程：阈值为 0 时，除「不可计算」的维度外全部标记为超阈值。
     *
     * <p><b>口径说明（为什么 0 差异也算命中）</b>：比较用的是需求原文的
     * {@code ≥}，故 {@code |0| ≥ 0} 成立 → 0 差异维度同样命中。
     * 「阈值为 0 时除差异为 0 的维度外全部标记」这句在 {@code ≥} 口径下，
     * 落点其实是「<b>不可计算</b>的维度不参与」——因为只有 {@code null} 才无法比较。
     * 本用例把这条边界写死，避免后续有人把 {@code ≥} 改成 {@code >}
     * 而悄悄改变「恰好等于阈值即超阈值」的核心约定。</p>
     */
    @Test
    public void shouldMarkAllComputableDimensionsWhenThresholdIsZero() {
        ThresholdMarker.MarkerOutcome outcome = marker.mark(
                BigDecimal.ZERO, new BigDecimal("0.01"), null, null, BigDecimal.ZERO);

        assertEquals(ThresholdMarker.FLAG_OVER_THRESHOLD, outcome.getFlag());
        assertEquals("两个可计算维度均命中（|0|≥0 与 |0.01|≥0），不可计算的机械/合计不参与",
                "LABOR、MATERIAL", outcome.getHitDimensions());
        assertFalse("不可计算的维度不应出现在命中列表",
                outcome.getHitDimensions().contains("MACHINE"));
    }

    /**
     * 阈值为 0 且四维全不可计算 → 仍判「数据不足」（不可计算优先于超阈值判定）。
     */
    @Test
    public void shouldStillMarkInsufficientWhenThresholdZeroAndNothingComputable() {
        ThresholdMarker.MarkerOutcome outcome = marker.mark(null, null, null, null, BigDecimal.ZERO);

        assertEquals(ThresholdMarker.FLAG_INSUFFICIENT, outcome.getFlag());
    }

    /**
     * 需求 UC-002 异常处理：四维度全不可计算 → 「数据不足」，且不进入超阈值筛选。
     */
    @Test
    public void shouldMarkInsufficientWhenAllDimensionsNotComputable() {
        ThresholdMarker.MarkerOutcome outcome = marker.mark(null, null, null, null, TEN);

        assertEquals(ThresholdMarker.FLAG_INSUFFICIENT, outcome.getFlag());
        assertNull("数据不足行不应有命中维度", outcome.getHitDimensions());
        assertFalse("不得进入超阈值筛选", outcome.isOverThreshold());
    }

    /**
     * 边界：仅有一个维度可计算且未超阈值 → 正常（不是「数据不足」）。
     *
     * <p>这条区分很重要：「数据不足」意味着<b>完全</b>无法判定，
     * 而部分维度可判定时应给出「正常」，否则会让用户误以为该行完全没法看。</p>
     */
    @Test
    public void shouldMarkNormalWhenOnlyOneDimensionComputableAndBelow() {
        ThresholdMarker.MarkerOutcome outcome = marker.mark(
                null, null, null, new BigDecimal("3"), TEN);

        assertEquals(ThresholdMarker.FLAG_NORMAL, outcome.getFlag());
    }

    /**
     * 常量口径：三个标记值与四个维度编码必须与 docs/sql/02-dict.sql 的 code_value 逐字一致。
     */
    @Test
    public void shouldKeepFlagsAlignedWithDictSql() {
        assertEquals("NORMAL", ThresholdMarker.FLAG_NORMAL);
        assertEquals("OVER_THRESHOLD", ThresholdMarker.FLAG_OVER_THRESHOLD);
        assertEquals("INSUFFICIENT", ThresholdMarker.FLAG_INSUFFICIENT);
        assertEquals("LABOR", ThresholdMarker.DIM_LABOR);
        assertEquals("MATERIAL", ThresholdMarker.DIM_MATERIAL);
        assertEquals("MACHINE", ThresholdMarker.DIM_MACHINE);
        assertEquals("TOTAL", ThresholdMarker.DIM_TOTAL);
    }
}
