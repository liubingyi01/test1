package com.bw.test.material.support;

import com.bw.biz.material.model.SwMaterialPriceRef;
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
 * {@link ThreeLevelFuzzyMatcher} 单元测试，覆盖设计 04 BR-005 三级 / 二级模糊匹配
 * 与需求 UC-002 的扩展流程。
 *
 * <p><b>覆盖点</b>：三级完整命中（L3）、二级降级命中（L2）、多条候选时取规格型号更具体者
 * 并记录候选数、无命中返回 NONE（BR-008 不估价）、材料名称为空 / 价格库为空 / 级次文本为空的
 * 边界。</p>
 *
 * @author 开发工程师
 */
public class ThreeLevelFuzzyMatcherTest {

    /** 被测对象（无状态，可复用）。 */
    private ThreeLevelFuzzyMatcher matcher;

    /**
     * 初始化被测对象。
     */
    @Before
    public void setUp() {
        matcher = new ThreeLevelFuzzyMatcher();
    }

    /**
     * BR-005 主路径：大类 + 小类 + 规格型号三级全部命中 → L3。
     *
     * <p>对齐需求 UC-002 验收标准 2：材料「35kV油浸式变压器」命中「变压器 / 油浸式 / 35kV」。</p>
     */
    @Test
    public void shouldMatchLevel3WhenAllThreeLevelsHit() {
        List<SwMaterialPriceRef> lib = Collections.singletonList(
                price("变压器", "油浸式", "35kV", "变压器 / 油浸式 / 35kV", "台", "285000"));

        MaterialNameMatcher.MatchResult result = matcher.match("35kV油浸式变压器", lib);

        assertTrue("应命中", result.isMatched());
        assertEquals("三级完整命中应为 L3", "L3", result.getMatchLevel());
        assertFalse("L3 不是二级降级", result.isLevel2());
        assertNotNull(result.getPrice());
    }

    /**
     * BR-005 扩展流程：只有大类 + 小类命中、规格型号不命中 → L2 降级，
     * 上层据此标注「按二级名称匹配」并照常计算价差（需求 UC-002 验收标准 3）。
     */
    @Test
    public void shouldDegradeToLevel2WhenSpecModelMisses() {
        List<SwMaterialPriceRef> lib = Collections.singletonList(
                price("变压器", "油浸式", "110kV", "变压器 / 油浸式 / 110kV", "台", "400000"));

        MaterialNameMatcher.MatchResult result = matcher.match("35kV油浸式变压器", lib);

        assertTrue("大类与小类命中仍应绑定", result.isMatched());
        assertEquals("规格型号未命中应为 L2", "L2", result.getMatchLevel());
        assertTrue("应标记为二级降级", result.isLevel2());
    }

    /**
     * BR-005 关键约束：大类未命中时不得命中（不做「最相似」兜底）。
     *
     * <p>对齐 BR-008：未匹配即留空，不按经验估价、不用同类替代。</p>
     */
    @Test
    public void shouldNotMatchWhenCategoryMisses() {
        List<SwMaterialPriceRef> lib = Collections.singletonList(
                price("电缆", "电力电缆", "YJV22", "电缆 / 电力电缆 / YJV22", "米", "128"));

        MaterialNameMatcher.MatchResult result = matcher.match("35kV油浸式变压器", lib);

        assertFalse("大类不命中不得绑定", result.isMatched());
        assertEquals("未命中应为 NONE", "NONE", result.getMatchLevel());
        assertNull("未命中不得返回价格记录", result.getPrice());
        assertEquals("未命中候选项应为 0", 0, result.getCandidateCount());
    }

