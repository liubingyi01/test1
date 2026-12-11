package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.biz.material.model.SwMaterialItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 设备成本汇总策略（设计 05 §7.1 {@code DeviceCostStrategy} / §7.2 步骤 9 第 3 条）。
 *
 * <p><b>作用</b>：取 04 模块的 {@code t_sw_material_item}，按「匹配到的库名称」
 * （{@code matched_name}，未匹配时退回材料名称）把装置性材料的
 * {@code total_price}（工程侧）与 {@code std_total_price}（标准侧）分组累加。</p>
 *
 * <p><b>「材料匹配未完成」的处置（需求 UC-003 异常处理 / 验收标准 3）</b>：
 * 该工程没有任何已匹配材料（全部 {@code UNMATCHED}）时，仍产出<b>一行</b>
 * 金额全为 {@code null} 的汇总，并标注 {@code data_issue='材料匹配未完成'}——
 * 置 {@code null} 而非 0，是为了让前端能区分「未执行匹配」与「匹配了但没有价差」，
 * 与设计 §7.2 步骤 9「该工程行置空 + data_issue='材料匹配未完成'」逐字一致。
 * 部分匹配时对<b>已匹配部分</b>照常汇总，并在标注中记明未匹配条数。</p>
 *
 * <p><b>为什么按 {@code matched_name} 而不是材料编码分组</b>：04 的材料明细来自
 * 造价文件的材料行，同一材料在全库可能命中同一条价格库记录；
 * 按「匹配到的库名称」分组等价于按标准侧对象分组，才能让
 * {@code engineer_total} 与 {@code standard_total} 可比（同物同名）。</p>
 *
 * @author 开发工程师
 */
@Component
public class DeviceCostStrategy extends AbstractCostSummaryStrategy {

    /** 标注：材料匹配未完成（逐字对齐设计 §7.2 与需求 UC-003 扩展流程）。 */
    public static final String ISSUE_MATERIAL_UNMATCHED = "材料匹配未完成";

    /** 匹配状态：已匹配（字典 {@code SW_MATERIAL_MATCH_STATUS}）。 */
    private static final String MATCH_STATUS_MATCHED = "MATCHED";

    /**
     * 返回汇总维度编码。
     *
     * @return {@code DEVICE}（字典 {@code SW_COST_SUMMARY_TYPE}）
     */
    @Override
    public String getSummaryType() {
        return "DEVICE";
    }

    /**
     * 按材料分组汇总设备成本。
     *
     * <p><b>边界</b>：工程缺失时返回空列表；无材料明细或全部未匹配时返回一行
     * 金额留空的标注行。</p>
     *
     * @param context 汇总上下文（含 04 的材料明细只读快照），非空
     * @return 设备成本汇总行列表，非 {@code null}
     */
    @Override
    public List<SwCompareSummary> summarize(CostSummaryContext context) {
        List<SwCompareSummary> rows = new ArrayList<SwCompareSummary>();
        if (context.getProjectId() == null) {
            return rows;
        }

        // 按「材料归并键」分组：已匹配用 matchedName，未匹配用 materialName（后者标准侧为 null）
        Map<String, Group> groups = new LinkedHashMap<String, Group>();
        for (SwMaterialItem item : context.getMaterialItems()) {
            String key = MATCH_STATUS_MATCHED.equals(item.getMatchStatus())
                    ? item.getMatchedName() : item.getMaterialName();
            if (key == null || key.trim().isEmpty()) {
                key = "未命名材料";
            }
            Group group = groups.get(key);
            if (group == null) {
                group = new Group(key);
                groups.put(key, group);
            }
            group.add(item);
        }

        for (Group group : groups.values()) {
            SwCompareSummary row = newRow(context, group.key, group.key, Integer.valueOf(group.count));
            applyAmounts(row, group.engineerTotal, group.standardTotal);
            if (group.matchedCount == 0) {
                // 需求 UC-003：材料匹配未完成 → 该行金额置空 + 标注
                row.setEngineerTotal(null);
                row.setStandardTotal(null);
                row.setCostDiff(null);
                row.setDiffPct(null);
                row.setDataIssue(ISSUE_MATERIAL_UNMATCHED);
            } else if (group.matchedCount < group.count) {
                row.setDataIssue(ISSUE_MATERIAL_UNMATCHED + "（" + (group.count - group.matchedCount) + " 条未匹配）");
            }
            rows.add(row);
        }

        if (rows.isEmpty()) {
            // 无任何材料明细：仍给出一行标注，避免汇总页「设备成本」维度完全空白而无解释
            SwCompareSummary row = newRow(context, context.getProjectId(), context.getProjectName(),
                    Integer.valueOf(0));
            row.setDataIssue(ISSUE_MATERIAL_UNMATCHED);
            rows.add(row);
        }
        return rows;
    }

    /**
     * 同一材料归并键下的累加器。
     *
     * <p><b>可变</b>：仅在 {@link #summarize} 的单次调用内使用，不跨线程共享。</p>
     *
     * @author 开发工程师
     */
    private static final class Group {

        /** 归并键（匹配到的库名称 / 材料名称）。 */
        private final String key;

        /** 归入本组的材料明细条数。 */
        private int count;

        /** 其中已匹配的条数。 */
        private int matchedCount;

        /** 工程侧合价累加。 */
        private BigDecimal engineerTotal;

        /** 标准侧合价累加。 */
        private BigDecimal standardTotal;

        /**
         * 构造分组。
         *
         * @param key 归并键，非空
         */
        private Group(String key) {
            this.key = key;
        }

        /**
         * 累加一条材料明细。
         *
         * <p><b>边界</b>：{@code totalPrice} / {@code stdTotalPrice} 为 {@code null} 时不参与累加
         * （04 的「未匹配不估价」语义），避免把缺失当成 0。</p>
         *
         * @param item 材料明细，非空
         */
        private void add(SwMaterialItem item) {
            count++;
            if (item.getTotalPrice() != null) {
                engineerTotal = engineerTotal == null ? item.getTotalPrice()
                        : engineerTotal.add(item.getTotalPrice());
            }
            if (MATCH_STATUS_MATCHED.equals(item.getMatchStatus())) {
                matchedCount++;
            }
            if (item.getStdTotalPrice() != null) {
                standardTotal = standardTotal == null ? item.getStdTotalPrice()
                        : standardTotal.add(item.getStdTotalPrice());
            }
        }
    }
}
