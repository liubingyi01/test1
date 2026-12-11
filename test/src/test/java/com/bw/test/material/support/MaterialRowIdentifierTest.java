package com.bw.test.material.support;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link MaterialRowIdentifier} 单元测试，覆盖设计 04 §7.2 的 BR-002 / BR-003 / BR-004。
 *
 * <p><b>覆盖点（逐条对应需求 §6.1 业务规则）</b>：</p>
 * <ul>
 *   <li>BR-002 四列有值判定：任一列非空且非零即命中；全空 / 全零不命中；</li>
 *   <li>BR-003 单价优先级：表三甲配件单价优先于未计价材料单价；表三乙建筑配件单价优先；
 *       同口径两列同时有值时标注「多列有值」；</li>
 *   <li>BR-004 合价取数：与单价同口径；对应列为空返回 {@code null}（不补算）。</li>
 * </ul>
 *
 * @author 开发工程师
 */
public class MaterialRowIdentifierTest {

    /** 被测对象（纯规则类，无依赖）。 */
    private MaterialRowIdentifier identifier;

    /**
     * 初始化被测对象。
     */
    @Before
    public void setUp() {
        identifier = new MaterialRowIdentifier();
    }

    /**
     * BR-002：四列任一有值即算装置性材料。
     */
    @Test
    public void shouldBeMaterialRowWhenAnyColumnHasValue() {
        assertTrue("配件单价有值应命中",
                identifier.isMaterialRow(new BigDecimal("100"), null, null, null));
        assertTrue("未计价材料单价有值应命中",
                identifier.isMaterialRow(null, null, null, new BigDecimal("100")));
        assertTrue("单价-未计价材料有值应命中",
                identifier.isMaterialRow(null, new BigDecimal("100"), null, null));
        assertTrue("建筑配件单价有值应命中",
                identifier.isMaterialRow(null, null, new BigDecimal("100"), null));
    }

