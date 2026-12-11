package com.bw.test.result.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.test.result.dto.ExportBatchRequest;
import com.bw.test.result.dto.ExportOneRequest;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.util.List;

/**
 * xlsx 导出器（设计 06 §7.1 {@code XlsxResultExporter}、§7.2「关键实现」）。
 *
 * <p><b>流式写</b>：{@link SXSSFWorkbook} 窗口 100 行，写完即刷到临时文件，
 * 500 工程 × 明细行的量级内存可控（设计 §3.3「性能与容量」③）。
 * 每个工程<b>单独查询一次</b>并立刻落行，不在内存里攒全量数据；
 * 未填筛选条件时走「单工程全量」查询，填了则按 {@value ExportFilters#EXPORT_CHUNK_SIZE}
 * 行分块读，两条路径都不把整表读进内存。</p>
 *
 * <p><b>逐字一致的产物形态（BR-007 / BR-008）</b>：两个工作表名
 * 「作业对比汇总表」「装置性材料明细」各占一个，不合并；表头 18 列 / 11 列
 * 与设计 §5.2.3 逐字一致，且与页面列名一致。</p>
 *
 * <p><b>只读上游（BR-002）</b>：本类只做「取落库结果 → 排版 → 写字典中文」，
 * <b>不重算差异、不改判阈值</b>；差异为 {@code null} 的格子写「—」而不是 0，
 * 避免把「未计算」显示成「无差异」。</p>
 *
 * @author 开发工程师
 */
@Component
public class XlsxResultExporter implements ResultExporter {

    /** 工作表名：作业对比汇总表（BR-007 逐字）。 */
    static final String SHEET_COMPARE = "作业对比汇总表";

    /** 工作表名：装置性材料明细（BR-007 逐字）。 */
    static final String SHEET_MATERIAL = "装置性材料明细";

    /** 汇总表表头 18 列（设计 §5.2.3 第 1 行，逐字）。 */
    static final String[] COMPARE_HEADERS = {
            "工程名称", "明细作业名称", "设备单位", "作业人工", "作业材料", "作业机械", "作业合计",
            "定额编码", "定额人工", "定额材料", "定额机械", "定额合计",
            "人工差异(%)", "材料差异(%)", "机械差异(%)", "合计差异(%)", "差异标记", "差异原因"
    };

    /** 材料明细表头 11 列（设计 §5.2.3 第 1 行，逐字）。 */
    static final String[] MATERIAL_HEADERS = {
            "工程名称", "材料名称", "匹配到的库名称", "单位", "工程数量", "工程单价",
            "工程合价", "标准单价", "标准合价", "价差", "匹配状态"
    };

    /** 分节标题前缀（设计 §5.2.3「【工程：XXX】」）。 */
    private static final String SECTION_PREFIX = "【工程：";

    /** 分节标题后缀。 */
    private static final String SECTION_SUFFIX = "】";

    /** 空值占位符，与页面「—」口径一致。 */
    private static final String DASH = "—";

    /** SXSSF 内存窗口行数（设计 §3.3）。 */
    private static final int WINDOW_ROWS = 100;

    /** 06 的只读查询服务。 */
    @Autowired
    private ISwResultQueryService swResultQueryService;

    /** 字典码 → 中文翻译器（导出件脱离前端，必须自己翻）。 */
    @Autowired
    private ExportDictTexts exportDictTexts;

