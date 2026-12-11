package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.submission.model.SwProject;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 四类成本汇总策略单元测试，覆盖设计 05 BR-008 / BR-009 / BR-010 与 §7.2 步骤 9。
 *
 * <p><b>覆盖点</b>：四类<b>并列</b>产出（BR-010 不得只输出一个总数）；
 * 作业成本按条目汇总；项目成本按工程自身降级并标注；设备成本按材料匹配情况分组，
 * 未匹配整行置空 + 标注；资产成本归入「未分类」；差额占比在工程侧为 0 时留空。</p>
 *
 * <p><b>关键红线</b>：金额不可得时必须 {@code null} 而非 0（与 BR-004 同一原则），
 * 否则前端无法区分「未匹配」与「匹配了但无价差」。</p>
 *
 * @author 开发工程师
 */
public class CostSummaryStrategyTest {

    /** 作业成本策略。 */
    private final JobCostStrategy jobStrategy = new JobCostStrategy();

    /** 项目成本策略。 */
    private final ProjectCostStrategy projectStrategy = new ProjectCostStrategy();

    /** 设备成本策略。 */
    private final DeviceCostStrategy deviceStrategy = new DeviceCostStrategy();

    /** 资产成本策略。 */
    private final AssetCostStrategy assetStrategy = new AssetCostStrategy();

    /**
     * BR-010：四个策略的 {@code summaryType} 必须互不相同且与字典一致，
     * 保证四类汇总在库中可各自独立切换查询。
     */
    @Test
    public void shouldExposeFourDistinctSummaryTypes() {
        assertEquals("JOB", jobStrategy.getSummaryType());
        assertEquals("PROJECT", projectStrategy.getSummaryType());
        assertEquals("DEVICE", deviceStrategy.getSummaryType());
        assertEquals("ASSET", assetStrategy.getSummaryType());
    }

    /**
     * BR-008：作业成本按条目汇总，一行一条作业，工程侧与标准侧分别取 {@code job_total} /
     * {@code quota_total}，差额 = 工程侧 - 标准侧。
     */
    @Test
    public void shouldSummarizeJobCostPerDetail() {
        CostSummaryContext context = context(Arrays.asList(
                detail("m1", "作业A", "100", "80"),
                detail("m2", "作业B", "200", "150")), new ArrayList<SwMaterialItem>());

        List<SwCompareSummary> rows = jobStrategy.summarize(context);

        assertEquals("应为每条作业一行", 2, rows.size());
        SwCompareSummary first = rows.get(0);
        assertEquals("对象标识应为匹配结果 ID", "m1", first.getObjectKey());
        assertEquals("对象名称应为作业条目名称", "作业A", first.getObjectName());
        assertEquals(0, new BigDecimal("100.00").compareTo(first.getEngineerTotal()));
        assertEquals(0, new BigDecimal("80.00").compareTo(first.getStandardTotal()));
        assertEquals("差额 = 工程侧 - 标准侧", 0, new BigDecimal("20.00").compareTo(first.getCostDiff()));
        assertEquals("差额占比 = 20/100*100", 0, new BigDecimal("20.0000").compareTo(first.getDiffPct()));
    }

    /**
     * 红线：作业成本两侧都缺失时金额必须为 {@code null} 并带标注，不能写成 0。
     */
    @Test
    public void shouldKeepJobCostAmountsNullWhenBothMissing() {
        SwCompareDetail empty = new SwCompareDetail();
        empty.setId("d1");
        empty.setJobMatchId("m1");
        empty.setJobName("无数据作业");
        CostSummaryContext context = context(Arrays.asList(empty), new ArrayList<SwMaterialItem>());

        List<SwCompareSummary> rows = jobStrategy.summarize(context);

        assertEquals(1, rows.size());
        assertNull("工程侧不得写 0", rows.get(0).getEngineerTotal());
        assertNull("标准侧不得写 0", rows.get(0).getStandardTotal());
        assertNotNull("应给出标注", rows.get(0).getDataIssue());
    }

