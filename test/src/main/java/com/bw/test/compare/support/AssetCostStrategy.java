package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.compare.model.SwCompareSummary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 资产成本汇总策略（设计 05 §7.1 {@code AssetCostStrategy} / §7.2 步骤 9 第 4 条）。
 *
 * <p><b>作用</b>：按资产分类维度累加作业成本（BR-009）。</p>
 *
 * <p><b>分类来源的能力边界（设计 §12.2 第 2 项 / 需求 §10 第 3 项）</b>：
 * 当前 {@code t_sw_job_match} 与 {@code t_sw_compare_detail} <b>均无资产分类字段</b>；
 * 需求已假设「工程已有分类字段、无分类归入未分类」。故本期<b>统一归入「未分类」</b>
 * 并标注 {@code data_issue='未分类'}，产出<b>一行</b>汇总。</p>
 *
 * <p><b>为什么不擅自加分类字段</b>：资产分类的来源与层级是需求未定义的待确认项
 * （§10 第 3 项），自行发明字段会让下游 06 的导出口径无处对齐；
 * 按设计 §12.2 的既定假设落到「未分类」是唯一可核对的实现。
 * 后续补齐分类字段时，本策略改为按字段分组即可，{@link CostSummaryStrategy} 契约不变。</p>
 *
 * @author 开发工程师
 */
@Component
public class AssetCostStrategy extends AbstractCostSummaryStrategy {

    /** 标注：未分类（逐字对齐设计 §7.2 与需求 §10 第 3 项假设）。 */
    public static final String ISSUE_UNCLASSIFIED = "未分类";

    /** 未分类时的对象标识。 */
    public static final String UNCLASSIFIED_KEY = "UNCLASSIFIED";

    /** 未分类时的展示名称。 */
    public static final String UNCLASSIFIED_NAME = "未分类";

    /**
     * 返回汇总维度编码。
     *
     * @return {@code ASSET}（字典 {@code SW_COST_SUMMARY_TYPE}）
     */
    @Override
    public String getSummaryType() {
        return "ASSET";
    }

    /**
     * 累加全部对比明细的作业成本，归入「未分类」一行。
     *
     * <p><b>边界</b>：无明细或工程缺失时返回空列表，不产出金额为 0 的空行
     * （0 值行无法与「真实无差异」区分）。</p>
     *
     * @param context 汇总上下文，非空
     * @return 资产成本汇总行列表（至多一行），非 {@code null}
     */
    @Override
    public List<SwCompareSummary> summarize(CostSummaryContext context) {
        List<SwCompareSummary> rows = new ArrayList<SwCompareSummary>();
        if (context.getProjectId() == null || context.getDetails().isEmpty()) {
            return rows;
        }

        BigDecimal engineerTotal = null;
        BigDecimal standardTotal = null;
        int itemCount = 0;
        for (SwCompareDetail detail : context.getDetails()) {
            BigDecimal jobTotal = jobTotalOf(detail);
            BigDecimal quotaTotal = quotaTotalOf(detail);
            if (jobTotal != null) {
                engineerTotal = engineerTotal == null ? jobTotal : engineerTotal.add(jobTotal);
            }
            if (quotaTotal != null) {
                standardTotal = standardTotal == null ? quotaTotal : standardTotal.add(quotaTotal);
            }
            itemCount++;
        }

        SwCompareSummary row = newRow(context, UNCLASSIFIED_KEY, UNCLASSIFIED_NAME, Integer.valueOf(itemCount));
        applyAmounts(row, engineerTotal, standardTotal);
        // 需求 §10 第 3 项的既定假设：无分类字段时归入「未分类」，标注以便后续补字段后重新汇总
        row.setDataIssue(ISSUE_UNCLASSIFIED);
        rows.add(row);
        return rows;
    }
}
