package com.bw.test.result.support;

import com.bw.biz.result.dto.CompareQueryParam;
import com.bw.biz.result.dto.MaterialQueryParam;
import com.bw.test.result.dto.ExportBatchRequest;
import com.bw.test.result.dto.ExportOneRequest;

import java.util.ArrayList;
import java.util.List;

/**
 * 导出筛选条件（设计 06 BR-009「筛选态可复现」的载体）。
 *
 * <p><b>作用</b>：把页面传来的四个筛选项收敛成一个对象，供导出器<b>逐工程</b>构造查询条件，
 * 使「导出的行」与「页面当时看到的行」完全一致；同时生成写入 Sheet 第二行的
 * 「筛选条件说明」（{@link #describe(ExportDictTexts)}）。</p>
 *
 * <p><b>为什么不直接把 {@code ExportBatchRequest} 传进导出器</b>：请求 DTO 里
 * {@code filterHitDimension} 是<b>单个字符串</b>（可能携带「、」分隔的多值），
 * 而 Mapper 需要 {@code List<String>} 才能拼 OR LIKE；同时批量与单工程两个请求 DTO 的
 * 字段名不同（{@code filterCostFileType} / {@code filterMatchStatus}）。
 * 本类是这两处口径的<b>唯一收敛点</b>，避免导出器与查询接口各拆一次、拆法不同。</p>
 *
 * <p><b>空值语义</b>：空白条件一律视为「未填」，不参与过滤（而不是按空串精确匹配）。</p>
 *
 * @author 开发工程师
 */
public class ExportFilters {

    /** 导出用的分块读取行数：单工程一次最多取这么多行，避免一次性把大工程全部明细读进内存。 */
    static final int EXPORT_CHUNK_SIZE = 5000;

    /** 差异标记，字典 {@code SW_DIFF_FLAG}（作用于汇总表）。 */
    private final String thresholdFlag;

    /** 命中维度，字典 {@code SW_DIFF_DIMENSION} 编码列表（作用于汇总表，OR 命中）。 */
    private final List<String> hitDimensions;

    /** 造价文件类型，字典 {@code SW_COST_FILE_TYPE}（作用于工程维度）。 */
    private final String costFileType;

    /** 材料匹配状态，字典 {@code SW_MATERIAL_MATCH_STATUS}（作用于材料明细表）。 */
    private final String matchStatus;

    /**
     * 构造筛选条件。
     *
     * @param thresholdFlag 差异标记，可为 {@code null}
     * @param hitDimensions 命中维度编码列表，可为 {@code null}
     * @param costFileType  造价文件类型，可为 {@code null}
     * @param matchStatus   材料匹配状态，可为 {@code null}
     */
    public ExportFilters(String thresholdFlag, List<String> hitDimensions,
                         String costFileType, String matchStatus) {
        this.thresholdFlag = trimToNull(thresholdFlag);
        this.hitDimensions = hitDimensions == null
                ? new ArrayList<String>() : new ArrayList<String>(hitDimensions);
        this.costFileType = trimToNull(costFileType);
        this.matchStatus = trimToNull(matchStatus);
    }

    /**
     * 从批量导出请求取筛选条件（命中维度按分隔符拆成列表）。
     *
     * @param req 批量导出请求，非空
     * @return 筛选条件
     */
    public static ExportFilters from(ExportBatchRequest req) {
        return new ExportFilters(req.getFilterThresholdFlag(),
                splitDimensions(req.getFilterHitDimension()), req.getFilterCostFileType(), null);
    }

    /**
     * 从单工程导出请求取筛选条件。
     *
     * @param req 单工程导出请求，非空
     * @return 筛选条件
     */
    public static ExportFilters from(ExportOneRequest req) {
        return new ExportFilters(req.getFilterThresholdFlag(),
                splitDimensions(req.getFilterHitDimension()), null, req.getFilterMatchStatus());
    }

