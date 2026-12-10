package com.bw.test.matchjob.controller;

import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.core.dto.PageResp;
import com.bw.framework.dto.BwResult;
import com.bw.test.matchjob.dto.CandidateVO;
import com.bw.test.matchjob.dto.JobMatchVO;
import com.bw.test.matchjob.dto.MatchRunResp;
import com.bw.test.matchjob.dto.MatchSummaryVO;
import com.bw.test.matchjob.dto.StdJobVO;
import com.bw.test.matchjob.dto.UnmatchedVO;
import com.bw.test.matchjob.txn.SwJobMatchAppService;
import com.bw.test.matchjob.txn.SwStdJobRefAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 作业匹配 Controller 接线验证（设计 03 §5.2.1 / §5.2.2 / §5.2.4~§5.2.7）。
 *
 * <p><b>为什么需要这层测试</b>：覆盖 {@code ExtendController#load} 后，框架原本的
 * 「VO 投影」与「排序白名单校验」都不再自动生效，二者必须由 Controller 自证
 * <b>接线正确</b>——防「实现了但没接线」。同时验证非法排序参数在到达业务层前即被拒绝
 * （ORDER BY 注入面）。</p>
 *
 * @author 开发工程师
 */
public class SwJobMatchControllerTest {

    /** 作业匹配应用服务替身。 */
    private SwJobMatchAppService appService;

    /** 标准作业条目应用服务替身。 */
    private SwStdJobRefAppService stdJobAppService;

    /** 被测：匹配结果控制器。 */
    private SwJobMatchController controller;

    /** 被测：标准作业条目控制器。 */
    private SwStdJobRefController stdJobController;

    /** 真实净化器（其自身行为由 S1 的单测覆盖，此处验证接线）。 */
    private SortParamSanitizer sanitizer;

    /**
     * 手工装配被测对象与替身。
     */
    @Before
    public void setUp() {
        appService = mock(SwJobMatchAppService.class);
        stdJobAppService = mock(SwStdJobRefAppService.class);
        sanitizer = new SortParamSanitizer();

        controller = new SwJobMatchController();
        inject(controller, "swJobMatchAppService", appService);
        inject(controller, "sortParamSanitizer", sanitizer);

        stdJobController = new SwStdJobRefController();
        inject(stdJobController, "swStdJobRefAppService", stdJobAppService);
        inject(stdJobController, "sortParamSanitizer", sanitizer);
    }

    /**
     * 通过反射注入私有字段。
     *
     * @param target 目标对象
     * @param field  字段名
     * @param value  字段值
     */
    private void inject(Object target, String field, Object value) {
        try {
            java.lang.reflect.Field declared = target.getClass().getDeclaredField(field);
            declared.setAccessible(true);
            declared.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("注入字段失败: " + field, e);
        }
    }

    // ---------- load 覆盖：VO 投影 + 排序净化 ----------

    /**
     * 合法请求：返回 VO 分页，且业务层收到的是<b>已净化</b>的排序参数。
     */
    @Test
    public void loadShouldProjectVoAndSanitizeSort() {
        PageResp<JobMatchVO> page = new PageResp<JobMatchVO>();
        JobMatchVO vo = new JobMatchVO();
        vo.setId("M1");
        page.setItems(Collections.singletonList(vo));
        page.setCount(1);
        when(appService.loadMatches(any(SwJobMatch.class))).thenReturn(page);

        SwJobMatch request = new SwJobMatch();
        request.setProjectId("P1");
        request.setSortName("createTime");
        request.setSortOrder("DESC");

        BwResult result = controller.load(request);

        assertNotNull(result);
        assertEquals(1, ((PageResp) result.getData()).getCount());
        // 净化后：方向转小写，字段转 t.UPPER_SNAKE
        assertEquals("t.CREATE_TIME", request.getSortName());
        assertEquals("desc", request.getSortOrder());
    }

    /**
     * 非法排序字段：必须被拒绝，且业务层<b>不被调用</b>（注入串绝不透传 Mapper）。
     */
    @Test
    public void loadWithIllegalSortNameShouldBeRejected() {
        SwJobMatch request = new SwJobMatch();
        request.setProjectId("P1");
        request.setSortName("id; drop table t_sw_job_match");

        BwResult result = controller.load(request);

        assertNotNull(result);
        verify(appService, never()).loadMatches(any(SwJobMatch.class));
    }

    /**
     * 非法排序方向：必须被拒绝。
     */
    @Test
    public void loadWithIllegalSortOrderShouldBeRejected() {
        SwJobMatch request = new SwJobMatch();
        request.setSortName("createTime");
        request.setSortOrder("asc, (select 1)");

        BwResult result = controller.load(request);

        assertNotNull(result);
        verify(appService, never()).loadMatches(any(SwJobMatch.class));
    }

    // ---------- run ----------

    /**
     * 触发匹配：成功时透出回执。
     */
    @Test
    public void runShouldReturnResp() {
        MatchRunResp resp = new MatchRunResp();
        resp.setProjectId("P1");
        resp.setStatus("SUCCESS");
        resp.setMatchedCount(3);
        when(appService.matchAll("P1", "ALL")).thenReturn(resp);

        BwResult result = controller.run("P1", "ALL");

        assertNotNull(result.getData());
        assertEquals(3, ((MatchRunResp) result.getData()).getMatchedCount());
    }

    /**
     * 触发匹配：库不可用时失败文案必须原样透出（不包装成通用「系统繁忙」）。
     */
    @Test
    public void runShouldPassThroughLibraryDownMessage() {
        when(appService.matchAll(anyString(), any())).thenThrow(
                new IllegalStateException(SwJobMatchAppService.MSG_QUOTA_LIB_DOWN));

        BwResult result = controller.run("P1", "ALL");

        assertNotNull(result);
        assertTrue(String.valueOf(result.getMsg())
                .contains(SwJobMatchAppService.MSG_QUOTA_LIB_DOWN));
    }

    // ---------- unmatched / candidates / summary ----------

    /**
     * 未匹配清单：透出列表。
     */
    @Test
    public void unmatchedShouldReturnList() {
        UnmatchedVO vo = new UnmatchedVO();
        vo.setUnmatchReason("关键字无命中");
        when(appService.unmatched("P1", null)).thenReturn(Collections.singletonList(vo));

        BwResult<List<UnmatchedVO>> result = controller.unmatched("P1", null);

        assertEquals(1, result.getData().size());
        assertEquals("关键字无命中", result.getData().get(0).getUnmatchReason());
    }

    /**
     * 候选查看：透出候选列表。
     */
    @Test
    public void candidatesShouldReturnList() {
        CandidateVO vo = new CandidateVO();
        vo.setJobId("J1");
        vo.setSelected(true);
        when(appService.candidates("M1")).thenReturn(Collections.singletonList(vo));

        BwResult<List<CandidateVO>> result = controller.candidates("M1");

        assertEquals(1, result.getData().size());
        assertTrue(result.getData().get(0).isSelected());
    }

    /**
     * 匹配汇总：透出汇总对象。
     */
    @Test
    public void summaryShouldReturnVo() {
        MatchSummaryVO vo = new MatchSummaryVO();
        vo.setQuotaTotal(10);
        vo.setMultiCandidateCount(2);
        when(appService.summary("P1")).thenReturn(vo);

        BwResult<MatchSummaryVO> result = controller.summary("P1");

        assertEquals(10, result.getData().getQuotaTotal());
        assertEquals(2, result.getData().getMultiCandidateCount());
    }

    // ---------- 标准作业条目：load 覆盖 ----------

    /**
     * 标准作业条目加载：返回 VO 分页并净化排序参数。
     */
    @Test
    public void stdJobLoadShouldProjectVoAndSanitizeSort() {
        PageResp<StdJobVO> page = new PageResp<StdJobVO>();
        StdJobVO vo = new StdJobVO();
        vo.setJobCode("JOB-1");
        List<StdJobVO> items = new ArrayList<StdJobVO>();
        items.add(vo);
        page.setItems(items);
        page.setCount(1);
        when(stdJobAppService.loadStdJobs(any(SwStdJobRef.class))).thenReturn(page);

        SwStdJobRef request = new SwStdJobRef();
        request.setJobCode("JOB-1");
        request.setSortName("jobCode");
        request.setSortOrder("ASC");

        BwResult result = stdJobController.load(request);

        assertEquals(1, ((PageResp) result.getData()).getCount());
        assertEquals("t.JOB_CODE", request.getSortName());
        assertEquals("asc", request.getSortOrder());
    }

    /**
     * 标准作业条目加载：非法排序字段必须被拒绝。
     */
    @Test
    public void stdJobLoadWithIllegalSortNameShouldBeRejected() {
        SwStdJobRef request = new SwStdJobRef();
        request.setSortName("password from t_base_operator");

        BwResult result = stdJobController.load(request);

        assertNotNull(result);
        verify(stdJobAppService, never()).loadStdJobs(any(SwStdJobRef.class));
    }
}