    /**
     * 差额占比留空：工程侧合计为 0 时 {@code diffPct} 必须为 {@code null}（需求 UC-003「留空」）。
     */
    @Test
    public void shouldLeaveDiffPctNullWhenEngineerTotalZero() {
        CostSummaryContext context = context(Arrays.asList(
                detail("m1", "作业A", "0", "0")), new ArrayList<SwMaterialItem>());

        List<SwCompareSummary> rows = jobStrategy.summarize(context);

        assertEquals(1, rows.size());
        assertNull("工程侧为 0 时差额占比应留空", rows.get(0).getDiffPct());
    }

    /**
     * 项目成本：以工程自身作为一级项目产出<b>一行</b>，并标注「按工程汇总」
     * （需求 UC-003 扩展流程「工程层级不存在上级项目」）。
     */
    @Test
    public void shouldSummarizeProjectCostAsSingleRowWithIssue() {
        CostSummaryContext context = context(Arrays.asList(
                detail("m1", "作业A", "100", "80"),
                detail("m2", "作业B", "200", "150")), new ArrayList<SwMaterialItem>());

        List<SwCompareSummary> rows = projectStrategy.summarize(context);

        assertEquals("项目成本只应有工程自身一行", 1, rows.size());
        SwCompareSummary row = rows.get(0);
        assertEquals("工程自身即一级项目", "p1", row.getObjectKey());
        assertEquals(0, new BigDecimal("300.00").compareTo(row.getEngineerTotal()));
        assertEquals(0, new BigDecimal("230.00").compareTo(row.getStandardTotal()));
        assertEquals("参与条目数应为明细行数", Integer.valueOf(2), row.getItemCount());
        assertEquals("应标注按工程汇总", ProjectCostStrategy.ISSUE_BY_PROJECT, row.getDataIssue());
    }

    /**
     * 项目成本：无明细时返回空列表（不产出金额为 0 的空行）。
     */
    @Test
    public void shouldReturnNoProjectRowWhenNoDetails() {
        CostSummaryContext context = context(new ArrayList<SwCompareDetail>(), new ArrayList<SwMaterialItem>());

        assertTrue(projectStrategy.summarize(context).isEmpty());
    }

    /**
     * 设备成本：按「匹配到的库名称」分组累加工程侧合价与标准合价。
     */
    @Test
    public void shouldSummarizeDeviceCostByMatchedName() {
        List<SwMaterialItem> materials = Arrays.asList(
                material("盘形悬式绝缘子", "1000", "900", "MATCHED"),
                material("盘形悬式绝缘子", "500", "450", "MATCHED"));
        CostSummaryContext context = context(new ArrayList<SwCompareDetail>(), materials);

        List<SwCompareSummary> rows = deviceStrategy.summarize(context);

        assertEquals("同材料应合并为一行", 1, rows.size());
        assertEquals(0, new BigDecimal("1500.00").compareTo(rows.get(0).getEngineerTotal()));
        assertEquals(0, new BigDecimal("1350.00").compareTo(rows.get(0).getStandardTotal()));
        assertEquals(Integer.valueOf(2), rows.get(0).getItemCount());
    }

    /**
     * 设备成本（需求 UC-003 验收标准 3）：材料匹配未完成时该行金额置 {@code null}
     * 并标注「材料匹配未完成」，<b>而不是写 0</b>。
     */
    @Test
    public void shouldBlankDeviceCostWhenMaterialUnmatched() {
        List<SwMaterialItem> materials = Arrays.asList(
                material("某未匹配材料", "1000", null, "UNMATCHED"));
        CostSummaryContext context = context(new ArrayList<SwCompareDetail>(), materials);

        List<SwCompareSummary> rows = deviceStrategy.summarize(context);

        assertEquals(1, rows.size());
        assertNull("未匹配时工程侧应置空", rows.get(0).getEngineerTotal());
        assertNull("未匹配时标准侧应置空", rows.get(0).getStandardTotal());
        assertEquals(DeviceCostStrategy.ISSUE_MATERIAL_UNMATCHED, rows.get(0).getDataIssue());
    }

    /**
     * 设备成本：完全没有材料明细时仍产出一行标注，避免汇总页该维度空白无解释。
     */
    @Test
    public void shouldEmitDeviceRowWhenNoMaterialAtAll() {
        CostSummaryContext context = context(new ArrayList<SwCompareDetail>(), new ArrayList<SwMaterialItem>());

        List<SwCompareSummary> rows = deviceStrategy.summarize(context);

        assertEquals(1, rows.size());
        assertEquals(DeviceCostStrategy.ISSUE_MATERIAL_UNMATCHED, rows.get(0).getDataIssue());
    }

