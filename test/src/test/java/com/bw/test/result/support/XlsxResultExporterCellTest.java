package com.bw.test.result.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.test.result.dto.ExportBatchRequest;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/**
 * {@link XlsxResultExporter} 的<b>单元格口径</b>单元测试，对齐设计 06 BR-002「不重算、不改判」
 * 与 BR-008「导出内容与页面展示一致」。
 *
 * <p><b>覆盖点</b>：① 金额与差异列写成<b>数值单元格</b>（可被 Excel 直接求和），
 * 值为落库的 BigDecimal 原值，不做四舍五入或重算（BR-002）；② 空值写「—」而不是 0 或空白，
 * 尤其差异为 {@code null}（未计算）不能被显示成「无差异」；③ 未匹配材料行的
 * 「匹配到的库名称 / 标准单价 / 标准合价 / 价差」四格全为「—」；④ 差异标记与匹配状态两列的值
 * <b>只能来自 {@link ExportDictTexts}</b>（导出的是中文不是编码），第 18 列「差异原因」写
 * {@code diffReason} 原文（不走字典、不写命中维度）；⑤ 工程名缺失时的分节兜底；
 * ⑥ 查询结果里的 {@code null} 行被跳过、不占行不抛异常。</p>
 *
 * <p><b>测试替身策略</b>：{@link ExportDictTexts} 用替身返回带「替身-」前缀的文案，
 * 导出值一旦等于该前缀串即可证明来源；查询服务按工程打桩固定行。</p>
 *
 * @author 开发工程师
 */
public class XlsxResultExporterCellTest {

    /** 数值断言容差。 */
    private static final double EPS = 0.000001;

    /** 只读查询服务替身。 */
    private ISwResultQueryService queryService;

    /** 字典翻译器替身。 */
    private ExportDictTexts dictTexts;

    /** 被测导出器。 */
    private XlsxResultExporter exporter;

    /** 本用例读回来的工作簿。 */
    private final List<XSSFWorkbook> openedBooks = new ArrayList<XSSFWorkbook>();

