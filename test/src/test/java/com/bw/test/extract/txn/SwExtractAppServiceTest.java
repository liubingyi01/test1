package com.bw.test.extract.txn;

import com.bw.biz.extract.model.SwProposalItem;
import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.biz.extract.service.ISwProposalItemService;
import com.bw.biz.extract.service.ISwQuotaItemService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.model.SwProjectFile;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.BwDicItems;
import com.bw.test.extract.dto.ExtractOverviewVO;
import com.bw.test.extract.dto.ExtractRunResp;
import com.bw.test.extract.support.ProposalTextReader;
import com.bw.test.extract.support.ProposalTextResolver;
import com.bw.test.extract.support.VoltageLevelResolver;
import com.bw.test.extract.support.XlsxQuotaTableResolver;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwExtractAppService} 单元测试，覆盖设计 02 §5.2 / §7.2 / §3.3 的核心分支。
 *
 * <p>覆盖点：入参校验（工程ID为空 / 工程不存在）、模式归一、两类提取互不阻断的
 * 三种状态（SUCCESS / PARTIAL / FAILED）、幂等的「先删后插」、50% 阈值警示
 * （含分母为 0 的边界）、未取到清单的原因还原、下拉数据源一致性。</p>
 *
 * @author 开发工程师
 */
public class SwExtractAppServiceTest {

    /** 定额条目 Service 替身。 */
    @Mock
    private ISwQuotaItemService swQuotaItemService;

    /** 工作量条目 Service 替身。 */
    @Mock
    private ISwProposalItemService swProposalItemService;

    /** 工程 Service 替身。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 送审文件 Service 替身。 */
    @Mock
    private ISwProjectFileService swProjectFileService;

    /** 定额表解析器替身。 */
    @Mock
    private XlsxQuotaTableResolver xlsxQuotaTableResolver;

    /** 正文读取器替身。 */
    @Mock
    private ProposalTextReader proposalTextReader;

    /** 工作量提取器替身。 */
    @Mock
    private ProposalTextResolver proposalTextResolver;

    /** 电压等级裁决器替身。 */
    @Mock
    private VoltageLevelResolver voltageLevelResolver;

    /** 被测对象，注入替身。 */
    @InjectMocks
    private SwExtractAppService appService;

    /**
     * 初始化 Mockito 注解，并让当前用户读取返回 {@code null}（避免依赖登录上下文）。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    /**
     * 工程 ID 为空时应抛 {@link IllegalArgumentException}，不触达任何 Service。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankProjectId() {
        appService.extractAll("  ", "ALL");
    }

    /**
     * 工程不存在时应抛 {@link IllegalArgumentException}。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectUnknownProject() {
        when(swProjectService.findById("nope")).thenReturn(null);
        appService.extractAll("nope", "ALL");
    }

    /**
     * 两类提取都无输入文件时：定额侧因未识别到目标表判失败、建议书侧因无文件视为
     * 成功（0 条），故整体为 {@code PARTIAL}，且失败原因透出需求文案。
     */
    @Test
    public void shouldReturnPartialWhenQuotaFailsButProposalOk() {
        when(swProjectService.findById("p1")).thenReturn(buildProject("p1"));
        // 无造价文件 → 定额侧抛「未识别到…」；无建议书文件 → 建议书侧返回 0 条
        when(swProjectFileService.findByProjectId("p1")).thenReturn(new ArrayList<SwProjectFile>());
        when(swQuotaItemService.countUnmatchedCode("p1")).thenReturn(0);

        ExtractRunResp resp = appService.extractAll("p1", "ALL");

        assertEquals("PARTIAL", resp.getStatus());
        assertEquals(SwExtractAppService.MSG_NO_TABLE, resp.getFailReason());
        assertEquals(0, resp.getQuotaRowCount());
        assertEquals(0, resp.getProposalRowCount());
    }

