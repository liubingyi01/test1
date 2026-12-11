package com.bw.test.submission.txn;

import com.bw.biz.submission.model.SwImportBatch;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.model.SwProjectFile;
import com.bw.biz.submission.service.ISwImportBatchService;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

/**
 * {@link SwImportParseTask} 单元测试，覆盖设计 §7.2「batchImport 内部步骤」第 4 条的任务体：
 * 解压 → 识别 → 聚合 → 择一 → 落库 → 回写批次。
 *
 * <p>断言重点：<br>
 * ① 一个压缩包含两个工程文件夹时，应按最小层级文件夹建出 2 条工程（BR-003）；<br>
 * ② 同一工程内同时存在结算与概算时，概算被标记 `isExcluded=1` 但仍落库（BR-004 不丢数据）；<br>
 * ③ 全部成功时批次置 `SUCCESS` 且回写计数；<br>
 * ④ 空输入时批次置 `FAILED` 并写整批失败原因（不抛异常）。</p>
 *
 * @author 开发工程师
 */
public class SwImportParseTaskTest {

    /** 每个用例独立的临时目录。 */
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    /** 批次服务替身。 */
    @Mock
    private ISwImportBatchService swImportBatchService;

    /** 工程服务替身。 */
    @Mock
    private ISwProjectService swProjectService;

    /** 送审文件服务替身。 */
    @Mock
    private ISwProjectFileService swProjectFileService;

    /** 被测对象，真实支撑类全部使用实现以便验证端到端行为。 */
    @InjectMocks
    private SwImportParseTask task;

