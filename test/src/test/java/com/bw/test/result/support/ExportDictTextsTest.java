package com.bw.test.result.support;

import com.bw.core.template.service.BaseTemplateRuleEnum;
import com.bw.core.template.service.SourceTemplateAbstractService.SourceTypeEnum;
import com.bw.core.template.service.SourceTemplateProvider;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;

/**
 * {@link ExportDictTexts} 的单元测试，对齐设计 06 BR-008「导出列名与页面一致」的延伸要求：
 * 导出件里的差异标记 / 命中维度 / 匹配状态 / 造价文件类型 / 工程状态必须是中文，
 * 且<b>字典不可用时不能阻断导出</b>。
 *
 * <p><b>覆盖点</b>：① 五个方法各走自己的字典（{@code dictEng=SW_DIFF_FLAG} /
 * {@code SW_DIFF_DIMENSION} / {@code SW_MATERIAL_MATCH_STATUS} / {@code SW_COST_FILE_TYPE} /
 * {@code SW_PROJECT_STATUS}），并且都按框架约定用 {@code paraService} + BEAN 数据源；
 * ② 命中维度是多值：逐码翻译后用「、」拼接，分隔符本身不会当成编码上送；
 * ③ 字典未命中（返回空串）时<b>原样退回编码</b>，多值里只降级未命中的那一段；
 * ④ 字典服务抛异常（如「服务未注册」）时同样退回编码，<b>绝不把异常抛给导出主流程</b>；
 * ⑤ 空/空白编码直接返回空串且不调用字典服务（不产生无意义查询）。</p>
 *
 * <p><b>测试替身策略</b>：只 mock 框架 {@link SourceTemplateProvider} 的
 * {@code getString(BaseTemplateRuleEnum, String)}（本类实际调用的唯一入口；
 * 未使用 {@code getBwDicItemsList}，故不打桩它），用 {@link ArgumentCaptor}
 * 抓框架规则对象核对字典编码与数据源，私有 {@code @Autowired} 字段用
 * {@link ReflectionTestUtils} 注入。</p>
 *
 * @author 开发工程师
 */
public class ExportDictTextsTest {

    /** 框架字典提供者替身。 */
    private SourceTemplateProvider provider;

    /** 被测翻译器。 */
    private ExportDictTexts dictTexts;

    /**
     * 装配翻译器并注入字典服务替身。
     */
    @Before
    public void setUp() {
        provider = Mockito.mock(SourceTemplateProvider.class);
        dictTexts = new ExportDictTexts();
        ReflectionTestUtils.setField(dictTexts, "sourceTemplateProvider", provider);
    }

    /**
     * BR-008 基本口径：五个方法的编码都能翻成中文（导出单元格里出现的是中文不是编码）。
     */
    @Test
    public void shouldTranslateCodesIntoChineseForAllFiveColumns() {
        stub("OVER_THRESHOLD", "超阈值");
        stub("TOTAL", "合计");
        stub("MATCHED", "已匹配");
        stub("PDF", "PDF 造价文件");
        stub("DONE", "已完成");

        assertEquals("超阈值", dictTexts.diffFlagText("OVER_THRESHOLD"));
        assertEquals("合计", dictTexts.dimensionTexts("TOTAL"));
        assertEquals("已匹配", dictTexts.matchStatusText("MATCHED"));
        assertEquals("PDF 造价文件", dictTexts.costFileTypeText("PDF"));
        assertEquals("已完成", dictTexts.projectStatusText("DONE"));
    }

    /**
     * 每个翻译器绑定自己的字典：规则对象的 {@code param} 必须是对应的
     * {@code dictEng=SW_*}，且统一用 {@code paraService} 这个数据字典 Bean、
     * BEAN 数据源、{@code exportDict} 属性名——串了字典就会把「差异标记」翻成
     * 「匹配状态」的同名编码。
     */
    @Test
    public void shouldBindEachTranslatorToItsOwnDictionaryAndBeanSource() {
        dictTexts.diffFlagText("C_FLAG");
        dictTexts.dimensionTexts("C_DIM");
        dictTexts.matchStatusText("C_MATCH");
        dictTexts.costFileTypeText("C_COST");
        dictTexts.projectStatusText("C_STATUS");

        ArgumentCaptor<BaseTemplateRuleEnum> rules = ArgumentCaptor.forClass(BaseTemplateRuleEnum.class);
        ArgumentCaptor<String> codes = ArgumentCaptor.forClass(String.class);
        Mockito.verify(provider, Mockito.times(5)).getString(rules.capture(), codes.capture());
        List<BaseTemplateRuleEnum> capturedRules = rules.getAllValues();
        List<String> capturedCodes = codes.getAllValues();

        String[] expectedDictEngs = {ExportDictTexts.DICT_DIFF_FLAG, ExportDictTexts.DICT_DIFF_DIMENSION,
                ExportDictTexts.DICT_MATERIAL_MATCH_STATUS, ExportDictTexts.DICT_COST_FILE_TYPE,
                ExportDictTexts.DICT_PROJECT_STATUS};
        for (int i = 0; i < expectedDictEngs.length; i++) {
            BaseTemplateRuleEnum rule = capturedRules.get(i);
            assertEquals("第 " + i + " 个方法用的字典编码", "dictEng=" + expectedDictEngs[i], rule.getParam());
            assertEquals("字典 Bean 名固定", "paraService", rule.getName());
            assertEquals("属性名固定", "exportDict", rule.getAttribute());
            assertEquals("走数据字典（BEAN）数据源", SourceTypeEnum.BEAN_SOURCE, rule.getSourceTypeEnum());
        }
        assertEquals("差异标记编码原样下送", "C_FLAG", capturedCodes.get(0));
        assertEquals("命中维度只下送拆出来的编码", "C_DIM", capturedCodes.get(1));
        assertEquals("匹配状态编码原样下送", "C_MATCH", capturedCodes.get(2));
        assertEquals("造价文件类型编码原样下送", "C_COST", capturedCodes.get(3));
        assertEquals("工程状态编码原样下送", "C_STATUS", capturedCodes.get(4));
    }

