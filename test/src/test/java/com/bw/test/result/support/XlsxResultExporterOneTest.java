package com.bw.test.result.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.dto.MaterialQueryParam;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.test.result.dto.ExportOneRequest;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

/**
 * {@link XlsxResultExporter#exportOne} 的单元测试，对齐设计 06 BR-006「取消勾选的内容不生成
 * 该 Sheet」、BR-007「Sheet 名与顺序逐字」与 §5.2.5「0 行也要给出可打开的文件」。
 *
 * <p><b>覆盖点</b>：① 只勾「作业对比汇总表」→ 只 1 个 Sheet，且<b>不查</b>材料明细；
 * ② 只勾「装置性材料明细」→ 只 1 个 Sheet，且<b>不查</b>对比明细；③ 两项都勾（即使前端
 * 上送顺序相反）Sheet 顺序仍是「汇总表 → 材料表」；④ 未上送 {@code exportContents}
 * （空清单或 {@code null}）按「全选」兜底，不产出无任何表的空工作簿；⑤ 编码大小写与首尾空格
 * 不影响勾选判定；⑥ 两张勾选表都 0 行时仍生成只有表头的文件且 {@code emptyContent} 为真；
 * ⑦ 单工程导出<b>不写</b>工程分节行（无合并单元格），数据从表头下一行开始；
 * ⑧ 有筛选说明时说明行占第 2 行、数据顺延。</p>
 *
 * <p><b>测试替身策略</b>：查询服务与字典翻译器都是 Mockito 替身，私有字段用
 * {@link ReflectionTestUtils} 注入；导出字节用真实 POI 读回断言。</p>
 *
 * @author 开发工程师
 */
public class XlsxResultExporterOneTest {

    /** 只读查询服务替身。 */
    private ISwResultQueryService queryService;

    /** 字典翻译器替身。 */
    private ExportDictTexts dictTexts;

    /** 被测导出器。 */
    private XlsxResultExporter exporter;

    /** 本用例读回来的工作簿。 */
    private final List<XSSFWorkbook> openedBooks = new ArrayList<XSSFWorkbook>();

    /**
     * 装配导出器，并打桩本工程的两张表明细。
     */
    @Before
    public void setUp() {
        queryService = Mockito.mock(ISwResultQueryService.class);
        dictTexts = Mockito.mock(ExportDictTexts.class);
        exporter = new XlsxResultExporter();
        ReflectionTestUtils.setField(exporter, "swResultQueryService", queryService);
        ReflectionTestUtils.setField(exporter, "exportDictTexts", dictTexts);
        Mockito.when(queryService.queryCompareByProject("P1"))
                .thenReturn(Arrays.asList(rowOf("主变安装"), rowOf("断路器安装")));
        Mockito.when(queryService.queryMaterialByProject("P1"))
                .thenReturn(Arrays.asList(materialOf("角钢")));
    }

    /**
     * 关闭本用例读回的全部工作簿。
     *
     * @throws IOException 关闭失败
     */
    @After
    public void closeWorkbooks() throws IOException {
        for (XSSFWorkbook book : openedBooks) {
            book.close();
        }
    }