    /**
     * BR-002 边界：四列全空或全零时不算装置性材料（「有值」= 非空且非零）。
     */
    @Test
    public void shouldNotBeMaterialRowWhenAllColumnsEmptyOrZero() {
        assertFalse("四列全空应排除", identifier.isMaterialRow(null, null, null, null));
        assertFalse("四列全零应排除（非空且非零口径）", identifier.isMaterialRow(
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    /**
     * BR-002 边界：零值不算「有值」，但另一列有非零值时仍命中。
     */
    @Test
    public void shouldTreatZeroAsNoValue() {
        assertFalse("仅有零值不算有值", identifier.hasValue(BigDecimal.ZERO));
        assertFalse("null 不算有值", identifier.hasValue(null));
        assertTrue("非零值算有值", identifier.hasValue(new BigDecimal("0.01")));
        assertTrue("负值也算有值（非零）", identifier.hasValue(new BigDecimal("-1")));
    }

    /**
     * BR-003：表三甲有配件单价时取配件单价，即使未计价材料单价也有值。
     */
    @Test
    public void shouldPreferPartsPriceForTable3A() {
        BigDecimal partsPrice = new BigDecimal("120");
        BigDecimal unvalued = new BigDecimal("80");
        BigDecimal actual = identifier.resolveUnitPrice(
                MaterialRowIdentifier.SOURCE_TABLE_3A, partsPrice, unvalued, null, null);
        assertEquals("表三甲应取配件单价", 0, partsPrice.compareTo(actual));
    }

    /**
     * BR-003：表三甲配件单价无值时回退未计价材料单价。
     */
    @Test
    public void shouldFallbackToUnvaluedPriceForTable3A() {
        BigDecimal unvalued = new BigDecimal("80");
        BigDecimal actual = identifier.resolveUnitPrice(
                MaterialRowIdentifier.SOURCE_TABLE_3A, null, unvalued, null, null);
        assertEquals("配件单价无值时应回退未计价材料单价", 0, unvalued.compareTo(actual));
    }

    /**
     * BR-003：表三乙取建筑配件单价优先。
     */
    @Test
    public void shouldPreferBuildPartsPriceForTable3B() {
        BigDecimal buildParts = new BigDecimal("300");
        BigDecimal unvalued = new BigDecimal("200");
        BigDecimal actual = identifier.resolveUnitPrice(
                "TABLE_3B", null, unvalued, buildParts, null);
        assertEquals("表三乙应取建筑配件单价", 0, buildParts.compareTo(actual));
    }

    /**
     * BR-003 边界：四列全无值时单价返回 {@code null}。
     */
    @Test
    public void shouldReturnNullUnitPriceWhenNoColumnHasValue() {
        assertNull(identifier.resolveUnitPrice("TABLE_3A", null, null, null, null));
        assertNull(identifier.resolveUnitPrice("TABLE_3B", null, null, null, null));
    }

    /**
     * BR-003 扩展流程：同口径两列同时有值需要标注「多列有值」。
     */
    @Test
    public void shouldFlagMultiValueRowWhenBothSameBranchColumnsHaveValue() {
        assertTrue("表三甲配件单价与未计价材料单价同时有值应标注",
                identifier.isMultiValueRow(MaterialRowIdentifier.SOURCE_TABLE_3A,
                        new BigDecimal("100"), new BigDecimal("50"), null, null));
        assertTrue("表三乙建筑配件单价与未计价材料单价同时有值应标注",
                identifier.isMultiValueRow("TABLE_3B", null, null,
                        new BigDecimal("100"), new BigDecimal("50")));
        assertFalse("只有一列有值不应标注",
                identifier.isMultiValueRow(MaterialRowIdentifier.SOURCE_TABLE_3A,
                        new BigDecimal("100"), null, null, null));
    }

    /**
     * BR-004：合价与单价同口径——单价取配件口径时合价也必须取配件合价。
     */
    @Test
    public void shouldResolveTotalPriceWithSameBranchAsUnitPrice() {
        BigDecimal partsPrice = new BigDecimal("120");
        BigDecimal partsTotal = new BigDecimal("1200");
        BigDecimal unvaluedTotal = new BigDecimal("800");
        BigDecimal actual = identifier.resolveTotalPrice(MaterialRowIdentifier.SOURCE_TABLE_3A,
                partsTotal, unvaluedTotal, null, partsPrice, partsPrice, null);
        assertEquals("应取与单价同口径的配件合价", 0, partsTotal.compareTo(actual));
    }

    /**
     * BR-004 关键约束：对应合价列为空时返回 {@code null}，<b>不用「单价 × 数量」补算</b>。
     */
    @Test
    public void shouldReturnNullTotalPriceWhenMatchedColumnMissing() {
        BigDecimal partsPrice = new BigDecimal("120");
        BigDecimal actual = identifier.resolveTotalPrice(MaterialRowIdentifier.SOURCE_TABLE_3A,
                null, new BigDecimal("800"), null, partsPrice, partsPrice, null);
        assertNull("配件合价为空时必须置空，不得补算", actual);
    }

    /**
     * BR-004 边界：单价为 {@code null} 时合价也返回 {@code null}。
     */
    @Test
    public void shouldReturnNullTotalPriceWhenUnitPriceAbsent() {
        assertNull(identifier.resolveTotalPrice(MaterialRowIdentifier.SOURCE_TABLE_3A,
                new BigDecimal("1200"), new BigDecimal("800"), null, null,
                new BigDecimal("120"), null));
    }

    /**
     * 常量口径：标注文案必须与需求 §6.1 BR-003 / BR-004 的措辞逐字一致。
     */
    @Test
    public void shouldKeepIssueTextAlignedWithRequirement() {
        assertEquals("多列有值", MaterialRowIdentifier.ISSUE_MULTI_VALUE);
        assertEquals("合价缺失", MaterialRowIdentifier.ISSUE_TOTAL_MISSING);
        assertEquals("TABLE_3A", MaterialRowIdentifier.SOURCE_TABLE_3A);
    }
}
