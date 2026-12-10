package com.bw.test.extract.controller;

import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.biz.extract.model.SwProposalItem;
import com.bw.core.dto.PageResp;
import com.bw.framework.dto.BwResult;
import com.bw.test.extract.dto.ProposalItemVO;
import com.bw.test.extract.dto.QuotaItemVO;
import com.bw.test.extract.txn.SwExtractAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 定额 / 工作量条目 Controller 接线验证（设计 02 §5.2.2 / §5.2.5）。
 *
 * <p><b>为什么需要这层测试</b>：覆盖 {@code ExtendController#load} 后，框架原本的
 * 「VO 投影」与「排序白名单校验」都不再自动生效，二者必须由 Controller 自证<
 * <b>接线正确</b>——防「实现了但没接线」。同时验证非法排序参数在到达业务层前即被拒绝
 * （ORDER BY 注入面）。</p>
 *
 * @author 开发工程师
 */
public class SwQuotaControllerTest {

    /** 提取应用服务替身。 */
    private SwExtractAppService appService;

    /** 被测：定额控制器。 */
    private SwQuotaController quotaController;

    /** 被测：工作量控制器。 */
    private SwProposalController proposalController;

    /** 真实净化器（其自身行为由 S1 的单测覆盖，此处验证接线）。 */
    private SortParamSanitizer sanitizer;

    /**
     * 手工装配被测对象与替身。
     */
    @Before
    public void setUp() {
        appService = org.mockito.Mockito.mock(SwExtractAppService.class);
        sanitizer = new SortParamSanitizer();

        quotaController = new SwQuotaController();
        inject(quotaController, "swExtractAppService", appService);
        inject(quotaController, "sortParamSanitizer", sanitizer);

        proposalController = new SwProposalController();
        inject(proposalController, "swExtractAppService", appService);
        inject(proposalController, "sortParamSanitizer", sanitizer);
    }

    /**
     * 合法请求：应返回 VO 投影，且业务层收到的是净化后的排序参数。
     */
    @Test
    public void shouldReturnQuotaProjectionWithSanitizedSort() {
        SwQuotaItem entity = new SwQuotaItem();
        entity.setId("q1");
        entity.setQuotaCode("JX-001");
        entity.setItemName("更换变压器");
        entity.setRepairFee(new BigDecimal("100.00"));

        PageResp<QuotaItemVO> page = new PageResp<QuotaItemVO>();
        QuotaItemVO vo = new QuotaItemVO();
        vo.setId("q1");
        vo.setQuotaCode("JX-001");
        page.setItems(new ArrayList<QuotaItemVO>(Collections.singletonList(vo)));
        page.setCount(1L);
        when(appService.loadQuotaItems(any(SwQuotaItem.class))).thenReturn(page);

        SwQuotaItem request = new SwQuotaItem();
        request.setProjectId("p1");
        request.setSortName("createTime");
        request.setSortOrder("DESC");

        BwResult result = quotaController.load(request);

        assertNotNull(result);
        assertEquals(BwResult.SUCCESS, result.getCode());
        PageResp<?> data = (PageResp<?>) result.getData();
        assertEquals(1L, data.getCount());
        // 排序参数已被净化为 t.UPPER_SNAKE 与统一小写方向
        assertEquals("t.CREATE_TIME", request.getSortName());
        assertEquals("desc", request.getSortOrder());
    }

    /**
     * ORDER BY 注入串必须在到达业务层前被拒绝，业务层 {@code never()} 被调用。
     */
    @Test
    public void shouldRejectSortInjectionBeforeService() {
        SwQuotaItem request = new SwQuotaItem();
        request.setSortName("id; DROP TABLE t_sw_quota_item--");

        BwResult result = quotaController.load(request);

        assertEquals(BwResult.FAIL, result.getCode());
        assertNull(result.getData());
        verify(appService, never()).loadQuotaItems(any(SwQuotaItem.class));
    }

    /**
     * 非白名单排序字段应被拒绝。
     */
    @Test
    public void shouldRejectUnknownSortField() {
        SwQuotaItem request = new SwQuotaItem();
        request.setSortName("notAField");

        BwResult result = quotaController.load(request);

        assertEquals(BwResult.FAIL, result.getCode());
        verify(appService, never()).loadQuotaItems(any(SwQuotaItem.class));
    }

    /**
     * 非法排序方向应被拒绝。
     */
    @Test
    public void shouldRejectInvalidSortOrder() {
        SwQuotaItem request = new SwQuotaItem();
        request.setSortName("createTime");
        request.setSortOrder("sideways");

        BwResult result = quotaController.load(request);

        assertEquals(BwResult.FAIL, result.getCode());
        verify(appService, never()).loadQuotaItems(any(SwQuotaItem.class));
    }

    /**
     * 无排序参数放行（Mapper 走默认排序分支）；{@code null} 请求体容忍。
     */
    @Test
    public void shouldAllowNoSortAndNullBody() {
        PageResp<QuotaItemVO> page = new PageResp<QuotaItemVO>();
        page.setItems(new ArrayList<QuotaItemVO>());
        page.setCount(0L);
        when(appService.loadQuotaItems(any())).thenReturn(page);

        assertEquals(BwResult.SUCCESS, quotaController.load(new SwQuotaItem()).getCode());
        assertEquals(BwResult.SUCCESS, quotaController.load(null).getCode());
    }

    /**
     * 工作量条目：合法请求返回投影；注入串被拒且<b>不再</b>触达业务层。
     *
     * <p>两次调用分开断言：先跑合法请求（业务层被调用 1 次），再跑注入请求并断言
     * 业务层调用次数<b>未增加</b>，避免「never()」被前一次调用污染。</p>
     */
    @Test
    public void shouldHandleProposalLoadProjectionAndInjection() {
        PageResp<ProposalItemVO> page = new PageResp<ProposalItemVO>();
        ProposalItemVO vo = new ProposalItemVO();
        vo.setId("s1");
        vo.setWorkItem("更换变压器");
        page.setItems(new ArrayList<ProposalItemVO>(Collections.singletonList(vo)));
        page.setCount(1L);
        when(appService.loadProposalItems(any(SwProposalItem.class))).thenReturn(page);

        SwProposalItem ok = new SwProposalItem();
        ok.setSortName("rowNo");
        ok.setSortOrder("asc");
        BwResult success = proposalController.load(ok);
        assertEquals(BwResult.SUCCESS, success.getCode());
        assertEquals("t.ROW_NO", ok.getSortName());

        // 注入串：必须被拒，且业务层调用次数保持为 1（不增加 = 未触达）
        SwProposalItem bad = new SwProposalItem();
        bad.setSortName("1=1 OR x");
        BwResult failed = proposalController.load(bad);
        assertEquals(BwResult.FAIL, failed.getCode());
        verify(appService, org.mockito.Mockito.times(1)).loadProposalItems(any(SwProposalItem.class));
    }

    /**
     * 通过反射注入私有依赖，避免引入 Spring 上下文。
     *
     * @param target 目标对象
     * @param field  字段名
     * @param value  注入值
     */
    private void inject(Object target, String field, Object value) {
        try {
            java.lang.reflect.Field f = target.getClass().getDeclaredField(field);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("注入失败: " + field, e);
        }
    }
}