    /**
     * 装配导出器并把字典翻译器的三类翻译打桩成可控文案。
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
     * 关闭本用例读回的全部工作簿。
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
     * BR-002 数值口径：作业人工 / 定额人工 / 人工差异等列写成 {@link CellType#NUMERIC}
     * 且值等于落库的 BigDecimal 原值（含负差异），未计算的机械列写「—」文本而不是 0——
     * 一旦实现把 null 当成 0 写入，「未计算」就会伪装成「无差异」。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldWriteNumericCellsForAmountsAndNullDiffAsDash() throws Exception {
        SwCompareDetail detail = new SwCompareDetail();
        detail.setJobName("主变安装");
        detail.setDeviceUnit("台");
        detail.setJobLabor(new BigDecimal("100.50"));
        detail.setJobMaterial(new BigDecimal("0.00"));
        detail.setQuotaLabor(new BigDecimal("90"));
        detail.setDiffLabor(new BigDecimal("-15.25"));
        Mockito.when(queryService.queryCompareByProject("P1"))
                .thenReturn(Arrays.asList(detail));
        Mockito.when(queryService.queryMaterialByProject("P1"))
                .thenReturn(new ArrayList<SwMaterialItem>());

        XSSFWorkbook book = readBack(export());

        Sheet compare = book.getSheetAt(0);
        Row data = compare.getRow(2);
        assertEquals("第 1 列写工程名称", "甲站110kV新建工程", data.getCell(0).getStringCellValue());
        assertEquals("作业人工是数值单元格", CellType.NUMERIC, data.getCell(3).getCellTypeEnum());
        assertEquals("作业人工原值不重算", 100.50, data.getCell(3).getNumericCellValue(), EPS);
        assertEquals("作业材料为 0 时照常写数值", CellType.NUMERIC, data.getCell(4).getCellTypeEnum());
        assertEquals("机械未计算写「—」", "—", data.getCell(5).getStringCellValue());
        assertEquals("机械未计算不得是数值 0", CellType.STRING, data.getCell(5).getCellTypeEnum());
        assertEquals("定额人工原值", 90.0, data.getCell(8).getNumericCellValue(), EPS);
        assertEquals("负差异按原值写出", -15.25, data.getCell(12).getNumericCellValue(), EPS);
        assertEquals("合计差异未计算写「—」", "—", data.getCell(15).getStringCellValue());
        assertNotEquals("数值格与文本格类型必须区分", data.getCell(3).getCellTypeEnum(),
                data.getCell(5).getCellTypeEnum());
    }

    /**
     * 未匹配材料行口径：库内没匹配上的材料，「匹配到的库名称」「标准单价」「标准合价」「价差」
     * 四格都是「—」，而工程数量 / 工程单价仍是数值，匹配状态取字典替身返回的中文。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldWriteDashForUnmatchedMaterialStandardColumns() throws Exception {
        SwMaterialItem matched = new SwMaterialItem();
        matched.setMaterialName("角钢");
        matched.setMatchedName("标准角钢");
        matched.setUnit("t");
        matched.setQuantity(new BigDecimal("2.5"));
        matched.setUnitPrice(new BigDecimal("4300"));
        matched.setStdPrice(new BigDecimal("4100"));
        matched.setStdTotalPrice(new BigDecimal("10250"));
        matched.setPriceDiff(new BigDecimal("500"));
        matched.setMatchStatus("MATCHED");
        SwMaterialItem unmatched = new SwMaterialItem();
        unmatched.setMaterialName("水泥");
        unmatched.setUnit("t");
        unmatched.setQuantity(new BigDecimal("10"));
        unmatched.setUnitPrice(new BigDecimal("480"));
        unmatched.setMatchStatus("UNMATCHED");
        Mockito.when(dictTexts.matchStatusText("UNMATCHED")).thenReturn("替身-未匹配");
        Mockito.when(queryService.queryCompareByProject("P1"))
                .thenReturn(new ArrayList<SwCompareDetail>());
        Mockito.when(queryService.queryMaterialByProject("P1"))
                .thenReturn(Arrays.asList(matched, unmatched));

        XSSFWorkbook book = readBack(export());

        Sheet material = book.getSheetAt(1);
        Row hit = material.getRow(2);
        assertEquals("匹配上的写库名称", "标准角钢", hit.getCell(2).getStringCellValue());
        assertEquals("工程数量是数值", CellType.NUMERIC, hit.getCell(4).getCellTypeEnum());
        assertEquals("工程数量原值", 2.5, hit.getCell(4).getNumericCellValue(), EPS);
        assertEquals("工程单价原值", 4300.0, hit.getCell(5).getNumericCellValue(), EPS);
        assertEquals("标准合价原值", 10250.0, hit.getCell(8).getNumericCellValue(), EPS);
        assertEquals("已匹配状态取字典中文", "替身-已匹配", hit.getCell(10).getStringCellValue());

        Row miss = material.getRow(3);
        assertEquals("未匹配无库名称写「—」", "—", miss.getCell(2).getStringCellValue());
        assertEquals("未匹配无标准单价写「—」", "—", miss.getCell(7).getStringCellValue());
        assertEquals("未匹配无标准合价写「—」", "—", miss.getCell(8).getStringCellValue());
        assertEquals("未匹配无价差写「—」", "—", miss.getCell(9).getStringCellValue());
        assertEquals("未匹配状态取字典中文", "替身-未匹配", miss.getCell(10).getStringCellValue());
        assertEquals("未匹配的工程数量仍是数值", 10.0, miss.getCell(4).getNumericCellValue(), EPS);
    }

    /**
     * BR-008 字典中文与只读文本列：差异标记与匹配状态两列的值<b>来自翻译器</b>而不是实体里的
     * 原始编码，并核翻译器的入参是落库编码；第 18 列「差异原因」写实体 {@code diffReason} 原文
     * （设计 §5.2.3 第 1 行表头逐字，页面同列只读展示），<b>不写命中维度、不走字典</b>——
     * 命中维度只在第 2 行筛选说明里出现。差异原因为空按「—」，与页面 {@code dash} 同口径。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldWriteDictionaryChineseFromInjectedTranslator() throws Exception {
        SwCompareDetail detail = new SwCompareDetail();
        detail.setJobName("构支架安装");
        detail.setThresholdFlag("OVER_THRESHOLD");
        detail.setHitDimensions("LABOR、TOTAL");
        detail.setDiffReason("人工超阈值，请复核");
        SwCompareDetail blank = new SwCompareDetail();
        blank.setJobName("避雷器安装");
        blank.setThresholdFlag("OVER_THRESHOLD");
        SwMaterialItem item = new SwMaterialItem();
        item.setMaterialName("角钢");
        item.setMatchStatus("MATCHED");
        Mockito.when(queryService.queryCompareByProject("P1")).thenReturn(Arrays.asList(detail, blank));
        Mockito.when(queryService.queryMaterialByProject("P1")).thenReturn(Arrays.asList(item));

        XSSFWorkbook book = readBack(export());

        Row data = book.getSheetAt(0).getRow(2);
        assertEquals("差异标记列写中文", "替身-超阈值", data.getCell(16).getStringCellValue());
        assertNotEquals("差异标记列不得写原始编码", "OVER_THRESHOLD", data.getCell(16).getStringCellValue());
        assertEquals("第 18 列写差异原因原文", "人工超阈值，请复核", data.getCell(17).getStringCellValue());
        assertNotEquals("第 18 列不写命中维度的翻译", "替身-人工、合计", data.getCell(17).getStringCellValue());
        assertEquals("无差异原因按「—」占位", "—", book.getSheetAt(0).getRow(3).getCell(17).getStringCellValue());
        assertEquals("匹配状态列写中文", "替身-已匹配",
                book.getSheetAt(1).getRow(2).getCell(10).getStringCellValue());

        // 两条明细同为 OVER_THRESHOLD，翻译器按行调用两次是预期行为（列值取字典中文，不写原始编码）
        Mockito.verify(dictTexts, Mockito.times(2)).diffFlagText("OVER_THRESHOLD");
        Mockito.verify(dictTexts).matchStatusText("MATCHED");
        Mockito.verify(dictTexts, Mockito.never()).dimensionTexts(ArgumentMatchers.<String>any());
    }

    /**
     * 工程名缺失兜底：分节标题与首列写「未命名工程」，避免出现「【工程：】」这类无意义标题。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldFallbackToUnnamedProjectWhenNameMissing() throws Exception {
        ExportableProjectRow project = new ExportableProjectRow();
        project.setProjectId("P9");
        project.setProjectName("   ");
        Mockito.when(queryService.queryCompareByProject("P9"))
                .thenReturn(Arrays.asList(rowOf("隔离开关安装")));
        Mockito.when(queryService.queryMaterialByProject("P9"))
                .thenReturn(new ArrayList<SwMaterialItem>());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        exporter.exportBatch(batchRequest(), Arrays.asList(project), ExportSheetNotes.NONE, out,
                ExportProgressListener.NOOP);

        XSSFWorkbook book = readBack(out.toByteArray());
        Sheet compare = book.getSheetAt(0);
        assertEquals("分节标题兜底", "【工程：未命名工程】", compare.getRow(1).getCell(0).getStringCellValue());
        assertEquals("首列兜底", "未命名工程", compare.getRow(2).getCell(0).getStringCellValue());
    }

    /**
     * 脏数据容错：查询结果里混入 {@code null} 行时跳过不写行（既不抛 NPE，也不影响
     * {@link ExportSummary} 的行数口径——只数真正落行的数据）。
     *
     * @throws Exception 导出或读回失败
     */
    @Test
    public void shouldSkipNullRowsReturnedByQueryService() throws Exception {
        Mockito.when(queryService.queryCompareByProject("P1"))
                .thenReturn(Arrays.asList(rowOf("电容器安装"), null));
        Mockito.when(queryService.queryMaterialByProject("P1"))
                .thenReturn(Arrays.asList((SwMaterialItem) null));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExportSummary summary = exporter.exportBatch(batchRequest(),
                Arrays.asList(project("P1", "甲站110kV新建工程")), ExportSheetNotes.NONE, out,
                ExportProgressListener.NOOP);

        XSSFWorkbook book = readBack(out.toByteArray());
        assertEquals("空行不占行号", 2, book.getSheetAt(0).getLastRowNum());
        assertEquals("空行不计数", 1, summary.getCompareRows());
        assertEquals("全为空行的材料表计数为 0", 0, summary.getMaterialRows());
    }

    /**
     * 构造无筛选的批量请求（走单工程全量取数路径）。
     *
     * @return 批量请求
     */
    private static ExportBatchRequest batchRequest() {
        ExportBatchRequest req = new ExportBatchRequest();
        req.setExportScope(ExportBatchRequest.SCOPE_ALL);
        return req;
    }

    /**
     * 构造一条最简对比明细。
     *
     * @param jobName 作业名
     * @return 明细
     */
    private static SwCompareDetail rowOf(String jobName) {
        SwCompareDetail detail = new SwCompareDetail();
        detail.setJobName(jobName);
        return detail;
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
     * 用默认工程「甲站110kV新建工程」跑一次批量导出。
     *
     * @return xlsx 字节
     * @throws IOException 导出失败
     */
    private byte[] export() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        exporter.exportBatch(batchRequest(), Arrays.asList(project("P1", "甲站110kV新建工程")),
                ExportSheetNotes.NONE, out, ExportProgressListener.NOOP);
        return out.toByteArray();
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
