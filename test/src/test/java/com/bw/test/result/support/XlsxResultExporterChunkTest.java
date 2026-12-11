package com.bw.test.result.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.result.dto.CompareQueryParam;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.dto.MaterialQueryParam;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.test.result.dto.ExportBatchRequest;
import com.bw.test.result.dto.ExportOneRequest;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

/**
 * {@link XlsxResultExporter} 的<b>取数路径</b>单元测试，对齐设计 06 §3.3「性能与容量」
 * 与 §7.2「按 {@value ExportFilters#EXPORT_CHUNK_SIZE} 行分块读、边读边写」。
 *
 * <p><b>覆盖点</b>：① 有筛选条件时按固定块大小循环取数，第二次请求的偏移量等于
 * 块大小（否则跨块会重复或漏行）；② 块大小与筛选条件（差异标记 / 命中维度列表 /
 * 造价文件类型）逐字段透传给查询服务，且<b>不带</b>排序参数（依赖 Mapper 的确定性默认排序）；
 * ③ 返回行数小于块大小即终止，不再发起下一次查询（防死循环）；④ 首批返回空或 {@code null}
 * 只查一次；⑤ <b>无任何筛选条件时走单工程全量查询，一次都不调用分页方法</b>；
 * ⑥ 只有材料匹配状态筛选时两张表都改走分页查询（导出口径：任一筛选项生效即整体分块读）。</p>
 *
 * <p><b>测试替身策略</b>：查询服务用 Mockito 替身，按调用次序打桩「满块 → 空块」，
 * 用 {@link ArgumentCaptor} 抓查询条件核对偏移量；导出流写进内存不读回（本组用例只关心取数行为，
 * 产物形态由 {@code XlsxResultExporterTest} 负责），因此单批行数控制在块大小以内。</p>
 *
 * @author 开发工程师
 */
public class XlsxResultExporterChunkTest {

    /** 一个满块的行数（与导出器内部常量同源，避免把 5000 写死在断言里）。 */
    private static final int CHUNK = ExportFilters.EXPORT_CHUNK_SIZE;

    /** 只读查询服务替身。 */
    private ISwResultQueryService queryService;

    /** 字典翻译器替身。 */
    private ExportDictTexts dictTexts;

    /** 被测导出器。 */
    private XlsxResultExporter exporter;

    /**
     * 装配导出器（导出器只读查询服务，字典替身返回编码本身即可）。
     */
    @Before
    public void setUp() {
        queryService = Mockito.mock(ISwResultQueryService.class);
        dictTexts = Mockito.mock(ExportDictTexts.class);
        exporter = new XlsxResultExporter();
        ReflectionTestUtils.setField(exporter, "swResultQueryService", queryService);
        ReflectionTestUtils.setField(exporter, "exportDictTexts", dictTexts);
    }

    /**
     * §7.2 分块取数：有筛选条件时第一次从偏移 0 取一整块，取满后继续取第二块，
     * 第二次的偏移量必须推进一个块大小；写入行数等于两块之和（证明跨块没有丢行）。
     *
     * @throws Exception 导出失败
     */
    @Test
    public void shouldKeepPagingByChunkSizeUntilChunkIsNotFull() throws Exception {
        Mockito.when(queryService.queryComparePage(any(CompareQueryParam.class)))
                .thenReturn(rows(CHUNK)).thenReturn(rows(10));
        Mockito.when(queryService.queryMaterialPage(any(MaterialQueryParam.class)))
                .thenReturn(new ArrayList<SwMaterialItem>());

        ExportSummary summary = exporter.exportBatch(filteredBatchRequest(),
                Arrays.asList(project("P1", "甲站110kV新建工程")), ExportSheetNotes.NONE,
                new ByteArrayOutputStream(), ExportProgressListener.NOOP);

        ArgumentCaptor<CompareQueryParam> params = ArgumentCaptor.forClass(CompareQueryParam.class);
        Mockito.verify(queryService, Mockito.times(2)).queryComparePage(params.capture());
        List<CompareQueryParam> captured = params.getAllValues();
        assertEquals("第一次从偏移 0 取", Integer.valueOf(0), captured.get(0).getBeginNum());
        assertEquals("第二次偏移推进一个块", Integer.valueOf(CHUNK), captured.get(1).getBeginNum());
        for (CompareQueryParam param : captured) {
            assertEquals("块大小取导出常量", Integer.valueOf(CHUNK), param.getPageSize());
            assertEquals("只查本工程", "P1", param.getProjectId());
        }
        assertEquals("跨块行数累加不漏", CHUNK + 10, summary.getCompareRows());
    }

