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

    // ---------- 注册路径断言（DP-03-API-3 回归防线） ----------

    /**
     * <b>🔴 DP-03-API-3 回归防线</b>：断言 {@code index} 实际注册路径为
     * <b>三段</b> {@code /matchjob/match/index.do}，与前端 {@code api/matchjob.js} 一致。
     *
     * <p><b>为什么必须用反射而非肉眼核对</b>：Spring MVC 的注册路径是「类级
     * {@code @RequestMapping} × 方法级 {@code @PostMapping}」拼接的结果，且
     * <b>继承来的方法也参与注册</b>。若子类只覆盖 {@code load} 给了 {@code /match/load.do}、
     * 却不覆盖 {@code index}，{@code index} 会以父类的裸 {@code index} 注册成
     * <b>两段</b> {@code /matchjob/index}——注解本身看着「很像对的」，只有把拼接结果算出来
     * 才能发现段数不对。{@code useSuffixPatternMatch} 只能裁掉 {@code .do} 后缀，
     * <b>不能跨段补全</b>，故这种错位在生产上必然是 404。</p>
     *
     * <p><b>断言口径</b>：取 {@link SwJobMatchController} 类上声明的 {@code index} 方法
     * （{@code getDeclaredMethod} 保证是本类声明的覆盖版本，而非继承版），
     * 把类级前缀与方法级 value 拼成完整路径逐字符比对。</p>
     */
    @Test
    public void indexShouldRegisterAtThreeSegmentPath() {
        assertEquals("/matchjob/match/index.do", resolveRegisteredPath("index"));
    }

    /**
     * 同口径断言 {@code load} 仍注册在三段路径，防止后续改动把两者再次拆开。
     */
    @Test
    public void loadShouldRegisterAtThreeSegmentPath() {
        assertEquals("/matchjob/match/load.do", resolveRegisteredPath("load"));
    }

    /**
     * 断言 {@code SwStdJobRefController#index} 的注册路径与前端
     * {@code api/matchjob.js} 调用的 {@code /matchjob/stdJob/index.do} 的<b>段数一致</b>，
     * 故仅靠可被裁掉的 {@code .do} 后缀即可命中（该路径不属 7 个 DP 契约，此处作口径确认）。
     *
     * <p><b>与 {@code SwJobMatchController} 的关键区别</b>：本控制器的 {@code index}
     * <b>未覆盖</b>，直接继承父类（方法级注解值即裸 {@code index}，
     * <b>不带前导斜杠</b>）；类级前缀 {@code /matchjob/stdJob} 与之拼接得
     * {@code /matchjob/stdJob/index}。Spring 的 {@code AntPathMatcher} 会规范化
     * 「有前缀、无前导斜杠」的组合（{@code /matchjob/stdJob} + {@code index} →
     * {@code /matchjob/stdJob/index}），故以下按<b>规范化后</b>的形态断言，
     * 并额外显式校验段数——段数才是「前端能否命中」的真正判据。</p>
     */
    @Test
    public void stdJobIndexShouldRegisterAtStdJobPath() {
        String raw = resolveInheritedRegisteredPathOf(SwStdJobRefController.class, "index", SwStdJobRef.class);
        // Spring 会把「前缀 + 无前导斜杠的方法值」规范化为带斜杠形态
        String normalized = raw.replaceAll("([^/])index$", "$1/index");
        assertEquals("/matchjob/stdJob/index", normalized);

        // 核心判据：与前端 URL 的段数必须一致（去掉可裁剪的 .do 后缀后逐段比较）
        String frontend = "/matchjob/stdJob/index.do";
        assertEquals("index 与前端 URL 段数必须一致，否则必然 404",
                segments(normalized), segments(frontend.substring(0, frontend.length() - ".do".length())));
    }

    /**
     * 取路径的段数（按 {@code /} 切分并忽略空段）。
     *
     * @param path 路径
     * @return 段数
     */
    private int segments(String path) {
        int count = 0;
        for (String part : path.split("/")) {
            if (!part.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /**
     * 计算「类级前缀 + 方法级 value」拼接结果，方法可来自<b>父类</b>。
     *
     * <p>{@link #resolveRegisteredPath(String)} 用 {@code getDeclaredMethod} 只查本类声明，
     * 用于断言「确实覆盖了」；本方法改为按方法名在<b>整个继承链</b>上查找，以断言
     * 「未覆盖时继承版的注册路径」——两者语义不同，不可混用。</p>
     *
     * <p><b>为什么不能按精确入参类型查</b>：父类 {@code ExtendController<T>} 的
     * {@code index(T)} 在字节码层面已擦除为 {@code index(IBaseModel)}，
     * 以 {@code SwStdJobRef.class} 查 {@code getMethod} 必然 {@code NoSuchMethodException}。
     * 故按方法名 + 单参数匹配，取继承链上第一个命中者。</p>
     *
     * @param controllerClass 控制器类型
     * @param methodName      方法名
     * @param paramType       方法入参类型的期望属主（用于校验兼容性）
     * @return 类级前缀与方法级 value 拼接后的完整路径
     */
    private String resolveInheritedRegisteredPathOf(Class<?> controllerClass, String methodName,
                                                    Class<?> paramType) {
        org.springframework.web.bind.annotation.RequestMapping classMapping =
                org.springframework.core.annotation.AnnotatedElementUtils
                        .findMergedAnnotation(controllerClass,
                                org.springframework.web.bind.annotation.RequestMapping.class);
        assertNotNull("控制器必须声明类级 @RequestMapping", classMapping);
        String classPath = classMapping.value().length > 0 ? classMapping.value()[0] : "";

        java.lang.reflect.Method matched = null;
        Class<?> current = controllerClass;
        while (current != null && current != Object.class && matched == null) {
            for (java.lang.reflect.Method candidate : current.getDeclaredMethods()) {
                if (!candidate.getName().equals(methodName) || candidate.getParameterTypes().length != 1) {
                    continue;
                }
                // 擦除后父类入参为 IBaseModel，故只要求「实参类型可赋给形参类型」
                if (candidate.getParameterTypes()[0].isAssignableFrom(paramType)
                        || paramType.isAssignableFrom(candidate.getParameterTypes()[0])) {
                    matched = candidate;
                    break;
                }
            }
            current = current.getSuperclass();
        }
        if (matched == null) {
            throw new IllegalStateException(
                    controllerClass.getSimpleName() + " 及其父类均无单参数方法 " + methodName);
        }

        org.springframework.web.bind.annotation.RequestMapping methodMapping =
                org.springframework.core.annotation.AnnotatedElementUtils
                        .findMergedAnnotation(matched, org.springframework.web.bind.annotation.RequestMapping.class);
        assertNotNull("方法必须声明 @PostMapping / @RequestMapping", methodMapping);
        String methodPath = methodMapping.value().length > 0 ? methodMapping.value()[0] : "";
        return classPath + methodPath;
    }

    /**
     * 计算某方法在本类上的「类级前缀 + 方法级 value」拼接结果。
     *
     * @param methodName 方法名（必须是本类声明的，不含继承）
     * @return 完整注册路径
     */
    private String resolveRegisteredPath(String methodName) {
        return resolveRegisteredPathOf(SwJobMatchController.class, methodName);
    }

    /**
     * 计算指定控制器类上某方法的完整注册路径。
     *
     * <p><b>边界</b>：仅支持方法级 {@code @PostMapping / @RequestMapping} 带单个 String value
     * 的形态（本仓库全部控制器都属该形态）；多 value 或正则模板不在本断言的覆盖范围，
     * 若未来出现须扩展本方法而非放宽断言。</p>
     *
     * @param controllerClass 控制器类型
     * @param methodName      方法名
     * @return 类级前缀与方法级 value 拼接后的完整路径
     */
    private String resolveRegisteredPathOf(Class<?> controllerClass, String methodName) {
        org.springframework.web.bind.annotation.RequestMapping classMapping =
                org.springframework.core.annotation.AnnotatedElementUtils
                        .findMergedAnnotation(controllerClass,
                                org.springframework.web.bind.annotation.RequestMapping.class);
        assertNotNull("控制器必须声明类级 @RequestMapping", classMapping);
        String classPath = classMapping.value().length > 0 ? classMapping.value()[0] : "";

        java.lang.reflect.Method method;
        try {
            method = controllerClass.getDeclaredMethod(methodName, SwJobMatch.class);
        } catch (NoSuchMethodException e) {
            try {
                // SwStdJobRefController 的 index 入参是 SwStdJobRef
                method = controllerClass.getDeclaredMethod(methodName, SwStdJobRef.class);
            } catch (NoSuchMethodException inner) {
                throw new IllegalStateException(
                        controllerClass.getSimpleName() + " 未声明方法 " + methodName, inner);
            }
        }

        org.springframework.web.bind.annotation.RequestMapping methodMapping =
                org.springframework.core.annotation.AnnotatedElementUtils
                        .findMergedAnnotation(method, org.springframework.web.bind.annotation.RequestMapping.class);
        assertNotNull("方法必须声明 @PostMapping / @RequestMapping", methodMapping);
        String methodPath = methodMapping.value().length > 0 ? methodMapping.value()[0] : "";
        return classPath + methodPath;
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

    // ---------- index 委托链路 ----------

    /**
     * {@code index} 覆盖方法必须把字典链路接通：委托 {@code super.index(...)} 后
     * 链路能走到 AppService 的 {@code getDics} 并返回成功包装（设计 §5.2.3 / §6.3）。
     *
     * <p><b>为什么这条测试不可省</b>：{@code index} 覆盖后方法体是 {@code super.index(...)}，
     * 链路能否出字典取决于 <b>AppService 的 {@code getDics} 与本类 {@code getBaseAppService}</b>
     * 是否正确接线。只断言路径可达（上一条）而不断言委托链路，会漏掉「路径对了但下拉为空」，
     * 而那正是 PM 指出的 DP-03-BIND-1/2/3 失效现象本身。</p>
     *
     * <p><b>实现说明</b>：用 {@code spy} 拦截 AppService 的 {@code getDics} 固定字典内容，
     * 不依赖其字段注入（字典构造逻辑已由
     * {@code SwJobMatchAppServiceTest#getDicsShouldMatchFrontendPropsAndDictValues} 覆盖）。</p>
     */
    @Test
    public void indexShouldDelegateAndReachGetDics() {
        List<com.bw.core.dto.BwDicItems> dics = new ArrayList<com.bw.core.dto.BwDicItems>();
        dics.add(new com.bw.core.dto.BwDicItems("sourceType",
                Collections.singletonList(Collections.singletonMap("value", "QUOTA"))));
        dics.add(new com.bw.core.dto.BwDicItems("matchStatus",
                Collections.singletonList(Collections.singletonMap("value", "MATCHED"))));

        // 用 spy 包住替身，让框架 buildIndexMain → getDics 能拿到可控的字典内容
        SwJobMatchAppService spiedService = org.mockito.Mockito.spy(new SwJobMatchAppService());
        org.mockito.Mockito.doReturn(dics).when(spiedService)
                .getDics(org.mockito.ArgumentMatchers.anyString(), any(SwJobMatch.class));

        SwJobMatchController wired = new SwJobMatchController();
        inject(wired, "swJobMatchAppService", spiedService);
        inject(wired, "sortParamSanitizer", sanitizer);

        BwResult result = wired.index(new SwJobMatch());

        assertNotNull("index 必须返回结果包装", result);
        // 委托链路确实走到了 getDics——这是两个下拉数据源能取到值的唯一前提
        org.mockito.Mockito.verify(spiedService)
                .getDics(org.mockito.ArgumentMatchers.anyString(), any(SwJobMatch.class));
    }
}
