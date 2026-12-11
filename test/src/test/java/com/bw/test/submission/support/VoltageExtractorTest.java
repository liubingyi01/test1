package com.bw.test.submission.support;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * {@link VoltageExtractor} 单元测试，覆盖设计 §7.2 BR-006 电压等级提取。
 *
 * <p>断言重点：只识别国网常见等级并归一为 {@code {数值}kV}；无法识别返回
 * {@code null} 而不抛异常（提取失败只影响展示）。</p>
 *
 * @author 开发工程师
 */
public class VoltageExtractorTest {

    /** 被测对象。 */
    private final VoltageExtractor extractor = new VoltageExtractor();

    /**
     * 标准写法应被识别并归一。
     */
    @Test
    public void shouldExtractStandardVoltage() {
        assertEquals("110kV", extractor.extract("XX110kV输电线路工程"));
        assertEquals("220kV", extractor.extract("XX220kV变电站"));
    }

    /**
     * 大小写与空格不影响识别。
     */
    @Test
    public void shouldBeCaseInsensitiveAndTolerateSpace() {
        assertEquals("35kV", extractor.extract("XX35KV工程"));
        assertEquals("500kV", extractor.extract("XX500 kV 工程"));
    }

    /**
     * 非白名单数值不识别，避免把年份等误判为电压等级。
     */
    @Test
    public void shouldIgnoreNonStandardLevel() {
        assertNull(extractor.extract("2024年工程"));
        assertNull(extractor.extract("XX120kV工程"));
    }

    /**
     * 空值与无电压等级文本返回 null。
     */
    @Test
    public void shouldReturnNullWhenNoVoltage() {
        assertNull(extractor.extract(null));
        assertNull(extractor.extract(""));
        assertNull(extractor.extract("XX普通工程"));
    }

    /**
     * 文本中先出现非白名单数值、后出现白名单数值时，应跳过前者命中后者。
     */
    @Test
    public void shouldSkipInvalidAndFindNextValid() {
        assertEquals("110kV", extractor.extract("XX120kV转110kV工程"));
    }
}
