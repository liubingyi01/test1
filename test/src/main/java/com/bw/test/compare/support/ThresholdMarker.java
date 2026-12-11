package com.bw.test.compare.support;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 阈值标记器（设计 05 §7.1 {@code ThresholdMarker} / §7.2 步骤 6）。
 *
 * <p><b>作用</b>：实现 BR-005「阈值判定取绝对值」与 BR-006「标记粒度」——
 * 对四维度差异取绝对值与阈值比较，任一达标即整行标「超阈值」，
 * 并<b>把全部命中维度都记录下来</b>（不只记第一个）。</p>
 *
 * <p><b>三个标记值的判定优先级（不可颠倒）</b>：</p>
 * <ol>
 *   <li>四维度<b>全部不可计算</b>（值均为 {@code null}）→ {@code INSUFFICIENT}
 *       （需求 UC-002 异常处理「全部维度均无法计算 → 标注数据不足，不进入超阈值筛选」）；</li>
 *   <li>任一可计算维度的绝对值 <b>≥</b> 阈值 → {@code OVER_THRESHOLD}；</li>
 *   <li>其余 → {@code NORMAL}。</li>
 * </ol>
 *
 * <p><b>边界语义</b>：比较用 {@code ≥} 而非 {@code >}——需求 UC-002 第 3 步原文即
 * 「任一维度绝对值 ≥ 阈值的明细行标记为『超阈值』」，故差异恰好等于 10%、阈值 10%
 * 时必须判为超阈值。</p>
 *
 * <p><b>为什么「全部不可计算」优先于「任一超阈值」</b>：两者互斥（不可计算的维度
 * 不参与阈值比较），故实际无冲突；把它们写成有序判定是为了让「数据不足」行
 * <b>不会被</b> 后续补充的可计算维度悄悄升级为「正常」。</p>
 *
 * <p><b>无状态</b>：本类不持有任何实例字段，可安全跨线程复用。</p>
 *
 * @author 开发工程师
 */
public class ThresholdMarker {

    /** 差异标记：正常（字典 {@code SW_DIFF_FLAG}）。 */
    public static final String FLAG_NORMAL = "NORMAL";

    /** 差异标记：超阈值（字典 {@code SW_DIFF_FLAG}）。 */
    public static final String FLAG_OVER_THRESHOLD = "OVER_THRESHOLD";

    /** 差异标记：数据不足（字典 {@code SW_DIFF_FLAG}）。 */
    public static final String FLAG_INSUFFICIENT = "INSUFFICIENT";

    /** 维度编码：人工（字典 {@code SW_DIFF_DIMENSION}）。 */
    public static final String DIM_LABOR = "LABOR";

    /** 维度编码：材料（字典 {@code SW_DIFF_DIMENSION}）。 */
    public static final String DIM_MATERIAL = "MATERIAL";

    /** 维度编码：机械（字典 {@code SW_DIFF_DIMENSION}）。 */
    public static final String DIM_MACHINE = "MACHINE";

    /** 维度编码：合计（字典 {@code SW_DIFF_DIMENSION}）。 */
    public static final String DIM_TOTAL = "TOTAL";

    /** 维度编码 → 中文名，用于拼装 {@code hit_dimensions}（「、」分隔，与前端字典文案一致）。 */
    private static final String SEPARATOR = "、";