    /**
     * 筛选条件透传：差异标记、命中维度（拆成列表）、造价文件类型都要带进分页查询条件，
     * 否则导出件会与页面所见不一致（BR-009）；排序参数不传，交由 Mapper 的确定性默认排序，
     * 避免调用方传入不稳定排序导致跨块重复/漏行。
     *
     * @throws Exception 导出失败
     */
    @Test
    public void shouldPassFilterConditionsAndNoSortParamsToPagedQuery() throws Exception {
        Mockito.when(queryService.queryComparePage(any(CompareQueryParam.class)))
                .thenReturn(new ArrayList<SwCompareDetail>());
        Mockito.when(queryService.queryMaterialPage(any(MaterialQueryParam.class)))
                .thenReturn(new ArrayList<SwMaterialItem>());

        exporter.exportBatch(filteredBatchRequest(), Arrays.asList(project("P1", "甲站110kV新建工程")),
                ExportSheetNotes.NONE, new ByteArrayOutputStream(), ExportProgressListener.NOOP);

        ArgumentCaptor<CompareQueryParam> compareParam = ArgumentCaptor.forClass(CompareQueryParam.class);
        Mockito.verify(queryService).queryComparePage(compareParam.capture());
        assertEquals("差异标记透传", "OVER_THRESHOLD", compareParam.getValue().getThresholdFlag());
        assertEquals("命中维度拆成列表", Arrays.asList("LABOR", "TOTAL"),
                compareParam.getValue().getHitDimensions());
        assertEquals("造价文件类型透传", "PDF", compareParam.getValue().getCostFileType());
        assertNull("不带排序字段名（用 Mapper 默认排序）", compareParam.getValue().getSortName());
        assertNull("不带排序方向", compareParam.getValue().getSortOrder());
    }

    /**
     * 终止条件：某一块返回的行数不足一块即视为读完，<b>不再发起下一次查询</b>
     * （实现若写成「直到返回空为止」会多打一次库，最坏情况在大工程上放大成 N+1 次扫描）。
     *
     * @throws Exception 导出失败
     */
    @Test
    public void shouldStopPagingWhenChunkIsSmallerThanChunkSize() throws Exception {
        Mockito.when(queryService.queryComparePage(any(CompareQueryParam.class)))
                .thenReturn(rows(3));
        Mockito.when(queryService.queryMaterialPage(any(MaterialQueryParam.class)))
                .thenReturn(new ArrayList<SwMaterialItem>());

        ExportSummary summary = exporter.exportBatch(filteredBatchRequest(),
                Arrays.asList(project("P1", "甲站110kV新建工程")), ExportSheetNotes.NONE,
                new ByteArrayOutputStream(), ExportProgressListener.NOOP);

        Mockito.verify(queryService, Mockito.times(1)).queryComparePage(any(CompareQueryParam.class));
        assertEquals(3, summary.getCompareRows());
    }

    /**
     * 空结果口径：对比查询返回 {@code null}、材料查询返回空清单时都只查一次、不写行、
     * 不抛异常（导出器把两者都当「没有数据」，不进入循环）。
     *
     * @throws Exception 导出失败
     */
    @Test
    public void shouldQueryOnceAndWriteNothingWhenFirstChunkIsEmpty() throws Exception {
        Mockito.when(queryService.queryComparePage(any(CompareQueryParam.class))).thenReturn(null);
        Mockito.when(queryService.queryMaterialPage(any(MaterialQueryParam.class)))
                .thenReturn(new ArrayList<SwMaterialItem>());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExportSummary summary = exporter.exportBatch(filteredBatchRequest(),
                Arrays.asList(project("P1", "甲站110kV新建工程")), ExportSheetNotes.NONE, out,
                ExportProgressListener.NOOP);

        Mockito.verify(queryService, Mockito.times(1)).queryComparePage(any(CompareQueryParam.class));
        Mockito.verify(queryService, Mockito.times(1)).queryMaterialPage(any(MaterialQueryParam.class));
        assertEquals("无数据不写行", 0, summary.totalRows());
        assertTrue("空内容可被上层识别", summary.isEmptyContent());
    }

    /**
     * 无筛选条件时<b>禁止</b>走分页：两张表各查一次全量（{@code queryCompareByProject} /
     * {@code queryMaterialByProject}），分页方法一次都不调用——这是导出器省掉分页扫描的
     * 快路径，一旦被改成分页会平白多打若干次库。
     *
     * @throws Exception 导出失败
     */
    @Test
    public void shouldUseWholeProjectQueryAndNeverPageWhenNoFilters() throws Exception {
        Mockito.when(queryService.queryCompareByProject("P1")).thenReturn(rows(2));
        Mockito.when(queryService.queryMaterialByProject("P1"))
                .thenReturn(Arrays.asList(materialOf("角钢"), materialOf("水泥")));

        ExportSummary summary = exporter.exportBatch(new ExportBatchRequest(),
                Arrays.asList(project("P1", "甲站110kV新建工程")), ExportSheetNotes.NONE,
                new ByteArrayOutputStream(), ExportProgressListener.NOOP);

        Mockito.verify(queryService).queryCompareByProject("P1");
        Mockito.verify(queryService).queryMaterialByProject("P1");
        Mockito.verify(queryService, Mockito.never()).queryComparePage(any(CompareQueryParam.class));
        Mockito.verify(queryService, Mockito.never()).queryMaterialPage(any(MaterialQueryParam.class));
        assertEquals("全量取数的行数照常统计", 4, summary.totalRows());
    }

