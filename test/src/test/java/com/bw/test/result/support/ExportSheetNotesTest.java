package com.bw.test.result.support;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link ExportSheetNotes} 单元测试，覆盖设计 06 §5.2.3「第 2 行：筛选条件说明」
 * 与需求 UC-002 扩展流程「导出结果列明被排除工程清单」合并进同一个说明单元格的口径。
 *
 * <p><b>覆盖点</b>：{@link ExportSheetNotes#NONE} 为空实例（无筛选、无排除，单工程导出的常见形态）；
 * 只有筛选说明 / 只有排除清单时原样输出该段；两段都有时用<b>全角空格 U+3000</b> 分隔且顺序固定为
 * 「筛选说明在前、被排除清单在后」；只含空白的段落按空处理（不留半截说明）；
 * {@code toCellText()} 在无说明时返回 {@code null}，导出器据此不写第二行。</p>
 *
 * <p><b>测试替身策略</b>：不打桩——纯文本合成逻辑，逐字断言拼接结果（含分隔符码位），
 * 因为导出件里的这行文本就是验收对象本身。</p>
 *
 * @author 开发工程师
 */
public class ExportSheetNotesTest {

    /** 两段说明之间的分隔符：全角空格 U+3000（与主代码一致，防止被误当普通空格改写）。 */
    private static final String GAP = "　";

    /**
     * 空实例既无筛选说明也无排除清单，{@code isEmpty} 为真且不产出单元格文本。
     */
    @Test
    public void shouldTreatNoneInstanceAsEmpty() {
        assertTrue(ExportSheetNotes.NONE.isEmpty());
        assertNull(ExportSheetNotes.NONE.toCellText());
        assertNull(ExportSheetNotes.NONE.getFilterNote());
        assertNull(ExportSheetNotes.NONE.getExcludedNote());
    }

    /**
     * 只有筛选条件说明时逐字输出该段（BR-009 要求导出件能复现页面筛选态）。
     */
    @Test
    public void shouldOutputFilterNoteAlone() {
        ExportSheetNotes notes = new ExportSheetNotes("筛选条件：差异标记=超阈值", null);

        assertFalse(notes.isEmpty());
        assertEquals("筛选条件：差异标记=超阈值", notes.toCellText());
        assertNull(notes.getExcludedNote());
    }

    /**
     * 只有被排除工程清单时（未填筛选但门禁排除了部分工程）也要写出说明行。
     */
    @Test
    public void shouldOutputExcludedNoteAlone() {
        ExportSheetNotes notes = new ExportSheetNotes(null, "已排除无已匹配作业的工程：110kV甲工程");

        assertFalse(notes.isEmpty());
        assertEquals("已排除无已匹配作业的工程：110kV甲工程", notes.toCellText());
    }

    /**
     * 两段都存在时合并进同一个单元格，顺序为筛选说明在前、被排除清单在后，
     * 中间只放一个全角空格——设计只允许第 2 行一个说明单元格。
     */
    @Test
    public void shouldJoinBothNotesWithIdeographicSpace() {
        String filterNote = "筛选条件：差异标记=超阈值";
        ExportSheetNotes notes = new ExportSheetNotes(filterNote, "已排除工程：乙工程");
        String cell = notes.toCellText();

        assertEquals(filterNote + GAP + "已排除工程：乙工程", cell);
        assertEquals("两段之间只有一个全角空格", '　', cell.charAt(filterNote.length()));
        assertEquals(filterNote.length() + 1 + "已排除工程：乙工程".length(), cell.length());
    }

    /**
     * 只含空白（空格 / 制表 / 换行）的段落视为没有说明，既不让 {@code isEmpty} 变真阳性，
     * 也不会在导出单元格里留下一串看不见的空白。
     */
    @Test
    public void shouldTreatBlankNotesAsEmpty() {
        assertTrue(new ExportSheetNotes("   ", null).isEmpty());
        assertTrue(new ExportSheetNotes(null, "\t").isEmpty());
        assertTrue(new ExportSheetNotes("  ", "\r\n").isEmpty());
        assertNull(new ExportSheetNotes("  ", "\r\n").toCellText());
    }

    /**
     * 一段空白 + 一段有值时，输出的就是有值那一段（空白段不参与拼接，不会出现前导全角空格）。
     */
    @Test
    public void shouldSkipBlankSegmentWhenJoining() {
        assertEquals("已排除工程：丙工程", new ExportSheetNotes("   ", "已排除工程：丙工程").toCellText());
        assertEquals("筛选条件：命中维度=人工", new ExportSheetNotes("筛选条件：命中维度=人工", "  ").toCellText());
    }
}
