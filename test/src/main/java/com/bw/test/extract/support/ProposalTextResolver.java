package com.bw.test.extract.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 项目建议书工作量提取器（设计 02 §7.2 {@code extractProposal} 关键步骤 3~6）。
 *
 * <p><b>作用</b>：在项目建议书正文中定位「技术实施方案」章节，按标准作业关键字做模糊匹配，
 * 取命中位置前后紧邻的<b>数字与单位</b>，产出工作量条目。</p>
 *
 * <p><b>关键字来源</b>：按设计 §12.2 第 4 项与 §14 待确认第 3 项，本期<b>不读三库</b>，
 * 使用项目配置目录下的初始关键字表（{@code bwapp.sw.extract.keyword-file}，
 * 默认落 {@code bwdevopt/booway/test/extract/keywords.txt}，一行一个关键字）。
 * 文件缺失时退回内置的国网常见作业关键字，保证功能可用而不报错。</p>
 *
 * <p><b>输入输出语义</b>：输入正文段落，输出工作量条目列表；未找到技术实施方案段落时
 * 返回空列表并把 {@code hasTechPlan} 视为 {@code false}，<b>不抛异常</b>
 * （需求 UC-002「不阻断」）。同一事项多次出现时<b>逐次成条、不去重</b>，
 * 由 {@code rowNo} 递增区分（需求扩展流程）。</p>
 *
 * <p><b>关键边界</b>：只取命中位置<b>之后</b>最近的一个「数字 + 单位」组合；
 * 只有数字没有单位、或只有单位没有数字时，该条目置空对应字段并标注「工作量缺失」，
 * 行仍然保留——这对应需求异常处理「工作事项缺数字或单位」的「不阻断」要求。</p>
 *
 * @author 开发工程师
 */
@Component
public class ProposalTextResolver {

    /** 技术实施方案章节的标题关键字（命中任一即认为进入该章节）。 */
    static final String[] TECH_PLAN_TITLES = {
            "技术实施方案", "技术方案", "实施方案", "技术措施方案"
    };

    /** 章节结束关键字：进入这些标题即认为离开技术实施方案章节。 */
    static final String[] SECTION_END_TITLES = {
            "投资估算", "经济评价", "结论", "建议", "附件", "附图", "工程概况", "编制说明"
    };

    /** 工作量单位枚举（国网技改检修作业常见单位）。 */
    static final String[] UNITS = {
            "米/基", "台/套", "台班", "千米", "公里", "米", "台", "套", "个", "基",
            "处", "组", "块", "只", "件", "根", "座", "面", "条", "间", "樘"
    };

    /** 「数字 + 单位」组合的正则：数字允许小数与千分位，单位取自枚举。 */
    private static final Pattern QTY_UNIT_PATTERN = buildQtyUnitPattern();

