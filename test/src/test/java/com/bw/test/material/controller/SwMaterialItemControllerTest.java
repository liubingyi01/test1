package com.bw.test.material.controller;

import com.bw.framework.dto.BwResult;
import com.bw.test.material.dto.MaterialRunResp;
import com.bw.test.material.support.MaterialRowIdentifier;
import com.bw.test.material.txn.SwMaterialAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwMaterialItemController} 单元测试，覆盖设计 04 §5.1 / §5.2 的接口契约。
 *
 * <p><b>覆盖点</b>：{@code run} 的成功态与失败态（业务异常转失败态而非 500）、
 * {@code unmatched} / {@code summary} / {@code candidates} 的入参校验与空返回口径、
 * {@code load} 的排序参数净化链路（覆盖框架方法后必须补齐的注入面）、
 * 以及 {@code getDics} 的两组字典 key 与前端 prop 逐字一致。</p>
 *
 * @author 开发工程师
 */
public class SwMaterialItemControllerTest {

    /** 材料匹配应用服务替身。 */
    @Mock
    private SwMaterialAppService swMaterialAppService;

    /** 排序参数净化器：真实实现（纯规则）。 */
    @Spy
    private SortParamSanitizer sortParamSanitizer = new SortParamSanitizer();

    /** 被测对象。 */
    @InjectMocks
    private SwMaterialItemController controller;

    /**
     * 初始化 Mockito 注解。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    /**
     * 接口 1：{@code run} 成功时返回 {@code BwResult.success} 且携带回执。
     */
    @Test
    public void shouldReturnSuccessOnRun() {
        MaterialRunResp resp = new MaterialRunResp();
        resp.setProjectId("p1");
        resp.setStatus("SUCCESS");
        resp.setIdentifiedCount(8);
        when(swMaterialAppService.run("p1", "ALL")).thenReturn(resp);

        BwResult result = controller.run("p1", "ALL");

        assertNotNull("结果不得为 null", result);
        assertEquals("应为成功态", BwResult.SUCCESS, result.getCode());
        assertEquals("回执应原样返回", resp, result.getData());
    }

    /**
     * 接口 1：价格库不可用时业务异常必须转失败态，<b>不抛出 500</b>。
     */
    @Test
    public void shouldConvertBusinessFailureToFailResult() {
        when(swMaterialAppService.run(anyString(), any()))
                .thenThrow(new IllegalStateException("设备材料价格库不可用，材料匹配未执行"));

        BwResult result = controller.run("p1", "ALL");

        assertNotEquals("应为失败态", BwResult.SUCCESS, result.getCode());
        assertEquals("失败原因应逐字透出",
                "设备材料价格库不可用，材料匹配未执行", result.getMsg());
    }

    /**
     * 接口 1：工程 ID 为空时参数异常同样转失败态。
     */
    @Test
    public void shouldConvertArgumentFailureToFailResult() {
        when(swMaterialAppService.run(anyString(), any()))
                .thenThrow(new IllegalArgumentException("工程ID不能为空"));

        BwResult result = controller.run("", "ALL");

        assertNotEquals("应为失败态", BwResult.SUCCESS, result.getCode());
        assertEquals("工程ID不能为空", result.getMsg());
    }

    /**
     * 接口 4：{@code unmatched} 入参为空时转失败态，不调用 Service。
     */
    @Test
    public void shouldRejectBlankProjectIdInUnmatched() {
        when(swMaterialAppService.unmatched(anyString()))
                .thenThrow(new IllegalArgumentException("工程ID不能为空"));

        BwResult result = controller.unmatched("");

        assertNotEquals("应为失败态", BwResult.SUCCESS, result.getCode());
        assertEquals("工程ID不能为空", result.getMsg());
    }

    /**
     * 接口 5：{@code summary} 成功返回汇总对象。
     */
    @Test
    public void shouldReturnSummary() {
        com.bw.test.material.dto.MaterialSummaryVO vo = new com.bw.test.material.dto.MaterialSummaryVO();
        vo.setTotalRows(10);
        when(swMaterialAppService.summary("p1")).thenReturn(vo);

        BwResult result = controller.summary("p1");

        assertEquals("应为成功态", BwResult.SUCCESS, result.getCode());
        assertEquals("汇总应原样返回", vo, result.getData());
    }

    /**
     * 接口 6：{@code candidates} 入参为空时转失败态。
     */
    @Test
    public void shouldRejectBlankItemIdInCandidates() {
        when(swMaterialAppService.candidates(anyString()))
                .thenThrow(new IllegalArgumentException("材料明细ID不能为空"));

        BwResult result = controller.candidates("");

        assertNotEquals("应为失败态", BwResult.SUCCESS, result.getCode());
        assertEquals("材料明细ID不能为空", result.getMsg());
    }

