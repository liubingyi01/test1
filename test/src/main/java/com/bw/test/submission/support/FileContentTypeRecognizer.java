package com.bw.test.submission.support;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 按文件首个内容页标题识别送审文件类型（设计 §7.2 BR-001 两步判据的第 ② 步）。
 *
 * <p><b>作用</b>：文件名未命中关键字时，读取文件首个内容页的标题文本，用同一套
 * 关键字映射再判一次，提升「文件名不含类型词、但正文标题含类型词」的识别率。</p>
 *
 * <p><b>输入输出语义</b>：{@code contentTitle} 由调用方用 Excel / POI 读取后传入；
 * 若为 {@code null}（非 Excel、加密或损坏），本实现直接返回 {@code null}，
 * 不抛异常——按设计 §12.1 风险 6，读取失败的文件应降级为「未识别」而不阻断整批。</p>
 *
 * <p><b>与 {@link FileNameTypeRecognizer} 的关系</b>：两者共用同一优先级规则
 * （字数降序 + 结算 &gt; 概算 &gt; 估算），故把关键字表抽到各自常量中保持一致；
 * 若后续新增类型，两处需同步（当前设计仅 5 类）。</p>
 *
 * @author 开发工程师
 */
@Component
public class FileContentTypeRecognizer implements FileTypeRecognizer {

    /** 内容页标题关键字 → 类型编码，顺序即优先级（字数降序 + 同类优先级）。 */
    private static final Map<String, String> KEYWORDS = new LinkedHashMap<String, String>();

    /** 类型编码 → 中文名，用于生成多类型命中备注。 */
    private static final Map<String, String> TYPE_NAMES = new LinkedHashMap<String, String>();

    static {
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
     * 按首个内容页标题识别类型。
     *
     * @param fileName     原始文件名（本实现不使用），允许为 {@code null}
     * @param contentTitle 首个内容页标题文本，可为 {@code null}
     * @return 识别结果；{@code contentTitle} 为空或无关键字命中时返回 {@code null}
     */
    @Override
    public Result recognize(String fileName, String contentTitle) {
        if (contentTitle == null || contentTitle.trim().isEmpty()) {
            return null;
        }

        String best = null;
        Map<String, String> others = new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> entry : KEYWORDS.entrySet()) {
            if (contentTitle.contains(entry.getKey())) {
                if (best == null) {
                    best = entry.getValue();
                } else if (!entry.getValue().equals(best)) {
                    others.put(entry.getValue(), TYPE_NAMES.get(entry.getValue()));
                }
            }
        }

        if (best == null) {
            return null;
        }
        return new Result(best, others);
    }

    /**
     * 本识别器的判据来源标识。
     *
     * @return 固定返回 {@code CONTENT}
     */
    @Override
    public String getTypeSource() {
        return "CONTENT";
    }
}
