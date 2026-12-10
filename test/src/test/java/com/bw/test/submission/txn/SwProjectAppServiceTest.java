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
     * 页码小于 1 时按第 1 页处理，beginNum 归零。
     */
    @Test
    public void shouldResetInvalidPageNo() {
        SwProject query = new SwProject();
        query.setBeginNum(Integer.valueOf(-5));
        query.setPageSize(Integer.valueOf(10));
        when(swProjectService.queryCount(any(SwProject.class))).thenReturn(0);
        when(swProjectService.queryPage(any(SwProject.class))).thenReturn(new ArrayList<SwProject>());

        appService.loadProjects(query);

        assertEquals(Integer.valueOf(0), query.getBeginNum());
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
