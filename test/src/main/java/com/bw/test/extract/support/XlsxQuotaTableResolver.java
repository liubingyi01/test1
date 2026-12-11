package com.bw.test.extract.support;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler.SheetContentsHandler;
import org.apache.poi.xssf.model.StylesTable;
import org.apache.poi.xssf.usermodel.XSSFComment;
import org.springframework.stereotype.Component;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.XMLReaderFactory;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 基于 SAX 事件流的 xlsx 定额表解析器（设计 02 §3.3 性能要求① / §7.1 / §12.1 风险 1、2）。
 *
 * <p><b>作用</b>：实现 {@link QuotaTableResolver}，用 {@code XSSFReader} +
 * {@code SheetContentsHandler} <b>流式</b>读取 xlsx，逐个 sheet 定位
 * 「表三甲 / 表三乙」并逐行取数。<b>不使用</b> {@code XSSFWorkbook} 把整本读进内存——
 * 2000 行 × 多 sheet 的造价表若整本载入会显著抬高峰值内存（设计 §3.3 ① 明确要求 SAX）。</p>
 *
 * <p><b>表结构识别（BR-001）</b>：sheet 是否为目标表由<b>表头列名关键字</b>判定，
 * 不写死行号与 sheet 名——客户模板表头可能在第 3 行甚至更后（设计 §12.1 风险 1）。
 * 判定规则：在前 {@link #MAX_HEADER_SCAN_ROWS} 行内找到同时含「项目名称」语义列与
 * 至少一个数值列（数量 / 合价）的行，该行即表头；表三甲 / 表三乙由 sheet 标题行或
 * 表头附近的表名文本区分。</p>
 *
 * <p><b>输入输出语义</b>：输入磁盘文件，输出 {@link ResolveResult}；
 * 文件加密 / 损坏 / 非 xlsx / 找不到目标表都表达为 {@code failReason}
 * （文案逐字对齐设计 §5.2.1「失败文案」），<b>不抛异常</b>。</p>
 *
 * <p><b>关键边界</b>：
 * ① 只处理 {@code .xlsx}；{@code .xls} 与其它格式返回「未识别到…」失败原因（设计 §12.2 第 2 项）；
 * ② 每个 sheet 读取行数上限 {@link #MAX_ROWS_PER_SHEET}，超出即停止——防止异常文件拖垮解析；
 * ③ 单行只取前 {@link #MAX_COLUMNS} 列，与定额表实际列宽相符。</p>
 *
 * @author 开发工程师
 */
@Component
public class XlsxQuotaTableResolver implements QuotaTableResolver {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(XlsxQuotaTableResolver.class);

    /** 未识别到目标表的统一失败文案（逐字对齐设计 §5.2.1）。 */
    static final String MSG_NO_TABLE = "未识别到设备检修/建筑修缮估（概、结）算表";

    /** 文件无法打开的失败文案（逐字对齐设计 §5.2.1）。 */
    static final String MSG_UNREADABLE = "文件无法打开，请确认未加密或未损坏";

    /** 表头扫描的最大行数：表头通常在前 20 行内（设计 §12.1 风险 1）。 */
    static final int MAX_HEADER_SCAN_ROWS = 20;

    /** 单个 sheet 最多处理的数据行数，防止异常文件无界读取。 */
    static final int MAX_ROWS_PER_SHEET = 5000;

    /** 单行最多处理的列数，与定额表实际列宽相符。 */
    static final int MAX_COLUMNS = 30;

    /** 表三甲标题关键字（设备检修单位工程估算表）。 */
    static final String TITLE_3A = "设备检修";

    /** 表三乙标题关键字（建筑修缮单位工程估算表）。 */
    static final String TITLE_3B = "建筑修缮";

    /** 表三甲 / 表三乙的通用标题关键字（二者共有的「单位工程估算表」）。 */
    static final String TITLE_COMMON_3 = "单位工程";

    /** 表头必需列：项目名称列的关键字。 */
    static final String HEAD_ITEM_NAME = "项目名称";

    /** 表头数值列：数量列的关键字。 */
    static final String HEAD_QUANTITY = "数量";

    /** 表头数值列：合价列的关键字。 */
    static final String HEAD_TOTAL = "合价";

    /**
     * 解析一个 xlsx 造价文件，取出全部表三甲 / 表三乙的数据行。
     *
     * <p><b>失败语义</b>：任何一步失败都返回带 {@code failReason} 的结果，
     * 由调用方置工程失败并写 {@code fail_reason}，<b>不向线程池抛出</b>。</p>
     *
     * @param file 造价文件，非空且应存在
     * @return 解析结果
     */
    @Override
    public ResolveResult resolve(File file) {
        if (file == null || !file.exists() || !file.isFile()) {
            return new ResolveResult(MSG_UNREADABLE);
        }
        String name = file.getName().toLowerCase();
        if (!name.endsWith(".xlsx")) {
            // .xls 为二进制 HSSF 格式，SAX 事件流不可用；本期明确不支持（设计 §12.2 第 2 项）
            return new ResolveResult(MSG_NO_TABLE);
        }

        OPCPackage pkg = null;
        try {
            pkg = OPCPackage.open(file, PackageAccess.READ);
            XSSFReader reader = new XSSFReader(pkg);
            StylesTable styles = reader.getStylesTable();
            ReadOnlySharedStringsTable strings = new ReadOnlySharedStringsTable(pkg);
            DataFormatter formatter = new DataFormatter();

            List<QuotaRow> all = new ArrayList<QuotaRow>();
            // POI 3.16 的 getSheetsData() 在本环境会对同一 sheet 产出重复流（实测 1 个 sheet
            // 迭代出 2 个），若不加约束会把所有行解析两遍。故先读 workbook.xml 得到真实
            // sheet 数，按该数字截断迭代——既保持 SAX 流式，又避免行重复。
            int declaredSheets = countDeclaredSheets(reader);
            java.util.Iterator<InputStream> sheets = reader.getSheetsData();
            int sheetIndex = 0;
            while (sheets.hasNext() && sheetIndex < declaredSheets) {
                sheetIndex++;
                InputStream sheetStream = sheets.next();
                try {
                    SheetCollector collector = new SheetCollector(sheetIndex);
                    parseSheet(styles, strings, formatter, sheetStream, collector);
                    all.addAll(collector.toRows());
                } finally {
                    closeQuietly(sheetStream);
                }
            }

            if (all.isEmpty()) {
                return new ResolveResult(MSG_NO_TABLE);
            }
            LOG.info("xlsx 定额表解析完成 file=" + file.getName()
                    + ", sheet 数=" + sheetIndex + ", 数据行=" + all.size());
            return new ResolveResult(all);
        } catch (Exception e) {
            // 加密、损坏、非法 zip 等统一归入「无法打开」；不记录文件内容明细
            LOG.warn("xlsx 定额表解析失败 file=" + file.getName() + ", 原因=" + e.getMessage());
            return new ResolveResult(MSG_UNREADABLE);
        } finally {
            if (pkg != null) {
                try {
                    pkg.revert();
                } catch (Exception ignored) {
                    // 释放只读包失败不影响结果
                }
            }
        }
    }

    /**
     * 读取 workbook.xml 中声明的真实 sheet 数量。
     *
     * <p><b>为什么需要</b>：POI 3.16 的 {@code XSSFReader#getSheetsData()} 在本环境会对
     * 同一 sheet 产出重复流，直接迭代会把每行解析两遍。按 workbook.xml 的
     * {@code <sheet>} 节点数截断迭代即可，且仍然只顺序读一份 XML、不整本载入内存。</p>
     *
     * @param reader 已打开的 XSSFReader
     * @return 声明的 sheet 数；解析失败时返回 {@link Integer#MAX_VALUE}（退回不截断）
     */
    private int countDeclaredSheets(XSSFReader reader) {
        InputStream in = null;
        try {
            in = reader.getWorkbookData();
            javax.xml.parsers.SAXParserFactory factory = javax.xml.parsers.SAXParserFactory.newInstance();
            factory.setNamespaceAware(false);
            final int[] count = {0};
            org.xml.sax.XMLReader parser = factory.newSAXParser().getXMLReader();
            parser.setContentHandler(new org.xml.sax.helpers.DefaultHandler() {
                @Override
                public void startElement(String uri, String localName, String qName,
                                         org.xml.sax.Attributes attributes) {
                    if ("sheet".equals(qName)) {
                        count[0]++;
                    }
                }
            });
            parser.parse(new InputSource(in));
            return count[0] > 0 ? count[0] : Integer.MAX_VALUE;
        } catch (Exception e) {
            // 读不出 workbook.xml 时不截断，交由后续解析结果决定成败
            return Integer.MAX_VALUE;
        } finally {
            closeQuietly(in);
        }
    }

    /**
     * 用 SAX 解析单个 sheet，把行事件交给 {@link SheetCollector}。
     *
     * @param styles    样式表（用于判定单元格数据类型）
     * @param strings   共享字符串表
     * @param formatter 单元格格式化器
     * @param stream    sheet 的 XML 流
     * @param collector 行收集器
     * @throws Exception XML 解析或 IO 异常，由调用方统一归入「无法打开」
     */
    private void parseSheet(StylesTable styles, ReadOnlySharedStringsTable strings,
                            DataFormatter formatter, InputStream stream, SheetCollector collector)
            throws Exception {
        XMLReader parser = XMLReaderFactory.createXMLReader();
        XSSFSheetXMLHandler handler =
                new XSSFSheetXMLHandler(styles, strings, collector, formatter, false);
        parser.setContentHandler(handler);
        parser.parse(new InputSource(stream));
    }

    /**
     * 关闭流且不抛出异常。
     *
     * @param stream 待关闭的流，可为 {@code null}
     */
    private void closeQuietly(InputStream stream) {
        if (stream == null) {
            return;
        }
        try {
            stream.close();
        } catch (Exception ignored) {
            // 关闭失败不影响已收集的数据
        }
    }

    /**
     * 单 sheet 的行收集器：负责表头识别、来源表判定与逐行取值。
     *
     * <p>POI 的 SAX 回调是「一行开始 / 每个单元格 / 一行结束」，本类把三者拼成
     * 「列索引 → 文本」的行映射，再在行结束时按表头列位置取值。</p>
     *
     * @author 开发工程师
     */
    final class SheetCollector implements SheetContentsHandler {

        /** sheet 序号（从 1 开始），仅用于日志与行号可追溯。 */
        private final int sheetIndex;

        /** 当前行号（POI 回调给出，从 0 开始）。 */
        private int currentRowNum = -1;

        /** 当前行的「列索引 → 文本」。 */
        private final Map<Integer, String> currentRow = new LinkedHashMap<Integer, String>();

        /** 是否已完成表头识别。 */
        private boolean headerResolved;

        /** 来源表编码：TABLE_3A / TABLE_3B；未判定前为 {@code null}。 */
        private String sourceTable;

        /** 表头列位置：项目名称列。 */
        private int colItemName = -1;

        /** 表头列位置：编制依据（定额编码）列。 */
        private int colQuotaCode = -1;

        /** 表头列位置：单位列。 */
        private int colUnit = -1;

        /** 表头列位置：数量列。 */
        private int colQuantity = -1;

        /** 表头列位置：合价-费用金额列。 */
        private int colRepairFee = -1;

        /** 表头列位置：人工列。 */
        private int colLaborFee = -1;

        /** 表头列位置：材料列。 */
        private int colMaterialFee = -1;

        /** 表头列位置：机械列。 */
        private int colMachineFee = -1;

        /** 表头列位置：合计列。 */
        private int colTotalFee = -1;

        /** 表头列位置：修缮单价列（仅表三乙）。 */
        private int colRepairUnitPrice = -1;

        /** 表头列位置：配件单价列（表三甲，设计 04 BR-002 四列之一）。 */
        private int colPartsPrice = -1;

        /** 表头列位置：单价-未计价材料列（设计 04 BR-002 四列之一）。 */
        private int colUnvaluedMatPrice = -1;

        /** 表头列位置：建筑配件单价列（表三乙，设计 04 BR-002 四列之一）。 */
        private int colBuildPartsPrice = -1;

        /** 表头列位置：未计价材料单价列（设计 04 BR-002 四列之一）。 */
        private int colUnvaluedMatPrice2 = -1;

        /** 已收集到的数据行。 */
        private final List<QuotaRow> rows = new ArrayList<QuotaRow>();

        /** 已处理的 sheet 标题文本缓冲（用于判定表三甲 / 表三乙）。 */
        private final StringBuilder titleBuf = new StringBuilder();

        /**
         * 构造收集器。
         *
         * @param sheetIndex sheet 序号，从 1 开始
         */
        SheetCollector(int sheetIndex) {
            this.sheetIndex = sheetIndex;
        }

        /**
         * 行开始：重置当前行缓冲。
         *
         * @param rowNum 行号（从 0 开始）
         * @param row    底层行对象（本实现不使用，避免整行驻留内存）
         */
        @Override
        public void startRow(int rowNum) {
            currentRowNum = rowNum;
            currentRow.clear();
        }

        /**
         * 行结束：先尝试表头识别，再按表头列位置取一条数据行。
         *
         * @param rowNum 行号（从 0 开始）
         */
        @Override
        public void endRow(int rowNum) {
            if (currentRow.isEmpty()) {
                return;
            }

            // 标题缓冲：表头之前的所有文本累计，用于判定表三甲 / 表三乙
            if (!headerResolved) {
                appendTitle();
            }

            if (!headerResolved) {
                tryResolveHeader(rowNum);
                return;
            }

            if (rows.size() >= MAX_ROWS_PER_SHEET) {
                return;
            }
            collectDataRow(rowNum);
        }

        /**
         * 单元格回调：按列索引登记文本。
         *
         * @param cell   单元格引用（含列号）
         * @param value  单元格文本（已由 DataFormatter 格式化）
         * @param comment 批注（不使用）
         */
        @Override
        public void cell(String cell, String value, XSSFComment comment) {
            int col = columnIndex(cell);
            if (col < 0 || col >= MAX_COLUMNS) {
                return;
            }
            if (value != null && !value.trim().isEmpty()) {
                currentRow.put(Integer.valueOf(col), value.trim());
            }
        }

        /**
         * 页眉 / 页脚回调（POI 3.16 的 {@link SheetContentsHandler} 要求实现）。
         *
         * <p>定额表的页眉页脚不含业务数据，直接忽略即可。</p>
         *
         * @param headerFooterType 页眉页脚类型
         * @param isHeader         是否为页眉
         * @param text             页眉页脚文本
         */
        @Override
        public void headerFooter(String headerFooterType, boolean isHeader, String text) {
            // 页眉页脚不含定额业务数据，无需采集
        }

        /**
         * 把当前行文本累计进标题缓冲（只取表头发现之前的有限长度）。
         */
        private void appendTitle() {
            if (titleBuf.length() > 512) {
                return;
            }
            for (String text : currentRow.values()) {
                titleBuf.append(text).append(' ');
            }
        }

        /**
         * 尝试识别表头行：命中「项目名称」+ 至少一个数值列即认为找到表头。
         *
         * @param rowNum 当前行号（从 0 开始）
         */
        private void tryResolveHeader(int rowNum) {
            if (rowNum >= MAX_HEADER_SCAN_ROWS) {
                return;
            }

            int itemName = -1;
            int quantity = -1;
            int total = -1;
            for (Map.Entry<Integer, String> e : currentRow.entrySet()) {
                String text = e.getValue();
                int col = e.getKey().intValue();
                if (itemName < 0 && text.contains(HEAD_ITEM_NAME)) {
                    itemName = col;
                } else if (quantity < 0 && text.contains(HEAD_QUANTITY)) {
                    quantity = col;
                } else if (total < 0 && text.contains(HEAD_TOTAL)) {
                    total = col;
                }
            }
            // 项目名称列 + 至少一个数值列，才认为这是定额表头
            if (itemName < 0 || (quantity < 0 && total < 0)) {
                return;
            }

            headerResolved = true;
            colItemName = itemName;
            colQuantity = quantity;
            colTotalFee = total;
            resolveColumnPositions();
            sourceTable = resolveSourceTable();
        }

        /**
         * 依据表头文本反查各业务列的位置。
         *
         * <p>定额表的列名口径在不同客户模板间存在差异（如「编制依据」/「定额编号」），
         * 故逐个列名做包含匹配，命中即登记；未命中的列保持 -1，取值时返回 {@code null}。</p>
         */
        private void resolveColumnPositions() {
            for (Map.Entry<Integer, String> e : currentRow.entrySet()) {
                String text = e.getValue();
                int col = e.getKey().intValue();
                // 🔴 设计 04 BR-002 四列单价：必须在通用「材料」「单价」判定之前，
                // 否则「单价-未计价材料」「未计价材料单价」会被「材料」分支吞掉，
                // 且「建筑配件单价」包含「配件单价」子串，故先判更长的那个。
                if (text.contains("建筑配件单价")) {
                    colBuildPartsPrice = col;
                } else if (text.contains("配件单价")) {
                    colPartsPrice = col;
                } else if (text.contains("单价-未计价材料") || text.contains("单价—未计价材料")) {
                    colUnvaluedMatPrice = col;
                } else if (text.contains("未计价材料单价")) {
                    colUnvaluedMatPrice2 = col;
                } else if (text.contains("编制依据") || text.contains("定额编号") || text.contains("定额编码")) {
                    colQuotaCode = col;
                } else if (text.contains("单位") && colUnit < 0) {
                    colUnit = col;
                } else if (text.contains("数量") && colQuantity < 0) {
                    colQuantity = col;
                } else if (text.contains("修缮单价") || text.contains("修缮")) {
                    colRepairUnitPrice = col;
                } else if (text.contains("合价") && text.contains("费用")) {
                    colRepairFee = col;
                } else if (text.contains("合价") && colTotalFee < 0) {
                    colTotalFee = col;
                } else if (text.contains("人工") && colLaborFee < 0) {
                    colLaborFee = col;
                } else if (text.contains("材料") && colMaterialFee < 0) {
                    colMaterialFee = col;
                } else if (text.contains("机械") && colMachineFee < 0) {
                    colMachineFee = col;
                }
            }
            if (colRepairFee < 0) {
                // 未显式给出「合价-费用」时，退回合价列作为费用金额（表三甲常见形态）
                colRepairFee = colTotalFee;
            }
        }

        /**
         * 判定本 sheet 属于表三甲还是表三乙。
         *
         * <p>判定顺序：标题文本含「建筑修缮」→ 表三乙；含「设备检修」→ 表三甲；
         * 都不含时按表头是否出现「修缮单价」列兜底；仍判不出则默认表三甲
         * （定额表绝大多数为设备检修单位工程估算表）。</p>
         *
         * @return {@code TABLE_3A} 或 {@code TABLE_3B}
         */
        private String resolveSourceTable() {
            String title = titleBuf.toString();
            if (title.contains(TITLE_3B)) {
                return "TABLE_3B";
            }
            if (title.contains(TITLE_3A)) {
                return "TABLE_3A";
            }
            if (colRepairUnitPrice >= 0) {
                return "TABLE_3B";
            }
            return "TABLE_3A";
        }

        /**
         * 取一条数据行；命中小计/合计/总计或无定额编码时标注排除原因。
         *
         * @param rowNum 行号（从 0 开始）
         */
        private void collectDataRow(int rowNum) {
            String itemName = text(colItemName);
            String quotaCode = ExtractTextUtils.normalize(text(colQuotaCode));
            String quantity = text(colQuantity);

            // 整行既无名称又无编码：空行或纯格式行，直接跳过（不计入任何清单）
            if (isEmpty(itemName) && isEmpty(quotaCode) && isEmpty(quantity)) {
                return;
            }

            QuotaRow row = new QuotaRow();
            row.setSourceTable(sourceTable);
            // Excel 行号从 1 开始，便于人工在源表中对照
            row.setRowNo(Integer.valueOf(rowNum + 1));
            row.setQuotaCode(quotaCode);
            row.setItemName(ExtractTextUtils.truncate(itemName, 500));
            row.setUnit(ExtractTextUtils.truncate(text(colUnit), 50));
            row.setQuantity(quantity);
            row.setRepairFee(text(colRepairFee));
            row.setLaborFee(text(colLaborFee));
            row.setMaterialFee(text(colMaterialFee));
            row.setMachineFee(text(colMachineFee));
            row.setTotalFee(text(colTotalFee));
            row.setRepairUnitPrice(text(colRepairUnitPrice));
            // 设计 04 BR-002 四列单价：02 在解析时一并产出，供 04 做「任一列有值即算装置性材料」判定
            row.setPartsPrice(text(colPartsPrice));
            row.setUnvaluedMatPrice(text(colUnvaluedMatPrice));
            row.setBuildPartsPrice(text(colBuildPartsPrice));
            row.setUnvaluedMatPrice2(text(colUnvaluedMatPrice2));
            row.setRowReason(resolveRowReason(itemName, quotaCode));
            rows.add(row);
        }

        /**
         * 判定该行是否应进入「未取到定额编码清单」（BR-004）。
         *
         * <p>汇总行判定优先于「无编码」判定：小计 / 合计 / 总计行本身也可能带编码，
         * 但语义上不属于可对比条目，原因标注为「汇总行」以便人工区分。</p>
         *
         * @param itemName  项目名称
         * @param quotaCode 定额编码（已归一，可能为 {@code null}）
         * @return {@code 汇总行} / {@code 无定额编码}；正常行返回 {@code null}
         */
        private String resolveRowReason(String itemName, String quotaCode) {
            if (isSummaryRow(itemName)) {
                return "汇总行";
            }
            if (isEmpty(quotaCode)) {
                return "无定额编码";
            }
            return null;
        }

        /**
         * 判定项目名称是否为汇总行（小计 / 合计 / 总计）。
         *
         * @param itemName 项目名称，可为 {@code null}
         * @return {@code true} 表示汇总行
         */
        private boolean isSummaryRow(String itemName) {
            if (itemName == null) {
                return false;
            }
            String normalized = ExtractTextUtils.normalize(itemName);
            if (normalized == null) {
                return false;
            }
            // 去空白与常见分隔符后再判，避免「小 计 」「合计金额」等变体漏判
            String compact = normalized.replaceAll("[\\s:：]", "");
            return compact.contains("小计") || compact.contains("合计") || compact.contains("总计")
                    || compact.contains("累计");
        }

        /**
         * 取指定列的文本。
         *
         * @param col 列索引，负值表示该列未识别
         * @return 文本；列为空或未识别时返回 {@code null}
         */
        private String text(int col) {
            if (col < 0) {
                return null;
            }
            return currentRow.get(Integer.valueOf(col));
        }

        /**
         * 判定文本是否为空。
         *
         * @param text 文本，可为 {@code null}
         * @return {@code true} 表示 {@code null} 或全空白
         */
        private boolean isEmpty(String text) {
            return text == null || text.trim().isEmpty();
        }

        /**
         * 把单元格引用（如 {@code C12}）转为 0 基列索引。
         *
         * @param cell 单元格引用，可为 {@code null}
         * @return 列索引；无法解析时返回 -1
         */
        private int columnIndex(String cell) {
            if (cell == null || cell.isEmpty()) {
                return -1;
            }
            int col = 0;
            boolean sawLetter = false;
            for (int i = 0; i < cell.length(); i++) {
                char c = cell.charAt(i);
                if (c >= 'A' && c <= 'Z') {
                    col = col * 26 + (c - 'A' + 1);
                    sawLetter = true;
                } else if (c >= 'a' && c <= 'z') {
                    col = col * 26 + (c - 'a' + 1);
                    sawLetter = true;
                } else {
                    break;
                }
            }
            return sawLetter ? col - 1 : -1;
        }

        /**
         * 返回本 sheet 收集到的行列表。
         *
         * @return 数据行列表；无数据时为空集合
         */
        List<QuotaRow> toRows() {
            return rows;
        }

        /**
         * 返回本 sheet 的序号，供日志使用。
         *
         * @return sheet 序号，从 1 开始
         */
        int getSheetIndex() {
            return sheetIndex;
        }
    }
}