    /**
     * 资产成本（BR-009 / 需求 §10 第 3 项）：无分类字段时统一归入「未分类」并标注。
     */
    @Test
    public void shouldSummarizeAssetCostAsUnclassified() {
        CostSummaryContext context = context(Arrays.asList(
                detail("m1", "作业A", "100", "80")), new ArrayList<SwMaterialItem>());

        List<SwCompareSummary> rows = assetStrategy.summarize(context);

        assertEquals(1, rows.size());
        assertEquals(AssetCostStrategy.UNCLASSIFIED_KEY, rows.get(0).getObjectKey());
        assertEquals(AssetCostStrategy.UNCLASSIFIED_NAME, rows.get(0).getObjectName());
        assertEquals(AssetCostStrategy.ISSUE_UNCLASSIFIED, rows.get(0).getDataIssue());
        assertEquals(0, new BigDecimal("100.00").compareTo(rows.get(0).getEngineerTotal()));
    }

    /**
     * 资产成本：无明细时返回空列表。
     */
    @Test
    public void shouldReturnNoAssetRowWhenNoDetails() {
        CostSummaryContext context = context(new ArrayList<SwCompareDetail>(), new ArrayList<SwMaterialItem>());

        assertTrue(assetStrategy.summarize(context).isEmpty());
    }

    /**
     * 工程缺失（{@code null}）时各策略均安全返回，不抛异常。
     */
    @Test
    public void shouldTolerateNullProject() {
        CostSummaryContext context = new CostSummaryContext(null,
                Arrays.asList(detail("m1", "作业A", "100", "80")), new ArrayList<SwMaterialItem>());

        assertTrue("工程缺失时作业成本仍可按明细算", jobStrategy.summarize(context).size() == 1);
        assertTrue("工程缺失时项目成本应返回空", projectStrategy.summarize(context).isEmpty());
        assertTrue("工程缺失时设备成本应返回空", deviceStrategy.summarize(context).isEmpty());
        assertTrue("工程缺失时资产成本应返回空", assetStrategy.summarize(context).isEmpty());
    }

    /**
     * 构造上下文（工程 ID 固定 p1）。
     *
     * @param details   对比明细
     * @param materials 材料明细
     * @return 汇总上下文
     */
    private CostSummaryContext context(List<SwCompareDetail> details, List<SwMaterialItem> materials) {
        SwProject project = new SwProject();
        project.setId("p1");
        project.setProjectName("测试工程");
        return new CostSummaryContext(project, details, materials);
    }

    /**
     * 构造一条对比明细（作业侧与定额侧合计已设定）。
     *
     * @param jobMatchId 匹配结果 ID
     * @param jobName    作业名称
     * @param jobTotal   作业合计
     * @param quotaTotal 定额合计
     * @return 明细实体
     */
    private SwCompareDetail detail(String jobMatchId, String jobName, String jobTotal, String quotaTotal) {
        SwCompareDetail detail = new SwCompareDetail();
        detail.setId("d-" + jobMatchId);
        detail.setJobMatchId(jobMatchId);
        detail.setJobName(jobName);
        detail.setJobTotal(new BigDecimal(jobTotal));
        detail.setQuotaTotal(new BigDecimal(quotaTotal));
        return detail;
    }

    /**
     * 构造一条材料明细。
     *
     * @param matchedName   匹配到的库名称（未匹配时作为材料名称使用）
     * @param totalPrice    工程合价
     * @param stdTotalPrice 标准合价，可为 {@code null}
     * @param matchStatus   匹配状态
     * @return 材料明细实体
     */
    private SwMaterialItem material(String matchedName, String totalPrice,
                                    String stdTotalPrice, String matchStatus) {
        SwMaterialItem item = new SwMaterialItem();
        item.setId("mi-1");
        item.setProjectId("p1");
        item.setMaterialName(matchedName);
        item.setMatchedName(matchedName);
        item.setTotalPrice(new BigDecimal(totalPrice));
        item.setStdTotalPrice(stdTotalPrice == null ? null : new BigDecimal(stdTotalPrice));
        item.setMatchStatus(matchStatus);
        return item;
    }
}