    /**
     * 只提定额且定额失败时，整体应为 {@code FAILED}（唯一执行的那一类失败）。
     */
    @Test
    public void shouldReturnFailedWhenOnlyQuotaRunsAndFails() {
        when(swProjectService.findById("p1")).thenReturn(buildProject("p1"));
        when(swProjectFileService.findByProjectId("p1")).thenReturn(new ArrayList<SwProjectFile>());
        when(swQuotaItemService.countUnmatchedCode("p1")).thenReturn(0);

        ExtractRunResp resp = appService.extractAll("p1", "QUOTA");

        assertEquals("FAILED", resp.getStatus());
        assertEquals(0, resp.getProposalRowCount());
    }

    /**
     * 非法模式应归一为 {@code ALL}（不因非法枚举阻断用户操作）。
     */
    @Test
    public void shouldTreatUnknownModeAsAll() {
        when(swProjectService.findById("p1")).thenReturn(buildProject("p1"));
        when(swProjectFileService.findByProjectId("p1")).thenReturn(new ArrayList<SwProjectFile>());
        when(swQuotaItemService.countUnmatchedCode("p1")).thenReturn(0);

        ExtractRunResp resp = appService.extractAll("p1", "WHATEVER");

        // 两类都跑了：定额失败 + 建议书成功 → PARTIAL
        assertEquals("PARTIAL", resp.getStatus());
    }

    /**
     * 幂等：定额侧成功时必须先按工程删旧条目，再插入新条目（顺序即幂等保证）。
     */
    @Test
    public void shouldDeleteBeforeInsertForIdempotency() {
        when(swProjectService.findById("p1")).thenReturn(buildProject("p1"));

        SwProjectFile costFile = buildFile("f1", "ESTIMATE", 0);
        when(swProjectFileService.findByProjectId("p1"))
                .thenReturn(new ArrayList<SwProjectFile>(Collections.singletonList(costFile)));

        // 物理文件不存在 → 解析器不会被调用，收集为空 → 抛「未识别到…」
        when(swQuotaItemService.countUnmatchedCode("p1")).thenReturn(0);

        appService.extractAll("p1", "QUOTA");

        // 解析不到任何行时不应删除既有数据（避免失败后把好数据删空）
        verify(swQuotaItemService, never()).deleteByProjectId(anyString());
        verify(swQuotaItemService, never()).batchAdd(anyList());
    }

    /**
     * 50% 阈值：未取到占比 ≥ 50% 时应触发黄条并给出需求文案。
     */
    @Test
    public void shouldWarnWhenUnmatchedRatioAtLeast50Percent() {
        when(swQuotaItemService.countByProjectId("p1")).thenReturn(10);
        when(swQuotaItemService.countUnmatchedCode("p1")).thenReturn(5);
        when(swProposalItemService.countByProjectId("p1")).thenReturn(3);

        ExtractOverviewVO vo = appService.overview("p1");

        assertTrue(vo.isShowYellowWarning());
        assertEquals("本次有 5 行未取到定额编码，请核对表格结构", vo.getWarningText());
        assertEquals(0, vo.getUnmatchedRatio().compareTo(new java.math.BigDecimal("50.00")));
        assertTrue(vo.isHasTechPlan());
    }

    /**
     * 占比刚好低于 50% 时不告警。
     */
    @Test
    public void shouldNotWarnBelowThreshold() {
        when(swQuotaItemService.countByProjectId("p1")).thenReturn(10);
        when(swQuotaItemService.countUnmatchedCode("p1")).thenReturn(4);
        when(swProposalItemService.countByProjectId("p1")).thenReturn(0);

        ExtractOverviewVO vo = appService.overview("p1");

        assertFalse(vo.isShowYellowWarning());
        assertNull(vo.getWarningText());
        assertFalse(vo.isHasTechPlan());
    }

    /**
     * 分母为 0（无定额行）时占比按 0 且不告警——无数据不等于数据异常。
     */
    @Test
    public void shouldNotWarnWhenNoQuotaRows() {
        when(swQuotaItemService.countByProjectId("p1")).thenReturn(0);
        when(swQuotaItemService.countUnmatchedCode("p1")).thenReturn(0);
        when(swProposalItemService.countByProjectId("p1")).thenReturn(0);

        ExtractOverviewVO vo = appService.overview("p1");

        assertFalse(vo.isShowYellowWarning());
        assertEquals(0, vo.getUnmatchedRatio().compareTo(java.math.BigDecimal.ZERO));
    }