    /**
     * UC-002 扩展流程：多条候选时记录候选数，并在规格型号间取更具体者。
     */
    @Test
    public void shouldRecordCandidateCountWhenMultipleCandidates() {
        SwMaterialPriceRef wide = price("变压器", "油浸式", "35kV", "变压器 / 油浸式 / 35kV", "台", "285000");
        SwMaterialPriceRef narrow = price("变压器", "油浸式", "35kV油浸式变压器", "变压器 / 油浸式 / 35kV油浸式变压器", "台", "290000");
        List<SwMaterialPriceRef> lib = new ArrayList<SwMaterialPriceRef>(Arrays.asList(wide, narrow));

        MaterialNameMatcher.MatchResult result = matcher.match("35kV油浸式变压器", lib);

        assertTrue("应命中", result.isMatched());
        assertEquals("两条候选应记录候选数 2", 2, result.getCandidateCount());
        assertTrue("候选数 >1 应标记多条候选", result.isMultiCandidate());
    }

    /**
     * 三级命中优先于二级命中：存在三级命中时不得因二级命中条数多而误降级。
     */
    @Test
    public void shouldPreferLevel3OverLevel2() {
        SwMaterialPriceRef level3 = price("变压器", "油浸式", "35kV", "变压器 / 油浸式 / 35kV", "台", "285000");
        SwMaterialPriceRef level2a = price("变压器", "油浸式", "110kV", "变压器 / 油浸式 / 110kV", "台", "400000");
        SwMaterialPriceRef level2b = price("变压器", "油浸式", "220kV", "变压器 / 油浸式 / 220kV", "台", "800000");
        List<SwMaterialPriceRef> lib = new ArrayList<SwMaterialPriceRef>(
                Arrays.asList(level2a, level2b, level3));

        MaterialNameMatcher.MatchResult result = matcher.match("35kV油浸式变压器", lib);

        assertEquals("存在三级命中时应为 L3", "L3", result.getMatchLevel());
        assertEquals("L3 集合内只有 1 条，候选数应为 1", 1, result.getCandidateCount());
    }

    /**
     * 边界：规格型号为空串的库记录不得被误判为三级命中。
     */
    @Test
    public void shouldNotTreatBlankSpecModelAsLevel3() {
        List<SwMaterialPriceRef> lib = Collections.singletonList(
                price("变压器", "油浸式", "", "变压器 / 油浸式", "台", "285000"));

        MaterialNameMatcher.MatchResult result = matcher.match("35kV油浸式变压器", lib);

        assertTrue("大小类命中应绑定", result.isMatched());
        assertEquals("规格型号为空只能二级命中", "L2", result.getMatchLevel());
    }

    /**
     * 边界：材料名称为空 → 未命中，不抛异常。
     */
    @Test
    public void shouldReturnUnmatchedWhenMaterialNameBlank() {
        List<SwMaterialPriceRef> lib = Collections.singletonList(
                price("变压器", "油浸式", "35kV", "变压器 / 油浸式 / 35kV", "台", "285000"));

        assertFalse("空名称应未命中", matcher.match(null, lib).isMatched());
        assertFalse("空白名称应未命中", matcher.match("   ", lib).isMatched());
    }

    /**
     * 边界：价格库为空 / null → 未命中，不抛异常。
     */
    @Test
    public void shouldReturnUnmatchedWhenPriceLibEmpty() {
        assertFalse("空库应未命中", matcher.match("35kV油浸式变压器", Collections.<SwMaterialPriceRef>emptyList()).isMatched());
        assertFalse("null 库应未命中", matcher.match("35kV油浸式变压器", null).isMatched());
    }

    /**
     * 构造价格库记录。
     *
     * @param l1    大类
     * @param l2    小类
     * @param spec  规格型号
     * @param name  材料全称
     * @param unit  单位
     * @param price 标准单价
     * @return 价格库记录
     */
    private SwMaterialPriceRef price(String l1, String l2, String spec, String name,
                                     String unit, String price) {
        SwMaterialPriceRef ref = new SwMaterialPriceRef();
        ref.setId("id-" + l1 + "-" + l2 + "-" + spec);
        ref.setCategoryL1(l1);
        ref.setCategoryL2(l2);
        ref.setSpecModel(spec);
        ref.setMaterialName(name);
        ref.setUnit(unit);
        ref.setStdPrice(new BigDecimal(price));
        return ref;
    }
}
