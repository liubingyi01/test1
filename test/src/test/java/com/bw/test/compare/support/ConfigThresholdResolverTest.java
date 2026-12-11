package com.bw.test.compare.support;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link ConfigThresholdResolver} 单元测试，覆盖设计 05 §5.2.7 阈值来源与回退，
 * 以及需求 UC-002 的阈值异常处理三条验收标准。
 *
 * <p><b>覆盖点</b>：覆盖值优先；配置正常值生效；配置缺失 / 空串 / 非数值 / 负数
 * 四类非法情形一律回退 10% 并置 {@code fallback=true} 且给出需求规定文案；
 * 阈值 0 是合法值（需求 UC-002 扩展流程明确讨论过 0 阈值）。</p>
 *
 * @author 开发工程师
 */
public class ConfigThresholdResolverTest {

    /** 被测对象。 */
    private final ConfigThresholdResolver resolver = new ConfigThresholdResolver();

    /**
     * 接口显式覆盖值优先，且不回退、不提示。
     */
    @Test
    public void shouldUseOverrideValueFirst() {
        resolver.setConfiguredThreshold("5");

        ThresholdResult result = resolver.resolve(new BigDecimal("25"));

        assertEquals(0, new BigDecimal("25").compareTo(result.getThreshold()));
        assertFalse("显式覆盖不应标记回退", result.isFallback());
        assertNull("未回退时不应有提示", result.getMessage());
    }

    /**
     * 未传覆盖值时读配置值。
     */
    @Test
    public void shouldUseConfiguredValueWhenNoOverride() {
        resolver.setConfiguredThreshold("12.5");

        ThresholdResult result = resolver.resolve(null);

        assertEquals(0, new BigDecimal("12.5").compareTo(result.getThreshold()));
        assertFalse(result.isFallback());
    }

    /**
     * 配置缺失（未注入，{@code null}）→ 回退 10% 并提示。
     *
     * <p>对应需求 UC-002 异常处理「阈值配置缺失」。</p>
     */
    @Test
    public void shouldFallbackWhenConfigMissing() {
        ThresholdResult result = resolver.resolve(null);

        assertEquals("默认应为 10", 0,
                ConfigThresholdResolver.DEFAULT_THRESHOLD.compareTo(result.getThreshold()));
        assertTrue("缺失应标记回退", result.isFallback());
        assertEquals("提示文案应逐字对齐设计",
                ConfigThresholdResolver.MSG_FALLBACK, result.getMessage());
    }

    /**
     * 配置为空串 → 回退 10%。
     */
    @Test
    public void shouldFallbackWhenConfigBlank() {
        resolver.setConfiguredThreshold("   ");

        ThresholdResult result = resolver.resolve(null);

        assertEquals(0, new BigDecimal("10").compareTo(result.getThreshold()));
        assertTrue(result.isFallback());
    }

    /**
     * 配置为非数值 → 回退 10% 且标记照常产生（对应需求 UC-002 验收标准 3）。
     *
     * <p>本用例是「配置为 String 而非 BigDecimal」这一设计的直接验证点：
     * 若声明为 BigDecimal，Spring 会在启动期失败，就做不到需求要求的「回退并提示」。</p>
     */
    @Test
    public void shouldFallbackWhenConfigNotNumeric() {
        resolver.setConfiguredThreshold("abc");

        ThresholdResult result = resolver.resolve(null);

        assertEquals(0, new BigDecimal("10").compareTo(result.getThreshold()));
        assertTrue("非数值应回退", result.isFallback());
        assertEquals(ConfigThresholdResolver.MSG_FALLBACK, result.getMessage());
    }

    /**
     * 配置为负数 → 回退 10%（需求 §6.2「阈值合法性：非空、为数值、≥ 0」）。
     */
    @Test
    public void shouldFallbackWhenConfigNegative() {
        resolver.setConfiguredThreshold("-5");

        ThresholdResult result = resolver.resolve(null);

        assertEquals(0, new BigDecimal("10").compareTo(result.getThreshold()));
        assertTrue("负数应回退", result.isFallback());
    }

    /**
     * 配置为 0 是<b>合法</b>值（需求 UC-002 扩展流程「阈值为 0」），不得回退。
     */
    @Test
    public void shouldAcceptZeroThreshold() {
        resolver.setConfiguredThreshold("0");

        ThresholdResult result = resolver.resolve(null);

        assertEquals("0 是合法阈值", 0, BigDecimal.ZERO.compareTo(result.getThreshold()));
        assertFalse("0 不应触发回退", result.isFallback());
    }

    /**
     * 覆盖值为负数时同样回退——否则负阈值会把所有行判成「正常」，
     * 让超阈值标记整体失效。
     */
    @Test
    public void shouldFallbackWhenOverrideNegative() {
        ThresholdResult result = resolver.resolve(new BigDecimal("-1"));

        assertEquals(0, new BigDecimal("10").compareTo(result.getThreshold()));
        assertTrue(result.isFallback());
    }

    /**
     * 常量口径：配置键必须与设计 §11.1 REG-3 登记的键逐字一致。
     */
    @Test
    public void shouldKeepConfigKeyAlignedWithDesign() {
        assertEquals("bwapp.sw.compare.threshold", ConfigThresholdResolver.CONFIG_KEY);
        assertEquals("阈值配置异常，已按默认 10% 标记", ConfigThresholdResolver.MSG_FALLBACK);
    }
}