    /**
     * BR-006 只勾汇总表：产物只有 1 个 Sheet 且名为「作业对比汇总表」；材料明细<b>一次都不查</b>
     * （取消勾选的内容连取数都不该发生，白读库会拖慢大工程导出）。
     * 同时锁死 BR-007 的另一半：单工程导出<b>不写</b>工程分节行，数据从表头下一行开始。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldCreateOnlyCompareSheetAndSkipMaterialQueryWhenOnlyCompareChecked() throws Exception {
        ExportOneRequest req = oneRequest(ExportOneRequest.CONTENT_COMPARE);

        XSSFWorkbook book = readBack(exportOne(req));

        assertEquals("取消勾选的 Sheet 不生成（BR-006）", 1, book.getNumberOfSheets());
        assertEquals(XlsxResultExporter.SHEET_COMPARE, book.getSheetName(0));
        Sheet compare = book.getSheetAt(0);
        assertEquals("单工程导出不写工程分节", 0, compare.getNumMergedRegions());
        assertEquals("数据行紧跟表头", "主变安装", compare.getRow(1).getCell(1).getStringCellValue());
        assertEquals("两条对比行", 2, compare.getLastRowNum());
        Mockito.verify(queryService, Mockito.never()).queryMaterialByProject(anyString());
        Mockito.verify(queryService, Mockito.never()).queryMaterialPage(any(MaterialQueryParam.class));
    }

    /**
     * BR-006 只勾材料表：产物只有 1 个 Sheet 且名为「装置性材料明细」，且不查对比明细。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldCreateOnlyMaterialSheetAndSkipCompareQueryWhenOnlyMaterialChecked() throws Exception {
        ExportOneRequest req = oneRequest(ExportOneRequest.CONTENT_MATERIAL);

        XSSFWorkbook book = readBack(exportOne(req));

        assertEquals(1, book.getNumberOfSheets());
        assertEquals("材料 Sheet 名逐字（BR-007）", XlsxResultExporter.SHEET_MATERIAL, book.getSheetName(0));
        assertEquals("材料数据行紧跟表头", "角钢", book.getSheetAt(0).getRow(1).getCell(1).getStringCellValue());
        Mockito.verify(queryService, Mockito.never()).queryCompareByProject(anyString());
    }

    /**
     * BR-007 顺序口径：两项都勾时 Sheet 顺序固定为「作业对比汇总表 → 装置性材料明细」，
     * 不随前端上送的勾选顺序变化（前端先点材料再点汇总也不能颠倒表序）。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldKeepFixedSheetOrderWhenContentsComeInReverseOrder() throws Exception {
        ExportOneRequest req = oneRequest(ExportOneRequest.CONTENT_MATERIAL,
                ExportOneRequest.CONTENT_COMPARE);

        XSSFWorkbook book = readBack(exportOne(req));

        assertEquals("两项都勾出两个 Sheet", 2, book.getNumberOfSheets());
        assertEquals("第 1 个恒为汇总表", XlsxResultExporter.SHEET_COMPARE, book.getSheetName(0));
        assertEquals("第 2 个恒为材料表", XlsxResultExporter.SHEET_MATERIAL, book.getSheetName(1));
    }

    /**
     * 未上送导出内容的兜底：空清单与 {@code null} 都按「全选」处理，两个 Sheet 都建
     * （源码 {@code wants} 的兜底分支，防御绕过编排层直接调用导出器时产出一份没有表的文件）。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldTreatMissingContentsAsEverythingChecked() throws Exception {
        ExportOneRequest empty = oneRequest();
        empty.setExportContents(new ArrayList<String>());
        XSSFWorkbook emptyBook = readBack(exportOne(empty));
        assertEquals("空清单按全选兜底", 2, emptyBook.getNumberOfSheets());

        ExportOneRequest nullContents = oneRequest();
        nullContents.setExportContents(null);
        XSSFWorkbook nullBook = readBack(exportOne(nullContents));
        assertEquals("null 清单同样按全选兜底", 2, nullBook.getNumberOfSheets());
        assertEquals(XlsxResultExporter.SHEET_COMPARE, nullBook.getSheetName(0));
    }

    /**
     * 勾选编码的容错：小写与首尾空格的编码仍算已勾选（前端传参口径不稳时不该静默少出一张表）。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldIgnoreCaseAndPaddingOfContentCodes() throws Exception {
        ExportOneRequest req = oneRequest(" compare ", "MATERIAL");

        XSSFWorkbook book = readBack(exportOne(req));

        assertEquals(2, book.getNumberOfSheets());
        assertEquals(XlsxResultExporter.SHEET_COMPARE, book.getSheetName(0));
        assertEquals(XlsxResultExporter.SHEET_MATERIAL, book.getSheetName(1));
    }

    /**
     * 设计 §5.2.5：勾选的两张表都没有数据时<b>不抛异常、不返回空流</b>，仍产出「只有表头」的
     * 可打开文件，统计上计入工程数但行数 0 且置 {@code emptyContent}（编排层据此在文件名上加
     * 「无对比数据」标记）。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldStillProduceHeaderOnlyFileWhenBothSheetsHaveNoRows() throws Exception {
        Mockito.when(queryService.queryCompareByProject("P1"))
                .thenReturn(new ArrayList<SwCompareDetail>());
        Mockito.when(queryService.queryMaterialByProject("P1"))
                .thenReturn(new ArrayList<SwMaterialItem>());
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        ExportSummary summary = exporter.exportOne(oneRequest(ExportOneRequest.CONTENT_COMPARE,
                ExportOneRequest.CONTENT_MATERIAL), project(), ExportSheetNotes.NONE, out);

        assertTrue("仍要写出可打开的文件", out.size() > 0);
        XSSFWorkbook book = readBack(out.toByteArray());
        assertEquals(2, book.getNumberOfSheets());
        assertEquals("汇总表只剩表头", 0, book.getSheetAt(0).getLastRowNum());
        assertEquals("材料表只剩表头", 0, book.getSheetAt(1).getLastRowNum());
        assertEquals("表头仍在", "工程名称", book.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
        assertEquals("空工程仍算导出过一个工程", 1, summary.getProjectCount());
        assertEquals(0, summary.totalRows());
        assertTrue("两表皆空要能被上层识别", summary.isEmptyContent());
    }

    /**
     * BR-009 单工程说明行：有筛选条件说明时第 2 行写说明文本，数据行从第 3 行开始；
     * 说明行同样只写进第 1 个单元格。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldWriteNoteRowAndShiftDataDownInExportOne() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        exporter.exportOne(oneRequest(ExportOneRequest.CONTENT_COMPARE, ExportOneRequest.CONTENT_MATERIAL),
                project(), new ExportSheetNotes("筛选条件：差异标记=超阈值", null), out);

        XSSFWorkbook book = readBack(out.toByteArray());
        Sheet compare = book.getSheetAt(0);
        assertEquals("筛选说明写在第 2 行", "筛选条件：差异标记=超阈值", compare.getRow(1).getCell(0).getStringCellValue());
        assertEquals("数据行顺延到第 3 行", "主变安装", compare.getRow(2).getCell(1).getStringCellValue());
        assertNull("说明行只写第 1 个单元格", compare.getRow(1).getCell(1));
        assertEquals("材料表同样有说明行", "筛选条件：差异标记=超阈值",
                book.getSheetAt(1).getRow(1).getCell(0).getStringCellValue());
    }

    /**
     * 构造单工程请求（默认工程 P1，无上送内容时按全选）。
     *
     * @param contents 勾选的导出内容编码
     * @return 单工程请求
     */
    private ExportOneRequest oneRequest(String... contents) {
        ExportOneRequest req = new ExportOneRequest();
        req.setProjectId("P1");
        req.setExportContents(contents == null || contents.length == 0
                ? new ArrayList<String>() : new ArrayList<String>(Arrays.asList(contents)));
        return req;
    }