    /**
     * 批量导出：一个文件、两 Sheet、各自按工程分节（BR-004 / BR-005）。
     *
     * <p><b>关键边界</b>：两个 Sheet <b>无条件创建</b>（即使全部工程都没有数据），
     * 满足 BR-007「工作表必存在」；{@code projects} 顺序即分节顺序，
     * 由门禁保证都是「已完成且有对比结果」的工程。</p>
     *
     * @param req      批量导出请求（取筛选条件）
     * @param projects 门禁放行的工程清单
     * @param notes    说明行文本，可为 {@code null}
     * @param out      目标流，调用方负责关闭
     * @param listener 进度回调，非空
     * @return 行数统计
     * @throws IOException 取数或写流失败
     */
    @Override
    public ExportSummary exportBatch(ExportBatchRequest req, List<ExportableProjectRow> projects,
                                     ExportSheetNotes notes, OutputStream out,
                                     ExportProgressListener listener) throws IOException {
        ExportFilters filters = ExportFilters.from(req);
        SXSSFWorkbook workbook = new SXSSFWorkbook(WINDOW_ROWS);
        try {
            Styles styles = new Styles(workbook);
            Sheet compare = createSheet(workbook, styles, SHEET_COMPARE, COMPARE_HEADERS);
            Sheet material = createSheet(workbook, styles, SHEET_MATERIAL, MATERIAL_HEADERS);
            Cursor compareCursor = new Cursor(afterHead(compare, notes, styles, COMPARE_HEADERS.length));
            Cursor materialCursor = new Cursor(afterHead(material, notes, styles, MATERIAL_HEADERS.length));

            ExportSummary summary = new ExportSummary();
            int total = projects == null ? 0 : projects.size();
            for (int i = 0; i < total; i++) {
                ExportableProjectRow project = projects.get(i);
                if (project == null) {
                    continue;
                }
                String title = SECTION_PREFIX + safeName(project.getProjectName()) + SECTION_SUFFIX;
                compareCursor.row = writeSection(compare, compareCursor.row, title, styles,
                        COMPARE_HEADERS.length);
                materialCursor.row = writeSection(material, materialCursor.row, title, styles,
                        MATERIAL_HEADERS.length);
                writeCompare(compare, compareCursor, project, filters, styles);
                writeMaterial(material, materialCursor, project, filters, styles);
                summary.addProject(compareCursor.written, materialCursor.written);
                compareCursor.written = 0;
                materialCursor.written = 0;
                listener.onProjectDone(i + 1, total);
            }
            workbook.write(out);
            return summary;
        } finally {
            // dispose 清理 SXSSF 的行缓存临时文件；close 由调用方对流负责
            workbook.dispose();
        }
    }

    /**
     * 单工程导出：勾选哪项内容生成哪个 Sheet，0 行也只写表头（BR-006 / BR-007）。
     *
     * <p><b>与设计 §7.2 的差异</b>：设计写「Sheet1 / Sheet2」，本实现按
     * {@code exportContents} 决定建哪几个（取消勾选的不建），
     * 这是需求 UC-003 验收标准 3 的字面要求。</p>
     *
     * @param req     单工程导出请求
     * @param project 工程信息
     * @param notes   说明行文本，可为 {@code null}
     * @param out     目标流，调用方负责关闭
     * @return 行数统计（含 {@code emptyContent} 空表标记）
     * @throws IOException 取数或写流失败
     */
    @Override
    public ExportSummary exportOne(ExportOneRequest req, ExportableProjectRow project,
                                   ExportSheetNotes notes, OutputStream out) throws IOException {
        ExportFilters filters = ExportFilters.from(req);
        boolean wantCompare = wants(req, ExportOneRequest.CONTENT_COMPARE);
        boolean wantMaterial = wants(req, ExportOneRequest.CONTENT_MATERIAL);
        SXSSFWorkbook workbook = new SXSSFWorkbook(WINDOW_ROWS);
        try {
            Styles styles = new Styles(workbook);
            ExportSummary summary = new ExportSummary();
            Cursor compareCursor = new Cursor(1);
            Cursor materialCursor = new Cursor(1);
            if (wantCompare) {
                Sheet sheet = createSheet(workbook, styles, SHEET_COMPARE, COMPARE_HEADERS);
                compareCursor.row = afterHead(sheet, notes, styles, COMPARE_HEADERS.length);
                writeCompare(sheet, compareCursor, project, filters, styles);
            }
            if (wantMaterial) {
                Sheet sheet = createSheet(workbook, styles, SHEET_MATERIAL, MATERIAL_HEADERS);
                materialCursor.row = afterHead(sheet, notes, styles, MATERIAL_HEADERS.length);
                writeMaterial(sheet, materialCursor, project, filters, styles);
            }
            summary.addProject(compareCursor.written, materialCursor.written);
            workbook.write(out);
            return summary;
        } finally {
            workbook.dispose();
        }
    }