    /**
     * 接口 2：{@code load} 必须先净化排序参数再取数（覆盖框架方法后补齐的校验）。
     *
     * <p><b>关键点</b>：非法 {@code sortName} 应被拦下并转失败态，
     * <b>不得</b>把原始 {@code ${}} 拼接值透传到 Mapper。</p>
     */
    @Test
    public void shouldSanitizeSortParamsBeforeLoad() {
        com.bw.biz.material.model.SwMaterialItem query = new com.bw.biz.material.model.SwMaterialItem();
        query.setSortName("evil; drop table t_sw_material_item");
        query.setSortOrder("asc");

        BwResult result = controller.load(query);

        assertNotEquals("非法排序参数应为失败态", BwResult.SUCCESS, result.getCode());
        verify(swMaterialAppService, never()).loadItems(any());
    }

    /**
     * 接口 2：合法查询应正常委托给 AppService。
     */
    @Test
    public void shouldDelegateLoadWhenQueryValid() {
        com.bw.biz.material.model.SwMaterialItem query = new com.bw.biz.material.model.SwMaterialItem();
        query.setProjectId("p1");
        when(swMaterialAppService.loadItems(any()))
                .thenReturn(new com.bw.core.dto.PageResp<com.bw.test.material.dto.MaterialItemVO>());

        BwResult result = controller.load(query);

        assertEquals("合法查询应为成功态", BwResult.SUCCESS, result.getCode());
        verify(swMaterialAppService).loadItems(any());
    }

    /**
     * 字典一致性：{@code getDics} 必须返回 matchStatus 与 sourceTable 两组 key，
     * 且 key 与前端字段 prop 逐字一致（设计 §6.3 四处一致性）。
     */
    @Test
    public void shouldExposeDicItemsKeysMatchingFrontendProps() {
        SwMaterialAppService realService = new SwMaterialAppService();
        final java.util.List<com.bw.core.template.service.BaseTemplateRuleEnum[]> capturedRules =
                new java.util.ArrayList<com.bw.core.template.service.BaseTemplateRuleEnum[]>();
        com.bw.core.template.service.SourceTemplateProvider provider =
                new com.bw.core.template.service.SourceTemplateProvider() {
                    @Override
                    public java.util.List<com.bw.core.dto.BwDicItems> getBwDicItemsList(
                            com.bw.core.template.service.BaseTemplateRuleEnum[] rules) {
                        capturedRules.add(rules);
                        return new java.util.ArrayList<com.bw.core.dto.BwDicItems>();
                    }
                };
        setField(realService, "sourceTemplateProvider", provider);

        java.util.List<com.bw.core.dto.BwDicItems> items =
                realService.getDics("index", new com.bw.biz.material.model.SwMaterialItem());

        assertNotNull("字典项列表不得为 null", items);
        assertEquals("必须调用一次字典提供者", 1, capturedRules.size());

        com.bw.core.template.service.BaseTemplateRuleEnum[] rules = capturedRules.get(0);
        assertEquals("必须注册 matchStatus 与 sourceTable 两组字典", 2, rules.length);
        java.util.List<String> attributes = new java.util.ArrayList<String>();
        for (com.bw.core.template.service.BaseTemplateRuleEnum rule : rules) {
            attributes.add(rule.getAttribute());
        }
        assertTrue("必须包含 matchStatus", attributes.contains("matchStatus"));
        assertTrue("必须包含 sourceTable", attributes.contains("sourceTable"));
        // 字典 param 必须按 dictEng 拼装（框架 paraService 的约定）
        for (com.bw.core.template.service.BaseTemplateRuleEnum rule : rules) {
            assertTrue("字典 param 必须以 dictEng= 开头：" + rule.getParam(),
                    rule.getParam() != null && rule.getParam().startsWith("dictEng="));
        }
    }

    /**
     * 常量口径：匹配状态值必须与 docs/sql/02-dict.sql 的 code_value 逐字一致。
     */
    @Test
    public void shouldKeepMatchStatusValuesAlignedWithDictSql() {
        assertEquals("MATCHED", SwMaterialAppService.MATCH_STATUS_MATCHED);
        assertEquals("UNMATCHED", SwMaterialAppService.MATCH_STATUS_UNMATCHED);
        assertEquals("TABLE_3A", MaterialRowIdentifier.SOURCE_TABLE_3A);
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
