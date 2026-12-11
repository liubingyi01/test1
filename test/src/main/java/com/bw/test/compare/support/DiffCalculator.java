package com.bw.test.compare.support;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 四维度差异计算器（设计 05 §7.1 {@code DiffCalculator} / §7.2 步骤 5）。
 *
 * <p><b>作用</b>：实现 BR-003「差值比对口径」与 BR-004「不可计算的处理」——
 * 把作业侧与定额侧的四个数值维度换算成百分比差异，并把「不可计算」的三种成因
 * （作业值为 0 / 作业值缺失 / 定额值缺失）如实报出，供上层写入 {@code data_issue}。</p>
 *
 * <p><b>口径写死（BR-003）</b>：{@code (作业 - 定额) / 作业 × 100}，
 * <b>分母是作业，不是定额</b>——这是需求原文对源文档截图表头的逐字复述，
 * 换分母会整体改变符号与量级。</p>
 *
 * <p><b>「缺失不写 0」（BR-004）</b>：三类不可计算一律返回 {@link DiffOutcome#notComputable(String)}
 * 的 {@code null} 值，<b>绝不返回 {@link BigDecimal#ZERO}</b>——
 * 0 是「恰好无差异」的合法结论，与「不知道」必须区分，
 * 否则审核人员会把数据缺失误读成「无差异」。</p>
 *
 * <p><b>精度</b>：设计 §4.1 将差异列定义为 {@code DECIMAL(12,4)}，
 * 而需求要求「保留两位小数」展示，故计算时按 4 位小数 {@code HALF_UP} 存库，
 * 前端再格式化两位（避免存两位后二次舍入丢精度）。</p>
 *
 * <p><b>无状态</b>：本类不持有任何实例字段，可安全跨线程复用。</p>
 *
 * @author 开发工程师
 */
public class DiffCalculator {

    /** 计算并落库所用的标度：4 位小数（对齐 {@code DECIMAL(12,4)}）。 */
    public static final int CALC_SCALE = 4;

    /** 百分比换算基数。 */
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    /** 标注：作业值为 0，无法作为分母（需求 UC-001 异常处理原文「作业值为0，未计算差异」）。 */
    public static final String ISSUE_JOB_ZERO = "作业值为0未计算差异";

    /** 标注：定额侧该维度无数值（需求 UC-001 异常处理原文「定额数据缺失」）。 */
    public static final String ISSUE_QUOTA_MISSING = "定额数据缺失";

    /** 标注：作业侧该维度本身缺失（与「为 0」区分，便于数据质量排查）。 */
    public static final String ISSUE_JOB_MISSING = "作业值缺失未计算差异";

    /**
     * 计算单个维度的百分比差异（BR-003 + BR-004）。
     *
     * <p><b>判定顺序（不可颠倒）</b>：</p>
     * <ol>
     *   <li>作业值缺失 → 不可计算，标注 {@link #ISSUE_JOB_MISSING}；</li>
     *   <li>作业值为 0 → 不可计算，标注 {@link #ISSUE_JOB_ZERO}（分母为 0，
     *       <b>不得</b>产出无穷大或 0）；</li>
     *   <li>定额值缺失 → 不可计算，标注 {@link #ISSUE_QUOTA_MISSING}；</li>
     *   <li>否则按 {@code (作业 - 定额) / 作业 × 100} 计算，4 位小数 {@code HALF_UP}。</li>
     * </ol>
     *
     * @param jobValue   作业侧数值，可为 {@code null}
     * @param quotaValue 定额侧数值，可为 {@code null}
     * @return 计算结果，永不为 {@code null}
     */
    public DiffOutcome calculate(BigDecimal jobValue, BigDecimal quotaValue) {
        if (jobValue == null) {
            return DiffOutcome.notComputable(ISSUE_JOB_MISSING);
        }
        if (jobValue.compareTo(BigDecimal.ZERO) == 0) {
            return DiffOutcome.notComputable(ISSUE_JOB_ZERO);
        }
        if (quotaValue == null) {
            return DiffOutcome.notComputable(ISSUE_QUOTA_MISSING);
        }
        BigDecimal diff = jobValue.subtract(quotaValue)
                .multiply(HUNDRED)
                .divide(jobValue, CALC_SCALE, RoundingMode.HALF_UP);
        return DiffOutcome.computable(diff);
    }

    /**
     * 校验作业合计与分项之和是否一致，不一致时按分项之和重算（设计 §7.2 步骤 5 第 1 条）。
     *
     * <p><b>容差</b>：超差阈值 {@code 0.01}（设计 §12.1 风险 2 明确「容差 0.01」）。
     * 上游为 {@code DECIMAL(18,6)}，0.01 足以吸收舍入误差而不掩盖真实不一致。</p>
     *
     * <p><b>语义</b>：不一致时<b>按分项重算并如实返回</b>，由调用方追加
     * 「合计与分项不一致已按分项重算」的标注，<b>不静默修正</b>——
     * 需求 UC-001 扩展流程要求用户可见该修正。</p>
     *
     * @param jobLabor    作业人工，可为 {@code null}（按 0 参与求和）
     * @param jobMaterial 作业材料，可为 {@code null}
     * @param jobMachine  作业机械，可为 {@code null}
     * @param jobTotal    作业合计原文，可为 {@code null}
     * @return 合计校验结果，永不为 {@code null}
     */
    public TotalOutcome verifyTotal(BigDecimal jobLabor, BigDecimal jobMaterial,
                                    BigDecimal jobMachine, BigDecimal jobTotal) {
        BigDecimal sum = zeroIfNull(jobLabor)
                .add(zeroIfNull(jobMaterial))
                .add(zeroIfNull(jobMachine));
        if (jobTotal == null) {
            // 合计缺失时按分项之和补出，同样标注为「不一致」以提示上游数据问题
            return new TotalOutcome(sum, true);
        }
        BigDecimal difference = jobTotal.subtract(sum).abs();
        if (difference.compareTo(new BigDecimal("0.01")) > 0) {
            return new TotalOutcome(sum, true);
        }
        return new TotalOutcome(jobTotal, false);
    }

    /**
     * 把 {@code null} 视为 0 参与求和（仅用于合计一致性校验，<b>不</b>用于差异计算）。
     *
     * @param value 原值，可为 {@code null}
     * @return 非空值
     */
    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 单维度差异计算结果（值 + 不可计算成因）。
     *
     * <p><b>不可变</b>：构造后不再变更。</p>
     *
     * @author 开发工程师
     */
    public static final class DiffOutcome {

        /** 差异百分比；不可计算时为 {@code null}。 */
        private final BigDecimal value;

        /** 不可计算成因；可计算时为 {@code null}。 */
        private final String issue;

        /**
         * 构造结果。
         *
         * @param value 差异百分比，可为 {@code null}
         * @param issue 不可计算成因，可为 {@code null}
         */
        private DiffOutcome(BigDecimal value, String issue) {
            this.value = value;
            this.issue = issue;
        }

        /**
         * 构造「可计算」结果。
         *
         * @param value 差异百分比，非空
         * @return 结果对象
         */
        static DiffOutcome computable(BigDecimal value) {
            return new DiffOutcome(value, null);
        }

        /**
         * 构造「不可计算」结果。
         *
         * @param issue 成因文案，非空
         * @return 结果对象
         */
        static DiffOutcome notComputable(String issue) {
            return new DiffOutcome(null, issue);
        }

        /**
         * 返回差异百分比。
         *
         * @return 差异百分比；不可计算时为 {@code null}
         */
        public BigDecimal getValue() {
            return value;
        }

        /**
         * 返回不可计算成因。
         *
         * @return 成因文案；可计算时为 {@code null}
         */
        public String getIssue() {
            return issue;
        }

        /**
         * 返回是否可计算。
         *
         * @return {@code true} 表示已算出百分比
         */
        public boolean isComputable() {
            return value != null;
        }
    }

    /**
     * 作业合计一致性校验结果。
     *
     * <p><b>不可变</b>：构造后不再变更。</p>
     *
     * @author 开发工程师
     */
    public static final class TotalOutcome {

        /** 采用后的合计值（一致时为原值，不一致时为分项之和）。 */
        private final BigDecimal total;

        /** 是否发生过「按分项重算」。 */
        private final boolean recalculated;

        /**
         * 构造结果。
         *
         * @param total        合计值，非空
         * @param recalculated 是否按分项重算
         */
        TotalOutcome(BigDecimal total, boolean recalculated) {
            this.total = total;
            this.recalculated = recalculated;
        }

        /**
         * 返回采用后的合计值。
         *
         * @return 合计值
         */
        public BigDecimal getTotal() {
            return total;
        }

        /**
         * 返回是否按分项重算过。
         *
         * @return {@code true} 表示合计与分项不一致并已重算
         */
        public boolean isRecalculated() {
            return recalculated;
        }
    }
}