    /**
     * 命中维度多值口径：按「、」逐码翻译后用「、」拼回，与页面展示一致；
     * 分隔符不会被当成编码下送（否则字典多查一次且拼出空段）。
     */
    @Test
    public void shouldTranslateEachDimensionAndJoinWithIdeographicComma() {
        stub("LABOR", "人工");
        stub("MATERIAL", "材料");

        assertEquals("人工、材料", dictTexts.dimensionTexts("LABOR、MATERIAL"));

        ArgumentCaptor<String> codes = ArgumentCaptor.forClass(String.class);
        Mockito.verify(provider, Mockito.times(2)).getString(any(BaseTemplateRuleEnum.class), codes.capture());
        assertEquals("只查两个编码", Arrays.asList("LABOR", "MATERIAL"), codes.getAllValues());
    }

    /**
     * 字典未命中（框架返回空串或 {@code null}）时退回原编码：单元格显示编码虽不美观，
     * 但比空白更能让用户与运维定位「字典缺项」；多值串里只降级未命中的那一段。
     */
    @Test
    public void shouldKeepOriginalCodeWhenDictionaryHasNoEntry() {
        Mockito.when(provider.getString(any(BaseTemplateRuleEnum.class), eq("UNKNOWN_FLAG")))
                .thenReturn("");
        Mockito.when(provider.getString(any(BaseTemplateRuleEnum.class), eq("LABOR")))
                .thenReturn("人工");
        Mockito.when(provider.getString(any(BaseTemplateRuleEnum.class), eq("UNKNOWN_DIM")))
                .thenReturn(null);

        assertEquals("未命中退回原编码", "UNKNOWN_FLAG", dictTexts.diffFlagText("UNKNOWN_FLAG"));
        assertEquals("多值里只降级未命中段", "人工、UNKNOWN_DIM", dictTexts.dimensionTexts("LABOR、UNKNOWN_DIM"));
    }

    /**
     * 字典服务异常不阻断导出：框架在 {@code paraService} 未注册时抛运行时异常，
     * 翻译器必须吞掉并退回编码（导出是只读操作，不能因字典抖动让用户重跑整份文件），
     * 且异常后同一实例仍可继续翻译其他编码。
     */
    @Test
    public void shouldFallBackToCodeWithoutRethrowingWhenDictionaryServiceFails() {
        Mockito.when(provider.getString(any(BaseTemplateRuleEnum.class), eq("OVER_THRESHOLD")))
                .thenThrow(new IllegalStateException("服务未注册：paraService"));
        stub("DONE", "已完成");

        assertEquals("异常时退回原编码", "OVER_THRESHOLD", dictTexts.diffFlagText("OVER_THRESHOLD"));
        assertEquals("翻译器仍可继续使用", "已完成", dictTexts.projectStatusText("DONE"));
    }

    /**
     * 空值短路：编码为 {@code null} 或全空白时返回空串，一次都不调用字典服务
     * （差异标记与命中维度允许为空，导出该行写「—」，不该为此打库）。
     */
    @Test
    public void shouldReturnEmptyTextWithoutQueryingWhenCodeIsBlank() {
        assertEquals("", dictTexts.diffFlagText(null));
        assertEquals("", dictTexts.diffFlagText("   "));
        assertEquals("", dictTexts.matchStatusText(null));
        assertEquals("", dictTexts.costFileTypeText(""));
        assertEquals("", dictTexts.projectStatusText(null));
        assertEquals("", dictTexts.dimensionTexts(null));
        assertEquals("", dictTexts.dimensionTexts("  "));

        Mockito.verify(provider, Mockito.never()).getString(any(BaseTemplateRuleEnum.class), anyString());
    }

    /**
     * 打桩：任意字典下指定编码翻成指定中文。
     *
     * @param code 编码
     * @param text 中文
     */
    private void stub(String code, String text) {
        Mockito.when(provider.getString(any(BaseTemplateRuleEnum.class), eq(code))).thenReturn(text);
    }
}
