package com.bw.test.result.controller;

import com.bw.core.dto.PageResp;
import com.bw.framework.ServiceLocator;
import com.bw.framework.dto.BwResult;
import com.bw.framework.util.SpringContextConfig;
import com.bw.test.result.dto.ExportBatchRequest;
import com.bw.test.result.dto.ExportOneRequest;
import com.bw.test.result.dto.ExportProgressQuery;
import com.bw.test.result.dto.ExportProgressVO;
import com.bw.test.result.dto.ExportableProjectQuery;
import com.bw.test.result.dto.ExportableProjectVO;
import com.bw.test.result.dto.ResultCompareQuery;
import com.bw.test.result.dto.ResultCompareVO;
import com.bw.test.result.dto.ResultIndexQuery;
import com.bw.test.result.dto.ResultIndexVO;
import com.bw.test.result.dto.ResultMaterialQuery;
import com.bw.test.result.dto.ResultMaterialVO;
import com.bw.test.result.support.ExportGateChecker;
import com.bw.test.result.support.ExportSubmitOutcome;
import com.bw.test.result.txn.SwResultAppService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwResultController} 的接口层单元测试（设计 06 §5.2.1~§5.2.7 契约、§5.2.3 异常处理行）。
 *
 * <p><b>本类验什么</b>：Controller 只做「参数接收 + 三态结局写出 + 统一结果包装」，
 * 故断言全部落在<b>响应形态</b>上，而不是取数口径（口径由
 * {@code SwResultAppServiceQueryTest} / {@code ExportGateCheckerTest} 覆盖）：
 * ① 五个 JSON 接口的成功包装（{@code code=0} 且 {@code data} 就是事务层返回的那个对象，
 * 用 {@code assertSame} 证明「没有中途复制/丢字段」）与参数类失败包装
 * （{@code code=1} 且 {@code msg} 逐字等于异常文案）；
 * ② 两个文件流接口的<b>三态</b>——拒绝态（200 + 失败 JSON、不出下载头）、
 * 任务态（200 + 含 {@code taskId} 的进度 JSON、不出文件流）、
 * 文件态（下载头 + 文件字节，文件名按框架 {@code encodeDownloadFileName} 的
 * URL 编码口径逐字对齐）；
 * ③ 异常收口——事务层抛非参数异常时写 <b>500 + {@code code=EXPORT_ERROR}</b> 的错误体
 * 且 {@code msg}/{@code message} 双字段都是「导出失败，请稍后重试」（不透出内部信息）；
 * 响应已提交时<b>只记日志、不再 reset/写体</b>；
 * ④ {@code finally} 一定调用 {@code deleteTempFile}（拒绝态与异常态也一样，不留半成品）；
 * ⑤ 注解契约（7 个 {@code @PostMapping} 路径、{@code @RequestBody(required = false)}、
 * 文件流接口 {@code void} 签名）与私有常量 {@code EXPORT_ERROR} 的防漂移反射断言。</p>
 *
 * <p><b>不起 Spring 容器的两个前置（缺一必炸，位置不能挪）</b>：
 * ① {@code ControllerUtil.printJson / downFile} 内部经 {@code JSonUtil.toJSonString}
 * 走 {@code ServiceLocator.getService(ObjectMapper.class)}，无上下文即
 * {@code NullPointerException}，故每个用例前把只含一个 {@code ObjectMapper} 单例的
 * {@link GenericApplicationContext} 交给 {@link ServiceLocator}
 * （{@code JSonUtil} 首次解析后会把 mapper 缓存在静态字段，后续用例不再回查）；
 * ② {@code ControllerUtil} 的<b>类初始化</b>会执行
 * {@code SpringContextConfig.getProp("sys.type")}，其静态 {@code Environment} 为空时
 * 直接 {@code ExceptionInInitializerError}（整个类都不可用），故必须先
 * {@link SpringContextConfig#setEnvironment} 塞一个空的 {@link MockEnvironment}
 * ——属性取不到返回 {@code null}，{@code appType != "single"}，跨域暴露头分支不进入，
 * 正是单测想要的形态。</p>
 *
 * @author 开发工程师
 */
public class SwResultControllerTest {

    /** 设计 §5.2.3 / §5.2.5 异常处理行的错误码（与被测类私有常量逐字核对，见常量用例）。 */
    private static final String CODE_EXPORT_ERROR = "EXPORT_ERROR";

    /** 设计 §5.2.3 / §5.2.5 逐字规定的导出失败统一文案。 */
    private static final String MSG_EXPORT_FAIL = "导出失败，请稍后重试";

    /** 框架成功码字面量（{@code BwResult.SUCCESS}）；断言写字面量以防常量口径漂移。 */
    private static final String CODE_OK = "0";

    /** 框架失败码字面量（{@code BwResult.FAIL}）。 */
    private static final String CODE_FAIL = "1";

    /** 设计 §5.2.1 参数类失败文案（工程 ID 为空）。 */
    private static final String MSG_NO_PROJECT = "工程ID不能为空";

    /** 设计 §5.2.4 参数类失败文案（任务 ID 为空）。 */
    private static final String MSG_NO_TASK = "任务标识不能为空";

    /** 设计 §5.2.3 / §5.2.4 异步提交回执（任务态 JSON 的 message）。 */
    private static final String MSG_TASK_SUBMITTED = "导出任务已提交，完成后可在下载中心获取";

    /** 成果页初始化：工程不存在的失败文案（事务层 {@code initIndex} 逐字口径）。 */
    private static final String MSG_PROJECT_NOT_FOUND = "工程不存在：P404";

    /** 对比成果输出应用服务替身（本类唯一协作者，反射注入）。 */
    @Mock
    private SwResultAppService swResultAppService;

    /** 被测控制器。 */
    private SwResultController controller;

    /** Servlet 请求替身（供框架下载工具读 User-Agent 判定文件名编码方式）。 */
    private MockHttpServletRequest servletRequest;

    /** Servlet 响应替身（断言状态码、下载头与响应体的唯一依据）。 */
    private MockHttpServletResponse servletResponse;

    /** 解析响应体的 JSON 读取器（断言字段值而非整串包含，避免子串假阳性）。 */
    private final ObjectMapper jsonReader = new ObjectMapper();

    /** 用例内创建的真实临时文件，统一在 {@link #cleanTempFiles()} 删除。 */
    private final List<File> tempFiles = new ArrayList<File>();

    /**
     * 装配被测对象，并铺平框架工具类的两处容器依赖。
     *
     * <p><b>顺序要求</b>：{@code SpringContextConfig.setEnvironment} 必须早于本类第一次
     * 触碰 {@code ControllerUtil}（其类初始化读 {@code bwapp.sys.type}）；
     * {@code ServiceLocator.setApplicationContext} 必须早于第一次
     * {@code JSonUtil.toJSonString}。两者都在 {@code @Before} 里，早于任何用例方法体。</p>
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);

        GenericApplicationContext context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("objectMapper", new ObjectMapper());
        context.refresh();
        ServiceLocator.setApplicationContext(context);

        SpringContextConfig.setEnvironment(new MockEnvironment());

        controller = new SwResultController();
        ReflectionTestUtils.setField(controller, "swResultAppService", swResultAppService);
        servletRequest = new MockHttpServletRequest();
        servletResponse = new MockHttpServletResponse();
    }

    /**
     * 删除用例内落在磁盘上的临时文件（{@code deleteTempFile} 是替身，不会真删）。
     */
    @After
    public void cleanTempFiles() {
        for (File file : tempFiles) {
            if (file != null && file.exists()) {
                file.delete();
            }
        }
        tempFiles.clear();
    }

    // ==================== §5.2.1 接口 1：compare/load.do ====================

    /**
     * §5.2.1 成功态：{@code code=0} 且 {@code data} 就是事务层返回的分页对象本身。
     *
     * <p>用 {@code assertSame} 而非 {@code assertEquals}：接口层若中途复制
     * （例如重新 new 一个 PageResp 只搬 items），{@code count} 最容易丢，
     * 引用同一性是「没有复制」的最强证据。</p>
     */
    @Test
    public void loadCompareShouldReturnCodeZeroAndSamePageObject() {
        ResultCompareQuery request = new ResultCompareQuery();
        request.setProjectId("P1");
        PageResp<ResultCompareVO> page = new PageResp<ResultCompareVO>();
        page.setCount(137L);
        page.setItems(Collections.singletonList(new ResultCompareVO()));
        when(swResultAppService.loadCompare(request)).thenReturn(page);

        BwResult<PageResp<ResultCompareVO>> result = controller.loadCompare(request);

        assertEquals(CODE_OK, result.getCode());
        assertSame("接口层不得复制或重建事务层返回体", page, result.getData());
        verify(swResultAppService, times(1)).loadCompare(request);
    }

    /**
     * §5.2.1 失败态：事务层抛 {@link IllegalArgumentException}（工程 ID 为空 / 非法排序参数）时
     * 必须转成 {@code code=1} 且 {@code msg} 逐字透出，<b>不向上抛</b>。
     *
     * <p>「HTTP 仍是 200」在本层等价于「方法正常返回、异常没漏给容器」——
     * 返回值由 Spring MVC 序列化，状态码不会被改成 4xx/5xx；
     * 一旦异常逃逸，本用例会以异常失败收场，故不吞异常本身就是断言。</p>
     */
    @Test
    public void loadCompareShouldConvertIllegalArgumentToFailBody() {
        ResultCompareQuery request = new ResultCompareQuery();

        when(swResultAppService.loadCompare(request))
                .thenThrow(new IllegalArgumentException(MSG_NO_PROJECT));

        BwResult<PageResp<ResultCompareVO>> result = controller.loadCompare(request);

        assertEquals(CODE_FAIL, result.getCode());
        assertEquals("参数类文案必须逐字透出，不能包成「系统繁忙」", MSG_NO_PROJECT, result.getMsg());
        assertNull(result.getData());
    }

    // ==================== §5.2.2 接口 2：material/load.do ====================

    /**
     * §5.2.2 成功态：材料明细分页原样透出（未匹配行的价差 {@code null} 由接口层保留，不填 0）。
     */
    @Test
    public void loadMaterialShouldReturnCodeZeroAndSamePageObject() {
        ResultMaterialQuery request = new ResultMaterialQuery();
        request.setProjectId("P1");
        PageResp<ResultMaterialVO> page = new PageResp<ResultMaterialVO>();
        page.setCount(2L);
        ResultMaterialVO unmatched = new ResultMaterialVO();
        unmatched.setMaterialName("铜铝过渡板");
        page.setItems(Collections.singletonList(unmatched));
        when(swResultAppService.loadMaterial(request)).thenReturn(page);

        BwResult<PageResp<ResultMaterialVO>> result = controller.loadMaterial(request);

        assertEquals(CODE_OK, result.getCode());
        assertSame(page, result.getData());
        assertNull("未匹配行的匹配名不得被接口层填成占位值",
                ((ResultMaterialVO) result.getData().getItems().get(0)).getMatchedName());
    }

    /**
     * §5.2.2 失败态：{@code IllegalArgumentException} 转 {@code code=1}，文案逐字。
     */
    @Test
    public void loadMaterialShouldConvertIllegalArgumentToFailBody() {
        ResultMaterialQuery request = new ResultMaterialQuery();
        when(swResultAppService.loadMaterial(request))
                .thenThrow(new IllegalArgumentException(MSG_NO_PROJECT));

        BwResult<PageResp<ResultMaterialVO>> result = controller.loadMaterial(request);

        assertEquals(CODE_FAIL, result.getCode());
        assertEquals(MSG_NO_PROJECT, result.getMsg());
    }

    // ==================== §5.2.4 接口 4：exportProgress.do ====================

    /**
     * §5.2.4 成功态：进度对象透出，且接口层负责把请求体<b>拆成 taskId</b> 传给事务层
     * （{@code request == null ? null : request.getTaskId()}）——拆包语义由 verify 钉住。
     */
    @Test
    public void exportProgressShouldUnwrapTaskIdAndReturnSameVo() {
        ExportProgressQuery request = new ExportProgressQuery();
        request.setTaskId("TASK-77");
        ExportProgressVO progress = runningProgress("TASK-77", 80);
        when(swResultAppService.exportProgress("TASK-77")).thenReturn(progress);

        BwResult<ExportProgressVO> result = controller.exportProgress(request);

        assertEquals(CODE_OK, result.getCode());
        assertSame(progress, result.getData());
        verify(swResultAppService, times(1)).exportProgress("TASK-77");
    }

    /**
     * §5.2.4 失败态：任务标识为空转 {@code code=1} +「任务标识不能为空」。
     */
    @Test
    public void exportProgressShouldConvertIllegalArgumentToFailBody() {
        ExportProgressQuery request = new ExportProgressQuery();
        when(swResultAppService.exportProgress(null)).thenThrow(new IllegalArgumentException(MSG_NO_TASK));

        BwResult<ExportProgressVO> result = controller.exportProgress(request);

        assertEquals(CODE_FAIL, result.getCode());
        assertEquals(MSG_NO_TASK, result.getMsg());
    }

    // ==================== §5.2.6 接口 6：index.do ====================

    /**
     * §5.2.6 成功态：初始化视图透出，且接口层把 {@code projectId} 拆出来传给事务层。
     */
    @Test
    public void indexShouldUnwrapProjectIdAndReturnSameVo() {
        ResultIndexQuery request = new ResultIndexQuery();
        request.setProjectId("P1");
        ResultIndexVO vo = new ResultIndexVO();
        vo.setProjectStatus("DONE");
        vo.setCanExport(true);
        vo.setCanViewReport(true);
        when(swResultAppService.initIndex("P1")).thenReturn(vo);

        BwResult<ResultIndexVO> result = controller.index(request);

        assertEquals(CODE_OK, result.getCode());
        assertSame(vo, result.getData());
        assertTrue("门禁开关必须原样透出（前端据此置灰导出按钮）", result.getData().isCanExport());
        verify(swResultAppService, times(1)).initIndex("P1");
    }

    /**
     * §5.2.6 失败态：工程不存在转 {@code code=1}，「工程不存在：X」逐字透出（便于定位路由参数）。
     */
    @Test
    public void indexShouldConvertProjectNotFoundToFailBody() {
        ResultIndexQuery request = new ResultIndexQuery();
        request.setProjectId("P404");
        when(swResultAppService.initIndex("P404"))
                .thenThrow(new IllegalArgumentException(MSG_PROJECT_NOT_FOUND));

        BwResult<ResultIndexVO> result = controller.index(request);

        assertEquals(CODE_FAIL, result.getCode());
        assertEquals(MSG_PROJECT_NOT_FOUND, result.getMsg());
    }

    // ==================== §5.2.7 接口 7：exportableProjects.do ====================

    /**
     * §5.2.7 成功态：可导出工程清单分页透出（{@code selectable} 逐行给出，接口层不复算门禁）。
     */
    @Test
    public void exportableProjectsShouldReturnCodeZeroAndSamePageObject() {
        ExportableProjectQuery request = new ExportableProjectQuery();
        request.setProjectName("变电站");
        PageResp<ExportableProjectVO> page = new PageResp<ExportableProjectVO>();
        ExportableProjectVO row = new ExportableProjectVO();
        row.setProjectId("P1");
        row.setSelectable(true);
        page.setItems(Collections.singletonList(row));
        page.setCount(1L);
        when(swResultAppService.exportableProjects(request)).thenReturn(page);

        BwResult<PageResp<ExportableProjectVO>> result = controller.exportableProjects(request);

        assertEquals(CODE_OK, result.getCode());
        assertSame(page, result.getData());
        assertTrue(result.getData().getItems().get(0).isSelectable());
    }

    /**
     * §5.2.7 失败态：参数类异常同样转 {@code code=1} 且文案逐字。
     *
     * <p>此处文案是构造的（本接口当前无必填校验），断言点是「任何
     * {@code IllegalArgumentException} 的文案都原样成为 {@code msg}」这条接口层规则本身。</p>
     */
    @Test
    public void exportableProjectsShouldConvertIllegalArgumentToFailBody() {
        ExportableProjectQuery request = new ExportableProjectQuery();
        when(swResultAppService.exportableProjects(request))
                .thenThrow(new IllegalArgumentException("工程名称过长，请缩短后重试"));

        BwResult<PageResp<ExportableProjectVO>> result = controller.exportableProjects(request);

        assertEquals(CODE_FAIL, result.getCode());
        assertEquals("工程名称过长，请缩短后重试", result.getMsg());
    }

    // ==================== 请求体为 null（@RequestBody(required = false)） ====================

    /**
     * 请求体为 {@code null} 时接口层<b>不 NPE</b>，且把 {@code null} <b>原样</b>交给事务层：
     * 三个查询接口都没有在接口层造默认条件（造了就会出现「接口层默认全量」的第二套口径），
     * 空值语义统一由事务层判定（{@code loadCompare} 会抛「工程ID不能为空」，
     * {@code exportableProjects} 按无条件分页查询）。
     */
    @Test
    public void nullRequestBodyShouldBePassedThroughWithoutNpe() {
        BwResult<PageResp<ResultCompareVO>> compare = controller.loadCompare(null);
        BwResult<PageResp<ResultMaterialVO>> material = controller.loadMaterial(null);
        BwResult<PageResp<ExportableProjectVO>> projects = controller.exportableProjects(null);

        assertEquals(CODE_OK, compare.getCode());
        assertNull(compare.getData());
        assertEquals(CODE_OK, material.getCode());
        assertNull(material.getData());
        assertEquals(CODE_OK, projects.getCode());
        assertNull(projects.getData());

        verify(swResultAppService, times(1)).loadCompare(null);
        verify(swResultAppService, times(1)).loadMaterial(null);
        verify(swResultAppService, times(1)).exportableProjects(null);
    }

    /**
     * {@code exportProgress} / {@code index} 的 null 请求体：三元式
     * {@code request == null ? null : request.getXxx()} 不 NPE，且传给事务层的是 {@code null}，
     * 由事务层给出「不能为空」的失败态（设计 §5.2.6「比在参数绑定阶段直接 400 更可定位」）。
     */
    @Test
    public void nullRequestBodyOnUnwrappedEndpointsShouldYieldFailBody() {
        when(swResultAppService.exportProgress(null)).thenThrow(new IllegalArgumentException(MSG_NO_TASK));
        when(swResultAppService.initIndex(null)).thenThrow(new IllegalArgumentException(MSG_NO_PROJECT));

        BwResult<ExportProgressVO> progress = controller.exportProgress(null);
        BwResult<ResultIndexVO> index = controller.index(null);

        assertEquals(CODE_FAIL, progress.getCode());
        assertEquals(MSG_NO_TASK, progress.getMsg());
        assertEquals(CODE_FAIL, index.getCode());
        assertEquals(MSG_NO_PROJECT, index.getMsg());
        verify(swResultAppService, times(1)).exportProgress(null);
        verify(swResultAppService, times(1)).initIndex(null);
    }

    /**
     * 非参数类异常（如 DB 不可用）<b>故意不被接口层吞掉</b>：§5.2.1 明确
     * 「其余异常交框架全局异常处理兜底并记日志」。
     *
     * <p>这条用例锁住边界：接口层只吞 {@link IllegalArgumentException}，
     * 若后续有人加一个 {@code catch (Exception)}，5 个 JSON 接口会把系统异常伪装成
     * 业务失败态，全局异常处理与告警同时失效。</p>
     */
    @Test
    public void unexpectedRuntimeExceptionShouldEscapeJsonEndpoint() {
        when(swResultAppService.loadCompare((ResultCompareQuery) null))
                .thenThrow(new IllegalStateException("数据库连接池已耗尽"));
        try {
            controller.loadCompare(null);
            fail("非参数异常必须交框架全局异常处理，接口层不得吞掉");
        } catch (IllegalStateException expected) {
            assertEquals("数据库连接池已耗尽", expected.getMessage());
        }
    }

    // ==================== §5.2.3 接口 3：exportBatch.do 三态 ====================

    /**
     * §5.2.3 三态之一「门禁拒绝」：必须写 <b>HTTP 200 + {@code code=1}</b> 的 JSON，
     * {@code msg} 为设计逐字文案，且<b>未写文件流</b>
     * （响应类型是 JSON 而不是 {@code application/octet-stream}，也没有 {@code Content-Disposition}）。
     *
     * <p>为什么不是 4xx：前端 {@code responseType: 'blob'} 的拦截器只在 200 +
     * {@code content-type: application/json} 时解析出 {@code code/msg} 弹提示；
     * 改成非 200 会走通用错误分支，「所选工程无对比结果可导出」这类需求文案就丢了。</p>
     */
    @Test
    public void exportBatchRejectedShouldWriteFailJsonWithoutFileStream() {
        ExportBatchRequest request = new ExportBatchRequest();
        request.setExportScope("FILTERED");
        when(swResultAppService.exportBatch(request))
                .thenReturn(ExportSubmitOutcome.reject(ExportGateChecker.MSG_NO_COMPARE_RESULT));

        controller.exportBatch(request, servletRequest, servletResponse);

        assertFailJsonBody(servletResponse, ExportGateChecker.MSG_NO_COMPARE_RESULT);
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    /**
     * §5.2.3 三态之二「转后台任务」：写 200 + {@code code=0} 的成功体，
     * {@code data} 是含 {@code taskId} 的进度对象（前端据此开始轮询 exportProgress.do），
     * 同样<b>不得出现下载头</b>——否则 blob 会被前端当文件落盘。
     */
    @Test
    public void exportBatchTaskShouldWriteProgressJsonWithoutFileStream() {
        ExportBatchRequest request = new ExportBatchRequest();
        request.setExportScope("ALL");
        ExportProgressVO progress = runningProgress("TASK-88", 80);
        when(swResultAppService.exportBatch(request)).thenReturn(ExportSubmitOutcome.task(progress));

        controller.exportBatch(request, servletRequest, servletResponse);

        assertEquals(HttpServletResponse.SC_OK, servletResponse.getStatus());
        assertTrue(servletResponse.getContentType().startsWith("application/json"));
        assertNull("任务态绝不能带下载头", servletResponse.getHeader("Content-Disposition"));
        JsonNode body = jsonBody(servletResponse);
        assertEquals(CODE_OK, body.path("code").asText());
        assertEquals("TASK-88", body.path("data").path("taskId").asText());
        assertEquals(ExportProgressVO.STATUS_RUNNING, body.path("data").path("status").asText());
        assertEquals(80, body.path("data").path("total").asInt());
        assertEquals(MSG_TASK_SUBMITTED, body.path("data").path("message").asText());
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    /**
     * §5.2.3 三态之三「同步出文件」：经 {@code ControllerUtil.downFile} 写出
     * 下载头 + 文件字节（逐字节比对），文件名按框架
     * {@code encodeDownloadFileName} 的 UTF-8 URL 编码口径断言
     * （无 User-Agent 时走 URLEncoder 分支），并且 {@code finally} 删除临时文件。
     *
     * @throws Exception 构造临时文件与 URL 编码时的受检异常
     */
    @Test
    public void exportBatchFileShouldWriteDownloadStreamAndCleanTempFile() throws Exception {
        ExportBatchRequest request = new ExportBatchRequest();
        request.setExportScope("MANUAL");
        request.setProjectIds(Collections.singletonList("P1"));
        byte[] bytes = xlsxLikeBytes();
        File temp = newTempFileWithContent(bytes);
        String fileName = "作业对比成果_批量导出_20240506120000.xlsx";
        when(swResultAppService.exportBatch(request))
                .thenReturn(ExportSubmitOutcome.file(temp, fileName, null));

        controller.exportBatch(request, servletRequest, servletResponse);

        assertEquals(HttpServletResponse.SC_OK, servletResponse.getStatus());
        assertTrue("文件流必须是框架统一的二进制类型",
                servletResponse.getContentType().startsWith("application/octet-stream"));
        assertEquals("attachment;filename=" + URLEncoder.encode(fileName, "UTF-8"),
                servletResponse.getHeader("Content-Disposition"));
        assertEquals(String.valueOf(bytes.length), servletResponse.getHeader("Content-Length"));
        assertArrayEquals("响应体必须就是临时文件的字节", bytes, servletResponse.getContentAsByteArray());
        verify(swResultAppService, times(1)).deleteTempFile(temp);
    }

    /**
     * §5.2.3 参数校验失败（事务层抛 {@link IllegalArgumentException}）与门禁拒绝<b>同构</b>：
     * 200 + 失败 JSON、不出文件、临时文件清理照样执行。
     */
    @Test
    public void exportBatchIllegalArgumentShouldWriteFailJson() {
        ExportBatchRequest request = new ExportBatchRequest();
        request.setExportScope("MIXED");
        when(swResultAppService.exportBatch(request))
                .thenThrow(new IllegalArgumentException("不支持的导出范围：MIXED"));

        controller.exportBatch(request, servletRequest, servletResponse);

        assertFailJsonBody(servletResponse, "不支持的导出范围：MIXED");
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    /**
     * §5.2.3「请求体缺失」：接口层不 NPE，按事务层「未选范围」的拒绝文案写 200 + 失败 JSON。
     *
     * <p>真实链路是 {@code exportBatch(null)} 内部把 {@code null} 归一成空请求体后由
     * {@code ExportGateChecker} 拒绝（口径见 {@code ExportGateCheckerTest}）；
     * 本用例只钉接口层两件事——null 透传不 NPE、拒绝文案写成 200 失败体。</p>
     */
    @Test
    public void exportBatchWithNullRequestShouldBeRejectedWithoutNpe() {
        when(swResultAppService.exportBatch((ExportBatchRequest) null))
                .thenReturn(ExportSubmitOutcome.reject(ExportGateChecker.MSG_NO_SCOPE));

        controller.exportBatch(null, servletRequest, servletResponse);

        assertFailJsonBody(servletResponse, ExportGateChecker.MSG_NO_SCOPE);
        verify(swResultAppService, times(1)).exportBatch((ExportBatchRequest) null);
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    /**
     * §5.2.3 异常处理行：事务层抛非参数异常（写盘中途失败等）时接口层必须自己收口——
     * <b>500</b> + {@code code=EXPORT_ERROR}，{@code msg} 与 {@code message} 都是
     * 「导出失败，请稍后重试」（前者给框架拦截器，后者给 axios 非 2xx 分支），
     * 内部原因（异常文案）<b>绝不进响应体</b>；{@code finally} 仍删临时文件。
     *
     * <p>为什么不能交全局异常处理：它会把响应改写成 200 的普通 JSON，
     * 前端把「下载成功但内容为空」当成导出成功。</p>
     */
    @Test
    public void exportBatchServiceExceptionShouldWrite500ExportErrorBodyWithoutLeak() {
        ExportBatchRequest request = new ExportBatchRequest();
        when(swResultAppService.exportBatch(request)).thenThrow(new RuntimeException("临时目录不可写：/opt/bw/tmp"));

        controller.exportBatch(request, servletRequest, servletResponse);

        assertExportErrorBody(servletResponse);
        assertFalse("内部原因不得透出给用户侧", rawBody(servletResponse).contains("临时目录不可写"));
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    /**
     * 响应<b>已开始提交</b>（下载头/部分文件流已发出）时只能记日志：
     * 不得再 {@code reset()}（真实容器会抛 {@code IllegalStateException}）、
     * 不得改状态码、不得写响应体。
     *
     * <p><b>为什么必须用替身记录调用而不只看状态码/响应体</b>：光断言「状态仍是 200、
     * 响应体仍为空」是<b>假阳性</b>——即便守卫被删掉，{@code reset()} 抛出的
     * {@code IllegalStateException} 也会被 {@code writeExportError} 自己的
     * {@code catch (RuntimeException)} 吞掉，结果形态看起来一样。
     * 故用 {@link CommittedResponseProbe} 把「有没有试图改写响应」显式记下来。</p>
     */
    @Test
    public void exportBatchShouldNotRewriteCommittedResponse() {
        ExportBatchRequest request = new ExportBatchRequest();
        CommittedResponseProbe probe = new CommittedResponseProbe();
        when(swResultAppService.exportBatch(request)).thenThrow(new RuntimeException("下载中途客户端断连"));

        controller.exportBatch(request, servletRequest, probe);

        assertEquals("已提交后不得再 reset（真实容器会抛 IllegalStateException）", 0, probe.resetCount);
        assertEquals("已提交后不得再改状态码", 0, probe.statusCount);
        assertEquals("已提交后不得再取 writer 写错误体", 0, probe.writerCount);
        assertEquals("已提交后不得再写任何字节", 0, probe.getContentAsByteArray().length);
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    /**
     * {@code downFile} 抛 {@link IOException}（此处用「临时文件已不存在」构造
     * {@code FileNotFoundException}，等价于写盘中途断）：同样落到 500 失败体，
     * <b>不向上抛</b>，且 {@code finally} 仍把该文件交给事务层删除。
     *
     * <p>这比「不可写文件」稳定：不依赖文件系统权限，也不会被安全策略影响。</p>
     *
     * @throws Exception URL 编码等受检异常
     */
    @Test
    public void exportBatchDownFileIoExceptionShouldWrite500ExportErrorBody() throws Exception {
        ExportBatchRequest request = new ExportBatchRequest();
        File missing = missingTempFile();
        assertFalse("前置条件：该文件必须不存在", missing.exists());
        when(swResultAppService.exportBatch(request))
                .thenReturn(ExportSubmitOutcome.file(missing, "作业对比成果_批量导出.xlsx", null));

        controller.exportBatch(request, servletRequest, servletResponse);

        assertExportErrorBody(servletResponse);
        verify(swResultAppService, times(1)).deleteTempFile(missing);
    }

    // ==================== §5.2.5 接口 5：exportOne.do ====================

    /**
     * §5.2.5 拒绝态（未完成门禁）：200 + 失败 JSON、不出文件流，临时文件清理照样执行。
     */
    @Test
    public void exportOneRejectedShouldWriteFailJsonWithoutFileStream() {
        ExportOneRequest request = new ExportOneRequest();
        request.setProjectId("P9");
        request.setExportContents(Collections.singletonList("COMPARE"));
        when(swResultAppService.exportOne(request))
                .thenReturn(ExportSubmitOutcome.reject("工程尚未处理完成，暂不可导出"));

        controller.exportOne(request, servletRequest, servletResponse);

        assertFailJsonBody(servletResponse, "工程尚未处理完成，暂不可导出");
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    /**
     * §5.2.5 成功态：出文件流（含「_无对比数据」标记的空表文件名同样要能下载），
     * 文件名按 URL 编码口径断言，临时文件在 {@code finally} 删除。
     *
     * <p>与批量导出的差异：单工程<b>恒为同步</b>，只有「文件流 / 失败 JSON」两态。</p>
     *
     * @throws Exception 构造临时文件与 URL 编码时的受检异常
     */
    @Test
    public void exportOneFileShouldWriteDownloadStreamAndCleanTempFile() throws Exception {
        ExportOneRequest request = new ExportOneRequest();
        request.setProjectId("P1");
        request.setExportContents(Collections.singletonList("MATERIAL"));
        byte[] bytes = xlsxLikeBytes();
        File temp = newTempFileWithContent(bytes);
        String fileName = "某变电站工程_对比成果_20240506120001_无对比数据.xlsx";
        when(swResultAppService.exportOne(request))
                .thenReturn(ExportSubmitOutcome.file(temp, fileName, "本工程无对比数据，已导出空表"));

        controller.exportOne(request, servletRequest, servletResponse);

        assertEquals(HttpServletResponse.SC_OK, servletResponse.getStatus());
        assertTrue(servletResponse.getContentType().startsWith("application/octet-stream"));
        assertEquals("attachment;filename=" + URLEncoder.encode(fileName, "UTF-8"),
                servletResponse.getHeader("Content-Disposition"));
        assertArrayEquals(bytes, servletResponse.getContentAsByteArray());
        verify(swResultAppService, times(1)).deleteTempFile(temp);
    }

    /**
     * §5.2.5「请求体缺失」：接口层不 NPE；事务层按「工程ID不能为空」抛参数异常，
     * 接口层转 200 + 失败 JSON（与门禁拒绝同构），并照常清理临时文件。
     */
    @Test
    public void exportOneWithNullRequestShouldBeRejectedWithoutNpe() {
        when(swResultAppService.exportOne((ExportOneRequest) null))
                .thenThrow(new IllegalArgumentException(MSG_NO_PROJECT));

        controller.exportOne(null, servletRequest, servletResponse);

        assertFailJsonBody(servletResponse, MSG_NO_PROJECT);
        verify(swResultAppService, times(1)).exportOne((ExportOneRequest) null);
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    /**
     * §5.2.5 异常处理行（与 §5.2.3 同一收口）：事务层抛非参数异常 → 500 + 错误体，
     * 文案逐字且不泄露内部信息。
     */
    @Test
    public void exportOneServiceExceptionShouldWrite500ExportErrorBodyWithoutLeak() {
        ExportOneRequest request = new ExportOneRequest();
        request.setProjectId("P1");
        when(swResultAppService.exportOne(request)).thenThrow(new IllegalStateException("导出写文件失败"));

        controller.exportOne(request, servletRequest, servletResponse);

        assertExportErrorBody(servletResponse);
        assertFalse("内部原因不得透出给用户侧", rawBody(servletResponse).contains("导出写文件失败"));
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    /**
     * 源码事实：{@code exportOne} 只判 {@code isRejected()}，<b>没有</b> {@code isTask()} 分支
     * （单工程恒为同步）。若上游误传 TASK 结局，接口层会拿 {@code null} 文件出流，
     * {@code downFile} 抛 {@code FileNotFoundException} → 落 500 失败体，
     * 而<b>不是</b>「成功形态的空文件」。
     *
     * <p>本用例把这条防御边界钉住：将来若真给单工程加异步，必须显式改接口层，
     * 不能悄悄退化成空文件。</p>
     */
    @Test
    public void exportOneTaskOutcomeIsUnsupportedAndFallsBackToErrorBody() {
        ExportOneRequest request = new ExportOneRequest();
        request.setProjectId("P1");
        when(swResultAppService.exportOne(request))
                .thenReturn(ExportSubmitOutcome.task(runningProgress("TASK-99", 5)));

        controller.exportOne(request, servletRequest, servletResponse);

        assertExportErrorBody(servletResponse);
        assertNull("绝不能写出下载头", servletResponse.getHeader("Content-Disposition"));
        verify(swResultAppService, times(1)).deleteTempFile((File) null);
    }

    // ==================== 契约防漂移（常量与注解） ====================

    /**
     * 私有常量逐字核对：错误码 {@code EXPORT_ERROR} 与设计 §5.2.3 一致，
     * 失败文案与 §5.2.3 / §5.2.5 逐字一致。
     *
     * <p>两者都是 {@code private static final}，前端契约与文案评审都要读它们，
     * 故用反射钉住：改名或改文案时必须同时改动设计文档与本用例。</p>
     *
     * @throws Exception 反射读取字段失败
     */
    @Test
    public void privateExportErrorConstantsShouldMatchDesignVerbatim() throws Exception {
        assertEquals(CODE_EXPORT_ERROR, readPrivateStaticString("CODE_EXPORT_ERROR"));
        assertEquals(MSG_EXPORT_FAIL, readPrivateStaticString("MSG_EXPORT_FAIL"));
    }

    /**
     * 🔴 注册路径逐字断言（防路径漂移）：7 个接口的「类级 {@code @RequestMapping} ×
     * 方法级 {@code @PostMapping}」拼接结果必须与设计 §5.2.1~§5.2.7 完全一致。
     *
     * <p>Spring MVC 注册的是拼接结果，改类级前缀或漏掉 {@code .do} 后缀都会让前端
     * 整片 404，而注解肉眼看着「很像对的」，只有把拼接结果算出来才能发现。</p>
     */
    @Test
    public void registeredPathsShouldMatchDesignContractVerbatim() {
        Map<String, String> expected = new LinkedHashMap<String, String>();
        expected.put("loadCompare", "/result/compare/load.do");
        expected.put("loadMaterial", "/result/material/load.do");
        expected.put("exportBatch", "/result/exportBatch.do");
        expected.put("exportProgress", "/result/exportProgress.do");
        expected.put("exportOne", "/result/exportOne.do");
        expected.put("index", "/result/index.do");
        expected.put("exportableProjects", "/result/exportableProjects.do");

        assertEquals("接口数量必须是 7（设计 §5.1）", 7, expected.size());
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            assertEquals("接口 " + entry.getKey() + " 的注册路径与设计不一致",
                    entry.getValue(), registeredPath(entry.getKey()));
        }
    }

    /**
     * 五个 JSON 接口的签名契约：入参只有请求体一个参数，且
     * {@code @RequestBody(required = false)}——这是「请求体缺失不得在参数绑定阶段 400」
     * 的前提（缺了它，本类的 null 分支永远不会被执行）。
     */
    @Test
    public void jsonEndpointsShouldTakeSingleOptionalBodyAndReturnBwResult() {
        Map<String, Class<?>> expected = new LinkedHashMap<String, Class<?>>();
        expected.put("loadCompare", ResultCompareQuery.class);
        expected.put("loadMaterial", ResultMaterialQuery.class);
        expected.put("exportProgress", ExportProgressQuery.class);
        expected.put("index", ResultIndexQuery.class);
        expected.put("exportableProjects", ExportableProjectQuery.class);

        for (Map.Entry<String, Class<?>> entry : expected.entrySet()) {
            Method method = findControllerMethod(entry.getKey(), 1);
            assertSame(entry.getKey() + " 的返回类型必须是 BwResult", BwResult.class, method.getReturnType());
            assertSame(entry.getKey() + " 的请求体类型漂移", entry.getValue(), method.getParameterTypes()[0]);
            assertOptionalBody(entry.getKey(), method);
        }
    }

    /**
     * 两个文件流接口的签名契约：返回 {@code void}、三参数
     * {@code (请求体, HttpServletRequest, HttpServletResponse)}，请求体同样可选。
     *
     * <p>{@code void} 是「由本类自己写响应流」的形态标记；若被改成交给返回值渲染，
     * 文件流与三态响应全部会失效。</p>
     */
    @Test
    public void fileEndpointsShouldBeVoidWithServletArguments() {
        Map<String, Class<?>> expected = new LinkedHashMap<String, Class<?>>();
        expected.put("exportBatch", ExportBatchRequest.class);
        expected.put("exportOne", ExportOneRequest.class);

        for (Map.Entry<String, Class<?>> entry : expected.entrySet()) {
            Method method = findControllerMethod(entry.getKey(), 3);
            assertEquals(entry.getKey() + " 必须返回 void 以自写响应流",
                    void.class, method.getReturnType());
            assertArrayEquals(entry.getKey() + " 的方法签名漂移",
                    new Class<?>[] {entry.getValue(), HttpServletRequest.class, HttpServletResponse.class},
                    method.getParameterTypes());
            assertOptionalBody(entry.getKey(), method);
        }
    }

    // ==================== 私有 helper ====================

    /**
     * 断言「200 + 失败态 JSON 且没有出文件流」：状态码、响应类型、无下载头、
     * {@code code=1}、{@code msg} 逐字。
     *
     * @param response    被测响应
     * @param expectedMsg 设计规定的拒绝文案
     */
    private void assertFailJsonBody(MockHttpServletResponse response, String expectedMsg) {
        assertEquals("门禁/校验失败必须仍是 200", HttpServletResponse.SC_OK, response.getStatus());
        assertNotNull("必须显式声明响应类型", response.getContentType());
        assertTrue("拒绝态响应类型必须是 JSON", response.getContentType().startsWith("application/json"));
        assertNull("拒绝态绝不能带下载头", response.getHeader("Content-Disposition"));
        JsonNode body = jsonBody(response);
        assertEquals(CODE_FAIL, body.path("code").asText());
        assertEquals("拒绝文案必须逐字（前端直接展示该串）", expectedMsg, body.path("msg").asText());
    }

    /**
     * 断言 §5.2.3 / §5.2.5 的异常错误体：500 + {@code code=EXPORT_ERROR}
     * 且 {@code msg}、{@code message} 双字段都是「导出失败，请稍后重试」。
     *
     * @param response 被测响应
     */
    private void assertExportErrorBody(MockHttpServletResponse response) {
        assertEquals("导出异常必须写 500，不能伪装成 200",
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR, response.getStatus());
        JsonNode body = jsonBody(response);
        assertEquals(CODE_EXPORT_ERROR, body.path("code").asText());
        assertEquals(MSG_EXPORT_FAIL, body.path("msg").asText());
        assertEquals("axios 非 2xx 分支读 message，两个字段都得给", MSG_EXPORT_FAIL, body.path("message").asText());
    }

    /**
     * 读取响应体原文（把 {@code getContentAsString()} 的受检异常转成断言失败，
     * 让用例方法不必为了 IO 声明 {@code throws}）。
     *
     * @param response 被测响应
     * @return 按响应字符集解码后的响应体（未写出时为空串）
     */
    private String rawBody(MockHttpServletResponse response) {
        try {
            return response.getContentAsString();
        } catch (IOException e) {
            throw new IllegalStateException("读取响应体失败", e);
        }
    }

    /**
     * 把响应体按 UTF-8 读成 JSON 树（{@code printJson} 会 {@code setCharacterEncoding("UTF-8")}，
     * 故 {@code getContentAsString()} 即按 UTF-8 解码）。
     *
     * <p>读不成 JSON 时抛带原文的异常，便于定位「响应被写成了文件流」这类形态错误。</p>
     *
     * @param response 被测响应
     * @return JSON 树
     */
    private JsonNode jsonBody(MockHttpServletResponse response) {
        String text = rawBody(response);
        assertFalse("响应体不应为空", text.isEmpty());
        try {
            return jsonReader.readTree(text);
        } catch (IOException e) {
            throw new IllegalStateException("响应体不是合法 JSON：" + text, e);
        }
    }

    /**
     * 构造一段确定性的「类 xlsx」字节（ZIP 魔数 + 定长载荷），供逐字节比对响应流。
     *
     * @return 文件字节
     * @throws IOException UTF-8 编码不可用
     */
    private byte[] xlsxLikeBytes() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[] {'P', 'K', 3, 4});
        out.write("sw-result-export-payload-0123456789".getBytes("UTF-8"));
        return out.toByteArray();
    }

    /**
     * 创建带内容的真实临时文件并登记到 {@link #tempFiles} 以便用例后删除
     * （被测代码里的 {@code deleteTempFile} 是替身，不会真的删盘）。
     *
     * @param content 文件内容
     * @return 临时文件
     * @throws IOException 写盘失败
     */
    private File newTempFileWithContent(byte[] content) throws IOException {
        File file = File.createTempFile("sw-result-ctl-", ".xlsx");
        tempFiles.add(file);
        FileOutputStream out = new FileOutputStream(file);
        try {
            out.write(content);
        } finally {
            out.close();
        }
        return file;
    }

    /**
     * 构造一个「确定不存在」的临时目录内文件，用于稳定复现 {@code downFile}
     * 打开文件流时的 {@code FileNotFoundException}。
     *
     * @return 不存在的文件句柄
     */
    private File missingTempFile() {
        return new File(System.getProperty("java.io.tmpdir"),
                "sw-result-ctl-missing-" + System.nanoTime() + ".xlsx");
    }

    /**
     * 构造「进行中」的进度对象（任务态 JSON 的 data）。
     *
     * @param taskId 任务 ID
     * @param total  待导出工程总数
     * @return 进度 VO（含设计 §5.2.3 的提交回执文案）
     */
    private ExportProgressVO runningProgress(String taskId, int total) {
        ExportProgressVO vo = new ExportProgressVO();
        vo.setTaskId(taskId);
        vo.setStatus(ExportProgressVO.STATUS_RUNNING);
        vo.setTotal(total);
        vo.setDone(0);
        vo.setPercent(0);
        vo.setMessage(MSG_TASK_SUBMITTED);
        return vo;
    }

    /**
     * 计算「类级 {@code @RequestMapping} 前缀 + 方法级 {@code @PostMapping} 值」的拼接结果。
     *
     * <p>类级注解用 {@code getDeclaredAnnotation} 读取，确保前缀确实声明在本类上
     * （而非从父类继承来的意外形态）；方法级只认 {@code @PostMapping}，
     * 与 7 个接口的声明方式一致。</p>
     *
     * @param methodName 接口方法名
     * @return 完整注册路径
     */
    private String registeredPath(String methodName) {
        RequestMapping classMapping = SwResultController.class.getDeclaredAnnotation(RequestMapping.class);
        assertNotNull("SwResultController 必须声明类级 @RequestMapping", classMapping);
        assertEquals("类级前缀只能有一个", 1, classMapping.value().length);

        Method method = findControllerMethod(methodName, -1);
        PostMapping postMapping = method.getAnnotation(PostMapping.class);
        assertNotNull(method.getName() + " 必须声明 @PostMapping", postMapping);
        assertEquals("方法级路径只能有一个", 1, postMapping.value().length);
        return classMapping.value()[0] + postMapping.value()[0];
    }

    /**
     * 按方法名取本类声明的接口方法（本类 7 个接口方法名互不重复）。
     *
     * @param methodName 方法名
     * @param paramCount 期望入参个数，传 {@code -1} 表示不校验
     * @return 唯一命中的方法
     */
    private Method findControllerMethod(String methodName, int paramCount) {
        List<Method> matched = new ArrayList<Method>();
        for (Method method : SwResultController.class.getDeclaredMethods()) {
            if (!method.getName().equals(methodName)) {
                continue;
            }
            if (paramCount >= 0 && method.getParameterTypes().length != paramCount) {
                continue;
            }
            matched.add(method);
        }
        assertEquals("方法名必须唯一确定一个接口：" + methodName, 1, matched.size());
        return matched.get(0);
    }

    /**
     * 断言接口第一个参数的 {@code @RequestBody(required = false)}。
     *
     * <p>这是「请求体缺失时进业务方法给出可定位的失败态」而不是被 Spring
     * 在绑定阶段判 400 的唯一保障，故与路径断言同等重要。</p>
     *
     * @param methodName 接口方法名（仅用于失败信息）
     * @param method     接口方法
     */
    private void assertOptionalBody(String methodName, Method method) {
        RequestBody requestBody = method.getParameters()[0].getAnnotation(RequestBody.class);
        assertNotNull(methodName + " 的请求体参数必须声明 @RequestBody", requestBody);
        assertFalse(methodName + " 必须允许请求体缺失（required = false）", requestBody.required());
    }

    /**
     * 反射读取被测类的私有静态字符串常量。
     *
     * @param fieldName 字段名
     * @return 常量值
     * @throws NoSuchFieldException 常量已被删除或改名（本身就是契约破坏）
     * @throws IllegalAccessException 反射受限
     */
    private String readPrivateStaticString(String fieldName)
            throws NoSuchFieldException, IllegalAccessException {
        Field field = SwResultController.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return (String) field.get(null);
    }

    /**
     * 记录「是否还试图改写响应」的已提交响应替身。
     *
     * <p>只用 {@code MockHttpServletResponse#setCommitted(true)} 会留下假阳性：
     * 断言「状态仍是 200、响应体仍为空」时，即便 {@code writeExportError} 的提交守卫
     * 被删掉，{@code reset()} 抛出的 {@code IllegalStateException} 也会沿着
     * {@code catch} 块逃到 {@code exportBatch} 外层——但那要看容器是否真的拒绝改写，
     * 光看最终形态并不直观。本替身在父类真实提交语义之上把「有没有调用过改写方法」
     * 显式计数，让「已提交即只记日志、绝不回写」成为可证伪的断言。</p>
     */
    private static final class CommittedResponseProbe extends MockHttpServletResponse {

        /** 调用 {@code reset()} 的次数。 */
        private int resetCount;

        /** 调用 {@code setStatus(int)} 的次数。 */
        private int statusCount;

        /** 调用 {@code getWriter()} 的次数（{@code printJson} 写体的必经入口）。 */
        private int writerCount;

        /**
         * 构造一个「容器视角下已提交」的响应：父类标记同步置位，
         * 因此真的调用 {@code reset()} 会抛 {@code IllegalStateException}，
         * 与真实容器的行为一致。
         */
        private CommittedResponseProbe() {
            setCommitted(true);
        }

        /**
         * 记录 reset 尝试，并沿用父类「已提交不得 reset」的抛异常语义。
         */
        @Override
        public void reset() {
            resetCount++;
            super.reset();
        }

        /**
         * 记录状态码改写尝试。
         *
         * @param sc 期望写入的状态码
         */
        @Override
        public void setStatus(int sc) {
            statusCount++;
            super.setStatus(sc);
        }

        /**
         * 记录取 writer 写体的尝试。
         *
         * @return 父类 writer
         * @throws UnsupportedEncodingException 编码不支持
         */
        @Override
        public PrintWriter getWriter() throws UnsupportedEncodingException {
            writerCount++;
            return super.getWriter();
        }
    }
}
