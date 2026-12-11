package com.bw.test.material.support;

import com.bw.biz.material.model.SwMaterialPriceRef;

import java.util.List;

/**
 * 材料名称匹配器扩展点（设计 04 §7.1「匹配器（支撑）」/ §3.3「已预留的扩展点」）。
 *
 * <p><b>作用</b>：把「以工程侧材料名称在价格库中找标准价格」这一动作抽象为接口，
 * 实现 BR-005 的三级 / 二级模糊匹配。本期只提供 {@link ThreeLevelFuzzyMatcher}
 * 一个默认实现；后续若要替换匹配算法（如引入分词、编辑距离），只需新增实现，
 * 业务层 {@code SwMaterialAppService} 零改动。</p>
 *
 * <p><b>输入输出语义</b>：输入为工程侧原始材料名称 + 已全量预加载的价格库列表；
 * 输出为 {@link MatchResult}，<b>必定非 {@code null}</b>——未命中时返回
 * {@code matched = false} 的结果，而不是 {@code null} 或抛异常，便于上层统一处理
 * 「未匹配留痕」（BR-008：不估价、不用同类替代）。</p>
 *
 * <p><b>扩展约定</b>：新增实现必须遵守「不猜、不估价」约定——无命中一律
 * {@code matched = false}，不得返回「最相似」的兜底结果；且必须能区分三级命中与
 * 二级降级，否则「按二级名称匹配」标注与 {@code level2MatchedCount} 统计会失真。</p>
 *
 * @author 开发工程师
 */
public interface MaterialNameMatcher {

    /**
     * 在价格库中匹配工程侧材料名称。
     *
     * @param materialName 工程侧材料名称，可为 {@code null}（此时返回未命中）
     * @param priceLib     已预加载的价格库全量记录，可为空集合（此时返回未命中）
     * @return 匹配结果，<b>不为 {@code null}</b>
     */
    MatchResult match(String materialName, List<SwMaterialPriceRef> priceLib);

    /**
     * 匹配结果：命中情况 + 匹配级别 + 候选条数 + 命中的价格库记录。
     *
     * <p>{@code matched = false} 时 {@code price} / {@code matchLevel} 的语义：
     * {@code price} 为 {@code null}，{@code matchLevel} 固定为 {@code NONE}。</p>
     *
     * @author 开发工程师
     */
    class MatchResult {

        /** 是否命中。 */
        private final boolean matched;

        /** 匹配级别：{@code L3} / {@code L2} / {@code NONE}，字典 {@code SW_MATCH_LEVEL}。 */
        private final String matchLevel;

        /** 命中的价格库记录；未命中为 {@code null}。 */
        private final SwMaterialPriceRef price;

        /** 候选条数（同级命中条数，>1 表示存在多条候选）。 */
        private final int candidateCount;

        /**
         * 构造匹配结果。
         *
         * @param matched        是否命中
         * @param matchLevel     匹配级别（{@code L3} / {@code L2} / {@code NONE}）
         * @param price          命中的价格库记录，未命中传 {@code null}
         * @param candidateCount 候选条数
         */
        public MatchResult(boolean matched, String matchLevel, SwMaterialPriceRef price, int candidateCount) {
            this.matched = matched;
            this.matchLevel = matchLevel;
            this.price = price;
            this.candidateCount = candidateCount;
        }

        /**
         * 构造未命中结果（BR-008：未匹配留痕，不估价）。
         *
         * @return 未命中结果，{@code matchLevel = NONE}
         */
        public static MatchResult unmatched() {
            return new MatchResult(false, "NONE", null, 0);
        }

        /**
         * 返回是否命中。
         *
         * @return {@code true} 表示命中价格库
         */
        public boolean isMatched() {
            return matched;
        }

        /**
         * 返回匹配级别。
         *
         * @return {@code L3} / {@code L2} / {@code NONE}
         */
        public String getMatchLevel() {
            return matchLevel;
        }

        /**
         * 返回命中的价格库记录。
         *
         * @return 价格库记录；未命中为 {@code null}
         */
        public SwMaterialPriceRef getPrice() {
            return price;
        }

        /**
         * 返回候选条数。
         *
         * @return 候选条数；未命中为 0
         */
        public int getCandidateCount() {
            return candidateCount;
        }

        /**
         * 判定是否为二级降级匹配（BR-005 扩展流程，需要标注「按二级名称匹配」）。
         *
         * @return {@code true} 表示按二级名称降级命中
         */
        public boolean isLevel2() {
            return "L2".equals(matchLevel);
        }

        /**
         * 判定是否存在多条候选（UC-002 扩展流程，需要标注「存在多条候选」）。
         *
         * @return {@code true} 表示同级命中多条
         */
        public boolean isMultiCandidate() {
            return candidateCount > 1;
        }
    }
}
