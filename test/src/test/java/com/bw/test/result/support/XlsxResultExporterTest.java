package com.bw.test.result.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.test.result.dto.ExportBatchRequest;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link XlsxResultExporter#exportBatch} 的产物形态单元测试，对齐设计 06 §5.2.3「文件结构」
 * 与 BR-004 / BR-005 / BR-007 / BR-009。
 *
 * <p><b>覆盖点</b>：① 工作表恰好两个且名称逐字为「作业对比汇总表」「装置性材料明细」，
 * 顺序与源码创建顺序一致（BR-007）；② 第 1 行表头逐格等于源码常量数组，
 * 并对关键列做字面断言（§5.2.3 表头逐字，防常量被改错）；③ 有说明时第 2 行为说明行、
 * 无说明时不占行（BR-009）；④ 每工程一行「【工程：工程名】」分节标题且为合并单元格，
 * 数据行落在各自分节之后（BR-004 / BR-005）；⑤ {@link ExportSummary} 计数自洽、
 * {@link ExportProgressListener} 按工程逐次回调且 done 递增到 total；
 * ⑥ 空数据工程不抛异常、Sheet 只剩表头与分节行、{@code isEmptyContent()} 为真。</p>
 *
 * <p><b>测试替身策略</b>：{@link ISwResultQueryService} 用 Mockito 替身按工程打桩明细行，
 * {@link ExportDictTexts} 用替身返回带「替身-」前缀的可控文案（导出值只能来自替身）；
 * 私有 {@code @Autowired} 字段用 {@link ReflectionTestUtils} 注入。导出字节流写进
 * {@link ByteArrayOutputStream} 后用 {@link XSSFWorkbook} 读回断言（真实 POI，不 mock），
 * 读回的工作簿由 {@link #closeWorkbooks()} 统一关闭。</p>
 *
 * @author 开发工程师
 */
public class XlsxResultExporterTest {

    /** 汇总表 Sheet 名（设计 §5.2.3 逐字）。 */
    private static final String SHEET_COMPARE_NAME = "作业对比汇总表";

    /** 材料明细 Sheet 名（设计 §5.2.3 逐字）。 */
    private static final String SHEET_MATERIAL_NAME = "装置性材料明细";

    /** 只读查询服务替身。 */
    private ISwResultQueryService queryService;

    /** 字典翻译器替身。 */
    private ExportDictTexts dictTexts;

    /** 被测导出器。 */
    private XlsxResultExporter exporter;

    /** 本用例读回来的工作簿，统一在收尾关闭。 */
    private final List<XSSFWorkbook> openedBooks = new ArrayList<XSSFWorkbook>();

    /**
     * 装配导出器：查询服务与字典翻译器都换成替身并注入私有字段。
     */
    @Before
    public void setUp() {
        queryService = Mockito.mock(ISwResultQueryService.class);
        dictTexts = Mockito.mock(ExportDictTexts.class);
        exporter = new XlsxResultExporter();
        ReflectionTestUtils.setField(exporter, "swResultQueryService", queryService);
        ReflectionTestUtils.setField(exporter, "exportDictTexts", dictTexts);
        Mockito.when(dictTexts.diffFlagText("OVER_THRESHOLD")).thenReturn("替身-超阈值");
        Mockito.when(dictTexts.dimensionTexts("LABOR、TOTAL")).thenReturn("替身-人工、合计");
        Mockito.when(dictTexts.matchStatusText("MATCHED")).thenReturn("替身-已匹配");
    }

    /**
     * 关闭本用例读回的全部工作簿，避免 POI 临时包文件泄漏。
     *
     * @throws IOException 关闭失败
     */
    @After
    public void closeWorkbooks() throws IOException {
        for (XSSFWorkbook book : openedBooks) {
            book.close();
        }
        openedBooks.clear();
    }

    /**
     * BR-007 工作表形态：批量导出<b>无条件</b>创建两个 Sheet，名称逐字、顺序与源码
     * {@code createSheet(SHEET_COMPARE) → createSheet(SHEET_MATERIAL)} 一致，
     * 且全部工程都无数据时两个 Sheet 依然存在（「工作表必存在」口径）。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldCreateExactlyTwoSheetsWithVerbatimNamesInSourceOrder() throws Exception {
        Mockito.when(queryService.queryCompareByProject("P1"))
                .thenReturn(new ArrayList<SwCompareDetail>());
        Mockito.when(queryService.queryMaterialByProject("P1"))
                .thenReturn(new ArrayList<SwMaterialItem>());

        XSSFWorkbook book = readBack(exportBatch(batchRequest(), projects(), ExportSheetNotes.NONE));

        assertEquals("两个 Sheet 各占一个，不得按工程展开", 2, book.getNumberOfSheets());
        assertEquals("Sheet 名必须逐字（BR-007）", SHEET_COMPARE_NAME, book.getSheetName(0));
        assertEquals("材料 Sheet 名必须逐字且排在第二", SHEET_MATERIAL_NAME, book.getSheetName(1));
        assertNotNull("按名取表也要能取到", book.getSheet(SHEET_MATERIAL_NAME));
    }

    /**
     * §5.2.3 表头逐字：第 1 行逐格等于源码常量数组 {@code COMPARE_HEADERS}（18 列）
     * 与 {@code MATERIAL_HEADERS}（11 列），并额外对「人工差异(%)」「差异标记」「差异原因」
     * 「匹配到的库名称」「标准合价」做字面断言——常量数组若被整批改错，常量对比会一起通过，
     * 字面断言才能兜住「与设计文档不一致」这一层。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldWriteVerbatimHeadersOnFirstRow() throws Exception {
        stubEmptyProject("P1");

        XSSFWorkbook book = readBack(exportBatch(batchRequest(), projects(), ExportSheetNotes.NONE));

        String[] compareHeader = headerOf(book.getSheetAt(0), XlsxResultExporter.COMPARE_HEADERS.length);
        String[] materialHeader = headerOf(book.getSheetAt(1), XlsxResultExporter.MATERIAL_HEADERS.length);
        assertArrayEquals("汇总表第 1 行必须逐格等于 COMPARE_HEADERS",
                XlsxResultExporter.COMPARE_HEADERS, compareHeader);
        assertArrayEquals("材料表第 1 行必须逐格等于 MATERIAL_HEADERS",
                XlsxResultExporter.MATERIAL_HEADERS, materialHeader);

        assertEquals("列数口径：汇总表 18 列", 18, compareHeader.length);
        assertEquals("列数口径：材料表 11 列", 11, materialHeader.length);
        assertEquals("差异百分比列名带半角括号与百分号", "人工差异(%)", compareHeader[12]);
        assertEquals("第 17 列是差异标记", "差异标记", compareHeader[16]);
        assertEquals("第 18 列文案为差异原因", "差异原因", compareHeader[17]);
        assertEquals("材料表第 3 列文案为匹配到的库名称", "匹配到的库名称", materialHeader[2]);
        assertEquals("材料表第 9 列文案为标准合价", "标准合价", materialHeader[8]);
    }

    /**
     * BR-009 说明行：有筛选条件说明时两个 Sheet 的<b>第 2 行</b>（下标 1）都是说明文本，
     * 且只占第 1 个单元格（设计把筛选说明与被排除清单合并在同一格）；分节标题顺延到第 3 行，
     * 数据行再顺延一行。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldWriteFilterNoteAsSecondRowAndShiftSectionsDown() throws Exception {
        stubProject("P1", 1, 1);
        ExportSheetNotes notes = new ExportSheetNotes("筛选条件：差异标记=超阈值", "被排除工程：丙（无对比结果）");

        XSSFWorkbook book = readBack(exportBatch(batchRequest(), projects(), notes));

        String expected = "筛选条件：差异标记=超阈值　被排除工程：丙（无对比结果）";
        assertEquals("说明行写合成后的整串文本", expected, cellText(book.getSheetAt(0), 1, 0));
        assertEquals("两个 Sheet 都写同一说明", expected, cellText(book.getSheetAt(1), 1, 0));
        assertNull("说明行只占第 1 个单元格", book.getSheetAt(0).getRow(1).getCell(1));
        assertEquals("分节标题被说明行挤到第 3 行", "【工程：甲站110kV新建工程】", cellText(book.getSheetAt(0), 2, 0));
        assertEquals("数据行随之下移", "甲作业-1", cellText(book.getSheetAt(0), 3, 1));
    }

    /**
     * 无说明不占行：{@link ExportSheetNotes#NONE}（无筛选条件、无被排除工程）时
     * 导出器<b>不写</b>第 2 行，第 2 行直接就是首个工程分节标题、第 3 行起是数据
     * （源码 {@code afterHead} 返回 1 的口径）。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldNotOccupySecondRowWhenNothingToNote() throws Exception {
        stubProject("P1", 1, 0);

        XSSFWorkbook book = readBack(exportBatch(batchRequest(), projects(), ExportSheetNotes.NONE));

        Sheet compare = book.getSheetAt(0);
        assertEquals("分节标题第 2 格留空（未写第二行说明）", "", cellText(compare, 1, 1));
        assertEquals("第 2 行即分节标题", "【工程：甲站110kV新建工程】", cellText(compare, 1, 0));
        assertEquals("第 3 行即首条数据", "甲作业-1", cellText(compare, 2, 1));
        assertEquals("表头 + 1 分节 + 1 数据行", 2, compare.getLastRowNum());
    }

    /**
     * BR-004 / BR-005 分节：两个 Sheet 里<b>每个工程一行</b>「【工程：工程名】」标题，
     * 标题行是<b>合并单元格</b>（汇总表合并 18 列、材料表合并 11 列），数据行落在各自分节之后；
     * 材料明细为空工程的乙站仍要有分节行（工程在两 Sheet 中都有对应分节）。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldSectionPerProjectWithMergedTitleAndDataBelow() throws Exception {
        Mockito.when(queryService.queryCompareByProject("P1"))
                .thenReturn(compareRows("甲", 2));
        Mockito.when(queryService.queryCompareByProject("P2"))
                .thenReturn(compareRows("乙", 1));
        Mockito.when(queryService.queryMaterialByProject("P1"))
                .thenReturn(materialRows("P1", 1));
        Mockito.when(queryService.queryMaterialByProject("P2"))
                .thenReturn(new ArrayList<SwMaterialItem>());

        XSSFWorkbook book = readBack(exportBatch(batchRequest(),
                Arrays.asList(project("P1", "甲站110kV新建工程"), project("P2", "乙站35kV改造工程")),
                ExportSheetNotes.NONE));

        Sheet compare = book.getSheetAt(0);
        assertEquals("每个工程一行分节标题", 2, compare.getNumMergedRegions());
        CellRangeAddress first = compare.getMergedRegion(0);
        assertEquals("首个分节紧跟表头", 1, first.getFirstRow());
        assertEquals("分节标题占满整行 18 列", 17, first.getLastColumn());
        assertEquals("同一行合并", first.getFirstRow(), first.getLastRow());
        assertEquals("【工程：甲站110kV新建工程】", cellText(compare, 1, 0));
        assertEquals("甲站数据行紧跟其分节", "甲作业-1", cellText(compare, 2, 1));
        assertEquals("甲站第 2 条数据", "甲作业-2", cellText(compare, 3, 1));
        CellRangeAddress second = compare.getMergedRegion(1);
        assertEquals("乙站分节排在甲站数据之后", 4, second.getFirstRow());
        assertEquals("乙站分节同样合并 18 列", 17, second.getLastColumn());
        assertEquals("【工程：乙站35kV改造工程】", cellText(compare, 4, 0));
        assertEquals("乙站数据行在其分节之后", "乙作业-1", cellText(compare, 5, 1));
        assertEquals("末行即乙站数据行", 5, compare.getLastRowNum());

        Sheet material = book.getSheetAt(1);
        assertEquals("无材料的工程也要有分节（BR-005）", 2, material.getNumMergedRegions());
        assertEquals("材料表分节合并 11 列", 10, material.getMergedRegion(0).getLastColumn());
        assertEquals("甲站材料分节", "【工程：甲站110kV新建工程】", cellText(material, 1, 0));
        assertEquals("甲站材料数据行", "角钢-P1-1", cellText(material, 2, 1));
        assertEquals("乙站材料分节紧随其后", "【工程：乙站35kV改造工程】", cellText(material, 3, 0));
        assertEquals("乙站无数据行", 3, material.getLastRowNum());
    }

    /**
     * 统计与进度口径：{@link ExportSummary} 的 {@code projectCount} 等于传入工程数、
     * 行数等于打桩明细行数之和（不含表头/说明/分节行），有数据时 {@code emptyContent} 为假；
     * {@link ExportProgressListener} 每个工程回调一次且 {@code done} 从 1 递增到 {@code total}。
     *
     * @throws Exception 导出失败
     */
    @Test
    public void shouldSummarizeRowCountsAndReportProgressPerProject() throws Exception {
        Mockito.when(queryService.queryCompareByProject("P1")).thenReturn(compareRows("甲", 2));
        Mockito.when(queryService.queryCompareByProject("P2")).thenReturn(compareRows("乙", 1));
        Mockito.when(queryService.queryMaterialByProject("P1")).thenReturn(materialRows("P1", 1));
        Mockito.when(queryService.queryMaterialByProject("P2")).thenReturn(materialRows("P2", 3));
        ExportProgressListener listener = Mockito.mock(ExportProgressListener.class);

        ExportSummary summary = exporter.exportBatch(batchRequest(),
                Arrays.asList(project("P1", "甲站110kV新建工程"), project("P2", "乙站35kV改造工程")),
                ExportSheetNotes.NONE, new ByteArrayOutputStream(), listener);

        assertEquals("工程数 = 门禁放行的工程数", 2, summary.getProjectCount());
        assertEquals("汇总表行数只数数据行", 3, summary.getCompareRows());
        assertEquals("材料表行数只数数据行", 4, summary.getMaterialRows());
        assertEquals("总行数 = 两表之和", 7, summary.totalRows());
        assertFalse("有数据不得判空", summary.isEmptyContent());

        ArgumentCaptor<Integer> done = ArgumentCaptor.forClass(Integer.class);
        ArgumentCaptor<Integer> total = ArgumentCaptor.forClass(Integer.class);
        Mockito.verify(listener, Mockito.times(2)).onProjectDone(done.capture(), total.capture());
        assertEquals("进度按工程逐次上报", Arrays.asList(Integer.valueOf(1), Integer.valueOf(2)), done.getAllValues());
        assertEquals("total 全程是工程总数", Arrays.asList(Integer.valueOf(2), Integer.valueOf(2)), total.getAllValues());
        InOrder inOrder = Mockito.inOrder(listener);
        inOrder.verify(listener).onProjectDone(1, 2);
        inOrder.verify(listener).onProjectDone(2, 2);
        inOrder.verifyNoMoreInteractions();
    }

    /**
     * 空数据工程：某工程两张表都没有明细时<b>不抛异常</b>，Sheet 只剩「表头 + 分节标题」
     * （无说明行时末行下标为 1），统计上仍计入工程数但行数为 0，
     * 并置 {@code emptyContent}（设计 §5.2.5 第 3 条「不拒绝、仍生成空表」的同类口径）。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldKeepHeaderAndSectionOnlyWhenProjectHasNoData() throws Exception {
        Mockito.when(queryService.queryCompareByProject("P1")).thenReturn(null);
        Mockito.when(queryService.queryMaterialByProject("P1"))
                .thenReturn(new ArrayList<SwMaterialItem>());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExportSummary summary = exporter.exportBatch(batchRequest(), projects(),
                ExportSheetNotes.NONE, out, ExportProgressListener.NOOP);

        XSSFWorkbook book = readBack(out.toByteArray());
        assertEquals("查询返回 null 视为无行：表头 + 分节", 1, book.getSheetAt(0).getLastRowNum());
        assertEquals("材料表同样只剩分节行", 1, book.getSheetAt(1).getLastRowNum());
        assertEquals("空工程仍计入工程数", 1, summary.getProjectCount());
        assertEquals("零行口径", 0, summary.totalRows());
        assertTrue("两表都无数据即空内容", summary.isEmptyContent());
    }

    /**
     * 构造批量请求：不带任何筛选条件，使导出走「单工程全量」取数路径。
     *
     * @return 批量导出请求
     */
    private static ExportBatchRequest batchRequest() {
        ExportBatchRequest req = new ExportBatchRequest();
        req.setExportScope(ExportBatchRequest.SCOPE_ALL);
        return req;
    }

    /**
     * 单工程清单（多数用例只需一个工程）。
     *
     * @return 工程清单
     */
    private static List<ExportableProjectRow> projects() {
        return Arrays.asList(project("P1", "甲站110kV新建工程"));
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
     * 构造对比明细行（差异标记与命中维度固定为替身可识别的编码）。
     *
     * @param prefix 作业名前缀
     * @param count  行数
     * @return 明细行
     */
    private static List<SwCompareDetail> compareRows(String prefix, int count) {
        List<SwCompareDetail> rows = new ArrayList<SwCompareDetail>();
        for (int i = 1; i <= count; i++) {
            SwCompareDetail detail = new SwCompareDetail();
            detail.setJobName(prefix + "作业-" + i);
            detail.setDeviceUnit("台");
            detail.setJobLabor(new BigDecimal("100.5"));
            detail.setQuotaLabor(new BigDecimal("90"));
            detail.setDiffLabor(new BigDecimal("-15.25"));
            detail.setThresholdFlag("OVER_THRESHOLD");
            detail.setHitDimensions("LABOR、TOTAL");
            rows.add(detail);
        }
        return rows;
    }

    /**
     * 构造材料明细行。
     *
     * @param projectMark 工程标记，用于区分不同工程的材料名
     * @param count       行数
     * @return 材料行
     */
    private static List<SwMaterialItem> materialRows(String projectMark, int count) {
        List<SwMaterialItem> rows = new ArrayList<SwMaterialItem>();
        for (int i = 1; i <= count; i++) {
            SwMaterialItem item = new SwMaterialItem();
            item.setMaterialName("角钢-" + projectMark + "-" + i);
            item.setMatchedName("标准角钢");
            item.setUnit("t");
            item.setQuantity(new BigDecimal("2"));
            item.setMatchStatus("MATCHED");
            rows.add(item);
        }
        return rows;
    }

    /**
     * 打桩：工程有指定数量的对比 / 材料明细。
     *
     * @param projectId    工程 ID
     * @param compareCount 对比行数
     * @param materialCount 材料行数
     */
    private void stubProject(String projectId, int compareCount, int materialCount) {
        Mockito.when(queryService.queryCompareByProject(projectId))
                .thenReturn(compareRows("甲", compareCount));
        Mockito.when(queryService.queryMaterialByProject(projectId))
                .thenReturn(materialRows(projectId, materialCount));
    }

    /**
     * 打桩：工程两张表都没有数据。
     *
     * @param projectId 工程 ID
     */
    private void stubEmptyProject(String projectId) {
        Mockito.when(queryService.queryCompareByProject(projectId))
                .thenReturn(new ArrayList<SwCompareDetail>());
        Mockito.when(queryService.queryMaterialByProject(projectId))
                .thenReturn(new ArrayList<SwMaterialItem>());
    }

    /**
     * 执行一次批量导出并把字节流写进内存。
     *
     * @param req     请求
     * @param targets 工程清单
     * @param notes   说明行文本
     * @return xlsx 字节
     * @throws IOException 导出失败
     */
    private byte[] exportBatch(ExportBatchRequest req, List<ExportableProjectRow> targets,
                               ExportSheetNotes notes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        exporter.exportBatch(req, targets, notes, out, ExportProgressListener.NOOP);
        return out.toByteArray();
    }

    /**
     * 用真实 POI 读回导出的工作簿（登记到本用例以便统一关闭）。
     *
     * @param bytes xlsx 字节
     * @return 工作簿
     * @throws IOException 读回失败
     */
    private XSSFWorkbook readBack(byte[] bytes) throws IOException {
        XSSFWorkbook book = new XSSFWorkbook(new ByteArrayInputStream(bytes));
        openedBooks.add(book);
        return book;
    }

    /**
     * 取某行的表头文本数组。
     *
     * @param sheet    工作表
     * @param columns  列数
     * @return 表头文案
     */
    private static String[] headerOf(Sheet sheet, int columns) {
        String[] header = new String[columns];
        for (int i = 0; i < columns; i++) {
            header[i] = cellText(sheet, 0, i);
        }
        return header;
    }

    /**
     * 取单元格文本；行或格不存在时返回 {@code null}。
     *
     * @param sheet 工作表
     * @param rowNo 行下标
     * @param colNo 列下标
     * @return 文本值
     */
    private static String cellText(Sheet sheet, int rowNo, int colNo) {
        Row row = sheet.getRow(rowNo);
        if (row == null) {
            return null;
        }
        Cell cell = row.getCell(colNo);
        return cell == null ? null : cell.getStringCellValue();
    }
}
