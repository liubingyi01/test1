package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.compare.model.SwCompareSummary;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * 成本汇总策略的公共骨架（金额标度、差额占比口径、审计字段填充）。
 *
 * <p><b>作用</b>：四个具体策略共用同一套金额取舍与差额占比口径，
 * 避免各自实现导致「同一次对比里四类汇总的小数位不一致」。
 * 抽取到这里还有一个目的：{@code diff_pct} 的分母口径（工程侧为 0 时留空）
 * 只写一遍，减少 BR-010 被逐个实现误读的机会。</p>
 *
 * <p><b>金额标度</b>：设计 §4.1 把 {@code engineer_total} / {@code standard_total} /
 * {@code cost_diff} 定义为 {@code DECIMAL(18,2)}，故入库前按 2 位小数
 * {@code HALF_UP} 收敛；{@code diff_pct} 为 {@code DECIMAL(10,4)}，按 4 位小数。</p>
 *
 * @author 开发工程师
 */
public abstract class AbstractCostSummaryStrategy implements CostSummaryStrategy {

    /** 金额标度：对齐 {@code DECIMAL(18,2)}。 */
    protected static final int AMOUNT_SCALE = 2;

    /** 百分比标度：对齐 {@code DECIMAL(10,4)}。 */
    protected static final int PERCENT_SCALE = 4;

    /** 百分比换算基数。 */
    protected static final BigDecimal HUNDRED = new BigDecimal("100");

    /**
     * 创建一行空白汇总（已设好工程 ID 与汇总维度），供子类填充金额。
     *
     * <p><b>为什么要统一在这里 new</b>：主键生成、{@code summary_type} 赋值
     * 与审计字段是四类汇总的共同步骤，集中一处可避免漏设
     * {@code summary_type} 导致下游按维度筛选时丢行。</p>
     *
     * @param context     汇总上下文，非空
     * @param objectKey   对象标识，可为 {@code null}
     * @param objectName  对象名称，可为 {@code null}
     * @param itemCount   参与条目数，可为 {@code null}
     * @return 已填充公共字段的汇总行
     */
    protected SwCompareSummary newRow(CostSummaryContext context, String objectKey,
                                      String objectName, Integer itemCount) {
        SwCompareSummary row = new SwCompareSummary();
        row.setId(UUID.randomUUID().toString().replace("-", ""));
        row.setProjectId(context.getProjectId());
        row.setSummaryType(getSummaryType());
        row.setObjectKey(truncate(objectKey, 200));
        row.setObjectName(truncate(objectName, 500));
        row.setItemCount(itemCount);
        return row;
    }

    /**
     * 按统一口径填充「工程侧 / 标准侧 / 差额 / 差额占比」四项金额。
     *
     * <p><b>差额口径</b>：{@code cost_diff = engineer_total - standard_total}
     * （需求 UC-003 列表字段「差额」原文）。任一侧为 {@code null} 时差额同样置
     * {@code null}——不完整的数据不给差额，避免把「缺失」误读成「无差异」。</p>
     *
     * <p><b>差额占比口径</b>：{@code diff_pct = cost_diff / engineer_total × 100}；
     * 工程侧为 0 或 {@code null} 时<b>留空</b>（需求 UC-003「工程侧为 0 时留空」），
     * 不退化为 0、不抛除零异常。</p>
     *
     * @param row           汇总行，非空
     * @param engineerTotal 工程侧合计，可为 {@code null}
     * @param standardTotal 标准侧合计，可为 {@code null}
     */
    protected void applyAmounts(SwCompareSummary row, BigDecimal engineerTotal, BigDecimal standardTotal) {
        BigDecimal engineer = scaleAmount(engineerTotal);
        BigDecimal standard = scaleAmount(standardTotal);
        row.setEngineerTotal(engineer);
        row.setStandardTotal(standard);
        if (engineer == null || standard == null) {
            row.setCostDiff(null);
            row.setDiffPct(null);
            return;
        }
        BigDecimal diff = scaleAmount(engineer.subtract(standard));
        row.setCostDiff(diff);
        if (engineer.compareTo(BigDecimal.ZERO) == 0) {
            row.setDiffPct(null);
            return;
        }
        row.setDiffPct(diff.multiply(HUNDRED).divide(engineer, PERCENT_SCALE, RoundingMode.HALF_UP));
    }

    /**
     * 按 2 位小数收敛金额；入参为空时原样返回 {@code null}。
     *
     * @param value 原金额，可为 {@code null}
     * @return 收敛后的金额
     */
    protected BigDecimal scaleAmount(BigDecimal value) {
        return value == null ? null : value.setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * 从对比明细上取作业侧四维之和（{@code job_total} 优先，缺失时按分项之和兜底）。
     *
     * <p><b>为什么用 {@code job_total} 优先</b>：{@code DiffCalculator} 已在计算阶段
     * 把「合计与分项不一致」的行按分项重算并写回 {@code job_total}，
     * 因此该字段已是权威值；仅当它缺失时才退回分项求和。</p>
     *
     * @param detail 对比明细行，非空
     * @return 作业侧合计；四维全缺失时返回 {@code null}
     */
    protected BigDecimal jobTotalOf(SwCompareDetail detail) {
        if (detail.getJobTotal() != null) {
            return detail.getJobTotal();
        }
        return sumOrNull(detail.getJobLabor(), detail.getJobMaterial(), detail.getJobMachine());
    }

    /**
     * 从对比明细上取定额侧四维之和（{@code quota_total} 优先，缺失时按分项之和兜底）。
     *
     * @param detail 对比明细行，非空
     * @return 定额侧合计；四维全缺失时返回 {@code null}
     */
    protected BigDecimal quotaTotalOf(SwCompareDetail detail) {
        if (detail.getQuotaTotal() != null) {
            return detail.getQuotaTotal();
        }
        return sumOrNull(detail.getQuotaLabor(), detail.getQuotaMaterial(), detail.getQuotaMachine());
    }

    /**
     * 对若干金额求和；全为 {@code null} 时返回 {@code null}（保持「缺失 ≠ 0」语义）。
     *
     * @param values 金额列表，可含 {@code null}
     * @return 求和结果；全为 {@code null} 时返回 {@code null}
     */
    protected BigDecimal sumOrNull(BigDecimal... values) {
        BigDecimal sum = null;
        for (BigDecimal value : values) {
            if (value == null) {
                continue;
            }
            sum = sum == null ? value : sum.add(value);
        }
        return sum;
    }

    /**
     * 把文本截断到列宽上限；入参为空时原样返回 {@code null}。
     *
     * @param text  原文，可为 {@code null}
     * @param limit 列宽上限
     * @return 截断后的文本
     */
    protected String truncate(String text, int limit) {
        if (text == null) {
            return null;
        }
        return text.length() <= limit ? text : text.substring(0, limit);
    }
}