    /**
     * 任一筛选项生效即两张表都改走分页：单工程导出只填「材料匹配状态」时，
     * 材料查询条件带上该状态，汇总表也改走分页（此时差异标记等条件为空），
     * 两个全量方法都不再调用。锁定该口径，避免后来者以为可以按表独立选择取数路径。
     *
     * @throws Exception 导出失败
     */
    @Test
    public void shouldSwitchBothTablesToPagedQueryWhenOnlyMatchStatusFilterSet() throws Exception {
        Mockito.when(queryService.queryComparePage(any(CompareQueryParam.class)))
                .thenReturn(new ArrayList<SwCompareDetail>());
        Mockito.when(queryService.queryMaterialPage(any(MaterialQueryParam.class)))
                .thenReturn(new ArrayList<SwMaterialItem>());
        ExportOneRequest req = new ExportOneRequest();
        req.setProjectId("P1");
        req.setExportContents(Arrays.asList(ExportOneRequest.CONTENT_COMPARE,
                ExportOneRequest.CONTENT_MATERIAL));
        req.setFilterMatchStatus("UNMATCHED");

        ExportableProjectRow project = project("P1", "甲站110kV新建工程");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        exporter.exportOne(req, project, ExportSheetNotes.NONE, out);

        ArgumentCaptor<MaterialQueryParam> materialParam = ArgumentCaptor.forClass(MaterialQueryParam.class);
        Mockito.verify(queryService).queryMaterialPage(materialParam.capture());
        assertEquals("匹配状态透传给材料查询", "UNMATCHED", materialParam.getValue().getMatchStatus());
        assertEquals("材料查询也按块取", Integer.valueOf(CHUNK), materialParam.getValue().getPageSize());
        ArgumentCaptor<CompareQueryParam> compareParam = ArgumentCaptor.forClass(CompareQueryParam.class);
        Mockito.verify(queryService).queryComparePage(compareParam.capture());
        assertNull("单工程导出不带造价文件类型条件", compareParam.getValue().getCostFileType());
        Mockito.verify(queryService, Mockito.never()).queryCompareByProject(anyString());
        Mockito.verify(queryService, Mockito.never()).queryMaterialByProject(anyString());
        Mockito.verify(queryService, Mockito.never()).countCompare(any(CompareQueryParam.class));
        Mockito.verify(queryService, Mockito.never()).countMaterial(any(MaterialQueryParam.class));
    }

    /**
     * 构造带筛选条件的批量请求（差异标记 + 多值命中维度 + 造价文件类型）。
     *
     * @return 批量请求
     */
    private static ExportBatchRequest filteredBatchRequest() {
        ExportBatchRequest req = new ExportBatchRequest();
        req.setExportScope(ExportBatchRequest.SCOPE_FILTERED);
        req.setFilterThresholdFlag("OVER_THRESHOLD");
        req.setFilterHitDimension("LABOR、TOTAL");
        req.setFilterCostFileType("PDF");
        return req;
    }

    /**
     * 构造工程行。
     *
     * @param id   工程 ID
     * @param name 工程名称
     * @return 工程行
     */
    private static ExportableProjectRow project(String id, String name) {
        ExportableProjectRow row = new ExportableProjectRow();
        row.setProjectId(id);
        row.setProjectName(name);
        row.setProcessStatus("DONE");
        row.setMatchedJobCount(1);
        return row;
    }

    /**
     * 造指定行数的对比明细（只为凑行数，字段留空由导出器写「—」）。
     *
     * @param count 行数
     * @return 明细行
     */
    private static List<SwCompareDetail> rows(int count) {
        List<SwCompareDetail> rows = new ArrayList<SwCompareDetail>();
        for (int i = 0; i < count; i++) {
            SwCompareDetail detail = new SwCompareDetail();
            detail.setJobName("作业-" + i);
            rows.add(detail);
        }
        return rows;
    }

    /**
     * 构造最简材料明细。
     *
     * @param name 材料名
     * @return 材料行
     */
    private static SwMaterialItem materialOf(String name) {
        SwMaterialItem item = new SwMaterialItem();
        item.setMaterialName(name);
        return item;
    }
}
