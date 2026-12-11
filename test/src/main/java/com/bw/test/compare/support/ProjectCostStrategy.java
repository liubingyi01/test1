package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.compare.model.SwCompareSummary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 项目成本汇总策略（设计 05 §7.1 {@code ProjectCostStrategy} / §7.2 步骤 9 第 2 条）。
 *
 * <p><b>作用</b>：按项目层级累加作业成本，产出一行项目成本汇总。</p>
 *
 * <p><b>层级推导的既定口径（设计 §12.2 能力边界第 3 项 / 需求 §10 第 4 项）</b>：
 * 本期<b>不</b>从文件夹结构推导上级项目——需求已假设「多文件导入的中间层级文件夹推定项目、
 * 单文件导入时工程自身即一级项目」，而当前 {@code t_sw_project} 无上级项目字段。
 * 故本策略<b>以工程自身作为一级项目</b>汇总一行，并标注 {@code data_issue='按工程汇总'}，
 * 与设计 §7.2 步骤 9 原文「无上级项目时以工程自身作为一级项目，
 * {@code data_issue='按工程汇总'}」逐字一致。</p>
 *
 * <p><b>为什么只产出一行</b>：BR-010 要求四类「并列」而非「同样多行」——
 * 项目成本的载体是项目节点，本期项目层级不存在，故只有工程自身一个节点。
 * 若后续补齐上级项目字段，本策略改为按节点分组即可，调用方不变。</p>
 *
 * @author 开发工程师
 */
@Component
public class ProjectCostStrategy extends AbstractCostSummaryStrategy {

    /** 标注：按工程汇总（无上级项目层级，逐字对齐设计 §7.2 与需求 UC-003 扩展流程）。 */
    public static final String ISSUE_BY_PROJECT = "按工程汇总";

    /**
     * 返回汇总维度编码。
     *
     * @return {@code PROJECT}（字典 {@code SW_COST_SUMMARY_TYPE}）
     */
    @Override
    public String getSummaryType() {
        return "PROJECT";
    }

    /**
     * 以工程自身作为一级项目，累加全部对比明细的作业成本。
     *
     * <p><b>边界</b>：无明细时返回空列表（不产出金额为 0 的空行，
     * 避免汇总页出现无法解释的 0 值行）；工程缺失时同样返回空列表。</p>
     *
     * @param context 汇总上下文，非空
     * @return 项目成本汇总行列表（至多一行），非 {@code null}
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

        SwCompareSummary row = newRow(context, context.getProjectId(), context.getProjectName(),
                Integer.valueOf(itemCount));
        applyAmounts(row, engineerTotal, standardTotal);
        // 需求 UC-003 扩展流程「工程层级不存在上级项目」→ 明确标注，提示读者这是降级口径而非真实层级
        row.setDataIssue(ISSUE_BY_PROJECT);
        rows.add(row);
        return rows;
    }
}
