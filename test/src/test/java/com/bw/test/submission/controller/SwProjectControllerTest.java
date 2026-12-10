package com.bw.test.submission.controller;

import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.PageResp;
import com.bw.framework.dto.BwResult;
import com.bw.test.submission.support.SortParamSanitizer;
import com.bw.test.submission.txn.SwProjectAppService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwProjectController} 接口接线测试，重点验证「排序参数净化确实接在
 * {@code load.do} 的调用链上」，而不仅仅是净化器类本身可独立工作。
 *
 * <p><b>为什么需要本类</b>：先前两轮返修的共同根因是「实现了但没接线」。
 * 只测 {@code SortParamSanitizer} 无法证明它真的被 {@code load} 调用；
 * 本类从 Controller 入口发起调用，断言注入串在到达业务层之前就被拒绝，
 * 且业务层在这些场景下<b>从未被调用</b>。</p>
 *
 * @author 开发工程师
 */
public class SwProjectControllerTest {

    /** 业务层替身。 */
    private SwProjectAppService swProjectAppService;

    /** 被测对象。 */
    private SwProjectController controller;

    /**
     * 装配被测控制器：真实净化器 + 业务层替身。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        swProjectAppService = mock(SwProjectAppService.class);
        controller = new SwProjectController();
        ReflectionTestUtils.setField(controller, "swProjectAppService", swProjectAppService);
        ReflectionTestUtils.setField(controller, "sortParamSanitizer", new SortParamSanitizer());
    }

    /**
     * 🔴 接线核心断言：{@code sortName} 传注入串时，{@code load.do} 必须返回失败态，
     * 且<b>业务层一次都没被调用</b>——证明净化确实在取数之前生效。
     */
    @Test
    public void shouldRejectInjectionBeforeReachingService() {
        SwProject request = new SwProject();
        request.setSortName("id; DROP TABLE t_sw_project--");

        BwResult result = controller.load(request);

        assertNotEquals("必须返回失败态", BwResult.SUCCESS, result.getCode());
        assertTrue("失败原因应指明排序字段非法",
                result.getMsg() != null && result.getMsg().contains("不支持的排序字段"));
        // 关键：非法排序不得触达业务层，因此不可能进入 Mapper
        verify(swProjectAppService, never()).loadProjects(any(SwProject.class));
    }

    /**
     * 非法排序方向同样应在进入业务层前被拒绝。
     */
    @Test
    public void shouldRejectIllegalSortOrderBeforeReachingService() {
        SwProject request = new SwProject();
        request.setSortOrder("desc; DROP TABLE t_sw_project--");

        BwResult result = controller.load(request);

        assertNotEquals("必须返回失败态", BwResult.SUCCESS, result.getCode());
        verify(swProjectAppService, never()).loadProjects(any(SwProject.class));
    }

    /**
     * 合法排序参数应被放行，并且业务层收到的是已转换的列名（{@code t.XXX}），
     * 证明净化结果真正传到了下游。
     */
    @Test
    public void shouldPassSanitizedColumnToService() {
        when(swProjectAppService.loadProjects(any(SwProject.class))).thenReturn(new PageResp());

        SwProject request = new SwProject();
        request.setSortName("createTime");
        request.setSortOrder("DESC");

        BwResult result = controller.load(request);

        assertEquals("合法请求必须成功", BwResult.SUCCESS, result.getCode());
        assertEquals("业务层应收到转换后的列名", "t.CREATE_TIME", request.getSortName());
        assertEquals("业务层应收到归一后的方向", "desc", request.getSortOrder());
        verify(swProjectAppService, times(1)).loadProjects(request);
    }

    /**
     * 不传排序参数时应正常放行，走 Mapper 的默认排序分支。
     */
    @Test
    public void shouldAllowRequestWithoutSortParams() {
        when(swProjectAppService.loadProjects(any(SwProject.class))).thenReturn(new PageResp());

        BwResult result = controller.load(new SwProject());

        assertEquals("无排序参数必须成功", BwResult.SUCCESS, result.getCode());
        verify(swProjectAppService, times(1)).loadProjects(any(SwProject.class));
    }

    /**
     * 请求体为 {@code null} 时不得抛异常（净化器需容忍空模型）。
     */
    @Test
    public void shouldTolerateNullRequestBody() {
        when(swProjectAppService.loadProjects(any())).thenReturn(new PageResp());

        BwResult result = controller.load(null);

        assertEquals("空请求体必须成功", BwResult.SUCCESS, result.getCode());
    }

    /**
     * 业务层抛异常时应转成失败态，而不是把 500 抛给前端。
     */
    @Test
    public void shouldConvertServiceExceptionToFail() {
        when(swProjectAppService.loadProjects(any(SwProject.class)))
                .thenThrow(new IllegalStateException("数据库连接失败"));

        BwResult result = controller.load(new SwProject());

        assertNotEquals("必须返回失败态", BwResult.SUCCESS, result.getCode());
        assertTrue("应带出异常信息", result.getMsg() != null);
        assertEquals("dto 不应有数据", null, result.getData());
    }
}