    /**
     * 按四维度差异与阈值判定整行标记（BR-005 + BR-006）。
     *
     * <p><b>入参语义</b>：四个差异值允许为 {@code null}（不可计算），
     * 不可计算的维度<b>不参与</b>阈值比较；阈值由调用方保证非空非负
     * （由 {@code ThresholdResolver} 兜底保证）。</p>
     *
     * @param diffLabor    人工差异（%），可为 {@code null}
     * @param diffMaterial 材料差异（%），可为 {@code null}
     * @param diffMachine  机械差异（%），可为 {@code null}
     * @param diffTotal    合计差异（%），可为 {@code null}
     * @param threshold    阈值（百分数），非空
     * @return 标记结果（标记值 + 命中维度），永不为 {@code null}
     */
    public MarkerOutcome mark(BigDecimal diffLabor, BigDecimal diffMaterial,
                              BigDecimal diffMachine, BigDecimal diffTotal,
                              BigDecimal threshold) {
        List<String> hitDimensions = new ArrayList<String>();
        int computableCount = 0;

        computableCount += collectHit(diffLabor, threshold, DIM_LABOR, hitDimensions);
        computableCount += collectHit(diffMaterial, threshold, DIM_MATERIAL, hitDimensions);
        computableCount += collectHit(diffMachine, threshold, DIM_MACHINE, hitDimensions);
        computableCount += collectHit(diffTotal, threshold, DIM_TOTAL, hitDimensions);

        if (computableCount == 0) {
            // 四维度全不可计算：需求明确「标注数据不足，不进入超阈值筛选」
            return new MarkerOutcome(FLAG_INSUFFICIENT, null);
        }
        if (!hitDimensions.isEmpty()) {
            return new MarkerOutcome(FLAG_OVER_THRESHOLD, join(hitDimensions));
        }
        return new MarkerOutcome(FLAG_NORMAL, null);
    }

    /**
     * 判定单个维度是否命中阈值，命中则把维度码记入列表。
     *
     * @param diff      该维度差异（%），可为 {@code null}
     * @param threshold 阈值（百分数），非空
     * @param dimension 维度编码
     * @param hits      命中维度收集器，非空
     * @return 1 表示该维度可参与判定（不论是否命中），0 表示不可计算
     */
    private int collectHit(BigDecimal diff, BigDecimal threshold, String dimension, List<String> hits) {
        if (diff == null) {
            return 0;
        }
        // BR-005：取绝对值后比较，负差异（作业低于定额）同样要能触发超阈值
        if (diff.abs().compareTo(threshold) >= 0) {
            hits.add(dimension);
        }
        return 1;
    }

    /**
     * 把命中维度编码列表拼成落库字符串（「、」分隔）。
     *
     * @param dimensions 维度编码列表，非空
     * @return 拼装后的字符串
     */
    private String join(List<String> dimensions) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < dimensions.size(); i++) {
            if (i > 0) {
                builder.append(SEPARATOR);
            }
            builder.append(dimensions.get(i));
        }
        return builder.toString();
    }

    /**
     * 标记结果（标记值 + 命中维度）。
     *
     * <p><b>不可变</b>：构造后不再变更。</p>
     *
     * @author 开发工程师
     */
    public static final class MarkerOutcome {

        /** 差异标记，字典 {@code SW_DIFF_FLAG}。 */
        private final String flag;

        /** 命中维度（「、」分隔）；无命中为 {@code null}。 */
        private final String hitDimensions;

        /**
         * 构造结果。
         *
         * @param flag          差异标记，非空
         * @param hitDimensions 命中维度，可为 {@code null}
         */
        MarkerOutcome(String flag, String hitDimensions) {
            this.flag = flag;
            this.hitDimensions = hitDimensions;
        }

        /**
         * 返回差异标记。
         *
         * @return {@link #FLAG_NORMAL} / {@link #FLAG_OVER_THRESHOLD} / {@link #FLAG_INSUFFICIENT}
         */
        public String getFlag() {
            return flag;
        }

        /**
         * 返回命中维度。
         *
         * @return 命中维度（「、」分隔）；无命中时为 {@code null}
         */
        public String getHitDimensions() {
            return hitDimensions;
        }

        /**
         * 返回是否为超阈值行。
         *
         * @return {@code true} 表示该行可填写差异原因（BR-012）
         */
        public boolean isOverThreshold() {
            return FLAG_OVER_THRESHOLD.equals(flag);
        }
    }
}
