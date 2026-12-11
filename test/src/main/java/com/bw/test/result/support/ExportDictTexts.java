package com.bw.test.result.support;

import com.bw.core.template.service.BaseTemplateRule;
import com.bw.core.template.service.SourceTemplateAbstractService.SourceTypeEnum;
import com.bw.core.template.service.SourceTemplateProvider;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 导出件的字典码 → 中文翻译器（设计 06 BR-008「导出列名与页面一致」的延伸）。
 *
 * <p><b>为什么导出件要自己翻译</b>：页面靠 {@code dicItems} 在前端翻中文，
 * 而 xlsx 是脱离前端的静态文件——若导出写 {@code OVER_THRESHOLD}，
 * 用户拿到的是看不懂的编码，直接违反 BR-008「导出内容与页面展示一致」。</p>
 *
 * <p><b>翻译失败不阻断导出</b>：框架 {@code SourceTemplateProvider} 在字典服务未注册时抛
 * {@code NormalRuntimeException("服务未注册")}，未命中编码时返回空串。本类把两种情况都
 * <b>降级为原样输出编码</b>并记一次 DEBUG——宁可在单元格里看到一个编码，
 * 也不能因为字典服务抖动就让整份导出失败（导出是只读操作，重试成本高）。</p>
 *
 * @author 开发工程师
 */
@Component
public class ExportDictTexts {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(ExportDictTexts.class);

    /** 字典编码：差异标记（{@code docs/sql/02-dict.sql}）。 */
    static final String DICT_DIFF_FLAG = "SW_DIFF_FLAG";

    /** 字典编码：差异维度。 */
    static final String DICT_DIFF_DIMENSION = "SW_DIFF_DIMENSION";

    /** 字典编码：材料匹配状态。 */
    static final String DICT_MATERIAL_MATCH_STATUS = "SW_MATERIAL_MATCH_STATUS";

    /** 字典编码：造价文件类型。 */
    static final String DICT_COST_FILE_TYPE = "SW_COST_FILE_TYPE";

    /** 字典编码：工程处理状态。 */
    static final String DICT_PROJECT_STATUS = "SW_PROJECT_STATUS";

    /** 字典取值参数模板（与框架 {@code paraService} 的约定一致，同 05 模块）。 */
    private static final String DICTPARAM = "dictEng=%s";

    /** 数据字典 Bean 名（框架固定）。 */
    private static final String PARA_SERVICE = "paraService";

    /** 多值分隔符（与页面/导出口径一致）。 */
    private static final String MULTI_SEP = "、";

    /** 框架字典提供者。 */
    @Autowired
    private SourceTemplateProvider sourceTemplateProvider;

    /**
     * 差异标记编码转中文。
     *
     * @param code 字典编码，可为 {@code null}
     * @return 中文名；翻译失败退回原编码，{@code null} 退回空串
     */
    public String diffFlagText(String code) {
        return translate(DICT_DIFF_FLAG, code);
    }

    /**
     * 命中维度（可多值）编码转中文，仍用「、」拼接。
     *
     * @param codes 「、」分隔的编码串，可为 {@code null}
     * @return 中文名串；无值返回空串
     */
    public String dimensionTexts(String codes) {
        if (codes == null || codes.trim().isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (String code : ExportFilters.splitDimensions(codes)) {
            if (text.length() > 0) {
                text.append(MULTI_SEP);
            }
            text.append(translate(DICT_DIFF_DIMENSION, code));
        }
        return text.toString();
    }

    /**
     * 材料匹配状态编码转中文。
     *
     * @param code 字典编码，可为 {@code null}
     * @return 中文名；翻译失败退回原编码
     */
    public String matchStatusText(String code) {
        return translate(DICT_MATERIAL_MATCH_STATUS, code);
    }

    /**
     * 造价文件类型编码转中文。
     *
     * @param code 字典编码，可为 {@code null}
     * @return 中文名；翻译失败退回原编码
     */
    public String costFileTypeText(String code) {
        return translate(DICT_COST_FILE_TYPE, code);
    }

    /**
     * 工程处理状态编码转中文（成果页初始化与门禁说明用）。
     *
     * @param code 字典编码，可为 {@code null}
     * @return 中文名；翻译失败退回原编码
     */
    public String projectStatusText(String code) {
        return translate(DICT_PROJECT_STATUS, code);
    }

    /**
     * 单个编码的翻译实现：字典异常或未命中时退回原编码。
     *
     * @param dictEng 字典英文编码
     * @param code    待翻译编码，可为 {@code null}
     * @return 中文名或原编码；{@code null} / 空串返回空串
     */
    private String translate(String dictEng, String code) {
        if (code == null || code.trim().isEmpty()) {
            return "";
        }
        try {
            BaseTemplateRule rule = new BaseTemplateRule("exportDict",
                    String.format(DICTPARAM, dictEng), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE);
            String text = sourceTemplateProvider.getString(rule, code);
            if (text == null || text.trim().isEmpty()) {
                LOG.debug("字典 " + dictEng + " 未命中编码 " + code + "，导出按原编码输出");
                return code;
            }
            return text;
        } catch (RuntimeException e) {
            // 字典服务未注册 / 数据源异常：降级为原编码，不影响导出主流程
            LOG.warn("字典 " + dictEng + " 翻译失败（" + e.getMessage() + "），导出按原编码输出");
            return code;
        }
    }
}
