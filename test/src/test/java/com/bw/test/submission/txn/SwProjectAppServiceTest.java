package com.bw.test.submission.txn;

import com.bw.biz.submission.model.SwImportBatch;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwImportBatchService;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.PageResp;
import com.bw.test.submission.dto.BatchProgressResp;
import com.bw.test.submission.dto.ProjectListVO;
import com.bw.test.submission.support.VoltageExtractor;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SwProjectAppService} 单元测试，覆盖设计 §5.2.4 / §5.2.7 / §5.2.8 的核心分支。
 *
 * <p>覆盖点：分页夹逼（pageSize ≤100）、删除级联、重新处理的前置状态校验与
 * 「不新增工程记录」约束、电压等级选项的空值兜底。</p>
 *
 * @author 开发工程师
 */
public class SwProjectAppServiceTest {

    /** 工程 Service 替身。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 送审文件 Service 替身。 */
    @Mock
    private ISwProjectFileService swProjectFileService;

    /** 被测对象，注入替身。 */
    @InjectMocks
    private SwProjectAppService appService;

    /**
     * 初始化 Mockito 注解。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    /**
     * 列表查询：count 与 items 应正确装配为 PageResp。
     */
    @Test
    public void shouldLoadProjectsWithPaging() {
        SwProject row = buildProject("p1", "DONE");
        when(swProjectService.queryCount(any(SwProject.class))).thenReturn(1);
        when(swProjectService.queryPage(any(SwProject.class)))
                .thenReturn(new ArrayList<SwProject>(Arrays.asList(row)));

        PageResp<ProjectListVO> page = appService.loadProjects(new SwProject());

        assertNotNull(page);
        assertEquals(1L, page.getCount());
        assertEquals(1, page.getItems().size());
        assertEquals("p1", page.getItems().get(0).getId());
    }

    /**
     * 分页夹逼：pageSize 超过 100 时夹到 100，避免一次拉全表。
     */
    @Test
    public void shouldClampPageSizeToHundred() {
        SwProject query = new SwProject();
        query.setPageSize(Integer.valueOf(9999));
        when(swProjectService.queryCount(any(SwProject.class))).thenReturn(0);
        when(swProjectService.queryPage(any(SwProject.class))).thenReturn(new ArrayList<SwProject>());

        appService.loadProjects(query);

        // 夹逼后写回查询对象，Mapper 用该值生成 LIMIT
        assertEquals(Integer.valueOf(100), query.getPageSize());
    }

    /**
     * 页码 {@code pageOffset} 小于 1（框架 setter 归一为 1）时按第 1 页处理，行偏移归零。
     */
    @Test
    public void shouldResetInvalidPageNo() {
        SwProject query = new SwProject();
        query.setPageOffset(Integer.valueOf(-5));
        query.setPageSize(Integer.valueOf(10));
        when(swProjectService.queryCount(any(SwProject.class))).thenReturn(0);
        when(swProjectService.queryPage(any(SwProject.class))).thenReturn(new ArrayList<SwProject>());

        appService.loadProjects(query);

        assertEquals(Integer.valueOf(0), query.getBeginNum());
    }

    /**
     * 行偏移契约（R1-1）：{@code pageOffset=2}、{@code pageSize=10} → 折算
     * {@code beginNum=10}，第 2 页不得再返回第 1 页的内容。
     */
    @Test
    public void shouldConvertPageOffsetToRowOffset() {
        SwProject query = new SwProject();
        query.setPageOffset(Integer.valueOf(2));
        query.setPageSize(Integer.valueOf(10));
        when(swProjectService.queryCount(any(SwProject.class))).thenReturn(0);
        when(swProjectService.queryPage(any(SwProject.class))).thenReturn(new ArrayList<SwProject>());

        appService.loadProjects(query);

        assertEquals("行偏移 =（页码 - 1）×页大小", Integer.valueOf(10), query.getBeginNum());
    }

