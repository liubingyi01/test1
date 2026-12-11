package com.bw.test.submission.support;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

/**
 * Excel 首个内容页标题读取器（设计 §10.2 步骤 6，配合 {@link FileContentTypeRecognizer}）。
 *
 * <p><b>作用</b>：打开 xls / xlsx 的第一个工作表，按行扫描前若干行，返回第一段非空文本，
 * 作为「首个内容页标题」交给按内容判据的识别器。</p>
 *
 * <p><b>输入输出语义</b>：只对 {@code .xls} / {@code .xlsx} 生效，其他格式直接返回
 * {@code null}；文件加密、损坏、或前 N 行全空时同样返回 {@code null}——
 * 按设计 §12.1 风险 6，读取失败应降级为「未识别」而不是阻断整批（BR-008）。</p>
 *
 * <p><b>关键边界</b>：最多扫描 {@link #MAX_SCAN_ROWS} 行、每行最多 {@link #MAX_SCAN_CELLS} 个单元格，
 * 避免超大表在识别阶段耗时失控；只读第一个 sheet。</p>
 *
 * @author 开发工程师
 */
@Component
public class FileContentTitleReader {

    /** 最多扫描的行数，标题通常在首页前几行。 */
    private static final int MAX_SCAN_ROWS = 20;

    /** 单行最多扫描的单元格数。 */
    private static final int MAX_SCAN_CELLS = 20;

    /** 返回文本的最大长度，避免超长串进入识别与日志。 */
    private static final int MAX_TITLE_LENGTH = 200;

    /**
     * 读取 Excel 首个内容页的标题文本。
     *
     * @param file 已落盘的送审文件，可为 {@code null}
     * @return 首段非空文本；非 Excel、读取失败或无内容时返回 {@code null}
     */
    public String readTitle(File file) {
        if (file == null || !file.exists() || !file.isFile()) {
            return null;
        }
        if (!isExcel(file.getName())) {
            return null;
        }

        InputStream in = null;
        Workbook workbook = null;
        try {
            in = new FileInputStream(file);
            workbook = WorkbookFactory.create(in);
            if (workbook.getNumberOfSheets() <= 0) {
                return null;
            }
            Sheet sheet = workbook.getSheetAt(0);
            int lastRow = Math.min(sheet.getLastRowNum(), MAX_SCAN_ROWS - 1);
            for (int r = 0; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                String text = firstTextInRow(row);
                if (text != null && !text.trim().isEmpty()) {
                    return truncate(text.trim());
                }
            }
            return null;
        } catch (Exception e) {
            // 加密 / 损坏 / 非标准格式：降级为未识别，不阻断整批（BR-008）
            return null;
        } finally {
            closeQuietly(workbook);
            closeQuietly(in);
        }
    }

    /**
     * 取一行的第一个非空文本单元格。
     *
     * @param row 行对象，可为 {@code null}
     * @return 文本；无文本时返回 {@code null}
     */
    private String firstTextInRow(Row row) {
        if (row == null) {
            return null;
        }
        int lastCell = Math.min(row.getLastCellNum(), MAX_SCAN_CELLS);
        for (int c = 0; c < lastCell; c++) {
            Cell cell = row.getCell(c);
            if (cell == null) {
                continue;
            }
            String text = cellText(cell);
            if (text != null && !text.trim().isEmpty()) {
                return text;
            }
        }
        return null;
    }

    /**
     * 按单元格类型取文本表示。
     *
     * @param cell 单元格，非空
     * @return 文本值；无可用文本时返回 {@code null}
     */
    private String cellText(Cell cell) {
        switch (cell.getCellType()) {
            case Cell.CELL_TYPE_STRING:
                return cell.getStringCellValue();
            case Cell.CELL_TYPE_NUMERIC:
                return String.valueOf(cell.getNumericCellValue());
            case Cell.CELL_TYPE_BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case Cell.CELL_TYPE_FORMULA:
                return cell.getCellFormula();
            default:
                return null;
        }
    }

    /**
     * 判断是否为 Excel 文件。
     *
     * @param fileName 文件名，可为 {@code null}
     * @return {@code true} 表示 xls / xlsx
     */
    private boolean isExcel(String fileName) {
        if (fileName == null) {
            return false;
        }
        String lower = fileName.toLowerCase();
        return lower.endsWith(".xls") || lower.endsWith(".xlsx");
    }

    /**
     * 截断标题，避免超长串进入识别与日志。
     *
     * @param text 原文本
     * @return 截断后的文本
     */
    private String truncate(String text) {
        return text.length() <= MAX_TITLE_LENGTH ? text : text.substring(0, MAX_TITLE_LENGTH);
    }

    /**
     * 静默关闭资源。
     *
     * @param closeable 资源，可为 {@code null}
     */
    private void closeQuietly(java.io.Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception ignored) {
                // 忽略关闭异常
            }
        }
    }
}