    /**
     * 建工作表并写表头行，同时设列宽（SXSSF 需在写数据前设列宽）。
     *
     * @param workbook 工作簿
     * @param styles   样式集
     * @param name     工作表名（逐字）
     * @param headers  表头文案
     * @return 已写表头的工作表
     */
    private Sheet createSheet(SXSSFWorkbook workbook, Styles styles, String name, String[] headers) {
        Sheet sheet = workbook.createSheet(name);
        for (int i = 0; i < headers.length; i++) {
            sheet.setColumnWidth(i, 16 * 256);
        }
        Row header = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(styles.header);
        }
        return sheet;
    }

    /**
     * 写第 2 行的说明（筛选条件 / 被排除清单），无说明时不占行。
     *
     * @param sheet    工作表
     * @param notes    说明文本，可为 {@code null}
     * @param styles   样式集
     * @param colCount 列数
     * @return 下一可用行号
     */
    private int afterHead(Sheet sheet, ExportSheetNotes notes, Styles styles, int colCount) {
        if (notes == null || notes.isEmpty()) {
            return 1;
        }
        Row row = sheet.createRow(1);
        Cell cell = row.createCell(0);
        cell.setCellValue(notes.toCellText());
        cell.setCellStyle(styles.note);
        return 2;
    }

    /**
     * 写工程分节标题行（合并整行，加粗）。
     *
     * @param sheet    工作表
     * @param rowIdx   当前行号
     * @param title    标题文本（含【工程：】）
     * @param styles   样式集
     * @param colCount 合并列数
     * @return 下一可用行号
     */
    private int writeSection(Sheet sheet, int rowIdx, String title, Styles styles, int colCount) {
        Row row = sheet.createRow(rowIdx);
        Cell cell = row.createCell(0);
        cell.setCellValue(title);
        cell.setCellStyle(styles.section);
        for (int i = 1; i < colCount; i++) {
            row.createCell(i).setCellStyle(styles.section);
        }
        sheet.addMergedRegion(new CellRangeAddress(rowIdx, rowIdx, 0, colCount - 1));
        return rowIdx + 1;
    }

    /**
     * 写某工程的作业对比明细行。
     *
     * <p><b>取数策略</b>：无筛选条件时一次取全量（{@code queryCompareByProject}）；
     * 有筛选条件时按 {@value ExportFilters#EXPORT_CHUNK_SIZE} 行分块读并边读边写。
     * 分块依赖 Mapper 的<b>确定性默认排序</b>（末位以 {@code id} 兜底排序），
     * 否则跨块可能重复或漏行——故这里<b>不</b>接受调用方传入的排序参数。</p>
     *
     * @param sheet   工作表
     * @param cursor  游标（当前行号 + 本工程已写行数）
     * @param project 工程
     * @param filters 筛选条件
     * @param styles  样式集
     */
    private void writeCompare(Sheet sheet, Cursor cursor, ExportableProjectRow project,
                              ExportFilters filters, Styles styles) {
        String projectId = project.getProjectId();
        String projectName = safeName(project.getProjectName());
        if (filters.isEmpty()) {
            appendCompareRows(sheet, cursor, swResultQueryService.queryCompareByProject(projectId),
                    projectName, styles);
            return;
        }
        int offset = 0;
        while (true) {
            List<SwCompareDetail> chunk = swResultQueryService.queryComparePage(
                    filters.compareParam(projectId, offset, ExportFilters.EXPORT_CHUNK_SIZE));
            if (chunk == null || chunk.isEmpty()) {
                return;
            }
            appendCompareRows(sheet, cursor, chunk, projectName, styles);
            if (chunk.size() < ExportFilters.EXPORT_CHUNK_SIZE) {
                return;
            }
            offset += ExportFilters.EXPORT_CHUNK_SIZE;
        }
    }

    /**
     * 把一批对比明细写成行。
     *
     * @param sheet       工作表
     * @param cursor      游标
     * @param rows        明细行，可为 {@code null}
     * @param projectName 工程名称（第 1 列）
     * @param styles      样式集
     */
    private void appendCompareRows(Sheet sheet, Cursor cursor, List<SwCompareDetail> rows,
                                   String projectName, Styles styles) {
        if (rows == null) {
            return;
        }
        for (SwCompareDetail item : rows) {
            if (item == null) {
                continue;
            }
            Row row = sheet.createRow(cursor.row++);
            int col = 0;
            text(row, col++, projectName);
            text(row, col++, item.getJobName());
            text(row, col++, item.getDeviceUnit());
            number(row, col++, item.getJobLabor());
            number(row, col++, item.getJobMaterial());
            number(row, col++, item.getJobMachine());
            number(row, col++, item.getJobTotal());
            text(row, col++, item.getQuotaCode());
            number(row, col++, item.getQuotaLabor());
            number(row, col++, item.getQuotaMaterial());
            number(row, col++, item.getQuotaMachine());
            number(row, col++, item.getQuotaTotal());
            number(row, col++, item.getDiffLabor());
            number(row, col++, item.getDiffMaterial());
            number(row, col++, item.getDiffMachine());
            number(row, col++, item.getDiffTotal());
            text(row, col++, exportDictTexts.diffFlagText(item.getThresholdFlag()));
            /*
             * 第 18 列是「差异原因」（设计 §5.2.3 表头逐字 / BR-008 导出列与页面列一致），
             * 落库的 diff_reason 由 05 模块维护，本模块只读直出（BR-002）；
             * 命中维度不是导出列，只在第 2 行筛选说明里出现（ExportFilters#describe）。
             */
            text(row, col, item.getDiffReason());
            cursor.written++;
        }
    }

    /**
     * 写某工程的装置性材料明细行（取数策略同 {@link #writeCompare}）。
     *
     * @param sheet   工作表
     * @param cursor  游标
     * @param project 工程
     * @param filters 筛选条件
     * @param styles  样式集
     */
    private void writeMaterial(Sheet sheet, Cursor cursor, ExportableProjectRow project,
                               ExportFilters filters, Styles styles) {
        String projectId = project.getProjectId();
        String projectName = safeName(project.getProjectName());
        if (filters.isEmpty()) {
            appendMaterialRows(sheet, cursor, swResultQueryService.queryMaterialByProject(projectId),
                    projectName);
            return;
        }
        int offset = 0;
        while (true) {
            List<SwMaterialItem> chunk = swResultQueryService.queryMaterialPage(
                    filters.materialParam(projectId, offset, ExportFilters.EXPORT_CHUNK_SIZE));
            if (chunk == null || chunk.isEmpty()) {
                return;
            }
            appendMaterialRows(sheet, cursor, chunk, projectName);
            if (chunk.size() < ExportFilters.EXPORT_CHUNK_SIZE) {
                return;
            }
            offset += ExportFilters.EXPORT_CHUNK_SIZE;
        }
    }

    /**
     * 把一批材料明细写成行。
     *
     * @param sheet       工作表
     * @param cursor      游标
     * @param rows        材料行，可为 {@code null}
     * @param projectName 工程名称（第 1 列）
     */
    private void appendMaterialRows(Sheet sheet, Cursor cursor, List<SwMaterialItem> rows,
                                    String projectName) {
        if (rows == null) {
            return;
        }
        for (SwMaterialItem item : rows) {
            if (item == null) {
                continue;
            }
            Row row = sheet.createRow(cursor.row++);
            int col = 0;
            text(row, col++, projectName);
            text(row, col++, item.getMaterialName());
            text(row, col++, item.getMatchedName());
            text(row, col++, item.getUnit());
            number(row, col++, item.getQuantity());
            number(row, col++, item.getUnitPrice());
            number(row, col++, item.getTotalPrice());
            number(row, col++, item.getStdPrice());
            number(row, col++, item.getStdTotalPrice());
            number(row, col++, item.getPriceDiff());
            text(row, col, exportDictTexts.matchStatusText(item.getMatchStatus()));
            cursor.written++;
        }
    }

    /**
     * 是否勾选了某项导出内容。
     *
     * <p><b>兜底</b>：{@code exportContents} 为空视为「全选」——正常请求已由
     * {@code SwResultAppService} 拒绝，这里只是防御被直接调用的场景，
     * 不静默产出「只有表头都没有」的空工作簿。</p>
     *
     * @param req  单工程导出请求
     * @param code 内容编码（{@code COMPARE} / {@code MATERIAL}）
     * @return 已勾选返回 {@code true}
     */
    private boolean wants(ExportOneRequest req, String code) {
        List<String> contents = req.getExportContents();
        if (contents == null || contents.isEmpty()) {
            return true;
        }
        for (String content : contents) {
            if (content != null && code.equalsIgnoreCase(content.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 写文本单元格，空值写「—」（不把「未计算」显示成空白或 0）。
     *
     * @param row   行
     * @param index 列号
     * @param value 文本，可为 {@code null}
     */
    private void text(Row row, int index, String value) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value == null || value.trim().isEmpty() ? DASH : value);
    }

    /**
     * 写数值单元格，空值写「—」（差异为 {@code null} 表示未计算，不能写 0）。
     *
     * @param row   行
     * @param index 列号
     * @param value 数值，可为 {@code null}
     */
    private void number(Row row, int index, BigDecimal value) {
        Cell cell = row.createCell(index);
        if (value == null) {
            cell.setCellValue(DASH);
            return;
        }
        cell.setCellValue(value.doubleValue());
    }

    /**
     * 工程名兜底，避免分节标题出现「【工程：】」。
     *
     * @param projectName 工程名称，可为 {@code null}
     * @return 非空名称
     */
    private String safeName(String projectName) {
        return projectName == null || projectName.trim().isEmpty() ? "未命名工程" : projectName.trim();
    }

    /**
     * 行游标：当前行号 + 本工程已写数据行数。
     */
    private static final class Cursor {

        /** 下一可用行号。 */
        private int row;

        /** 本工程已写入的数据行数（写完由统计类清零）。 */
        private int written;

        /**
         * 构造游标。
         *
         * @param row 起始行号
         */
        private Cursor(int row) {
            this.row = row;
        }
    }

    /**
     * 工作簿级样式集（POI 的样式必须整本复用，逐格新建会撑爆样式表并触发上限）。
     */
    private static final class Styles {

        /** 表头样式：加粗 + 细边框。 */
        private final CellStyle header;

        /** 分节标题样式：加粗 + 细边框。 */
        private final CellStyle section;

        /** 说明行样式：斜体。 */
        private final CellStyle note;

        /**
         * 在工作簿上创建三种样式。
         *
         * @param workbook 工作簿
         */
        private Styles(SXSSFWorkbook workbook) {
            this.header = build(workbook, true, false);
            this.section = build(workbook, true, false);
            this.note = build(workbook, false, true);
        }

        /**
         * 构造一个样式。
         *
         * @param workbook 工作簿
         * @param bold     是否加粗
         * @param italic   是否斜体
         * @return 样式
         */
        private static CellStyle build(SXSSFWorkbook workbook, boolean bold, boolean italic) {
            CellStyle style = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(bold);
            font.setItalic(italic);
            style.setFont(font);
            style.setBorderBottom(BorderStyle.THIN);
            return style;
        }
    }
}
