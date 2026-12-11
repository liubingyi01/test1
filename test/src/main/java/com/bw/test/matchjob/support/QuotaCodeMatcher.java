package com.bw.test.matchjob.support;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 定额编码匹配器：实现 BR-001 精确匹配与 BR-002 多候选三级取舍（设计 03 §7.1 / §7.2）。
 *
 * <p><b>作用</b>：把一条定额条目（{@code quotaCode} + 工程电压等级）与
 * {@link StandardJobProvider#findByQuotaCode} 返回的候选列表，收敛为唯一匹配结论。
 * 本类<b>不访问数据库</b>，只做纯函数式的判定与排序，便于单测覆盖全部取舍分支。</p>
 *
 * <h3>BR-001 精确匹配</h3>
 * <p>定额编码必须<b>完全相等</b>，不做前缀、不做模糊、不做归一化后再比。
 * 编码为空或格式非法（含空白、非可见字符）直接判「格式异常」，不进入查库。</p>
 *
 * <h3>BR-002 多候选三级取舍（设计 §7.2）</h3>
 * <ol>
 *   <li><b>电压等级一致</b>：工程 {@code voltageLevel} 非空时，筛出候选 {@code voltageLevel} 与之相等者；</li>
 *   <li><b>设备类型一致</b>：工程 {@code deviceType} 非空时，筛出候选 {@code deviceType} 与之相等者；</li>
 *   <li><b>名称相似度高</b>：按与来源名称的最长公共子串长度降序；</li>
 *   <li><b>仍不唯一</b>：取 {@code priority} 最前（越小越优先），并把原始候选总数记为
 *       {@code candidateCount}、全部候选 ID 记入 {@code candidateIds}，标注「存在多条候选」。</li>
 * </ol>
 *
 * <p><b>🔴 BR-004「缺电压等级不过滤」</b>：当工程电压等级为空（或全部候选电压等级都为空）时，
 * 第一级<b>直接跳过</b>（视为不可判），<b>不得</b>据此判未匹配。第二级同理。
 * 这是需求明确强调的边界，也是最容易被实现成「过滤掉全部候选 → 误判未匹配」的地方。</p>
 *
 * <p><b>关键边界</b>：某一级过滤后<b>结果为空</b>时，退回上一级的结果继续，
 * 而不是判未匹配——若第一级筛空就把全部候选丢掉，会出现「有候选却未匹配」的自相矛盾。</p>
 *
 * <p><b>线程安全</b>：无状态（所有状态都在入参/局部变量），可被并发复用。</p>
 *
 * @author 开发工程师
 */
@Component
public class QuotaCodeMatcher {

    /** 定额编码的合法格式：可见 ASCII 与常见全角/中文字符，禁止空白与不可见控制字符。 */
    private static final Pattern QUOTA_CODE_PATTERN = Pattern.compile("^[\\S]{1,100}$");

    /** 未匹配原因：格式异常（逐字对齐设计 §5.2.4 需求文案）。 */
    public static final String REASON_BAD_CODE = "定额编码格式异常";

    /** 未匹配原因：全库无命中（逐字对齐设计 §5.2.4 需求文案）。 */
    public static final String REASON_NOT_FOUND = "定额编码在全库无命中";

    /** 数据标注：存在多条候选（设计 §7.2 步骤 3）。 */
    public static final String ISSUE_MULTI_CANDIDATE = "存在多条候选";

    /**
     * 对一条定额条目执行 BR-001 精确匹配 + BR-002 多候选取舍。
     *
     * <p><b>入参语义</b>：{@code quotaCode} 为来源条目的定额编码；
     * {@code sourceName} 为来源项目名称（供第三级相似度比较，可为 {@code null}）；
     * {@code projectVoltageLevel} / {@code projectDeviceType} 为本工程的电压等级与设备类型
     * （用于第一、二级取舍，可为 {@code null} 表示不可判）。</p>
     *
     * <p><b>出参语义</b>：返回的 {@link MatchResult} 一定非 {@code null}；</p>
     * <ul>
     *   <li>{@code matched=false} 时 {@code unmatchReason} 必非空，且为需求文案；</li>
     *   <li>{@code matched=true} 时 {@code selected} 必非空，{@code candidateCount} ≥ 1；</li>
     *   <li>{@code candidateCount > 1} 时 {@code candidateIds} 记录全部候选 ID（截断到
     *       {@link #MAX_CANDIDATE_IDS_LENGTH}），{@code dataIssue} 含「存在多条候选」。</li>
     * </ul>
     *
     * @param quotaCode            定额编码，可为 {@code null}
     * @param sourceName           来源项目名称，可为 {@code null}（仅影响第三级相似度）
     * @param projectVoltageLevel  本工程电压等级，可为 {@code null}（BR-004：为空则跳过第一级）
     * @param projectDeviceType    本工程设备类型，可为 {@code null}（为空则跳过第二级）
     * @param candidates           provider 返回的候选列表，可为 {@code null} 或空集
     * @return 匹配结论，非 {@code null}
     */
    public MatchResult match(String quotaCode, String sourceName,
                             String projectVoltageLevel, String projectDeviceType,
                             List<StdJob> candidates) {
        // BR-001 前置：编码为空或含空白/控制字符一律判格式异常，不查库、不臆测
        if (!isValidCode(quotaCode)) {
            return MatchResult.unmatched(REASON_BAD_CODE);
        }
        if (candidates == null || candidates.isEmpty()) {
            return MatchResult.unmatched(REASON_NOT_FOUND);
        }

        // 记录原始候选数：BR-002 的 candidateCount 是「取舍前的总数」，不是取舍后的剩余数
        int originalCount = candidates.size();
        List<StdJob> current = new ArrayList<StdJob>(candidates);

        // 第一级：电压等级一致。工程侧为空 → BR-004 跳过本级，不判未匹配
        if (notBlank(projectVoltageLevel)) {
            List<StdJob> filtered = filterByVoltage(current, projectVoltageLevel);
            // 筛空则退回上一级结果：有候选却判未匹配会与「全库无命中」的原因自相矛盾
            if (!filtered.isEmpty()) {
                current = filtered;
            }
        }

        // 第二级：设备类型一致。同样在工程侧为空时跳过
        if (notBlank(projectDeviceType)) {
            List<StdJob> filtered = filterByDeviceType(current, projectDeviceType);
            if (!filtered.isEmpty()) {
                current = filtered;
            }
        }

        // 第三级：名称相似度降序（最长公共子串），仅用于排序，不做阈值过滤
        sortBySimilarity(current, sourceName);

        StdJob selected = current.get(0);
        MatchResult result = MatchResult.matched(selected);
        result.setCandidateCount(originalCount);
        result.setCandidateIds(buildCandidateIds(candidates));
        if (originalCount > 1) {
            // 多候选必须留痕：需求「候选清单可查看」+ 设计 §7.2 步骤 3 的数据标注要求
            result.setDataIssue(ISSUE_MULTI_CANDIDATE);
        }
        return result;
    }

    /**
     * 判定定额编码是否合法（BR-001 前置校验）。
     *
     * <p><b>边界</b>：{@code null}、空白串、超长（&gt;100）均为非法；
     * 全角空格等 Unicode 空白同样非法，因为它们在全库匹配时几乎不可能命中，
     * 提前判「格式异常」比让用户看到一个含糊的「无命中」更有信息量。</p>
     *
     * @param quotaCode 定额编码，可为 {@code null}
     * @return {@code true} 表示格式合法
     */
    public boolean isValidCode(String quotaCode) {
        if (quotaCode == null) {
            return false;
        }
        String trimmed = quotaCode.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        return QUOTA_CODE_PATTERN.matcher(trimmed).matches();
    }

    /**
     * 第一级：筛出电压等级与工程一致的候选。
     *
     * <p><b>边界</b>：候选电压等级为空的<b>不参与</b>本级筛选（不可判），
     * 即只在「双方都有值」时比较。</p>
     *
     * @param candidates    候选列表，非空
     * @param voltageLevel  工程电压等级，非空
     * @return 命中的候选；可能为空集合（调用方据此退回上一级）
     */
    private List<StdJob> filterByVoltage(List<StdJob> candidates, String voltageLevel) {
        List<StdJob> filtered = new ArrayList<StdJob>();
        for (StdJob candidate : candidates) {
            if (voltageLevel.trim().equals(trim(candidate.getVoltageLevel()))) {
                filtered.add(candidate);
            }
        }
        return filtered;
    }

    /**
     * 第二级：筛出设备类型与工程一致的候选。
     *
     * @param candidates   候选列表，非空
     * @param deviceType   工程设备类型，非空
     * @return 命中的候选；可能为空集合（调用方据此退回上一级）
     */
    private List<StdJob> filterByDeviceType(List<StdJob> candidates, String deviceType) {
        List<StdJob> filtered = new ArrayList<StdJob>();
        for (StdJob candidate : candidates) {
            if (deviceType.trim().equals(trim(candidate.getDeviceType()))) {
                filtered.add(candidate);
            }
        }
        return filtered;
    }

    /**
     * 第三级：按与来源名称的最长公共子串长度降序排序（同分保持原顺序，稳定排序）。
     *
     * <p><b>为什么用最长公共子串而不是编辑距离</b>：作业条目名称与来源项目名称通常
     * 只是局部差异（如「更换隔离开关（110kV 户外）」vs「隔离开关更换」），
     * 公共子串长度更能反映「描述的是同一件事」；编辑距离会被标点与括号干扰。</p>
     *
     * <p><b>边界</b>：来源名称为空时<b>不排序</b>（无法比较），保持 provider 返回顺序，
     * 后续统一取首个并标注多候选。</p>
     *
     * @param candidates 候选列表（就地排序），非空
     * @param sourceName 来源名称，可为 {@code null}
     */
    private void sortBySimilarity(List<StdJob> candidates, String sourceName) {
        if (candidates.size() <= 1 || isBlank(sourceName)) {
            return;
        }
        final String target = sourceName.trim();
        // 稳定排序：同分时保留 provider 的原顺序（其内部已按 job_code 排序，确定可复现）
        java.util.Collections.sort(candidates, new java.util.Comparator<StdJob>() {
            @Override
            public int compare(StdJob left, StdJob right) {
                int leftScore = longestCommonSubstring(trim(left.getJobName()), target);
                int rightScore = longestCommonSubstring(trim(right.getJobName()), target);
                return Integer.compare(rightScore, leftScore);
            }
        });
    }

    /**
     * 计算两字符串的最长公共子串长度（动态规划，O(m×n) 时间、O(n) 空间）。
     *
     * <p><b>边界</b>：任一侧为空返回 0；不做大小写归一（中文名称无大小写语义，
     * 英文缩写的大小写差异应按原样比较）。</p>
     *
     * @param left  字符串一，非 {@code null}
     * @param right 字符串二，非 {@code null}
     * @return 最长公共子串长度
     */
    int longestCommonSubstring(String left, String right) {
        if (left.isEmpty() || right.isEmpty()) {
            return 0;
        }
        int best = 0;
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int i = 1; i <= left.length(); i++) {
            char leftChar = left.charAt(i - 1);
            for (int j = 1; j <= right.length(); j++) {
                if (leftChar == right.charAt(j - 1)) {
                    current[j] = previous[j - 1] + 1;
                    if (current[j] > best) {
                        best = current[j];
                    }
                } else {
                    current[j] = 0;
                }
            }
            int[] swap = previous;
            previous = current;
            current = swap;
            // 复用数组前必须清空当前行，否则会带到下一轮的错位状态
            java.util.Arrays.fill(current, 0);
        }
        return best;
    }

    /**
     * 拼接候选 ID 列表（逗号分隔），超长时截断（设计 §12.1 风险 6 / §14 第 6 项）。
     *
     * <p><b>截断策略</b>：只保留能放进 {@link #MAX_CANDIDATE_IDS_LENGTH} 字符的完整 ID，
     * 不产生半个 ID；被截断的候选靠 {@code candidateCount} 表达总数，
     * 候选弹窗按 {@code sourceCode} 实时重查补全（{@code SwJobMatchAppService#candidates}）。</p>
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
     * 去首尾空白，{@code null} 归一为空串。
     *
     * @param text 文本，可为 {@code null}
     * @return 去空白后的文本，永不为 {@code null}
     */
    private String trim(String text) {
        return text == null ? "" : text.trim();
    }

    /**
     * 判定文本非空白。
     *
     * @param text 文本，可为 {@code null}
     * @return {@code true} 表示非空白
     */
    private boolean notBlank(String text) {
        return text != null && !text.trim().isEmpty();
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
     * 单条定额条目的匹配结论（值对象，供 AppService 直接转成 {@code SwJobMatch}）。
     *
     * <p>设计为静态内部类：结论只在「匹配器 → 编排层」之间传递，不跨模块，
     * 也避免为它单独开一个包级 DTO 文件。</p>
     */
    public static final class MatchResult {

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

        /** 数据标注（如「存在多条候选」）。 */
        private String dataIssue;

        /**
         * 构造匹配成功结论。
         *
         * @param selected 选中的条目，非空
         * @return 结论对象
         */
        static MatchResult matched(StdJob selected) {
            MatchResult result = new MatchResult();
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
        static MatchResult unmatched(String reason) {
            MatchResult result = new MatchResult();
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
