package com.bw.test.result.support;

/**
 * 一次导出的结果统计（设计 06 §3.3「日志与可观测性」①的取数来源）。
 *
 * <p><b>作用</b>：导出器把「写了多少工程 / 多少行汇总 / 多少行材料 / 是否空表」回传给
 * 编排层，编排层据此记日志（工程数、明细行数、文件大小、耗时）并决定单工程导出的
 * 文件名是否加「无对比数据」标记。导出器本身不记业务日志，避免同一件事两处记录。</p>
 *
 * @author 开发工程师
 */
public class ExportSummary {

    /** 实际写入的工程数（被排除的不在其中）。 */
    private int projectCount;

    /** 写入「作业对比汇总表」的数据行数（不含表头/说明/分节行）。 */
    private int compareRows;

    /** 写入「装置性材料明细」的数据行数。 */
    private int materialRows;

    /** 是否两张表都没有数据行（单工程导出据此加提示性文件名）。 */
    private boolean emptyContent;

    /**
     * 记录一个工程写入的行数并累加统计。
     *
     * @param compareRows  该工程写入汇总表的行数
     * @param materialRows 该工程写入材料明细表的行数
     */
    public void addProject(int compareRows, int materialRows) {
        this.projectCount++;
        this.compareRows += compareRows;
        this.materialRows += materialRows;
        this.emptyContent = this.compareRows == 0 && this.materialRows == 0;
    }

    /**
     * 总数据行数（两张表之和），供日志口径使用。
     *
     * @return 总行数
     */
    public int totalRows() {
        return compareRows + materialRows;
    }

    public int getProjectCount() {
        return projectCount;
    }

    public int getCompareRows() {
        return compareRows;
    }

    public int getMaterialRows() {
        return materialRows;
    }

    public boolean isEmptyContent() {
        return emptyContent;
    }
}
