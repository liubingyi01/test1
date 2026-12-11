package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareSummary;

import java.util.List;

/**
 * 成本汇总策略扩展点（设计 05 §3.3「已预留的扩展点」/ §7.1 {@code CostSummaryStrategy}）。
 *
 * <p><b>作用</b>：把「四类成本怎么汇总」各自封装为一个实现，实现 BR-010
 * 「四类并列输出、不得只输出一个总数」。新增汇总维度时<b>只需新增实现</b>，
 * 编排方 {@code SwCompareAppService} 遍历注入的 {@code List<CostSummaryStrategy>}
 * 即可，无需改动调用点。</p>
 *
 * <p><b>四个实现在语义上互不引用</b>（设计 §12.1 风险 3 的缓解措施）：
 * 作业成本按作业条目汇总、项目成本按项目层级、设备成本取 04 的材料匹配结果、
 * 资产成本按资产分类；{@code object_key} 各用各的编码域，避免重复计算。</p>
 *
 * <p><b>契约（所有实现必须遵守）</b>：</p>
 * <ol>
 *   <li>无数据时返回空列表，<b>不返回 {@code null}</b>；</li>
 *   <li>「金额不可得」用 {@code null} 承载并写 {@code data_issue} 说明，
 *       <b>不得写 0</b>（与 BR-004 同一原则）；</li>
 *   <li>{@code diff_pct} 在工程侧合计为 0 时置 {@code null}（需求 UC-003「留空」）；</li>
 *   <li>实现必须无副作用，不写库——落库由编排方统一执行。</li>
 * </ol>
 *
 * @author 开发工程师
 */
public interface CostSummaryStrategy {

    /**
     * 返回本策略对应的汇总维度编码（字典 {@code SW_COST_SUMMARY_TYPE}）。
     *
     * <p><b>用途</b>：编排方据此在日志与回执中区分四类汇总；同时作为
     * {@code t_sw_compare_summary.summary_type} 的取值来源。</p>
     *
     * @return 汇总维度编码，非空
     */
    String getSummaryType();

    /**
     * 计算该工程在本汇总维度下的全部汇总行。
     *
     * @param context 汇总上下文（工程 ID、对比明细、材料明细等只读取数入口），非空
     * @return 汇总行列表；无数据时返回空列表（非 {@code null}）
     */
    List<SwCompareSummary> summarize(CostSummaryContext context);
}
