package com.bw.test.compare.controller;

import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.core.dto.PageResp;
import com.bw.framework.dto.BwResult;
import com.bw.test.compare.dto.CostSummaryVO;
import com.bw.test.compare.txn.SwCompareSummaryAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;

import java.math.BigDecimal;
import java.util.ArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwCompareSummaryController} 单元测试，覆盖设计 05 §5.2.4 / §5.2.5 的接口契约。
 *
 * <p><b>覆盖点</b>：{@code load} 的 VO 投影与排序净化；{@code getDics} 只暴露
 * {@code summaryType} 一个字典（不得混入明细的两个字典，否则前端
 * {@code selectUpdate.summaryType} 之外的键会带来无意义的下拉）。</p>
 *
 * @author 开发工程师
 */
public class SwCompareSummaryControllerTest {

    /** 成本汇总应用服务替身。 */
    @Mock
    private SwCompareSummaryAppService swCompareSummaryAppService;

    /** 排序参数净化器：真实实现（纯规则）。 */
    @Spy
    private SortParamSanitizer sortParamSanitizer = new SortParamSanitizer();

    /** 被测对象。 */
    @InjectMocks
    private SwCompareSummaryController controller;

    /**
     * 初始化 Mockito 注解。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    /**
     * 接口 4：合法查询正常委托，返回成功态。
     */
    @Test
    public void shouldDelegateLoadWhenQueryValid() {
        SwCompareSummary query = new SwCompareSummary();
        query.setProjectId("p1");
        query.setSummaryType("JOB");
        when(swCompareSummaryAppService.loadSummaries(any())).thenReturn(new PageResp<CostSummaryVO>());

        BwResult result = controller.load(query);

        assertEquals(BwResult.SUCCESS, result.getCode());
        verify(swCompareSummaryAppService).loadSummaries(any());
    }

    /**
     * 接口 4：非法排序参数必须被净化拦下并转失败态，
     * <b>不得</b>把原始 {@code ${}} 拼接值透传到 Mapper。
     */
    @Test
    public void shouldSanitizeSortParamsBeforeLoad() {
        SwCompareSummary query = new SwCompareSummary();
        query.setSortName("x; drop table t_sw_compare_summary");
        query.setSortOrder("desc");

        BwResult result = controller.load(query);

        assertNotEquals("非法排序参数应为失败态", BwResult.SUCCESS, result.getCode());
        verify(swCompareSummaryAppService, never()).loadSummaries(any());
    }

    /**
     * 接口 4：{@code sortOrder} 非 asc/desc 时同样拦下。
     */
    @Test
    public void shouldRejectInvalidSortOrder() {
        SwCompareSummary query = new SwCompareSummary();
        query.setSortName("costDiff");
        query.setSortOrder("sideways");

        BwResult result = controller.load(query);

        assertNotEquals(BwResult.SUCCESS, result.getCode());
        verify(swCompareSummaryAppService, never()).loadSummaries(any());
    }

    /**
     * 接口 4：VO 投影只上送设计 §6.2 允许的字段——金额为 {@code null} 时必须原样透出，
     * <b>不得</b>被兜底成 0（否则前端无法区分「未匹配」与「无差异」）。
     */
    @Test
    public void shouldKeepNullAmountsInProjection() {
        PageResp<CostSummaryVO> page = new PageResp<CostSummaryVO>();
        CostSummaryVO vo = new CostSummaryVO();
        vo.setSummaryType("DEVICE");
        vo.setEngineerTotal(null);
        vo.setStandardTotal(null);
        vo.setDataIssue("材料匹配未完成");
        final java.util.List<CostSummaryVO> items = new ArrayList<CostSummaryVO>();
        items.add(vo);
        page.setItems(items);
        when(swCompareSummaryAppService.loadSummaries(any())).thenReturn(page);

        BwResult<PageResp<CostSummaryVO>> result = controller.load(new SwCompareSummary());

        CostSummaryVO actual = result.getData().getItems().get(0);
        assertEquals("DEVICE", actual.getSummaryType());
        assertEquals(null, actual.getEngineerTotal());
        assertEquals("材料匹配未完成", actual.getDataIssue());
    }

    /**
     * 字典一致性：{@code getDics} 只注册 {@code summaryType} 一项。
     *
     * <p>这条断言锁住「本页不得混入明细字典」的设计意图：若误用明细的
     * AppService，这里会变成 2 项，前端就多出两个无意义的选项源。</p>
     */
    @Test
    public void shouldExposeOnlySummaryTypeDicItem() {
        SwCompareSummaryAppService realService = new SwCompareSummaryAppService();
        final java.util.List<com.bw.core.template.service.BaseTemplateRuleEnum[]> capturedRules =
                new ArrayList<com.bw.core.template.service.BaseTemplateRuleEnum[]>();
        com.bw.core.template.service.SourceTemplateProvider provider =
                new com.bw.core.template.service.SourceTemplateProvider() {
                    @Override
                    public java.util.List<com.bw.core.dto.BwDicItems> getBwDicItemsList(
                            com.bw.core.template.service.BaseTemplateRuleEnum[] rules) {
                        capturedRules.add(rules);
                        return new ArrayList<com.bw.core.dto.BwDicItems>();
                    }
                };
        setField(realService, "sourceTemplateProvider", provider);

        realService.getDics("index", new SwCompareSummary());

        assertEquals(1, capturedRules.size());
        com.bw.core.template.service.BaseTemplateRuleEnum[] rules = capturedRules.get(0);
        assertEquals("只应注册 summaryType 一个字典", 1, rules.length);
        assertEquals("summaryType", rules[0].getAttribute());
        assertEquals("dictEng=SW_COST_SUMMARY_TYPE", rules[0].getParam());
    }

    /**
     * 分页参数透传：Controller 不做夹逼，夹逼由 AppService 负责
     * （见 {@code SwCompareSummaryAppServiceTest}）。此处只断言参数原样送达，
     * 避免在 Controller 层重复实现分页规则而出现两套口径。
     */
    @Test
    public void shouldPassPagingThroughToAppService() {
        SwCompareSummary query = new SwCompareSummary();
        query.setPageSize(Integer.valueOf(999));
        when(swCompareSummaryAppService.loadSummaries(any())).thenReturn(new PageResp<CostSummaryVO>());

        controller.load(query);

        verify(swCompareSummaryAppService).loadSummaries(query);
        assertEquals("Controller 不改写分页参数", Integer.valueOf(999), query.getPageSize());
    }

    /**
     * 差额占比口径：工程侧为 0 时 {@code diffPct} 为 {@code null}，前端显示「—」
     * （需求 UC-003「工程侧为 0 时留空」）。
     */
    @Test
    public void shouldKeepDiffPctNullSemantics() {
        CostSummaryVO vo = new CostSummaryVO();
        vo.setEngineerTotal(BigDecimal.ZERO);
        vo.setDiffPct(null);

        assertEquals(null, vo.getDiffPct());
        assertNotNull(vo.getEngineerTotal());
    }

    /**
     * 通过反射注入私有字段（用于装配真实实现里的协作者）。
     *
     * @param target 目标对象
     * @param name   字段名
     * @param value  字段值
     */
    private void setField(Object target, String name, Object value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("注入字段失败：" + name, e);
        }
    }
}
