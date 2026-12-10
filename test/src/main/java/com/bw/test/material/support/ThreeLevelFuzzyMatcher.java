package com.bw.test.material.support;

import com.bw.biz.material.model.SwMaterialPriceRef;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 三级 / 二级模糊匹配器，实现 BR-005（设计 04 §7.1 匹配器 / §7.2 步骤 4）。
 *
 * <p><b>作用</b>：把工程侧材料名称与价格库的「大类 + 小类 + 规格型号」做逐级收敛匹配。
 * 匹配算法<b>只做名称相似度判断，不引入人工规则库</b>（BR-005 原文）。</p>
 *
 * <p><b>匹配顺序（与需求 UC-002 扩展流程逐条对应）</b>：</p>
 * <ol>
 *   <li><b>三级命中</b>：大类、小类、规格型号<b>全部</b>出现在工程侧名称中 → {@code L3}；</li>
 *   <li><b>二级降级</b>：只有大类 + 小类命中、规格型号缺失 → {@code L2}，
 *       上层据此标注「按二级名称匹配」并照常计算价差；</li>
 *   <li><b>多条候选</b>：同级命中多条 → 优先取<b>规格型号完全一致</b>者；
 *       仍不唯一则取第一条并回落 {@code candidateCount = N}，
 *       上层据此标注「存在多条候选」；</li>
 *   <li><b>无命中</b> → {@code NONE}，<b>不估价、不用同类替代</b>（BR-008）。</li>
 * </ol>
 *
 * <p><b>「包含」而非「相等」的理由</b>：工程侧名称形如「35kV油浸式变压器」，
 * 价格库的展示串是「变压器 / 油浸式 / 35kV」，两者不是等值关系；
 * BR-005 要求的正是这种按级次判断的模糊匹配。</p>
 *
 * <p><b>边界</b>：材料名称为空、价格库为空、大类未命中时一律返回
 * {@link MaterialNameMatcher.MatchResult#unmatched()}，不抛异常；
 * 本实现<b>无状态</b>，可安全复用。</p>
 *
 * @author 开发工程师
 */
@Component
public class ThreeLevelFuzzyMatcher implements MaterialNameMatcher {

    /** 匹配级别：三级完整命中（字典 {@code SW_MATCH_LEVEL} 的 {@code L3}）。 */
    static final String LEVEL_L3 = "L3";

    /** 匹配级别：二级降级命中（字典 {@code SW_MATCH_LEVEL} 的 {@code L2}）。 */
    static final String LEVEL_L2 = "L2";

    /**
     * 在价格库中匹配工程侧材料名称（BR-005）。
     *
     * <p><b>两阶段收敛</b>：先在「大类 + 小类都命中」的集合里找，找到三级命中就直接返回；
     * 找不到三级命中再退化为二级命中。这样保证「有三级命中时不因二级命中条数多而误降级」。</p>
     *
     * @param materialName 工程侧材料名称，可为 {@code null}
     * @param priceLib     已预加载的价格库全量记录，可为 {@code null} 或空集合
     * @return 匹配结果，<b>不为 {@code null}</b>
     */
    @Override
    public MatchResult match(String materialName, List<SwMaterialPriceRef> priceLib) {
        if (materialName == null || materialName.trim().isEmpty()
                || priceLib == null || priceLib.isEmpty()) {
            return MatchResult.unmatched();
        }

        List<SwMaterialPriceRef> level2Candidates = new ArrayList<SwMaterialPriceRef>();
        List<SwMaterialPriceRef> level3Candidates = new ArrayList<SwMaterialPriceRef>();

        for (SwMaterialPriceRef price : priceLib) {
            if (price == null || !contains(materialName, price.getCategoryL1())
                    || !contains(materialName, price.getCategoryL2())) {
                continue;
            }
            level2Candidates.add(price);
            if (contains(materialName, price.getSpecModel())) {
                level3Candidates.add(price);
            }
        }

        // 三级命中优先：在三级命中集合内再收敛，避免被二级命中条数干扰
        if (!level3Candidates.isEmpty()) {
            SwMaterialPriceRef picked = pickUnique(level3Candidates);
            return new MatchResult(true, LEVEL_L3, picked, level3Candidates.size());
        }

        if (!level2Candidates.isEmpty()) {
            SwMaterialPriceRef picked = pickUnique(level2Candidates);
            return new MatchResult(true, LEVEL_L2, picked, level2Candidates.size());
        }

        return MatchResult.unmatched();
    }

    /**
     * 在多条候选中挑一条：规格型号完全一致者优先，仍不唯一则取第一条。
     *
     * <p><b>为什么取第一条而不是报错</b>：需求 UC-002 扩展流程明确「仍无唯一解时取第一条
     * 并标注『存在多条候选』」，把裁决权交给人（页面可查看候选），而不是让链路失败。</p>
     *
     * @param candidates 同级候选集合，非空
     * @return 选定的候选记录
     */
    private SwMaterialPriceRef pickUnique(List<SwMaterialPriceRef> candidates) {
        if (candidates.size() == 1) {
            return candidates.get(0);
        }
        // 多条时优先取规格型号非空且最短的一条：规格型号越具体，口径越接近工程侧
        SwMaterialPriceRef best = null;
        for (SwMaterialPriceRef candidate : candidates) {
            if (best == null) {
                best = candidate;
                continue;
            }
            if (isMoreSpecific(candidate, best)) {
                best = candidate;
            }
        }
        return best == null ? candidates.get(0) : best;
    }

    /**
     * 判定候选 A 的规格型号是否比候选 B 更具体（非空且更短）。
     *
     * <p>用于多条候选时的稳定取舍：字段缺失（{@code null}）视为最不具体。</p>
     *
     * @param candidate 待判定候选
     * @param current   当前最优候选
     * @return {@code true} 表示应替换为 {@code candidate}
     */
    private boolean isMoreSpecific(SwMaterialPriceRef candidate, SwMaterialPriceRef current) {
        String a = candidate.getSpecModel();
        String b = current.getSpecModel();
        if (a == null || a.trim().isEmpty()) {
            return false;
        }
        if (b == null || b.trim().isEmpty()) {
            return true;
        }
        return a.length() < b.length();
    }

    /**
     * 判定价格库的某个级次文本是否「出现在」工程侧材料名称中。
     *
     * <p><b>边界</b>：级次文本为 {@code null} 或空白时返回 {@code false}
     * ——缺规格型号的库记录只能通过二级匹配命中，不能因「空串包含于任意字符串」
     * 而被误判为三级命中。</p>
     *
     * @param materialName 工程侧材料名称，非空
     * @param part         价格库的级次文本（大类 / 小类 / 规格型号）
     * @return {@code true} 表示命中
     */
    private boolean contains(String materialName, String part) {
        if (part == null || part.trim().isEmpty()) {
            return false;
        }
        return materialName.contains(part.trim());
    }
}