    /**
     * 手工注入真实支撑类实现（纯函数/无外部依赖，不必 mock）。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        task = new SwImportParseTask();
        setField("safeZipExtractor", new com.bw.test.submission.support.SafeZipExtractor());
        setField("fileNameTypeRecognizer", new com.bw.test.submission.support.FileNameTypeRecognizer());
        setField("fileContentTypeRecognizer", new com.bw.test.submission.support.FileContentTypeRecognizer());
        setField("fileContentTitleReader", new com.bw.test.submission.support.FileContentTitleReader());
        setField("projectAggregator", new com.bw.test.submission.support.ProjectAggregator());
        setField("costFileSelector", new com.bw.test.submission.support.CostFileSelector());
        setField("voltageExtractor", new com.bw.test.submission.support.VoltageExtractor());
        setField("batchProgressHolder", new com.bw.test.submission.support.BatchProgressHolder());
        setField("swImportBatchService", swImportBatchService);
        setField("swProjectService", swProjectService);
        setField("swProjectFileService", swProjectFileService);
    }

    /**
     * 一个压缩包内两个工程文件夹 → 建出 2 条工程，批次置 SUCCESS。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldBuildTwoProjectsFromOneZip() throws IOException {
        File zip = folder.newFile("batch.zip");
        writeZip(zip, new String[]{
                "送审资料/110kV甲工程/结算书.xlsx",
                "送审资料/110kV甲工程/概算书.xlsx",
                "送审资料/220kV乙工程/结算书.xlsx"
        });
        File extractRoot = folder.newFolder("extract");
        SwImportBatch batch = newBatch();

        task.run(batch, new File[]{zip}, extractRoot);

        // 两条工程：甲工程 / 乙工程
        ArgumentCaptor<SwProject> projectCaptor = ArgumentCaptor.forClass(SwProject.class);
        verify(swProjectService, atLeastOnce()).add(projectCaptor.capture());
        List<SwProject> projects = projectCaptor.getAllValues();
        assertEquals(2, projects.size());

        SwProject jia = findBySuffix(projects, "110kV甲工程");
        assertNotNull("应建立 110kV甲工程", jia);
        assertEquals("110kV", jia.getVoltageLevel());
        assertEquals("SETTLEMENT", jia.getCostFileType());
        assertEquals("PENDING", jia.getProcessStatus());

        SwProject yi = findBySuffix(projects, "220kV乙工程");
        assertNotNull("应建立 220kV乙工程", yi);
        assertEquals("220kV", yi.getVoltageLevel());

        // 批次汇总：2 个工程全部成功，状态 SUCCESS
        assertEquals(Integer.valueOf(2), batch.getTotalProjects());
        assertEquals(Integer.valueOf(2), batch.getSuccessProjects());
        assertEquals("SUCCESS", batch.getStatus());
        assertEquals(Integer.valueOf(1), batch.getExcludedFiles());
    }

    /**
     * 同一工程内结算与概算并存：概算被标记排除，但文件记录仍落库（不物理删除）。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldMarkExcludedButKeepFileRecord() throws IOException {
        File zip = folder.newFile("conflict.zip");
        writeZip(zip, new String[]{
                "工程A/结算书.xlsx",
                "工程A/概算书.xlsx"
        });
        File extractRoot = folder.newFolder("extract2");
        SwImportBatch batch = newBatch();

        task.run(batch, new File[]{zip}, extractRoot);

        ArgumentCaptor<SwProjectFile> fileCaptor = ArgumentCaptor.forClass(SwProjectFile.class);
        verify(swProjectFileService, atLeastOnce()).add(fileCaptor.capture());
        List<SwProjectFile> files = fileCaptor.getAllValues();

        // 两份文件都落库（择一不丢数据），其中概算被标记排除
        assertEquals(2, files.size());
        int excluded = 0;
        for (SwProjectFile f : files) {
            if (f.getIsExcluded() != null && f.getIsExcluded().intValue() == 1) {
                excluded++;
                assertNotNull("排除必须有原因", f.getExcludeReason());
            }
        }
        assertEquals(1, excluded);
    }

    /**
     * 空输入：批次置 FAILED 且写原因，不抛异常（前端轮询不会卡在 RUNNING）。
     */
    @Test
    public void shouldMarkFailedWhenNoFiles() {
        File extractRoot;
        try {
            extractRoot = folder.newFolder("extract3");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        SwImportBatch batch = newBatch();

        task.run(batch, new File[0], extractRoot);

        assertEquals("FAILED", batch.getStatus());
        assertNotNull(batch.getErrorMsg());
        assertTrue(batch.getErrorMsg().contains("整批无任何工程可建"));
    }

    /**
     * 单个文件异常不应中断整批：损坏的 zip 被记入未识别，其余文件仍处理。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldNotAbortBatchOnBrokenZip() throws IOException {
        File broken = folder.newFile("broken.zip");
        FileOutputStream out = new FileOutputStream(broken);
        out.write(new byte[]{0x00, 0x01});
        out.close();

        File good = folder.newFile("good.zip");
        writeZip(good, new String[]{"工程C/结算书.xlsx"});

        File extractRoot = folder.newFolder("extract4");
        SwImportBatch batch = newBatch();

        task.run(batch, new File[]{broken, good}, extractRoot);

        // 正常包仍然建成工程，批次为 SUCCESS
        assertEquals("SUCCESS", batch.getStatus());
        assertEquals(Integer.valueOf(1), batch.getSuccessProjects());
    }

    /**
     * 构造一个处于 RUNNING 的批次。
     *
     * @return 批次实体
     */
    private SwImportBatch newBatch() {
        SwImportBatch batch = new SwImportBatch();
        batch.setId("b-test");
        batch.setBatchNo("20261210120000000001");
        batch.setImportType("BATCH");
        batch.setStatus("RUNNING");
        batch.setTotalProjects(Integer.valueOf(0));
        batch.setSuccessProjects(Integer.valueOf(0));
        batch.setExcludedFiles(Integer.valueOf(0));
        batch.setUnrecognizedFiles(Integer.valueOf(0));
        return batch;
    }

    /**
     * 按工程名后缀查找工程。
     *
     * @param projects 工程列表
     * @param suffix   后缀
     * @return 命中的工程；未找到返回 {@code null}
     */
    private SwProject findBySuffix(List<SwProject> projects, String suffix) {
        for (SwProject p : projects) {
            if (p.getProjectName() != null && p.getProjectName().contains(suffix)) {
                return p;
            }
        }
        return null;
    }

    /**
     * 生成测试 zip。
     *
     * @param target 目标文件
     * @param names  条目名
     * @throws IOException 写失败
     */
    private void writeZip(File target, String[] names) throws IOException {
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(target));
        try {
            for (String name : names) {
                zos.putNextEntry(new ZipEntry(name));
                zos.write(("content of " + name).getBytes("UTF-8"));
                zos.closeEntry();
            }
        } finally {
            zos.close();
        }
    }

    /**
     * 反射注入私有字段（被测类无 setter，且不想为测试放宽可见性）。
     *
     * @param name  字段名
     * @param value 字段值
     */
    private void setField(String name, Object value) {
        try {
            java.lang.reflect.Field f = SwImportParseTask.class.getDeclaredField(name);
            f.setAccessible(true);
            f.set(task, value);
        } catch (Exception e) {
            throw new IllegalStateException("注入字段失败：" + name, e);
        }
    }
}
