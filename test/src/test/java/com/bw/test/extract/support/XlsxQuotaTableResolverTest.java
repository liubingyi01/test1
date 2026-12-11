package com.bw.test.extract.support;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link XlsxQuotaTableResolver} 单元测试，覆盖设计 02 §3.3 性能要求①（SAX 流式）、
 * §7.2 {@code extractQuota} 步骤 2~4 与 BR-001~BR-004。
 *
 * <p>覆盖点：真实 xlsx 端到端解析（不 mock POI）、表头按列名关键字动态定位
 * （不写死行号）、表三甲/表三乙来源表判定、汇总行排除为「汇总行」、
 * 无编码行标注「无定额编码」、空文件与不支持格式的失败文案。</p>
 *
 * @author 开发工程师
 */
public class XlsxQuotaTableResolverTest {

    /** 临时目录，用于生成测试用 xlsx。 */
    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    /** 被测对象。 */
    private final XlsxQuotaTableResolver resolver = new XlsxQuotaTableResolver();

    /**
     * 标准表三甲：表头在第 1 行，应逐行取到定额条目，
     * 汇总行与小计行进入「汇总行」，无编码行进入「无定额编码」。
     *
     * @throws Exception 生成文件失败
     */
    @Test
    public void shouldResolveTable3AWithHeaderDetection() throws Exception {
        File file = tempFolder.newFile("表三甲.xlsx");
        writeWorkbook(file, "设备检修单位工程估算表", new String[][]{
                {"编制依据", "项目名称", "单位", "数量", "合价-检修费-费用金额", "人工", "材料", "机械", "合计"},
                {"JX-001", "更换变压器", "台", "2", "1000.00", "300.00", "500.00", "200.00", "1000.00"},
                {"JX-002", "更换断路器", "台", "3", "600.50", "200.00", "300.00", "100.50", "600.50"},
                {"", "小计", "", "", "1600.50", "", "", "", "1600.50"},
                {"", "其他零星工作", "项", "1", "50.00", "", "", "", "50.00"}
        });

        QuotaTableResolver.ResolveResult result = resolver.resolve(file);

        assertTrue(result.isSuccess());
        List<QuotaTableResolver.QuotaRow> rows = result.getRows();
        assertEquals(4, rows.size());

        // 正常行
        QuotaTableResolver.QuotaRow first = rows.get(0);
        assertEquals("TABLE_3A", first.getSourceTable());
        assertEquals("JX-001", first.getQuotaCode());
        assertEquals("更换变压器", first.getItemName());
        assertEquals("台", first.getUnit());
        assertEquals("2", first.getQuantity());
        assertEquals("1000.00", first.getRepairFee());
        assertNull(first.getRowReason());
        assertEquals(Integer.valueOf(2), first.getRowNo());

        // 汇总行：原因标注为「汇总行」
        QuotaTableResolver.QuotaRow summary = rows.get(2);
        assertEquals("汇总行", summary.getRowReason());

        // 有名称无编码：原因标注为「无定额编码」
        QuotaTableResolver.QuotaRow noCode = rows.get(3);
        assertEquals("无定额编码", noCode.getRowReason());
    }

