package com.bw.test.extract.support;

import com.bw.test.submission.support.VoltageExtractor;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * {@link VoltageLevelResolver} 单元测试，覆盖设计 02 §7.2「电压等级冲突规则」与 BR-006。
 *
 * <p>覆盖点：名称优先于正文；名称无值时回退正文；两者冲突时以名称为准并产出
 * 「正文电压等级与名称不一致」标注；两者都无值时返回 {@code null} 且不标注。</p>
 *
 * @author 开发工程师
 */
public class VoltageLevelResolverTest {

    /** 被测对象（手动注入 01 模块的提取器，避免依赖 Spring 上下文）。 */
    private VoltageLevelResolver resolver;

    /**
     * 注入电压等级提取器。
     */
    @Before
    public void setUp() {
        resolver = new VoltageLevelResolver();
        VoltageExtractor extractor = new VoltageExtractor();
        try {
            java.lang.reflect.Field field =
                    VoltageLevelResolver.class.getDeclaredField("voltageExtractor");
            field.setAccessible(true);
            field.set(resolver, extractor);
        } catch (Exception e) {
            throw new IllegalStateException("注入电压等级提取器失败", e);
        }
    }

    /**
     * 名称有值时以名称为准，正文一致时不产生冲突标注。
     */
    @Test
    public void shouldPreferNameWhenConsistent() {
        VoltageLevelResolver.ResolveResult result =
                resolver.resolve("110kV某某变电站改造工程", "本工程电压等级为110kV。");

        assertEquals("110kV", result.getVoltageLevel());
        assertNull(result.getDataIssue());
    }

    /**
     * 名称与正文冲突时以名称为准，并标注「正文电压等级与名称不一致」（需求 UC-002 扩展流程）。
     */
    @Test
    public void shouldPreferNameOnConflict() {
        VoltageLevelResolver.ResolveResult result =
                resolver.resolve("110kV某某变电站改造工程", "本工程电压等级为220kV。");

        assertEquals("110kV", result.getVoltageLevel());
        assertEquals(VoltageLevelResolver.MSG_CONFLICT, result.getDataIssue());
    }

    /**
     * 名称无值时回退正文。
     */
    @Test
    public void shouldFallbackToContent() {
        VoltageLevelResolver.ResolveResult result =
                resolver.resolve("某某变电站改造工程", "本工程电压等级为35kV。");

        assertEquals("35kV", result.getVoltageLevel());
        assertNull(result.getDataIssue());
    }

    /**
     * 两者都无值时返回 {@code null} 且不标注。
     */
    @Test
    public void shouldReturnNullWhenNoVoltageLevel() {
        VoltageLevelResolver.ResolveResult result = resolver.resolve("某某工程", "正文无电压等级");

        assertNull(result.getVoltageLevel());
        assertNull(result.getDataIssue());
        assertNull(resolver.resolve(null, null).getVoltageLevel());
    }
}
