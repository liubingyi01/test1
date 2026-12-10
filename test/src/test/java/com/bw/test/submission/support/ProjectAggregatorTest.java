package com.bw.test.submission.support;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * {@link ProjectAggregator} 单元测试，覆盖设计 §7.2 BR-003 最小层级文件夹聚合。
 *
 * <p>断言重点：同一文件夹下的文件归为一组；路径分隔符归一；散装文件归入根组；
 * 该分组结果即工程划分与 {@code folder_path} 幂等键的来源。</p>
 *
 * @author 开发工程师
 */
public class ProjectAggregatorTest {

    /** 被测对象。 */
    private final ProjectAggregator aggregator = new ProjectAggregator();

    /**
     * 不同文件夹应聚成不同工程，同一文件夹聚成一个。
     */
    @Test
    public void shouldGroupFilesByMinimalFolder() {
        List<ProjectAggregator.AggregatedFile> files = new ArrayList<ProjectAggregator.AggregatedFile>();
        files.add(new ProjectAggregator.AggregatedFile("工程A/结算书.xlsx", "结算书.xlsx", 100L));
        files.add(new ProjectAggregator.AggregatedFile("工程A/概算书.xlsx", "概算书.xlsx", 100L));
        files.add(new ProjectAggregator.AggregatedFile("工程B/结算书.xlsx", "结算书.xlsx", 100L));

        Map<String, List<ProjectAggregator.AggregatedFile>> grouped = aggregator.aggregate(files);

        assertEquals(2, grouped.size());
        assertEquals(2, grouped.get("工程A").size());
        assertEquals(1, grouped.get("工程B").size());
    }

    /**
     * Windows 反斜杠路径应被归一，避免同一文件夹被拆成两组。
     */
    @Test
    public void shouldNormalizeBackslashPath() {
        assertEquals("a/b/c.xlsx", aggregator.normalizePath("a\\b\\c.xlsx"));
        assertEquals("a/b", aggregator.normalizePath("/a/b/"));
    }

    /**
     * 无目录的散装文件归入根组（空串键），不丢弃。
     */
    @Test
    public void shouldPutLooseFileIntoRootGroup() {
        List<ProjectAggregator.AggregatedFile> files = new ArrayList<ProjectAggregator.AggregatedFile>();
        files.add(new ProjectAggregator.AggregatedFile("散装结算书.xlsx", "散装结算书.xlsx", 10L));

        Map<String, List<ProjectAggregator.AggregatedFile>> grouped = aggregator.aggregate(files);

        assertEquals(1, grouped.size());
        assertTrue(grouped.containsKey(""));
    }

    /**
     * 空入参返回空映射而不是 null。
     */
    @Test
    public void shouldReturnEmptyOnNullInput() {
        assertEquals(0, aggregator.aggregate(null).size());
    }

    /**
     * 父目录与最后一段的解析应正确处理多级路径。
     */
    @Test
    public void shouldResolveParentFolderAndLastSegment() {
        assertEquals("a/b", aggregator.parentFolder("a/b/c.xlsx"));
        assertEquals("", aggregator.parentFolder("c.xlsx"));
        assertEquals("c.xlsx", aggregator.lastSegment("a/b/c.xlsx"));
    }
}