    /**
     * 构造被导出的工程行。
     *
     * @return 工程行
     */
    private ExportableProjectRow project() {
        ExportableProjectRow row = new ExportableProjectRow();
        row.setProjectId("P1");
        row.setProjectName("甲站110kV新建工程");
        row.setProcessStatus("DONE");
        row.setMatchedJobCount(2);
        return row;
    }

    /**
     * 用默认请求执行一次单工程导出（工程取 {@link #project()}，说明行为空）。
     *
     * @param req 单工程请求
     * @return xlsx 字节
     * @throws IOException 导出失败
     */
    private byte[] exportOne(ExportOneRequest req) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        exporter.exportOne(req, project(), ExportSheetNotes.NONE, out);
        return out.toByteArray();
    }

    /**
     * 构造最简对比明细。
     *
     * @param jobName 作业名
     * @return 对比明细
     */
    private static SwCompareDetail rowOf(String jobName) {
        SwCompareDetail detail = new SwCompareDetail();
        detail.setJobName(jobName);
        detail.setDeviceUnit("台");
        return detail;
    }

    /**
     * 构造最简材料明细。
     *
     * @param materialName 材料名
     * @return 材料明细
     */
    private static SwMaterialItem materialOf(String materialName) {
        SwMaterialItem item = new SwMaterialItem();
        item.setMaterialName(materialName);
        item.setMatchStatus("MATCHED");
        return item;
    }

    /**
     * 读回导出字节并登记以便统一关闭。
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
}