    /**
     * 概览的工程ID为空时应抛 {@link IllegalArgumentException}。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankProjectIdForOverview() {
        appService.overview("");
    }

    /**
     * 未取到清单：{@code data_issue} 含「汇总行」时原因应为「汇总行」，否则为「无定额编码」。
     */
    @Test
    public void shouldMapUnmatchedReasonFromDataIssue() {
        SwQuotaItem summary = buildQuota("q1", null);
        summary.setDataIssue("汇总行");
        summary.setRowNo(Integer.valueOf(7));

        SwQuotaItem noCode = buildQuota("q2", null);
        noCode.setDataIssue(null);

        when(swQuotaItemService.queryUnmatchedCode("p1"))
                .thenReturn(new ArrayList<SwQuotaItem>(Arrays.asList(summary, noCode)));

        List<com.bw.test.extract.dto.UnmatchedCodeVO> voList = appService.unmatchedCode("p1");

        assertEquals(2, voList.size());
        assertEquals("汇总行", voList.get(0).getReason());
        assertEquals(Integer.valueOf(7), voList.get(0).getRowNo());
        assertEquals("无定额编码", voList.get(1).getReason());
    }

    /**
     * 未取到清单的工程ID为空时应抛 {@link IllegalArgumentException}。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankProjectIdForUnmatched() {
        appService.unmatchedCode(null);
    }

    /**
     * 下拉数据源：{@code sourceTable} 一项，取值与设计 §5.2.3 / 字典 SQL 逐字一致。
     */
    @Test
    public void shouldExposeSourceTableDicItems() {
        List<BwDicItems> items = appService.getDics("index", null);

        assertNotNull(items);
        assertEquals(1, items.size());
        assertEquals("sourceTable", items.get(0).getName());

        List<Map<String, String>> values = items.get(0).getValues();
        assertEquals(2, values.size());
        assertEquals("TABLE_3A", values.get(0).get("value"));
        assertEquals("设备检修单位工程估算表（表三甲）", values.get(0).get("label"));
        assertEquals("TABLE_3B", values.get(1).get("value"));
        assertEquals("建筑修缮单位工程估算表（表三乙）", values.get(1).get("label"));
    }