    /** 仅有数字的正则（用于判定「缺单位」）。 */
    private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)");

    /** 内置兜底关键字：配置不可用时使用，覆盖国网技改检修高频作业。 */
    private static final String[] FALLBACK_KEYWORDS = {
            "更换变压器", "更换断路器", "更换隔离开关", "更换电流互感器", "更换电压互感器",
            "更换避雷器", "更换开关柜", "更换电缆", "敷设电缆", "更换导线", "架设导线",
            "组立杆塔", "拆除杆塔", "基础浇筑", "接地装置安装", "母线安装", "屏柜安装",
            "保护装置改造", "自动化系统改造", "土建基础", "构架加固", "防腐处理"
    };

    /** 关键字表文件路径，由外部配置注入（设计 §14 待确认第 3 项）。 */
    @Value("${bwapp.sw.extract.keyword-file:}")
    private String keywordFile;

    /** 运行期加载缓存，避免每次提取都读盘。 */
    private volatile List<String> cachedKeywords;

    /**
     * 从正文段落提取工作量条目。
     *
     * @param paragraphs 正文段落（已按文档顺序），可为 {@code null}
     * @return 工作量条目列表；无技术实施方案段落或无命中时返回空列表
     */
    public List<ProposalEntry> resolve(List<String> paragraphs) {
        List<ProposalEntry> entries = new ArrayList<ProposalEntry>();
        if (paragraphs == null || paragraphs.isEmpty()) {
            return entries;
        }

        List<String> section = extractTechPlanSection(paragraphs);
        if (section.isEmpty()) {
            return entries;
        }

        List<String> keywords = loadKeywords();
        int rowNo = 0;
        // 逐段匹配；同一段内多个关键字命中时按「最长关键字优先」取一次，避免同一处重复成条
        for (String paragraph : section) {
            String hit = matchLongestKeyword(paragraph, keywords);
            if (hit == null) {
                continue;
            }
            rowNo++;
            entries.add(buildEntry(paragraph, hit, rowNo));
        }
        return entries;
    }

    /**
     * 判定正文中是否找到了技术实施方案段落（设计 §5.2.7 {@code hasTechPlan}）。
     *
     * @param paragraphs 正文段落，可为 {@code null}
     * @return {@code true} 表示找到该章节
     */
    public boolean hasTechPlan(List<String> paragraphs) {
        if (paragraphs == null || paragraphs.isEmpty()) {
            return false;
        }
        return !extractTechPlanSection(paragraphs).isEmpty();
    }

    /**
     * 截取「技术实施方案」章节段落。
     *
     * <p>截取规则：命中章节标题后开始收集，遇到下一个章节结束标题（投资估算 / 结论 等）停止。
     * 只识别到文件末尾仍未遇到结束标题时，取剩余全部段落。</p>
     *
     * @param paragraphs 正文段落
     * @return 章节段落列表；未找到章节时返回空列表
     */
    List<String> extractTechPlanSection(List<String> paragraphs) {
        List<String> section = new ArrayList<String>();
        boolean inside = false;
        for (String paragraph : paragraphs) {
            if (paragraph == null) {
                continue;
            }
            String compact = paragraph.replaceAll("\\s", "");
            if (!inside) {
                if (containsAny(compact, TECH_PLAN_TITLES)) {
                    inside = true;
                }
                continue;
            }
            if (containsAny(compact, SECTION_END_TITLES) && compact.length() <= 40) {
                break;
            }
            section.add(paragraph);
        }
        return section;
    }

    /**
     * 判定文本是否包含任一关键字。
     *
     * @param text    待判定文本
     * @param targets 关键字数组
     * @return {@code true} 表示至少命中一个
     */
    private boolean containsAny(String text, String[] targets) {
        for (String target : targets) {
            if (text.contains(target)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 在一段文本中匹配最长的命中关键字。
     *
     * <p>取最长是为了避免「更换变压器」被「变压器」抢占，导致工作事项名称过于宽泛。</p>
     *
     * @param paragraph 段落文本
     * @param keywords  关键字清单
     * @return 命中的关键字；无命中返回 {@code null}
     */
    String matchLongestKeyword(String paragraph, List<String> keywords) {
        String best = null;
        for (String keyword : keywords) {
            if (keyword == null || keyword.isEmpty()) {
                continue;
            }
            if (paragraph.contains(keyword) && (best == null || keyword.length() > best.length())) {
                best = keyword;
            }
        }
        return best;
    }

    /**
     * 依据命中关键字与段落构造工作量条目。
     *
     * @param paragraph 段落文本
     * @param keyword   命中的关键字
     * @param rowNo     原文序号，从 1 开始
     * @return 工作量条目
     */
    ProposalEntry buildEntry(String paragraph, String keyword, int rowNo) {
        ProposalEntry entry = new ProposalEntry();
        entry.setWorkItem(ExtractTextUtils.truncate(keyword, 500));
        entry.setKeyword(ExtractTextUtils.truncate(keyword, 200));
        entry.setRowNo(Integer.valueOf(rowNo));
        entry.setSourceText(ExtractTextUtils.truncate(paragraph, 1000));

        int keywordEnd = paragraph.indexOf(keyword) + keyword.length();
        String after = keywordEnd <= paragraph.length() ? paragraph.substring(keywordEnd) : "";

        // 优先取「数字 + 单位」完整组合
        Matcher combo = QTY_UNIT_PATTERN.matcher(after);
        if (combo.find()) {
            entry.setWorkQty(ExtractTextUtils.parseQuantity(combo.group(1)));
            entry.setWorkUnit(ExtractTextUtils.truncate(combo.group(2), 50));
            return entry;
        }

        // 退一步：命中位置之前也可能写作「3 台 XXX 更换」，取关键字前最近组合
        String before = paragraph.substring(0, Math.max(0, paragraph.indexOf(keyword)));
        Matcher comboBefore = QTY_UNIT_PATTERN.matcher(before);
        String pickedQty = null;
        String pickedUnit = null;
        while (comboBefore.find()) {
            // 取最后一个，即紧邻关键字的那一处
            pickedQty = comboBefore.group(1);
            pickedUnit = comboBefore.group(2);
        }
        if (pickedQty != null) {
            entry.setWorkQty(ExtractTextUtils.parseQuantity(pickedQty));
            entry.setWorkUnit(ExtractTextUtils.truncate(pickedUnit, 50));
            return entry;
        }

        // 再退一步：只有数字没有单位
        Matcher number = NUMBER_PATTERN.matcher(after);
        if (number.find()) {
            entry.setWorkQty(ExtractTextUtils.parseQuantity(number.group(1)));
            entry.setDataIssue("工作量缺失");
            return entry;
        }

        // 完全取不到数值：条目保留但标注缺失
        entry.setDataIssue("工作量缺失");
        return entry;
    }

    /**
     * 加载关键字清单：优先读配置的外部文件，缺失时退回内置清单。
     *
     * @return 关键字列表，非空
     */
    List<String> loadKeywords() {
        List<String> cached = cachedKeywords;
        if (cached != null) {
            return cached;
        }

        Set<String> keywords = new LinkedHashSet<String>();
        if (keywordFile != null && !keywordFile.trim().isEmpty()) {
            readKeywordFile(new File(keywordFile.trim()), keywords);
        }
        if (keywords.isEmpty()) {
            for (String keyword : FALLBACK_KEYWORDS) {
                keywords.add(keyword);
            }
        }
        List<String> result = new ArrayList<String>(keywords);
        cachedKeywords = result;
        return result;
    }

    /**
     * 读取关键字文件（一行一个关键字，{@code #} 开头为注释）。
     *
     * @param file     关键字文件
     * @param keywords 输出集合（保持文件顺序）
     */
    private void readKeywordFile(File file, Set<String> keywords) {
        if (file == null || !file.exists() || !file.isFile()) {
            return;
        }
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = ExtractTextUtils.normalize(line);
                if (trimmed == null || trimmed.startsWith("#")) {
                    continue;
                }
                keywords.add(trimmed);
            }
        } catch (Exception e) {
            // 读取失败时保持调用方的兜底逻辑，不阻断提取
            keywords.clear();
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                    // 关闭失败不影响结果
                }
            }
        }
    }

    /**
     * 构造「数字 + 单位」正则，单位按长度降序拼接，保证「米/基」优先于「米」。
     *
     * @return 正则对象
     */
    private static Pattern buildQtyUnitPattern() {
        List<String> ordered = new ArrayList<String>();
        for (String unit : UNITS) {
            ordered.add(unit);
        }
        // 长度降序，避免短单位抢先匹配
        ordered.sort(new java.util.Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return b.length() - a.length();
            }
        });
        StringBuilder sb = new StringBuilder();
        sb.append("(\\d+(?:[.,]\\d+)?)\\s*(?:台\\/套|\\S{1,3})?\\s*(");
        for (int i = 0; i < ordered.size(); i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(Pattern.quote(ordered.get(i)));
        }
        sb.append(')');
        return Pattern.compile(sb.toString());
    }

    /**
     * 工作量条目（提取过程中的中间对象，落库前由业务层补齐工程 ID 与审计字段）。
     *
     * @author 开发工程师
     */
    public static class ProposalEntry {

        /** 工作事项（本期取命中关键字本身）。 */
        private String workItem;

        /** 命中的关键字。 */
        private String keyword;

        /** 工作量数值，未取到为 {@code null}。 */
        private BigDecimal workQty;

        /** 单位，未取到为 {@code null}。 */
        private String workUnit;

        /** 来源原文片段。 */
        private String sourceText;

        /** 数据异常标注（如「工作量缺失」）。 */
        private String dataIssue;

        /** 原文序号，从 1 开始。 */
        private Integer rowNo;

        public String getWorkItem() {
            return workItem;
        }

        public void setWorkItem(String workItem) {
            this.workItem = workItem;
        }

        public String getKeyword() {
            return keyword;
        }

        public void setKeyword(String keyword) {
            this.keyword = keyword;
        }

        public BigDecimal getWorkQty() {
            return workQty;
        }

        public void setWorkQty(BigDecimal workQty) {
            this.workQty = workQty;
        }

        public String getWorkUnit() {
            return workUnit;
        }

        public void setWorkUnit(String workUnit) {
            this.workUnit = workUnit;
        }

        public String getSourceText() {
            return sourceText;
        }

        public void setSourceText(String sourceText) {
            this.sourceText = sourceText;
        }

        public String getDataIssue() {
            return dataIssue;
        }

        public void setDataIssue(String dataIssue) {
            this.dataIssue = dataIssue;
        }

        public Integer getRowNo() {
            return rowNo;
        }

        public void setRowNo(Integer rowNo) {
            this.rowNo = rowNo;
        }
    }
}
