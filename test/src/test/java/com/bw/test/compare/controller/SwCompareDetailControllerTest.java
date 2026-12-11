package com.bw.test.compare.controller;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.core.dto.PageResp;
import com.bw.framework.dto.BwResult;
import com.bw.test.compare.dto.CompareDetailVO;
import com.bw.test.compare.dto.CompareRunResp;
import com.bw.test.compare.dto.ThresholdVO;
import com.bw.test.compare.support.ConfigThresholdResolver;
import com.bw.test.compare.txn.SwCompareAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwCompareDetailController} 单元测试，覆盖设计 05 §5.1 / §5.2 的接口契约。
 *
 * <p><b>覆盖点</b>：6 个接口的成功态与失败态；业务异常<b>转失败态而非 500</b>；
 * {@code saveReason} 的「错误码 | 文案」拆分（让前端能按码区分五种失败情形）；
 * {@code load} 的排序参数净化链路（覆盖框架方法后必须补齐的注入面）；
 * {@code getDics} 两组字典 key 与前端 prop 逐字一致。</p>
 *
 * @author 开发工程师
 */
public class SwCompareDetailControllerTest {

    /** 对比分析应用服务替身。 */
    @Mock
    private SwCompareAppService swCompareAppService;

    /** 排序参数净化器：真实实现（纯规则）。 */
    @Spy
    private SortParamSanitizer sortParamSanitizer = new SortParamSanitizer();

    /** 被测对象。 */
    @InjectMocks
    private SwCompareDetailController controller;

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
        CompareRunResp resp = new CompareRunResp();
        resp.setProjectId("p1");
        resp.setStatus(SwCompareAppService.STATUS_SUCCESS);
        resp.setDetailCount(Integer.valueOf(8));
        when(swCompareAppService.run("p1", null)).thenReturn(resp);

        BwResult result = controller.run("p1", null);

