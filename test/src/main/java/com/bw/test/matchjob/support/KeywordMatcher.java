package com.bw.test.matchjob.support;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 关键字匹配器：实现 BR-005 最长关键字模糊匹配与 BR-006 工作量取数（设计 03 §7.1 / §7.2）。
 *
 * <p><b>作用</b>：把一条技术实施方案工作量条目（{@code workItem} 文本）与
 * {@link StandardJobProvider#findByKeyword} 返回的候选，收敛为唯一匹配结论。
 * 本类<b>不访问数据库</b>，是纯函数式判定，便于单测覆盖全部取舍分支。</p>
 *
 * <h3>BR-005 最长关键字匹配</h3>
 * <p>多个关键字同时命中时<b>取最长者</b>：关键字越长语义越具体，误匹配概率越低
 * （「更换隔离开关」优先于「隔离开关」）。长度相同时按 {@code priority} 升序取最前
 * （设计 §4.2 {@code priority}「同长度排序号」）。</p>
 *
 * <h3>BR-006 工作量取数</h3>
 * <p>命中后绑定作业条目；若来源的 {@code workQty} / {@code workUnit} 缺失，
 * <b>仍判已匹配</b>但标注「工作量缺失」（需求 UC-002 扩展流程），
 * <b>不</b>因工作量缺失而判未匹配——匹配的是「做什么」，工作量是「做多少」，两者独立。</p>
 *
 * <p><b>关键边界</b>：{@code workItem} 为空时判「关键字无命中」还是「格式异常」？
 * 按设计 §5.2.4 的原因枚举，UC-002 侧只有「关键字无命中」，故空文本也归入该原因，
 * 但额外用 {@code dataIssue} 标注「工作量缺失」以保留信息量。</p>
 *
 * <p><b>线程安全</b>：无状态，可被并发复用。</p>
 *
 * @author 开发工程师
 */
@Component
public class KeywordMatcher {

    /** 未匹配原因：关键字无命中（逐字对齐设计 §5.2.4 需求文案）。 */
    public static final String REASON_NO_KEYWORD = "关键字无命中";

    /** 数据标注：工作量缺失（需求 UC-002 扩展流程）。 */
    public static final String ISSUE_QTY_MISSING = "工作量缺失";

    /** 数据标注：存在多条候选（多个条目命中同一最长关键字）。 */
    public static final String ISSUE_MULTI_CANDIDATE = "存在多条候选";

    /**
     * 对一条工作量条目执行 BR-005 最长关键字匹配 + BR-006 工作量判定。
     *
     * <p><b>入参语义</b>：{@code workItem} 为工作事项文本（可能为空）；
     * {@code workQty} 为工作量数值（可为 {@code null}）；{@code workUnit} 为单位（可为 {@code null}）；
     * {@code candidates} 为 provider 按关键字命中的条目（已按长度降序 + priority 升序排列，
     * 见 {@code LocalRefTableProvider#findByKeyword}）。</p>
     *
     * <p><b>出参语义</b>：返回的 {@link KeywordMatchResult} 一定非 {@code null}；</p>
     * <ul>
     *   <li>无候选 → {@code matched=false}，原因是「关键字无命中」；</li>
     *   <li>有候选 → {@code matched=true}，{@code selected} 取<b>第一个</b>候选
     *       （provider 已按最长关键字排好序，首个即 BR-005 的最长解）；</li>
     *   <li>{@code candidateCount > 1} 时记候选数与 ID 串并标注「存在多条候选」；</li>
     *   <li>{@code workQty} 或 {@code workUnit} 任一为空 → 标注「工作量缺失」，<b>不影响</b>匹配状态。</li>
     * </ul>
     *
     * @param workItem   工作事项文本，可为 {@code null}
     * @param workQty    工作量数值，可为 {@code null}
     * @param workUnit   工作量单位，可为 {@code null}
     * @param candidates 关键字命中的候选列表（须已按最长关键字排序），可为 {@code null}
     * @return 匹配结论，非 {@code null}
     */
    public KeywordMatchResult match(String workItem, java.math.BigDecimal workQty,
                                    String workUnit, List<StdJob> candidates) {
        if (isBlank(workItem)) {
            // 空事项无从匹配：归入「关键字无命中」并标注工作量缺失，保留信息量
            KeywordMatchResult result = KeywordMatchResult.unmatched(REASON_NO_KEYWORD);
            result.setDataIssue(ISSUE_QTY_MISSING);
            return result;
        }
        if (candidates == null || candidates.isEmpty()) {
            KeywordMatchResult result = KeywordMatchResult.unmatched(REASON_NO_KEYWORD);
            if (isQtyMissing(workQty, workUnit)) {
                result.setDataIssue(ISSUE_QTY_MISSING);
            }
            return result;
        }

        int candidateCount = candidates.size();
        StdJob selected = selectLongest(candidates);

        KeywordMatchResult result = KeywordMatchResult.matched(selected);
        result.setCandidateCount(candidateCount);
        result.setCandidateIds(buildCandidateIds(candidates));

        // 数据标注按优先级合并：多候选优先展示（它解释「为什么选中这条」），
        // 其次才是工作量缺失（那是数据质量问题，不改变匹配结论）
        List<String> issues = new ArrayList<String>();
        if (candidateCount > 1) {
            issues.add(ISSUE_MULTI_CANDIDATE);
        }
        if (isQtyMissing(workQty, workUnit)) {
            issues.add(ISSUE_QTY_MISSING);
        }
        if (!issues.isEmpty()) {
            StringBuilder builder = new StringBuilder();
            for (String issue : issues) {
                if (builder.length() > 0) {
                    builder.append('；');
                }
                builder.append(issue);
            }
            result.setDataIssue(builder.toString());
        }
        return result;
    }

    /**
     * 按 BR-005 从候选中选出最长关键字命中的条目。
     *
     * <p><b>实现</b>：provider 返回的列表已按「关键字长度降序 → priority 升序 → 字典序」排好，
     * 因此首个元素即最长解；此处再做一次显式比较是为了在候选来自其它 provider 实现
     * （未排序）时仍能保证 BR-005 语义——{@link StdJob#getPriority()} 承载命中关键字的排序号。</p>
     *
     * @param candidates 候选列表，非空
     * @return 选中的条目，非 {@code null}
     */
    private StdJob selectLongest(List<StdJob> candidates) {
        StdJob selected = candidates.get(0);
        if (candidates.size() == 1) {
            return selected;
        }
        // 同长度时取 priority 更小者；priority 为 null 视为最大（排最后）
        int selectedPriority = priorityOf(selected);
        for (int i = 1; i < candidates.size(); i++) {
            StdJob candidate = candidates.get(i);
            if (priorityOf(candidate) < selectedPriority) {
                selected = candidate;
                selectedPriority = priorityOf(selected);
            }
        }
        return selected;
    }

    /**
     * 取条目的关键字排序号，{@code null} 归一为 {@link Integer#MAX_VALUE}。
     *
     * @param job 条目，非空
     * @return 排序号
     */
    private int priorityOf(StdJob job) {
        Integer priority = job.getPriority();
        return priority == null ? Integer.MAX_VALUE : priority.intValue();
    }

    /**
     * 拼接候选 ID 列表（逗号分隔），超长时只保留完整 ID（设计 §12.1 风险 6）。
     *
     * @param candidates 候选列表，非空
     * @return 逗号分隔的候选 ID 串；全部 ID 缺失时返回 {@code null}
     */
    private String buildCandidateIds(List<StdJob> candidates) {
        StringBuilder builder = new StringBuilder();
        for (StdJob candidate : candidates) {
            if (candidate.getId() == null) {
                continue;
            }
            int extra = candidate.getId().length() + (builder.length() == 0 ? 0 : 1);
            if (builder.length() + extra > MAX_CANDIDATE_IDS_LENGTH) {
                break;
            }
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(candidate.getId());
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    /**
     * 判定工作量是否缺失（数量与单位任一为空即视为缺失，BR-006 / 需求 UC-002）。
     *
     * @param workQty  工作量数值，可为 {@code null}
     * @param workUnit 工作量单位，可为 {@code null}
     * @return {@code true} 表示缺失
     */
    private boolean isQtyMissing(java.math.BigDecimal workQty, String workUnit) {
        return workQty == null || isBlank(workUnit);
    }

    /**
     * 判定文本为空白。
     *
     * @param text 文本，可为 {@code null}
     * @return {@code true} 表示 {@code null} 或全空白
     */
    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    /** {@code candidate_ids} 列长度上限（{@code VARCHAR(1000)}）。 */
    static final int MAX_CANDIDATE_IDS_LENGTH = 1000;

    /**
     * 单条工作量条目的匹配结论（值对象，供 AppService 直接转成 {@code SwJobMatch}）。
     */
    public static final class KeywordMatchResult {

        /** 是否匹配成功。 */
        private boolean matched;

        /** 选中的作业条目；未匹配时为 {@code null}。 */
        private StdJob selected;

        /** 未匹配原因；已匹配时为 {@code null}。 */
        private String unmatchReason;

        /** 候选条数（取舍前）。 */
        private int candidateCount;

        /** 候选 ID 串（逗号分隔，可能截断）。 */
        private String candidateIds;

        /** 数据标注（多候选 / 工作量缺失）。 */
        private String dataIssue;

        /**
         * 构造匹配成功结论。
         *
         * @param selected 选中的条目，非空
         * @return 结论对象
         */
        static KeywordMatchResult matched(StdJob selected) {
            KeywordMatchResult result = new KeywordMatchResult();
            result.matched = true;
            result.selected = selected;
            result.candidateCount = 1;
            return result;
        }

        /**
         * 构造未匹配结论。
         *
         * @param reason 未匹配原因，非空
         * @return 结论对象
         */
        static KeywordMatchResult unmatched(String reason) {
            KeywordMatchResult result = new KeywordMatchResult();
            result.matched = false;
            result.unmatchReason = reason;
            result.candidateCount = 0;
            return result;
        }

        public boolean isMatched() {
            return matched;
        }

        public StdJob getSelected() {
            return selected;
        }

        public String getUnmatchReason() {
            return unmatchReason;
        }

        public int getCandidateCount() {
            return candidateCount;
        }

        void setCandidateCount(int candidateCount) {
            this.candidateCount = candidateCount;
        }

        public String getCandidateIds() {
            return candidateIds;
        }

        void setCandidateIds(String candidateIds) {
            this.candidateIds = candidateIds;
        }

        public String getDataIssue() {
            return dataIssue;
        }

        void setDataIssue(String dataIssue) {
            this.dataIssue = dataIssue;
        }
    }
}