    /**
     * 删除工程：应先级联删文件，再删工程本体。
     */
    @Test
    public void shouldCascadeDeleteProjectFiles() {
        // deleteByProjectId 返回 int，不能使用 doNothing()，用 when 指定返回值
        when(swProjectFileService.deleteByProjectId(anyString())).thenReturn(1);
        doNothing().when(swProjectService).delete(anyString());

        appService.deleteProject("p1");

        verify(swProjectFileService, times(1)).deleteByProjectId("p1");
        verify(swProjectService, times(1)).delete("p1");
    }

    /**
     * 覆盖基类 {@code delete(String)} 后，框架 {@code delete.do} 走接口必须级联删文件。
     *
     * <p>回归点：{@code ExtendController#delete} 只调 {@code getBaseAppService().delete(id)}，
     * 若本类不覆盖则只删主表、{@code t_sw_project_file} 留孤儿行（DDL 无外键兜底）。</p>
     */
    @Test
    public void shouldCascadeWhenDeletedViaFrameworkEntry() {
        when(swProjectFileService.deleteByProjectId(anyString())).thenReturn(1);
        doNothing().when(swProjectService).delete(anyString());

        // 模拟框架 delete.do 的调用路径
        appService.delete("p9");

        verify(swProjectFileService, times(1)).deleteByProjectId("p9");
        verify(swProjectService, times(1)).delete("p9");
    }

    /**
     * 覆盖基类 {@code delete(List)} 后，批量删除同样要逐条级联，不留孤儿文件行。
     */
    @Test
    public void shouldCascadeWhenDeletedBatchViaFrameworkEntry() {
        when(swProjectFileService.deleteByProjectId(anyString())).thenReturn(1);
        doNothing().when(swProjectService).delete(anyString());

        appService.delete(Arrays.asList("p101", "p102"));

        verify(swProjectFileService, times(1)).deleteByProjectId("p101");
        verify(swProjectFileService, times(1)).deleteByProjectId("p102");
        verify(swProjectService, times(1)).delete("p101");
        verify(swProjectService, times(1)).delete("p102");
    }

    /**
     * 批量删除空列表应直接返回，不触碰数据库。
     */
    @Test
    public void shouldIgnoreEmptyIdsOnBatchDelete() {
        appService.delete(new ArrayList<String>());

        verify(swProjectService, times(0)).delete(anyString());
        verify(swProjectFileService, times(0)).deleteByProjectId(anyString());
    }

    /**
     * 列表投影只应包含 §5.2.4 约定的九项，不得上送内部字段。
     *
     * <p>回归点：设计 §5.2.4 契约为 {@code PageResp<ProjectListVO>}；
     * {@code folderPath} 含服务器目录结构（§6.2 点名的安全项），不得出接口。
     * 该断言用反射列出 VO 的全部属性名，防止后续有人给 VO 加内部字段。</p>
     */
    @Test
    public void shouldExposeOnlyContractFieldsInListVo() {
        SwProject row = buildProject("p1", "DONE");
        row.setBatchId("batch-internal");
        row.setFolderPath("/secret/server/path");
        row.setCreator("admin");
        row.setCreatorUserId("u-1");
        when(swProjectService.queryCount(any(SwProject.class))).thenReturn(1);
        when(swProjectService.queryPage(any(SwProject.class)))
                .thenReturn(new ArrayList<SwProject>(Arrays.asList(row)));

        PageResp<ProjectListVO> page = appService.loadProjects(new SwProject());
        ProjectListVO vo = page.getItems().get(0);

        java.util.Set<String> props = new java.util.HashSet<String>();
        for (java.lang.reflect.Method m : ProjectListVO.class.getMethods()) {
            if (m.getName().startsWith("get") && m.getParameterTypes().length == 0) {
                props.add(m.getName().substring(3));
            }
        }

        // 九项契约字段齐全
        assertTrue("缺少 id", props.contains("Id"));
        assertTrue("缺少 projectName", props.contains("ProjectName"));
        assertTrue("缺少 voltageLevel", props.contains("VoltageLevel"));
        assertTrue("缺少 costFileType", props.contains("CostFileType"));
        assertTrue("缺少 fileCount", props.contains("FileCount"));
        assertTrue("缺少 processStatus", props.contains("ProcessStatus"));
        assertTrue("缺少 processProgress", props.contains("ProcessProgress"));
        assertTrue("缺少 batchNo", props.contains("BatchNo"));
        assertTrue("缺少 createTime", props.contains("CreateTime"));

        // 内部字段不得出现
        org.junit.Assert.assertFalse("不得上送 folderPath", props.contains("FolderPath"));
        org.junit.Assert.assertFalse("不得上送 batchId", props.contains("BatchId"));
        org.junit.Assert.assertFalse("不得上送 creator", props.contains("Creator"));
        org.junit.Assert.assertFalse("不得上送 creatorUserId", props.contains("CreatorUserId"));
        org.junit.Assert.assertFalse("不得上送 updateTime", props.contains("UpdateTime"));

        // 投影结果本身也不应带出内部值
        assertEquals("p1", vo.getId());
        assertEquals("测试工程p1", vo.getProjectName());
    }

