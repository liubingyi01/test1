package com.bw.test.submission.support;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 按文件名识别送审文件类型（设计 §7.2 BR-001 两步判据的第 ① 步）。
 *
 * <p><b>作用</b>：从文件名中收集命中的全部类型关键字，按「关键字字数降序」排序，
 * 字数相同者按「结算 &gt; 概算 &gt; 估算」优先级；取排序后的第一个作为识别结果，
 * 其余命中写入 {@code multi_type_hit} 备注供人工核对。</p>
 *
 * <p><b>输入输出语义</b>：{@code fileName} 为原始文件名（不含路径），大小写不敏感；
 * 未命中任何关键字时返回 {@code null}，由调用方继续尝试
 * {@link FileContentTypeRecognizer}。</p>
 *
 * <p><b>关键边界</b>：{@code null} 或空白文件名直接返回 {@code null}，不抛异常——
 * 单个文件识别失败不应阻断整批导入（BR-008）。</p>
 *
 * @author 开发工程师
 */
@Component
public class FileNameTypeRecognizer implements FileTypeRecognizer {

    /**
     * 关键字 → 类型编码映射。
     *
     * <p>用 {@link LinkedHashMap} 保证插入序，作为「字数相同」时的兜底优先级：
     * 结算 &gt; 概算 &gt; 估算 &gt; 项目建议书 &gt; 可行性研究报告。</p>
     */
    private static final Map<String, String> KEYWORDS = new LinkedHashMap<String, String>();

    /** 类型编码 → 中文名，用于生成多类型命中备注。 */
    private static final Map<String, String> TYPE_NAMES = new LinkedHashMap<String, String>();

    static {
        // 关键字按「字数降序 + 同级优先级」预排：先长关键字，保证「可行性研究报告」不会被「可行」类误配
        KEYWORDS.put("可行性研究报告", "FEASIBILITY");
        KEYWORDS.put("项目建议书", "PROPOSAL");
        KEYWORDS.put("结算", "SETTLEMENT");
        KEYWORDS.put("概算", "BUDGET");
        KEYWORDS.put("估算", "ESTIMATE");

        TYPE_NAMES.put("FEASIBILITY", "可行性研究报告");
        TYPE_NAMES.put("PROPOSAL", "项目建议书");
        TYPE_NAMES.put("SETTLEMENT", "结算书");
        TYPE_NAMES.put("BUDGET", "概算书");
        TYPE_NAMES.put("ESTIMATE", "估算书");
    }

    /**
     * 按文件名关键字识别类型。
     *
     * @param fileName     原始文件名，可为 {@code null}
     * @param contentTitle 本实现不使用（按文件名判据），允许为 {@code null}
     * @return 识别结果；无关键字命中时返回 {@code null}
     */
    @Override
    public Result recognize(String fileName, String contentTitle) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return null;
        }

        // 步骤 ①：收集命中的全部关键字（按 KEYWORDS 的预排顺序 = 字数降序 + 同级优先级）
        String best = null;
        Map<String, String> others = new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> entry : KEYWORDS.entrySet()) {
            if (fileName.contains(entry.getKey())) {
                if (best == null) {
                    best = entry.getValue();
                } else if (!entry.getValue().equals(best)) {
                    others.put(entry.getValue(), TYPE_NAMES.get(entry.getValue()));
                }
            }
        }

        // 步骤 ②：无任何关键字命中 → 交给下一个识别器
        if (best == null) {
            return null;
        }

        // 步骤 ③：取最高优先级为结果，其余进多类型命中备注
        return new Result(best, others);
    }

    /**
     * 本识别器的判据来源标识。
     *
     * @return 固定返回 {@code NAME}
     */
    @Override
    public String getTypeSource() {
        return "NAME";
    }
}
