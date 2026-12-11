package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.compare.model.SwCompareSummary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 作业成本汇总策略（设计 05 §7.1 {@code JobCostStrategy} / §7.2 步骤 9 第 1 条）。
 *
 * <p><b>作用</b>：实现 BR-008「作业成本汇总」——按工程对<b>已匹配作业</b>的
 * 人工 / 材料 / 机械 / 合计四维度消耗量求和，每个作业条目产出一行汇总。</p>
 *
 * <p><b>为什么只统计已匹配作业</b>：对比明细表本身只含已匹配作业
 * （{@code t_sw_job_match.match_status = MATCHED} 的行才会被 {@code run} 取用），
 * 故本策略天然满足「未匹配作业不计入」。{@code item_count} 记录该对象参与汇集的条目数，
 * 供汇总页脚注展示「被排除的条数」时与明细行数对账。</p>
 *
 * <p><b>工程侧与标准侧的取数口径</b>：工程侧取 {@code job_*} 四维、标准侧取
 * {@code quota_*} 四维——两侧同源于 {@code t_sw_job_match} 的冗余四维基准与
 * {@code t_sw_quota_item} 的定额数值（设计 §3.3 性能与容量①），
 * 故本策略<b>不再回查上游表</b>，避免 N+1。</p>
 *
 * @author 开发工程师
 */
@Component
public class JobCostStrategy extends AbstractCostSummaryStrategy {

    /**
     * 返回汇总维度编码。
     *
     * @return {@code JOB}（字典 {@code SW_COST_SUMMARY_TYPE}）
     */
    @Override
    public String getSummaryType() {
        return "JOB";
    }

    /**
     * 逐作业条目产出作业成本汇总行。
     *
     * <p><b>入参语义</b>：{@code context.getDetails()} 为本次重算产出的对比明细内存快照，
     * 一行一条已匹配作业。</p>
     *
     * <p><b>返回语义</b>：无明细时返回空列表；每个作业条目一行，
     * {@code object_key} 用 {@code job_match_id}（回溯匹配结果），
     * {@code object_name} 用 {@code job_name}（作业条目名称）。</p>
     *
     * @param context 汇总上下文，非空
     * @return 作业成本汇总行列表，非 {@code null}
     */
    @Override
    public List<SwCompareSummary> summarize(CostSummaryContext context) {
        List<SwCompareSummary> rows = new ArrayList<SwCompareSummary>();
        for (SwCompareDetail detail : context.getDetails()) {
            SwCompareSummary row = newRow(context, detail.getJobMatchId(), detail.getJobName(), Integer.valueOf(1));
            BigDecimal engineerTotal = jobTotalOf(detail);
            BigDecimal standardTotal = quotaTotalOf(detail);
            // 两侧都缺失时仍产出该行（金额留空），保证「四类汇总均有输出」的完整性（需求 §6.2 校验规则）
            applyAmounts(row, engineerTotal, standardTotal);
            if (engineerTotal == null && standardTotal == null) {
                row.setDataIssue("作业与定额数值均缺失");
            } else if (standardTotal == null) {
                row.setDataIssue("定额数据缺失");
            }
            rows.add(row);
        }
        return rows;
    }
}
