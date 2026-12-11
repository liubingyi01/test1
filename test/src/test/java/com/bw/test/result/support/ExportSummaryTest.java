package com.bw.test.result.support;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@link ExportSummary} 单元测试，覆盖设计 06 §3.3「日志与可观测性」①的取数口径
 * 与 §7.2 {@code exportOne} 步骤 4 的「空表文件名标记」判定来源。
 *
 * <p><b>覆盖点</b>：{@code addProject} 同时累加工程数与两张表的数据行数（日志里的
 * 「工程数 / 明细行数」必须来自同一次累加，不能两处各算一遍）；{@code totalRows()}
 * 是两张表行数之和；{@code isEmptyContent()} 只在<b>累计</b>两表行数都为 0 时为真——
 * 批量导出里只要有一个工程有数据就不能标成「无对比数据」。</p>
 *
 * <p><b>测试替身策略</b>：不打桩——被测类是纯计数字段，直接按导出器的真实调用节奏
 * （每写完一个工程调一次 {@code addProject}）驱动并断言累计结果。</p>
 *
 * @author 开发工程师
 */
public class ExportSummaryTest {

    /** 被测对象。 */
    private ExportSummary summary;

    /**
     * 每个用例使用全新的统计对象，避免累计字段跨用例污染。
     */
    @Before
    public void setUp() {
        summary = new ExportSummary();
    }

    /**
     * 未写入任何工程时各项计数为 0、总行数为 0，且不算「空表」：
     * 空表标记只描述「写了工程但两张表都没有数据行」，未开工的批次不走该文案。
     */
    @Test
    public void shouldStartWithZeroCounts() {
        assertEquals(0, summary.getProjectCount());
        assertEquals(0, summary.getCompareRows());
        assertEquals(0, summary.getMaterialRows());
        assertEquals(0, summary.totalRows());
        assertFalse(summary.isEmptyContent());
    }

    /**
     * 单个工程写入两张表行数后，工程数加一、行数分别落到各自的计数器、总行数为两者之和
     * （日志口径「明细行数」= 汇总表行数 + 材料表行数）。
     */
    @Test
    public void shouldAccumulateRowsOfSingleProject() {
        summary.addProject(7, 3);

        assertEquals(1, summary.getProjectCount());
        assertEquals(7, summary.getCompareRows());
        assertEquals(3, summary.getMaterialRows());
        assertEquals(10, summary.totalRows());
        assertFalse(summary.isEmptyContent());
    }

    /**
     * 多工程逐个累加：三行两次写入应得到 4/6 的分表计数与 5 的工程总数。
     */
    @Test
    public void shouldAccumulateAcrossProjects() {
        summary.addProject(4, 0);
        summary.addProject(0, 6);
        summary.addProject(0, 0);

        assertEquals(3, summary.getProjectCount());
        assertEquals(4, summary.getCompareRows());
        assertEquals(6, summary.getMaterialRows());
        assertEquals(10, summary.totalRows());
    }

    /**
     * 两张表都 0 行时标记为空表——单工程导出据此追加「_无对比数据」文件名（设计 §7.2 步骤 4）。
     */
    @Test
    public void shouldMarkEmptyContentWhenBothSheetsHaveNoRows() {
        summary.addProject(0, 0);

        assertTrue(summary.isEmptyContent());
        assertEquals(1, summary.getProjectCount());
        assertEquals(0, summary.totalRows());
    }

    /**
     * 只要有任一表有数据就不能判空表：先写空工程、后写有数据工程时标记必须被翻回 false，
     * 反之亦然（判空看的是<b>累计</b>行数，而不是最后一个工程的行数）。
     */
    @Test
    public void shouldNotMarkEmptyWhenAnySheetHasRows() {
        ExportSummary first = new ExportSummary();
        first.addProject(0, 0);
        first.addProject(2, 0);
        assertFalse("先空后有：不应保留空表标记", first.isEmptyContent());

        ExportSummary second = new ExportSummary();
        second.addProject(0, 5);
        second.addProject(0, 0);
        assertFalse("先有后空：累计仍有数据", second.isEmptyContent());
    }
}