    /**
     * 删除空 ID 应直接返回，不触碰数据库（删除操作幂等）。
     */
    @Test
    public void shouldIgnoreBlankProjectIdOnDelete() {
        appService.deleteProject(null);
        appService.deleteProject("  ");

        verify(swProjectService, times(0)).delete(anyString());
    }

    /**
     * 重新处理：FAILED 状态可重置为 PENDING、进度归零、清空失败原因。
     */
    @Test
    public void shouldReprocessFailedProject() {
        SwProject p = buildProject("p2", "FAILED");
        p.setFailReason("解析失败");
        p.setProcessProgress(Integer.valueOf(60));
        when(swProjectService.findById("p2")).thenReturn(p);
        doNothing().when(swProjectService).update(any(SwProject.class));

        appService.reprocess("p2");

        assertEquals("PENDING", p.getProcessStatus());
        assertEquals(Integer.valueOf(0), p.getProcessProgress());
        assertEquals("", p.getFailReason());
        verify(swProjectService, times(1)).update(p);
        // 不新增工程记录：add 不得被调用
        verify(swProjectService, times(0)).add(any(SwProject.class));
    }

    /**
     * 非 FAILED 状态不得重新处理，应抛业务异常。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectReprocessWhenNotFailed() {
        when(swProjectService.findById("p3")).thenReturn(buildProject("p3", "DONE"));

        appService.reprocess("p3");
    }

    /**
     * 工程不存在时抛业务异常，提示工程不存在。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectReprocessWhenProjectMissing() {
        when(swProjectService.findById("none")).thenReturn(null);

        appService.reprocess("none");
    }

    /**
     * 电压等级选项为空时返回空列表而非 null（前端下拉需可遍历）。
     */
    @Test
    public void shouldReturnEmptyVoltageOptionsWhenNull() {
        when(swProjectService.queryVoltageOptions()).thenReturn(null);

        List<String> options = appService.voltageOptions();

        assertNotNull(options);
        assertTrue(options.isEmpty());
    }

    /**
     * 字典项应包含 costFileType 与 processStatus 两个数据源（设计 §5.2.5 / §6.3）。
     */
    @Test
    public void shouldProvideTwoDictSources() {
        List<com.bw.core.dto.BwDicItems> dics = appService.getDics("index", new SwProject());

        assertEquals(2, dics.size());
        assertEquals("costFileType", dics.get(0).getName());
        assertEquals("processStatus", dics.get(1).getName());
        assertEquals(3, dics.get(0).getValues().size());
        assertEquals(4, dics.get(1).getValues().size());
    }

    /**
     * 构造测试用工程实体。
     *
     * @param id     主键
     * @param status 处理状态
     * @return 工程实体
     */
    private SwProject buildProject(String id, String status) {
        SwProject p = new SwProject();
        p.setId(id);
        p.setProjectName("测试工程" + id);
        p.setProcessStatus(status);
        p.setProcessProgress(Integer.valueOf(100));
        p.setFileCount(Integer.valueOf(2));
        return p;
    }
}
