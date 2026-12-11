package com.bw.test.extract.support;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link ExtractTextUtils} 单元测试，覆盖设计 02 §12.1 风险 5（全角/半角归一）
 * 与「数值异常不阻断、行保留」的判定口径。
 *
 * <p>覆盖点：全角转半角、编码规范化判定、数量/金额解析（千分位、货币符号、
 * 会计负数写法）、截断、异常标注合并。</p>
 *
 * @author 开发工程师
 */
public class ExtractTextUtilsTest {

    /**
     * 全角数字与字母应转成半角，并去除首尾空白。
     */
    @Test
    public void shouldNormalizeFullWidthToHalfWidth() {
        assertEquals("10-1", ExtractTextUtils.normalize("　１０－１　"));
        assertEquals("ABC123", ExtractTextUtils.normalize("ＡＢＣ１２３"));
    }

    /**
     * 全角空格应转半角并 trim；全空白与 {@code null} 均返回 {@code null}。
     */
    @Test
    public void shouldReturnNullForBlank() {
        assertNull(ExtractTextUtils.normalize(null));
        assertNull(ExtractTextUtils.normalize("   "));
        assertNull(ExtractTextUtils.normalize("　"));
    }

    /**
     * 归一前后不同即视为「编码已规范化」；相同或任一为空则不算。
     */
    @Test
    public void shouldDetectNormalizationChange() {
        assertTrue(ExtractTextUtils.changed("１０-１", ExtractTextUtils.normalize("１０-１")));
        assertFalse(ExtractTextUtils.changed("10-1", ExtractTextUtils.normalize("10-1")));
        assertFalse(ExtractTextUtils.changed(null, "x"));
        assertFalse(ExtractTextUtils.changed("x", null));
    }

    /**
     * 数量解析：容忍千分位与首尾空白，按 6 位小数落位。
     */
    @Test
    public void shouldParseQuantityWithThousandSeparator() {
        assertEquals(new BigDecimal("1234.500000"), ExtractTextUtils.parseQuantity(" 1,234.5 "));
        assertEquals(new BigDecimal("10.000000"), ExtractTextUtils.parseQuantity("10"));
    }

    /**
     * 金额解析：容忍货币符号与单位后缀，按 2 位小数 HALF_UP 落位。
     */
    @Test
    public void shouldParseAmountWithCurrencySymbol() {
        assertEquals(new BigDecimal("998.00"), ExtractTextUtils.parseAmount("￥998"));
        assertEquals(new BigDecimal("1234.57"), ExtractTextUtils.parseAmount("1,234.565"));
        assertEquals(new BigDecimal("12.00"), ExtractTextUtils.parseAmount("12元"));
    }

    /**
     * 会计负数写法（括号包裹）应解析为负值。
     */
    @Test
    public void shouldParseAccountingNegative() {
        assertEquals(new BigDecimal("-1234.00"), ExtractTextUtils.parseAmount("(1,234.00)"));
    }

    /**
     * 无法解析的文本返回 {@code null}，而不是 0——「没取到」与「0」业务含义不同。
     */
    @Test
    public void shouldReturnNullForNonNumeric() {
        assertNull(ExtractTextUtils.parseQuantity("—"));
        assertNull(ExtractTextUtils.parseQuantity(""));
        assertNull(ExtractTextUtils.parseAmount(null));
        assertNull(ExtractTextUtils.parseAmount("-"));
        assertNull(ExtractTextUtils.parseAmount("."));
    }

    /**
     * 截断：超长按上限截，未超长原样返回，{@code null} 保持 {@code null}。
     */
    @Test
    public void shouldTruncateByLength() {
        assertEquals("abc", ExtractTextUtils.truncate("abcdef", 3));
        assertEquals("abc", ExtractTextUtils.truncate("abc", 10));
        assertNull(ExtractTextUtils.truncate(null, 10));
    }

    /**
     * 异常标注合并：去重、按「；」拼接，两者皆空返回 {@code null}。
     */
    @Test
    public void shouldMergeIssueWithoutDuplication() {
        assertEquals("汇总行", ExtractTextUtils.mergeIssue(null, "汇总行"));
        assertEquals("汇总行", ExtractTextUtils.mergeIssue("汇总行", null));
        assertEquals("汇总行", ExtractTextUtils.mergeIssue("汇总行", "汇总行"));
        assertEquals("汇总行；数值格式异常", ExtractTextUtils.mergeIssue("汇总行", "数值格式异常"));
        assertNull(ExtractTextUtils.mergeIssue(null, "  "));
    }
}