    /**
     * 表头不在第 1 行（客户模板在第 3 行）时，按列名关键字仍应正确定位。
     *
     * @throws Exception 生成文件失败
     */
    @Test
    public void shouldDetectHeaderAtLaterRow() throws Exception {
        File file = tempFolder.newFile("偏移表头.xlsx");
        writeWorkbook(file, "设备检修单位工程估算表", new String[][]{
                {"某某工程估算书"},
                {"编制单位：某某设计院"},
                {"编制依据", "项目名称", "单位", "数量", "合价"},
                {"JX-010", "更换隔离开关", "组", "4", "800"}
        });

        QuotaTableResolver.ResolveResult result = resolver.resolve(file);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getRows().size());
        QuotaTableResolver.QuotaRow row = result.getRows().get(0);
        assertEquals("JX-010", row.getQuotaCode());
        assertEquals("更换隔离开关", row.getItemName());
        assertEquals("4", row.getQuantity());
        assertEquals("800", row.getRepairFee());
    }

    /**
     * 标题含「建筑修缮」时应判为表三乙。
     *
     * @throws Exception 生成文件失败
     */
    @Test
    public void shouldResolveTable3BFromTitle() throws Exception {
        File file = tempFolder.newFile("表三乙.xlsx");
        writeWorkbook(file, "建筑修缮单位工程估算表", new String[][]{
                {"编制依据", "项目名称", "单位", "数量", "合价", "修缮单价"},
                {"JX-101", "外墙修缮", "平方米", "120", "9600", "80"}
        });

        QuotaTableResolver.ResolveResult result = resolver.resolve(file);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getRows().size());
        QuotaTableResolver.QuotaRow row = result.getRows().get(0);
        assertEquals("TABLE_3B", row.getSourceTable());
        assertEquals("80", row.getRepairUnitPrice());
    }

    /**
     * 找不到目标表（只有无关内容）时返回「未识别到…」失败文案。
     *
     * @throws Exception 生成文件失败
     */
    @Test
    public void shouldFailWhenNoTargetTable() throws Exception {
        File file = tempFolder.newFile("无关.xlsx");
        writeWorkbook(file, "无关内容", new String[][]{
                {"这是一份与定额无关的材料"}
        });

        QuotaTableResolver.ResolveResult result = resolver.resolve(file);

        assertFalse(result.isSuccess());
        assertEquals(XlsxQuotaTableResolver.MSG_NO_TABLE, result.getFailReason());
        assertTrue(result.getRows().isEmpty());
    }

    /**
     * 非 xlsx 格式（xls）本期不支持，返回「未识别到…」而非抛异常。
     *
     * @throws Exception 生成文件失败
     */
    @Test
    public void shouldRejectUnsupportedFormat() throws Exception {
        File file = tempFolder.newFile("旧格式.xls");
        QuotaTableResolver.ResolveResult result = resolver.resolve(file);

        assertFalse(result.isSuccess());
        assertEquals(XlsxQuotaTableResolver.MSG_NO_TABLE, result.getFailReason());
    }

    /**
     * 文件不存在时返回「文件无法打开」失败文案。
     */
    @Test
    public void shouldFailForMissingFile() {
        QuotaTableResolver.ResolveResult result =
                resolver.resolve(new File(tempFolder.getRoot(), "not-exists.xlsx"));

        assertFalse(result.isSuccess());
        assertEquals(XlsxQuotaTableResolver.MSG_UNREADABLE, result.getFailReason());
    }

    /**
     * 加密 / 损坏文件应返回「文件无法打开」而非抛异常。
     *
     * @throws Exception 生成文件失败
     */
    @Test
    public void shouldFailForCorruptFile() throws Exception {
        File file = tempFolder.newFile("损坏.xlsx");
        OutputStream out = new FileOutputStream(file);
        try {
            out.write(new byte[]{'P', 'K', 0x03, 0x04, 0x00, 0x01, 0x02});
        } finally {
            out.close();
        }

        QuotaTableResolver.ResolveResult result = resolver.resolve(file);

        assertFalse(result.isSuccess());
        assertEquals(XlsxQuotaTableResolver.MSG_UNREADABLE, result.getFailReason());
    }

    /**
     * 空文件（{@code null}）返回「文件无法打开」。
     */
    @Test
    public void shouldFailForNullFile() {
        QuotaTableResolver.ResolveResult result = resolver.resolve(null);
        assertFalse(result.isSuccess());
        assertNotNull(result.getFailReason());
    }

    /**
     * 生成一个含单个 sheet 的 xlsx：第 1 行为标题，其后为数据行。
     *
     * @param file    目标文件
     * @param title   sheet 标题
     * @param content 行内容（第一行为表头）
     * @throws Exception 写文件失败
     */
    private void writeWorkbook(File file, String title, String[][] content) throws Exception {
        XSSFWorkbook workbook = new XSSFWorkbook();
        OutputStream out = null;
        try {
            Sheet sheet = workbook.createSheet(title);
            int rowIdx = 0;
            for (String[] line : content) {
                Row row = sheet.createRow(rowIdx++);
                for (int c = 0; c < line.length; c++) {
                    Cell cell = row.createCell(c);
                    cell.setCellValue(line[c]);
                }
            }
            out = new FileOutputStream(file);
            workbook.write(out);
        } finally {
            if (out != null) {
                out.close();
            }
            workbook.close();
        }
    }
}
