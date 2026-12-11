package com.bw.test.result.support;

/**
 * 导出 Sheet 的说明行文本（设计 06 §5.2.3 文件结构「第2行：筛选条件说明」）。
 *
 * <p><b>载体说明</b>：设计只规定了「筛选条件说明」这一行；需求 UC-002 扩展流程还要求
 * 「导出结果里列明被排除的工程清单」，但没给载体。这里把两类说明<b>合并写进同一个
 * 第二行单元格</b>（筛选说明在前、被排除清单在后），理由：① 不新增第 3 行，
 * 保持「第 1 行表头、第 2 行说明、第 3 行起数据」的设计结构不被破坏；
 * ② 说明行只有一个单元格，Excel 里不会因为多单元格错位影响筛选与列宽。</p>
 *
 * <p><b>空值语义</b>：两段都为空时 {@link #isEmpty()} 为真，导出器<b>不写</b>第二行
 * （数据仍从第 2 行开始，与设计「说明行仅在有筛选时写」一致）。</p>
 *
 * @author 开发工程师
 */
public class ExportSheetNotes {

    /** 空实例：无筛选条件且无被排除工程（单工程导出的常见形态）。 */
    public static final ExportSheetNotes NONE = new ExportSheetNotes(null, null);

    /** 筛选条件说明（BR-009），可为 {@code null}。 */
    private final String filterNote;

    /** 被排除工程清单说明（需求 UC-002 扩展流程），可为 {@code null}。 */
    private final String excludedNote;

    /**
     * 构造说明行文本。
     *
     * @param filterNote   筛选条件说明，可为 {@code null}
     * @param excludedNote 被排除工程清单，可为 {@code null}
     */
    public ExportSheetNotes(String filterNote, String excludedNote) {
        this.filterNote = filterNote;
        this.excludedNote = excludedNote;
    }

    /**
     * 是否没有任何说明需要写。
     *
     * @return 两段说明都为空返回 {@code true}
     */
    public boolean isEmpty() {
        return isBlank(filterNote) && isBlank(excludedNote);
    }

    /**
     * 合成第二行的单元格文本（两段之间存在时用「　」分隔）。
     *
     * @return 说明文本；无说明时返回 {@code null}
     */
    public String toCellText() {
        if (isEmpty()) {
            return null;
        }
        if (isBlank(filterNote)) {
            return excludedNote;
        }
        if (isBlank(excludedNote)) {
            return filterNote;
        }
        return filterNote + "　" + excludedNote;
    }

    /**
     * 判空白。
     *
     * @param value 待判值
     * @return 为 {@code null} 或全空白返回 {@code true}
     */
    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public String getFilterNote() {
        return filterNote;
    }

    public String getExcludedNote() {
        return excludedNote;
    }
}