        assertNotNull(result);
        assertEquals(BwResult.SUCCESS, result.getCode());
        assertEquals(resp, result.getData());
    }

    /**
     * 接口 1：{@code status=EMPTY}（无已匹配作业）属成功态，
     * 前端据 {@code message} 给出提示而非报错（需求 UC-001 异常处理）。
     */
    @Test
    public void shouldReturnSuccessWithEmptyStatus() {
        CompareRunResp resp = new CompareRunResp();
        resp.setStatus(SwCompareAppService.STATUS_EMPTY);
        resp.setMessage(SwCompareAppService.MSG_NO_MATCHED_JOB);
        when(swCompareAppService.run(anyString(), any())).thenReturn(resp);

        BwResult result = controller.run("p1", null);

        assertEquals("EMPTY 不是失败", BwResult.SUCCESS, result.getCode());
    }

    /**
     * 接口 1：参数异常必须转失败态，<b>不抛出 500</b>。
     */
    @Test
    public void shouldConvertArgumentFailureToFailResult() {
        when(swCompareAppService.run(anyString(), any()))
                .thenThrow(new IllegalArgumentException("工程ID不能为空"));

        BwResult result = controller.run("", null);

        assertNotEquals(BwResult.SUCCESS, result.getCode());
        assertEquals("工程ID不能为空", result.getMsg());
    }

    /**
     * 接口 6：{@code saveReason} 成功时返回最新行视图。
     */
    @Test
    public void shouldReturnSuccessOnSaveReason() {
        CompareDetailVO vo = new CompareDetailVO();
        vo.setId("d1");
        vo.setDiffReason("设备型号变更");
        when(swCompareAppService.saveReason("d1", "设备型号变更", Integer.valueOf(0))).thenReturn(vo);

        SwCompareDetail request = new SwCompareDetail();
        request.setId("d1");
        request.setDiffReason("设备型号变更");
        request.setVersion(Integer.valueOf(0));

        BwResult result = controller.saveReason(request);

        assertEquals(BwResult.SUCCESS, result.getCode());
        assertEquals(vo, result.getData());
    }

    /**
     * 接口 6：业务失败时<b>错误码必须写进 {@code code}</b>、文案写进 {@code msg}，
     * 让前端按码分支而不是匹配文本（设计 §5.2.6 五个错误码）。
     */
    @Test
    public void shouldSplitBusinessErrorCodeAndMessage() {
        when(swCompareAppService.saveReason(anyString(), any(), any()))
                .thenThrow(new IllegalStateException(
                        SwCompareAppService.ERR_VERSION_CONFLICT + "|" + SwCompareAppService.MSG_VERSION_CONFLICT));

        SwCompareDetail request = new SwCompareDetail();
        request.setId("d1");
        request.setDiffReason("原因");
        request.setVersion(Integer.valueOf(0));

        BwResult result = controller.saveReason(request);

        assertEquals("错误码应写入 code", SwCompareAppService.ERR_VERSION_CONFLICT, result.getCode());
        assertEquals("文案应写入 msg", SwCompareAppService.MSG_VERSION_CONFLICT, result.getMsg());
    }

    /**
     * 接口 6：非超阈值行 → 错误码 {@code SW_NOT_OVER_THRESHOLD}。
     */
    @Test
    public void shouldExposeNotOverThresholdCode() {
        when(swCompareAppService.saveReason(anyString(), any(), any()))
                .thenThrow(new IllegalStateException(
                        SwCompareAppService.ERR_NOT_OVER_THRESHOLD + "|" + SwCompareAppService.MSG_NOT_OVER_THRESHOLD));

        SwCompareDetail request = new SwCompareDetail();
        request.setId("d1");
        request.setVersion(Integer.valueOf(0));

        BwResult result = controller.saveReason(request);

        assertEquals(SwCompareAppService.ERR_NOT_OVER_THRESHOLD, result.getCode());
        assertEquals(SwCompareAppService.MSG_NOT_OVER_THRESHOLD, result.getMsg());
    }

    /**
     * 接口 6：{@code request} 为 {@code null} 时拒绝，不调用 Service。
     */
    @Test
    public void shouldRejectNullSaveReasonRequest() {
        BwResult result = controller.saveReason(null);

        assertNotEquals(BwResult.SUCCESS, result.getCode());
        verify(swCompareAppService, never()).saveReason(any(), any(), any());
    }

    /**
     * 接口 7：{@code threshold} 正常返回阈值视图。
     */
    @Test
    public void shouldReturnThreshold() {
        ThresholdVO vo = new ThresholdVO();
        vo.setThreshold(new BigDecimal("10"));
        vo.setFallback(Boolean.FALSE);
        when(swCompareAppService.threshold()).thenReturn(vo);

        BwResult result = controller.threshold();

        assertEquals(BwResult.SUCCESS, result.getCode());
        assertEquals(vo, result.getData());
        assertNull("正常时无提示", vo.getMessage());
    }

    /**
     * 接口 8：{@code overThreshold} 无记录时返回成功态 + 空列表（不报错）。
     */
    @Test
    public void shouldReturnEmptyOverThresholdList() {
        when(swCompareAppService.overThreshold("p1")).thenReturn(new ArrayList<CompareDetailVO>());

        BwResult<List<CompareDetailVO>> result = controller.overThreshold("p1");

        assertEquals(BwResult.SUCCESS, result.getCode());
        assertNotNull(result.getData());
        assertTrue(result.getData().isEmpty());
    }

    /**
     * 接口 8：工程 ID 为空时转失败态。
     */
    @Test
    public void shouldRejectBlankProjectIdInOverThreshold() {
        when(swCompareAppService.overThreshold(anyString()))
                .thenThrow(new IllegalArgumentException("工程ID不能为空"));

        BwResult result = controller.overThreshold("");

        assertNotEquals(BwResult.SUCCESS, result.getCode());
        assertEquals("工程ID不能为空", result.getMsg());
    }

    /**
     * 接口 2：{@code load} 必须先净化排序参数再取数。
     *
     * <p><b>关键点</b>：非法 {@code sortName} 应被拦下并转失败态，
     * <b>不得</b>把原始 {@code ${}} 拼接值透传到 Mapper。</p>
     */
    @Test
    public void shouldSanitizeSortParamsBeforeLoad() {
        SwCompareDetail query = new SwCompareDetail();
        query.setSortName("evil; drop table t_sw_compare_detail");
        query.setSortOrder("asc");

        BwResult result = controller.load(query);

        assertNotEquals("非法排序参数应为失败态", BwResult.SUCCESS, result.getCode());
        verify(swCompareAppService, never()).loadDetails(any());
    }

    /**
     * 接口 2：合法查询应正常委托给 AppService。
     */
    @Test
    public void shouldDelegateLoadWhenQueryValid() {
        SwCompareDetail query = new SwCompareDetail();
        query.setProjectId("p1");
        when(swCompareAppService.loadDetails(any())).thenReturn(new PageResp<CompareDetailVO>());

        BwResult result = controller.load(query);

        assertEquals(BwResult.SUCCESS, result.getCode());
        verify(swCompareAppService).loadDetails(any());
    }

    /**
     * 字典一致性：{@code getDics} 必须返回 thresholdFlag 与 hitDimension 两组 key，
     * 且 key 与前端字段 prop 逐字一致（设计 §6.3 四处一致性）。
     *
     * <p>注意是 {@code hitDimension}（单数）——设计 §5.2.2 / §6.3 的筛选入参名，
     * 与库字段 {@code hit_dimensions}（复数）不同，混用会让前端下拉静默失效。</p>
     */
    @Test
    public void shouldExposeDicItemsKeysMatchingFrontendProps() {
        SwCompareAppService realService = new SwCompareAppService();
        final List<com.bw.core.template.service.BaseTemplateRuleEnum[]> capturedRules =
                new ArrayList<com.bw.core.template.service.BaseTemplateRuleEnum[]>();
        com.bw.core.template.service.SourceTemplateProvider provider =
                new com.bw.core.template.service.SourceTemplateProvider() {
                    @Override
                    public List<com.bw.core.dto.BwDicItems> getBwDicItemsList(
                            com.bw.core.template.service.BaseTemplateRuleEnum[] rules) {
                        capturedRules.add(rules);
                        return new ArrayList<com.bw.core.dto.BwDicItems>();
                    }
                };
        setField(realService, "sourceTemplateProvider", provider);

        List<com.bw.core.dto.BwDicItems> items = realService.getDics("index", new SwCompareDetail());

        assertNotNull("字典项列表不得为 null", items);
        assertEquals("必须调用一次字典提供者", 1, capturedRules.size());

        com.bw.core.template.service.BaseTemplateRuleEnum[] rules = capturedRules.get(0);
        assertEquals("必须注册 thresholdFlag 与 hitDimension 两组字典", 2, rules.length);
        List<String> attributes = new ArrayList<String>();
        for (com.bw.core.template.service.BaseTemplateRuleEnum rule : rules) {
            attributes.add(rule.getAttribute());
        }
        assertTrue("必须包含 thresholdFlag", attributes.contains("thresholdFlag"));
        assertTrue("必须包含 hitDimension（单数）", attributes.contains("hitDimension"));
        for (com.bw.core.template.service.BaseTemplateRuleEnum rule : rules) {
            assertTrue("字典 param 必须以 dictEng= 开头：" + rule.getParam(),
                    rule.getParam() != null && rule.getParam().startsWith("dictEng="));
        }
    }

    /**
     * 常量口径：五个错误码与五条文案必须与设计 §5.2.6 逐字一致。
     *
     * <p>这组断言把「文案」与「错误码」变成受测契约——一旦有人改写文案，
     * 需求验收标准里的提示语就会失配。</p>
     */
    @Test
    public void shouldKeepErrorCodesAndMessagesAlignedWithDesign() {
        assertEquals("SW_DETAIL_NOT_FOUND", SwCompareAppService.ERR_DETAIL_NOT_FOUND);
        assertEquals("SW_NOT_OVER_THRESHOLD", SwCompareAppService.ERR_NOT_OVER_THRESHOLD);
        assertEquals("SW_REASON_TOO_LONG", SwCompareAppService.ERR_REASON_TOO_LONG);
        assertEquals("SW_REASON_BLANK", SwCompareAppService.ERR_REASON_BLANK);
        assertEquals("SW_REASON_VERSION_CONFLICT", SwCompareAppService.ERR_VERSION_CONFLICT);

        assertEquals("该明细行已不存在，请刷新后重试", SwCompareAppService.MSG_DETAIL_NOT_FOUND);
        assertEquals("仅超阈值行可填写差异原因", SwCompareAppService.MSG_NOT_OVER_THRESHOLD);
        assertEquals("差异原因不能超过 500 字", SwCompareAppService.MSG_REASON_TOO_LONG);
        assertEquals("差异原因不能只包含空白字符", SwCompareAppService.MSG_REASON_BLANK);
        assertEquals("该行差异原因已被他人更新，当前显示最新内容", SwCompareAppService.MSG_VERSION_CONFLICT);

        assertEquals("阈值配置异常，已按默认 10% 标记", ConfigThresholdResolver.MSG_FALLBACK);
        assertEquals("本工程无已匹配作业，无法生成对比", SwCompareAppService.MSG_NO_MATCHED_JOB);
    }

    /**
     * 设计 §5.2.8 口径：{@code overThreshold} 只投影超阈值行，返回体为集合。
     */
    @Test
    public void shouldProjectOverThresholdRows() {
        CompareDetailVO vo = new CompareDetailVO();
        vo.setId("d1");
        vo.setReasonEditable(Boolean.TRUE);
        when(swCompareAppService.overThreshold("p1")).thenReturn(Arrays.asList(vo));

        BwResult<List<CompareDetailVO>> result = controller.overThreshold("p1");

        assertEquals(1, result.getData().size());
        assertTrue(result.getData().get(0).getReasonEditable());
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