    /**
     * 拆命中维度多值串。
     *
     * <p>需求与页面允许多选，前端以「、」拼接上送；这里同时兼容中英文逗号与分号，
     * 避免用户手工输入分隔符时静默查不到数据。</p>
     *
     * @param raw 原始串，可为 {@code null}
     * @return 去空白后的编码列表；无值时为空列表
     */
    public static List<String> splitDimensions(String raw) {
        List<String> items = new ArrayList<String>();
        if (raw == null || raw.trim().isEmpty()) {
            return items;
        }
        String[] parts = raw.split("[、,，;；\\s]+");
        for (String part : parts) {
            String value = trimToNull(part);
            if (value != null && !items.contains(value)) {
                items.add(value);
            }
        }
        return items;
    }

    /**
     * 是否未填任何筛选条件（未填时导出走「单工程全量」查询，省掉分页扫描）。
     *
     * @return 无任何筛选条件返回 {@code true}
     */
    public boolean isEmpty() {
        return thresholdFlag == null && hitDimensions.isEmpty()
                && costFileType == null && matchStatus == null;
    }

    /**
     * 构造某工程的汇总表查询条件（不带排序参数，走 Mapper 的确定性默认排序）。
     *
     * @param projectId 工程 ID
     * @param beginNum  起始偏移（{@code LIMIT} 的偏移量）
     * @param pageSize  本次读取行数
     * @return 查询条件
     */
    public CompareQueryParam compareParam(String projectId, int beginNum, int pageSize) {
        CompareQueryParam param = new CompareQueryParam();
        param.setProjectId(projectId);
        param.setThresholdFlag(thresholdFlag);
        param.setHitDimensions(new ArrayList<String>(hitDimensions));
        param.setCostFileType(costFileType);
        param.setBeginNum(Integer.valueOf(beginNum));
        param.setPageSize(Integer.valueOf(pageSize));
        return param;
    }

    /**
     * 构造某工程的按页查询条件（材料明细表）。
     *
     * @param projectId 工程 ID
     * @param beginNum  起始偏移
     * @param pageSize  本次读取行数
     * @return 查询条件
     */
    public MaterialQueryParam materialParam(String projectId, int beginNum, int pageSize) {
        MaterialQueryParam param = new MaterialQueryParam();
        param.setProjectId(projectId);
        param.setMatchStatus(matchStatus);
        param.setBeginNum(Integer.valueOf(beginNum));
        param.setPageSize(Integer.valueOf(pageSize));
        return param;
    }

    /**
     * 生成写入 Sheet 第二行的筛选条件说明（BR-009）。
     *
     * @param dictTexts 字典文案翻译器，非空
     * @return 说明串，如「筛选条件：差异标记=超阈值；命中维度=人工、材料」；未填条件返回 {@code null}
     */
    public String describe(ExportDictTexts dictTexts) {
        StringBuilder text = new StringBuilder();
        append(text, "差异标记", dictTexts.diffFlagText(thresholdFlag));
        append(text, "命中维度", dictTexts.dimensionTexts(join(hitDimensions)));
        append(text, "造价文件类型", dictTexts.costFileTypeText(costFileType));
        append(text, "匹配状态", dictTexts.matchStatusText(matchStatus));
        return text.length() == 0 ? null : "筛选条件：" + text;
    }

    /**
     * 追加分项说明；值为空时不追加（不留「=」空项）。
     *
     * @param text 目标串
     * @param name 条件中文名
     * @param value 条件中文值，可为空
     */
    private void append(StringBuilder text, String name, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        if (text.length() > 0) {
            text.append('；');
        }
        text.append(name).append('=').append(value);
    }

    /**
     * 列表拼串（用于把编码列表交给字典翻译器统一翻译）。
     *
     * @param items 列表，可为 {@code null}
     * @return 「、」拼接的串；空列表返回 {@code null}
     */
    private String join(List<String> items) {
        if (items == null || items.isEmpty()) {
            return null;
        }
        StringBuilder text = new StringBuilder();
        for (String item : items) {
            if (text.length() > 0) {
                text.append('、');
            }
            text.append(item);
        }
        return text.toString();
    }

    /**
     * 去空白并把空串转 {@code null}。
     *
     * @param value 原值，可为 {@code null}
     * @return 去空白后的值，空串返回 {@code null}
     */
    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public String getThresholdFlag() {
        return thresholdFlag;
    }

    public List<String> getHitDimensions() {
        return hitDimensions;
    }

    public String getCostFileType() {
        return costFileType;
    }

    public String getMatchStatus() {
        return matchStatus;
    }
}
