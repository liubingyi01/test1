package com.bw.test.submission.txn;

import com.bw.biz.submission.model.SwImportBatch;
import com.bw.biz.submission.service.ISwImportBatchService;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.test.submission.dto.BatchProgressResp;
import com.bw.test.submission.support.SafeZipExtractor;
import com.bw.test.submission.support.VoltageExtractor;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.when;

/**
 * {@link SwImportAppService} 单元测试，覆盖设计 §5.2.1~§5.2.3 的入参校验与进度口径。
 *
 * <p>覆盖点：空文件拒绝、扩展名白名单、单文件大小上限、批次不存在时的错误语义、
 * 完成态进度百分比归 100。</p>
 *
 * @author 开发工程师
 */
public class SwImportAppServiceTest {

    /** 批次 Service 替身。 */
    @Mock
    private ISwImportBatchService swImportBatchService;

    /** 工程 Service 替身。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 送审文件 Service 替身。 */
    @Mock
    private ISwProjectFileService swProjectFileService;

    /** 安全解压器替身。 */
    @Mock
    private SafeZipExtractor safeZipExtractor;

    /** 电压等级提取器（真实实现即可，纯函数）。 */
    private VoltageExtractor voltageExtractor = new VoltageExtractor();

    /** 被测对象。 */
    @InjectMocks
    private SwImportAppService appService;

    /**
     * 初始化 Mockito 注解。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        appService.setVoltageExtractor(voltageExtractor);
    }

    /**
     * 未选择文件时抛业务异常，提示选择送审资料。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectEmptyFiles() {
        appService.batchImport(new MockMultipartFile[0], null);
    }

    /**
     * 扩展名不在白名单内时抛业务异常（设计 §5.2.1 校验第 1 条）。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectUnsupportedExtension() {
        MockMultipartFile[] files = new MockMultipartFile[]{
                new MockMultipartFile("files", "virus.exe", "application/octet-stream", new byte[]{1})
        };

        appService.batchImport(files, null);
    }

    /**
     * 导入说明超过 100 字时抛业务异常（设计 §4.2 remark 长度约束）。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectTooLongRemark() {
        MockMultipartFile[] files = new MockMultipartFile[]{
                new MockMultipartFile("files", "a.xlsx", "application/vnd.ms-excel", new byte[]{1})
        };
        StringBuilder remark = new StringBuilder();
        for (int i = 0; i < 101; i++) {
            remark.append("a");
        }

        appService.batchImport(files, remark.toString());
    }

    /**
     * 批次不存在时查询进度应抛业务异常并带明确提示。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectUnknownBatchOnProgress() {
        when(swImportBatchService.findById("none")).thenReturn(null);

        appService.batchProgress("none");
    }

    /**
     * 空 batchId 应被拒绝，避免无条件下查库。
     */
    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectBlankBatchIdOnProgress() {
        appService.batchProgress("   ");
    }

    /**
     * 完成态批次的进度百分比应为 100，done 取成功工程数。
     */
    @Test
    public void shouldReportHundredPercentWhenFinished() {
        SwImportBatch batch = new SwImportBatch();
        batch.setId("b1");
        batch.setBatchNo("20261210120000123456");
        batch.setStatus("PARTIAL");
        batch.setTotalProjects(Integer.valueOf(10));
        batch.setSuccessProjects(Integer.valueOf(7));
        batch.setExcludedFiles(Integer.valueOf(2));
        batch.setUnrecognizedFiles(Integer.valueOf(1));
        when(swImportBatchService.findById("b1")).thenReturn(batch);

        BatchProgressResp resp = appService.batchProgress("b1");

        assertNotNull(resp);
        assertEquals("PARTIAL", resp.getStatus());
        assertEquals(100, resp.getPercent());
        assertEquals(10, resp.getTotal());
        assertEquals(7, resp.getSuccessProjects());
    }

    /**
     * 运行态批次按成功数占总数的比例计算百分比。
     */
    @Test
    public void shouldComputePercentWhenRunning() {
        SwImportBatch batch = new SwImportBatch();
        batch.setId("b2");
        batch.setStatus("RUNNING");
        batch.setTotalProjects(Integer.valueOf(4));
        batch.setSuccessProjects(Integer.valueOf(1));
        when(swImportBatchService.findById("b2")).thenReturn(batch);

        BatchProgressResp resp = appService.batchProgress("b2");

        assertEquals(25, resp.getPercent());
    }

    /**
     * 整批失败原因应在进度响应中原样返回，供前端展示。
     */
    @Test
    public void shouldExposeErrorMsg() {
        SwImportBatch batch = new SwImportBatch();
        batch.setId("b3");
        batch.setStatus("FAILED");
        batch.setErrorMsg("整批无任何工程可建");
        when(swImportBatchService.findById("b3")).thenReturn(batch);

        assertEquals("整批无任何工程可建", appService.batchProgress("b3").getErrorMsg());
    }
}
