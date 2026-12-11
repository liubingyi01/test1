package com.bw.test.result.txn;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.result.dto.CompareQueryParam;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.dto.MaterialQueryParam;
import com.bw.biz.result.dto.ProjectQueryParam;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.BwDicItems;
import com.bw.core.dto.PageResp;
import com.bw.core.template.service.BaseTemplateRuleEnum;
import com.bw.core.template.service.SourceTemplateProvider;
import com.bw.test.result.dto.ExportProgressVO;
import com.bw.test.result.dto.ExportableProjectQuery;
import com.bw.test.result.dto.ExportableProjectVO;
import com.bw.test.result.dto.ResultCompareQuery;
import com.bw.test.result.dto.ResultCompareVO;
import com.bw.test.result.dto.ResultIndexVO;
import com.bw.test.result.dto.ResultMaterialQuery;
import com.bw.test.result.dto.ResultMaterialVO;
import com.bw.test.result.support.ExportDictTexts;
import com.bw.test.result.support.ExportProgressHolder;
import com.bw.test.submission.support.SortParamSanitizer;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwResultAppService} 只读查询侧单元测试（设计 06 §5.2.1 / §5.2.2 / §5.2.4 /
 * §5.2.6 / §5.2.7，即接口 1、2、4、6、7）。
 *
 * <p><b>覆盖点</b>：必填校验与分页口径（{@code pageOffset} 优先于 {@code pageNo}、页大小
 * 夹到 1~100、{@code count==0} 不查列表、总数与列表同源）；排序参数在取数<b>之前</b>被白名单
 * 拒绝（05 册返修根因）；BR-002「只查不算」——实体到 VO 逐字段透传、空值不填 0 也不填「—」；
 * §5.2.6 门禁开关恒等于「工程已 DONE」、五个字典项的前端字段名逐字对齐、字典异常降级不阻断；
 * §5.2.7 的 {@code selectable} 即 BR-003 口径；§5.2.4 未知任务兜底失败态、有附件才给下载地址。</p>
 *
 * <p><b>测试替身策略</b>：查询服务 / 工程服务 / 字典提供者 / 字典翻译器用 Mockito 替身；
 * {@link SortParamSanitizer}（纯规则）与 {@link ExportProgressHolder}（进程内纯状态）用
 * <b>真实实例</b>——前者才能证明非法排序真被拦下，后者才能断言进度真读自持有器。
 * 私有 {@code @Autowired} 字段一律 {@link ReflectionTestUtils#setField} 注入，不启 Spring 容器。</p>
 *
 * @author 开发工程师
 */
public class SwResultAppServiceQueryTest {

    /** 只读查询服务替身（本模块唯一取数入口）。 */
    @Mock
    private ISwResultQueryService swResultQueryService;

    /** 工程服务替身（读处理状态与失败原因）。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 字典选项提供者替身（框架组件）。 */
    @Mock
    private SourceTemplateProvider sourceTemplateProvider;

    /** 字典翻译器替身（状态中文名）。 */
    @Mock
    private ExportDictTexts exportDictTexts;

    /** 被测事务层。 */
    private SwResultAppService svc;

    /** 真实进度持有器：进度查询必须读到真实状态。 */
    private ExportProgressHolder progressHolder;

    /** 装配事务层：查询侧协作者逐个注入，导出侧字段留空以证明查询链路不碰它们。 */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        progressHolder = new ExportProgressHolder();
        svc = new SwResultAppService();
        ReflectionTestUtils.setField(svc, "swResultQueryService", swResultQueryService);
        ReflectionTestUtils.setField(svc, "swProjectService", swProjectService);
        ReflectionTestUtils.setField(svc, "sourceTemplateProvider", sourceTemplateProvider);
        ReflectionTestUtils.setField(svc, "exportDictTexts", exportDictTexts);
        ReflectionTestUtils.setField(svc, "sortParamSanitizer", new SortParamSanitizer());
        ReflectionTestUtils.setField(svc, "progressHolder", progressHolder);
        ReflectionTestUtils.setField(svc, "asyncThreshold", 50);
    }

    /** §5.2.1 必填校验：工程 ID 空白直接拒绝，且在触达查询服务之前返回（防全表扫描）。 */
    @Test
    public void shouldRejectBlankProjectIdBeforeAnyQuery() {
        ResultCompareQuery query = new ResultCompareQuery();
        query.setProjectId("   ");
        try {
            svc.loadCompare(query);
            fail("工程ID为空必须拒绝");
        } catch (IllegalArgumentException e) {
            assertEquals("文案逐字（与 05 册一致）", "工程ID不能为空", e.getMessage());
        }
        verify(swResultQueryService, never()).countCompare(any(CompareQueryParam.class));
        verify(swResultQueryService, never()).queryComparePage(any(CompareQueryParam.class));
    }

    /** §5.2.1 空结果：总数为 0 不再查列表，{@code items} 为空集合而非 {@code null}。 */
    @Test
    public void shouldSkipListQueryWhenCountIsZero() {
        when(swResultQueryService.countCompare(any(CompareQueryParam.class))).thenReturn(0);
        PageResp<ResultCompareVO> page = svc.loadCompare(compareQuery("P1"));
        assertEquals("总数原样透出", 0L, page.getCount());
        assertNotNull("空页也要给集合，前端不必判空", page.getItems());
        assertTrue(page.getItems().isEmpty());
        verify(swResultQueryService, never()).queryComparePage(any(CompareQueryParam.class));
    }

    /** §5.2.1 分页口径：框架键名 {@code pageOffset}（1-based）折算行偏移，筛选值去空白。 */
    @Test
    public void shouldConvertPageOffsetToRowOffset() {
        ResultCompareQuery query = compareQuery("P1");
        query.setPageOffset(Integer.valueOf(2));
        query.setPageSize(Integer.valueOf(20));
        query.setThresholdFlag("  OVER_THRESHOLD  ");
        when(swResultQueryService.countCompare(any(CompareQueryParam.class))).thenReturn(0);
        svc.loadCompare(query);
        CompareQueryParam param = captureCompareParam();
        assertEquals("行偏移 =（页码-1）×页大小", 20, param.getBeginNum().intValue());
        assertEquals(20, param.getPageSize().intValue());
        assertEquals("筛选值需去空白后入参", "OVER_THRESHOLD", param.getThresholdFlag());
        assertNull("未填的造价类型不得写成空串", param.getCostFileType());
    }

    /**
     * §5.2.1 页码兼容：调用方只按设计键名 {@code pageNo} 翻页时也必须生效。
     *
     * <p>框架 {@code BaseModel#setPageOffset} 会把 {@code null} 归一成 1，运行期
     * {@code pageOffset} 永不为 {@code null}，所以这里<b>不能</b>用 {@code setPageOffset(null)}
     * 造「缺失」场景（会直接 NPE）——只设 {@code pageNo}，让 {@code pageOffset} 停在默认值 1，
     * 正是接口测试只发设计键名时的真实形态。</p>
     */
    @Test
    public void shouldFallBackToPageNoWhenPageOffsetMissing() {
        ResultCompareQuery query = compareQuery("P1");
        query.setPageNo(Integer.valueOf(3));
        query.setPageSize(Integer.valueOf(10));
        when(swResultQueryService.countCompare(any(CompareQueryParam.class))).thenReturn(0);
        svc.loadCompare(query);
        CompareQueryParam param = captureCompareParam();
        assertEquals("只给 pageNo 时按 pageNo 折算行偏移", 20, param.getBeginNum().intValue());
        assertEquals(10, param.getPageSize().intValue());
    }

    /** §5.2.1 键名冲突：{@code pageOffset} 与 {@code pageNo} 都给真实页码时框架键名胜出。 */
    @Test
    public void shouldPreferPageOffsetWhenBothPageKeysPresent() {
        ResultCompareQuery query = compareQuery("P1");
        query.setPageOffset(Integer.valueOf(2));
        query.setPageNo(Integer.valueOf(5));
        query.setPageSize(Integer.valueOf(20));
        when(swResultQueryService.countCompare(any(CompareQueryParam.class))).thenReturn(0);
        svc.loadCompare(query);
        assertEquals("pageOffset 优先，不被 pageNo 覆盖", 20,
                captureCompareParam().getBeginNum().intValue());
    }

    /** §5.2.1「默认 20 / 上限 100」：超上限夹到 100、非正值回默认 20，防大页拖垮库。 */
    @Test
    public void shouldClampPageSizeToUpperBoundAndDefault() {
        when(swResultQueryService.countCompare(any(CompareQueryParam.class))).thenReturn(0);
        ResultCompareQuery tooBig = compareQuery("P1");
        tooBig.setPageSize(Integer.valueOf(500));
        ResultCompareQuery nonPositive = compareQuery("P1");
        nonPositive.setPageSize(Integer.valueOf(0));
        svc.loadCompare(tooBig);
        svc.loadCompare(nonPositive);
        ArgumentCaptor<CompareQueryParam> captor = ArgumentCaptor.forClass(CompareQueryParam.class);
        verify(swResultQueryService, times(2)).countCompare(captor.capture());
        assertEquals("超上限夹到 100", 100, captor.getAllValues().get(0).getPageSize().intValue());
        assertEquals("非正值回默认 20", 20, captor.getAllValues().get(1).getPageSize().intValue());
    }

    /** 🔴 安全基线：{@code sortName}/{@code sortOrder} 是 {@code ORDER BY ${}} 注入面，非法值须拒绝且不取数。 */
    @Test
    public void shouldRejectIllegalSortParamsBeforeAnyQuery() {
        ResultCompareQuery injected = compareQuery("P1");
        injected.setSortName("id; DROP TABLE t_sw_compare_detail--");
        ResultCompareQuery badOrder = compareQuery("P1");
        badOrder.setSortOrder("ASC'");
        try {
            svc.loadCompare(injected);
            fail("非法排序字段必须拒绝");
        } catch (IllegalArgumentException e) {
            assertTrue("文案应指明非法字段：" + e.getMessage(), e.getMessage().contains("不支持的排序字段"));
        }
        try {
            svc.loadCompare(badOrder);
            fail("非法排序方向必须拒绝");
        } catch (IllegalArgumentException e) {
            assertTrue("文案应给出允许值：" + e.getMessage(),
                    e.getMessage().contains("排序方向仅支持 asc / desc"));
        }
        verify(swResultQueryService, never()).countCompare(any(CompareQueryParam.class));
    }

    /** §5.2.1 合法排序按框架同款规则改写为 {@code t.UPPER_SNAKE} + 小写方向后再入参。 */
    @Test
    public void shouldRewriteLegalSortNameToAliasedColumn() {
        ResultCompareQuery query = compareQuery("P1");
        query.setSortName("jobName");
        query.setSortOrder("DESC");
        when(swResultQueryService.countCompare(any(CompareQueryParam.class))).thenReturn(0);
        svc.loadCompare(query);
        CompareQueryParam param = captureCompareParam();
        assertEquals("排序段须带表别名且转下划线大写", "t.JOB_NAME", param.getSortName());
        assertEquals("方向统一小写", "desc", param.getSortOrder());
    }

    /** BR-002「只查不算」：实体到 VO 逐字段原样透传（含四维差异与差异原因），空值保持 {@code null}。 */
    @Test
    public void shouldPassCompareFieldsThroughWithoutRecalculation() {
        SwCompareDetail row = new SwCompareDetail();
        row.setJobName("10kV 架空线路");
        row.setDeviceUnit("架空线");
        row.setJobLabor(new BigDecimal("12.50"));
        row.setDiffLabor(new BigDecimal("25.00"));
        row.setDiffMaterial(new BigDecimal("-3.20"));
        row.setDiffTotal(new BigDecimal("8.15"));
        row.setThresholdFlag("OVER_THRESHOLD");
        row.setHitDimensions("LABOR、TOTAL");
        when(swResultQueryService.countCompare(any(CompareQueryParam.class))).thenReturn(1);
        when(swResultQueryService.queryComparePage(any(CompareQueryParam.class))).thenReturn(Arrays.asList(row));

        ResultCompareVO vo = svc.loadCompare(compareQuery("P1")).getItems().get(0);

        assertEquals("10kV 架空线路", vo.getJobName());
        assertEquals("架空线", vo.getDeviceUnit());
        assertEquals(0, new BigDecimal("12.50").compareTo(vo.getJobLabor()));
        assertEquals(0, new BigDecimal("25.00").compareTo(vo.getDiffLabor()));
        assertEquals("负差异不得取绝对值", 0, new BigDecimal("-3.20").compareTo(vo.getDiffMaterial()));
        assertEquals(0, new BigDecimal("8.15").compareTo(vo.getDiffTotal()));
        assertEquals("OVER_THRESHOLD", vo.getThresholdFlag());
        assertEquals("命中维度按库中原样透出", "LABOR、TOTAL", vo.getHitDimensions());
        assertNull("无差异原因保持 null，不填「—」", vo.getDiffReason());
    }

    /** §5.2.1 多选筛选：顿号串拆成维度列表并去重去空白（Mapper 按「命中任一」消费）。 */
    @Test
    public void shouldSplitHitDimensionIntoDimensionList() {
        ResultCompareQuery query = compareQuery("P1");
        query.setHitDimension("LABOR、 MATERIAL、LABOR、 ");
        when(swResultQueryService.countCompare(any(CompareQueryParam.class))).thenReturn(0);
        svc.loadCompare(query);
        assertEquals("拆分后不得保留空白与重复项",
                Arrays.asList("LABOR", "MATERIAL"), captureCompareParam().getHitDimensions());
    }

    /** §5.2.2 分页口径与接口 1 同源（同一套折算规则，避免两套分页语义）。 */
    @Test
    public void shouldApplySamePagingRuleToMaterialQuery() {
        ResultMaterialQuery query = new ResultMaterialQuery();
        query.setProjectId("P1");
        query.setPageOffset(Integer.valueOf(2));
        query.setPageSize(Integer.valueOf(20));
        query.setMaterialName("  水泥  ");
        when(swResultQueryService.countMaterial(any(MaterialQueryParam.class))).thenReturn(5);
        when(swResultQueryService.queryMaterialPage(any(MaterialQueryParam.class)))
                .thenReturn(new ArrayList<SwMaterialItem>());
        svc.loadMaterial(query);
        ArgumentCaptor<MaterialQueryParam> captor = ArgumentCaptor.forClass(MaterialQueryParam.class);
        verify(swResultQueryService).queryMaterialPage(captor.capture());
        assertEquals(20, captor.getValue().getBeginNum().intValue());
        assertEquals(20, captor.getValue().getPageSize().intValue());
        assertEquals("P1", captor.getValue().getProjectId());
        assertEquals("模糊条件同样去空白", "水泥", captor.getValue().getMaterialName());
    }

    /** §5.2.2 空结果同样不查列表（总数与列表同源）。 */
    @Test
    public void shouldSkipMaterialListQueryWhenCountIsZero() {
        ResultMaterialQuery query = new ResultMaterialQuery();
        query.setProjectId("P1");
        when(swResultQueryService.countMaterial(any(MaterialQueryParam.class))).thenReturn(0);
        PageResp<ResultMaterialVO> page = svc.loadMaterial(query);
        assertEquals(0L, page.getCount());
        assertTrue(page.getItems().isEmpty());
        verify(swResultQueryService, never()).queryMaterialPage(any(MaterialQueryParam.class));
    }

    /**
     * 🔴 §5.2.2 未匹配行口径：{@code matchedName / stdPrice / stdTotalPrice / priceDiff}
     * 缺失时 VO 必须仍为 {@code null}——填 0 会被当成「标准价 0 元」的真实价差参与判断。
     */
    @Test
    public void shouldKeepNullPriceFieldsForUnmatchedMaterialRow() {
        SwMaterialItem row = new SwMaterialItem();
        row.setMaterialName("水泥");
        row.setUnit("t");
        row.setTotalPrice(new BigDecimal("800"));
        row.setMatchStatus("UNMATCHED");
        when(swResultQueryService.countMaterial(any(MaterialQueryParam.class))).thenReturn(1);
        when(swResultQueryService.queryMaterialPage(any(MaterialQueryParam.class))).thenReturn(Arrays.asList(row));

        ResultMaterialVO vo = svc.loadMaterial(materialQuery("P1")).getItems().get(0);

        assertNull("未匹配不得凭空补出库名称", vo.getMatchedName());
        assertNull("未匹配不得把标准单价填成 0", vo.getStdPrice());
        assertNull(vo.getStdTotalPrice());
        assertNull("未匹配不存在价差，0 会被当成真实结论", vo.getPriceDiff());
        assertEquals("UNMATCHED", vo.getMatchStatus());
        assertEquals(0, new BigDecimal("800").compareTo(vo.getTotalPrice()));
    }

    /** §5.2.6 工程不存在：文案以「工程不存在：」开头并带工程 ID，便于定位路由参数问题。 */
    @Test
    public void shouldFailFastWhenProjectNotFoundOnIndex() {
        when(swProjectService.findById("P404")).thenReturn(null);
        try {
            svc.initIndex("P404");
            fail("工程不存在必须拒绝");
        } catch (IllegalArgumentException e) {
            assertTrue("文案应带工程 ID：" + e.getMessage(),
                    e.getMessage().startsWith("工程不存在：") && e.getMessage().contains("P404"));
        }
    }

    /** §5.2.6 门禁：{@code DONE} 时两个开关同时为真（不留两套口径），状态名取字典翻译。 */
    @Test
    public void shouldOpenBothGatesWhenProjectDone() {
        when(swProjectService.findById("P1")).thenReturn(project("DONE", null, 100));
        when(exportDictTexts.projectStatusText("DONE")).thenReturn("已完成");
        ResultIndexVO vo = svc.initIndex("P1");
        assertTrue("已完成可看报表（UC-001）", vo.isCanViewReport());
        assertTrue("已完成可导出（UC-003）", vo.isCanExport());
        assertEquals("DONE", vo.getProjectStatus());
        assertEquals("已完成", vo.getProjectStatusName());
        assertEquals("进度取落库值", 100, vo.getProgress());
    }

    /** §5.2.6 失败工程：两个门禁都为假并透出失败原因，进度缺失回 0 而非负值。 */
    @Test
    public void shouldCloseBothGatesAndExposeFailReasonWhenProjectFailed() {
        when(swProjectService.findById("P2")).thenReturn(project("FAILED", "造价文件解析失败", null));
        ResultIndexVO vo = svc.initIndex("P2");
        assertFalse(vo.isCanViewReport());
        assertFalse("未完成禁止导出（UC-003）", vo.isCanExport());
        assertEquals("造价文件解析失败", vo.getFailReason());
        assertEquals("进度缺失按 0 渲染", 0, vo.getProgress());
    }

    /**
     * §5.2.6 四处一致性：下拉数据源恰好五个规则，{@code attribute}（= 前端字段名）逐字为
     * {@code thresholdFlag/hitDimension/matchStatus/costFileType/processStatus}，
     * 字典编码只出现在后端参数里（前端不出现字典编码）。
     *
     * <p><b>为什么不用 Mockito 打桩</b>：框架方法是<b>变参</b>
     * （{@code getBwDicItemsList(BaseTemplateRuleEnum...)}），数组匹配器与调用方展开后的
     * 五个实参匹配不上，打不中时 Mockito 静默返回空集合，用例会「假通过」。
     * 沿用 05 册 {@code SwCompareDetailControllerTest} 的既有做法：用真实匿名实现接管，
     * 逐字拿到调用方传下来的规则数组。</p>
     */
    @Test
    public void shouldLoadFiveDictionariesWithFrontendFieldNames() {
        when(swProjectService.findById("P1")).thenReturn(project("DONE", null, 60));
        final List<BwDicItems> items = new ArrayList<BwDicItems>();
        items.add(new BwDicItems("thresholdFlag", null));
        final List<BaseTemplateRuleEnum> rules = new ArrayList<BaseTemplateRuleEnum>();
        ReflectionTestUtils.setField(svc, "sourceTemplateProvider", new SourceTemplateProvider() {
            @Override
            public List<BwDicItems> getBwDicItemsList(BaseTemplateRuleEnum... called) {
                rules.addAll(Arrays.asList(called));
                return items;
            }
        });

        ResultIndexVO vo = svc.initIndex("P1");

        assertSame("字典项直接来自提供者", items, vo.getDicItems());
        List<String> attributes = new ArrayList<String>();
        List<String> params = new ArrayList<String>();
        for (BaseTemplateRuleEnum rule : rules) {
            attributes.add(rule.getAttribute());
            params.add(rule.getParam());
        }
        assertEquals("五个下拉且顺序与前端字段一致",
                Arrays.asList("thresholdFlag", "hitDimension", "matchStatus", "costFileType", "processStatus"),
                attributes);
        assertEquals("字典编码写在后端参数里", "dictEng=SW_DIFF_FLAG", params.get(0));
        assertEquals("取数走框架 paraService Bean", "paraService", rules.get(0).getName());
    }

    /**
     * §5.2.6 降级：字典异常不阻断成果页——{@code dicItems} 为空集合，门禁仍按工程状态给出。
     *
     * <p>同样用真实实现抛异常（变参方法打桩不生效，见上一个用例的说明），并用
     * {@code called} 标记证明链路<b>确实触达</b>了字典提供者，避免用例空跑假通过。</p>
     */
    @Test
    public void shouldDegradeToEmptyDictionariesWhenDictServiceFails() {
        when(swProjectService.findById("P1")).thenReturn(project("DONE", null, 60));
        final boolean[] called = new boolean[1];
        ReflectionTestUtils.setField(svc, "sourceTemplateProvider", new SourceTemplateProvider() {
            @Override
            public List<BwDicItems> getBwDicItemsList(BaseTemplateRuleEnum... rules) {
                called[0] = true;
                throw new IllegalStateException("字典服务不可用");
            }
        });

        ResultIndexVO vo = svc.initIndex("P1");

        assertTrue("必须真的触达字典提供者，否则本用例没有验证到降级分支", called[0]);
        assertNotNull("不得返回 null 让前端崩", vo.getDicItems());
        assertTrue(vo.getDicItems().isEmpty());
        assertTrue("字典失败不影响门禁判定", vo.isCanExport());
    }

    /** BR-003：{@code selectable} 逐行等于「已完成且已匹配数 &gt; 0」；分页与模糊条件同源折算。 */
    @Test
    public void shouldMarkOnlyDoneAndMatchedProjectsSelectable() {
        when(swResultQueryService.countExportableProjects(any(ProjectQueryParam.class))).thenReturn(2);
        when(swResultQueryService.queryExportableProjects(any(ProjectQueryParam.class)))
                .thenReturn(Arrays.asList(row("P1", "工程甲", "DONE", 5), row("P2", "工程乙", "FAILED", 0)));
        ExportableProjectQuery query = new ExportableProjectQuery();
        query.setProjectName(" 工程 ");
        query.setPageOffset(Integer.valueOf(2));
        query.setPageSize(Integer.valueOf(10));

        PageResp<ExportableProjectVO> page = svc.exportableProjects(query);

        assertEquals(2L, page.getCount());
        assertTrue("已完成且已匹配 5 条可勾选", page.getItems().get(0).isSelectable());
        assertFalse("未完成或无对比结果不可勾选", page.getItems().get(1).isSelectable());
        assertEquals("工程甲", page.getItems().get(0).getProjectName());
        ArgumentCaptor<ProjectQueryParam> captor = ArgumentCaptor.forClass(ProjectQueryParam.class);
        verify(swResultQueryService).queryExportableProjects(captor.capture());
        assertEquals(10, captor.getValue().getBeginNum().intValue());
        assertEquals("工程", captor.getValue().getProjectName());
    }

    /** §5.2.7 空清单：总数为 0 不查列表并返回空集合（弹窗显示空态而非报错）。 */
    @Test
    public void shouldReturnEmptyExportableListWhenCountIsZero() {
        when(swResultQueryService.countExportableProjects(any(ProjectQueryParam.class))).thenReturn(0);
        PageResp<ExportableProjectVO> page = svc.exportableProjects(null);
        assertEquals(0L, page.getCount());
        assertTrue(page.getItems().isEmpty());
        verify(swResultQueryService, never()).queryExportableProjects(any(ProjectQueryParam.class));
    }

    /** §5.2.4 必填校验：任务标识空白直接抛异常（轮询缺 ID 属接线错误，须显式暴露）。 */
    @Test
    public void shouldRejectBlankTaskId() {
        try {
            svc.exportProgress("  ");
            fail("任务标识为空必须拒绝");
        } catch (IllegalArgumentException e) {
            assertEquals("任务标识不能为空", e.getMessage());
        }
    }

    /**
     * §5.2.4 / §14 第 6 项：进度只在内存，未知 {@code taskId}（进程重启或伪造）返回
     * <b>失败终态</b> +「导出任务已失效，请重新导出」，避免前端无限轮询；无附件不给下载地址。
     */
    @Test
    public void shouldReturnExpiredFailedProgressForUnknownTaskId() {
        ExportProgressVO vo = svc.exportProgress("not-a-real-task");
        assertEquals("not-a-real-task", vo.getTaskId());
        assertEquals(ExportProgressVO.STATUS_FAILED, vo.getStatus());
        assertEquals("导出任务已失效，请重新导出", vo.getMessage());
        assertNull("无附件不得给出下载地址", vo.getDownloadUrl());
    }

    /** §5.2.4 运行中：百分比按已完成/总数计算，未归档附件前不给下载地址。 */
    @Test
    public void shouldReportRunningPercentWithoutDownloadUrl() {
        progressHolder.init("t1", 2);
        progressHolder.updateDone("t1", 1);
        ExportProgressVO vo = svc.exportProgress("t1");
        assertEquals(ExportProgressVO.STATUS_RUNNING, vo.getStatus());
        assertEquals("百分比 = done/total", 50, vo.getPercent());
        assertNull(vo.getDownloadUrl());
    }

    /** §5.2.4 完成态：百分比恒 100，有 {@code attId} 才给框架统一下载地址。 */
    @Test
    public void shouldReturnDoneProgressWithDownloadUrlWhenAttachmentPersisted() {
        progressHolder.init("t1", 2);
        progressHolder.markDone("t1", "评审差异分析表_20240101120000.xlsx", "att-9", null);
        ExportProgressVO vo = svc.exportProgress("t1");
        assertEquals(ExportProgressVO.STATUS_DONE, vo.getStatus());
        assertEquals("完成即 100，不受 done 计数影响", 100, vo.getPercent());
        assertEquals("att-9", vo.getAttId());
        assertEquals("评审差异分析表_20240101120000.xlsx", vo.getFileName());
        assertEquals(ExportProgressVO.DOWNLOAD_URL, vo.getDownloadUrl());
    }

    // ==================== 构造辅助 ====================

    /** 构造仅含工程 ID 的汇总表查询（分页取 {@code BaseModel} 默认值）。 */
    private ResultCompareQuery compareQuery(String projectId) {
        ResultCompareQuery query = new ResultCompareQuery();
        query.setProjectId(projectId);
        return query;
    }

    /** 构造仅含工程 ID 的材料明细查询。 */
    private ResultMaterialQuery materialQuery(String projectId) {
        ResultMaterialQuery query = new ResultMaterialQuery();
        query.setProjectId(projectId);
        return query;
    }

    /** 构造工程实体（处理状态 / 失败原因 / 进度）。 */
    private SwProject project(String status, String reason, Integer process) {
        SwProject project = new SwProject();
        project.setId("P1");
        project.setProcessStatus(status);
        project.setFailReason(reason);
        project.setProcessProgress(process);
        return project;
    }

    /** 构造可导出工程行（BR-003 判定入参）。 */
    private ExportableProjectRow row(String id, String name, String status, int matched) {
        ExportableProjectRow row = new ExportableProjectRow();
        row.setProjectId(id);
        row.setProjectName(name);
        row.setProcessStatus(status);
        row.setMatchedJobCount(matched);
        return row;
    }

    /** 取最近一次传给查询服务的汇总表条件。 */
    private CompareQueryParam captureCompareParam() {
        ArgumentCaptor<CompareQueryParam> captor = ArgumentCaptor.forClass(CompareQueryParam.class);
        verify(swResultQueryService).countCompare(captor.capture());
        return captor.getValue();
    }
}