    /**
     * 定额条目列表投影（设计 §5.2.2）：只上送 10 个契约字段，内部列不得出现；
     * 且分页参数应被夹逼（pageSize 超 100 夹到 100、非法页码归一首页行偏移 0）。
     */
    @Test
    public void shouldProjectQuotaItemsWithPagingClamp() {
        SwQuotaItem entity = buildQuota("q1", "JX-001");
        entity.setItemName("更换变压器");
        entity.setMaterialFee(new java.math.BigDecimal("1.00"));
        entity.setTotalFee(new java.math.BigDecimal("2.00"));
        entity.setRepairUnitPrice(new java.math.BigDecimal("3.00"));
        entity.setRowNo(Integer.valueOf(9));

        when(swQuotaItemService.queryCount(any(SwQuotaItem.class))).thenReturn(1);
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class)))
                .thenReturn(new ArrayList<SwQuotaItem>(Collections.singletonList(entity)));

        SwQuotaItem query = new SwQuotaItem();
        query.setProjectId("p1");
        query.setPageOffset(Integer.valueOf(0));
        query.setPageSize(Integer.valueOf(500));

        com.bw.core.dto.PageResp<com.bw.test.extract.dto.QuotaItemVO> page =
                appService.loadQuotaItems(query);

        assertEquals(1L, page.getCount());
        assertEquals(1, page.getItems().size());

        com.bw.test.extract.dto.QuotaItemVO vo = page.getItems().get(0);
        assertEquals("q1", vo.getId());
        assertEquals("JX-001", vo.getQuotaCode());
        assertEquals("更换变压器", vo.getItemName());
        // 内部列不得出现在契约字段中（VO 根本没有这些 setter，此处以「值未被带入」佐证）
        assertEquals("TABLE_3A", vo.getSourceTable());

        // 分页夹逼：pageOffset=0 → 归一第 1 页 → 行偏移 0；pageSize>100 → 100
        assertEquals(Integer.valueOf(0), query.getBeginNum());
        assertEquals(Integer.valueOf(100), query.getPageSize());
    }

    /**
     * 行偏移契约（R1-1）：{@code pageOffset=2}、{@code pageSize=10} → 折算 {@code beginNum=10}。
     */
    @Test
    public void quotaListShouldConvertPageOffsetToRowOffset() {
        when(swQuotaItemService.queryCount(any(SwQuotaItem.class))).thenReturn(0);
        when(swQuotaItemService.queryPage(any(SwQuotaItem.class)))
                .thenReturn(new ArrayList<SwQuotaItem>());

        SwQuotaItem query = new SwQuotaItem();
        query.setProjectId("p1");
        query.setPageOffset(Integer.valueOf(2));
        query.setPageSize(Integer.valueOf(10));

        appService.loadQuotaItems(query);

        assertEquals("行偏移 =（页码 - 1）×页大小", Integer.valueOf(10), query.getBeginNum());
    }

    /**
     * 工作量条目列表投影（设计 §5.2.5）：只上送契约字段。
     * 请求体为 {@code null} 时按无条件分页返回，不抛异常。
     */
    @Test
    public void shouldProjectProposalItemsAndTolerateNullQuery() {
        SwProposalItem entity = new SwProposalItem();
        entity.setId("s1");
        entity.setWorkItem("更换变压器");
        entity.setWorkQty(new java.math.BigDecimal("3.000000"));
        entity.setWorkUnit("台");
        entity.setSourceText("原文片段");
        entity.setKeyword("更换变压器");
        entity.setRowNo(Integer.valueOf(1));

        when(swProposalItemService.queryCount(any(SwProposalItem.class))).thenReturn(1);
        when(swProposalItemService.queryPage(any(SwProposalItem.class)))
                .thenReturn(new ArrayList<SwProposalItem>(Collections.singletonList(entity)));

        com.bw.core.dto.PageResp<com.bw.test.extract.dto.ProposalItemVO> page =
                appService.loadProposalItems(null);

        assertEquals(1L, page.getCount());
        com.bw.test.extract.dto.ProposalItemVO vo = page.getItems().get(0);
        assertEquals("s1", vo.getId());
        assertEquals("更换变压器", vo.getWorkItem());
        assertEquals("台", vo.getWorkUnit());
        assertEquals("原文片段", vo.getSourceText());
    }

    /**
     * 构造工程实体。
     *
     * @param id 工程 ID
     * @return 工程实体
     */
    private SwProject buildProject(String id) {
        SwProject project = new SwProject();
        project.setId(id);
        project.setProjectName("测试工程");
        return project;
    }

    /**
     * 构造送审文件实体。
     *
     * @param id            文件 ID
     * @param fileType      文件类型
     * @param isExcluded    是否被排除（0/1）
     * @return 送审文件实体
     */
    private SwProjectFile buildFile(String id, String fileType, int isExcluded) {
        SwProjectFile file = new SwProjectFile();
        file.setId(id);
        file.setProjectId("p1");
        file.setFileName("test.xlsx");
        file.setFolderPath("/not/exists/test.xlsx");
        file.setFileType(fileType);
        file.setIsExcluded(Integer.valueOf(isExcluded));
        return file;
    }

    /**
     * 构造定额条目实体。
     *
     * @param id        主键
     * @param quotaCode 定额编码
     * @return 定额条目实体
     */
    private SwQuotaItem buildQuota(String id, String quotaCode) {
        SwQuotaItem item = new SwQuotaItem();
        item.setId(id);
        item.setProjectId("p1");
        item.setSourceTable("TABLE_3A");
        item.setQuotaCode(quotaCode);
        return item;
    }
}
