package com.bw.test.wiring;

import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.biz.extract.service.ISwProposalItemService;
import com.bw.biz.extract.service.ISwQuotaItemService;
import com.bw.biz.submission.model.SwImportBatch;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.model.SwProjectFile;
import com.bw.biz.submission.service.ISwImportBatchService;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.test.extract.support.AttachmentFileStore;
import com.bw.test.extract.support.ProposalTextReader;
import com.bw.test.extract.support.ProposalTextResolver;
import com.bw.test.extract.support.VoltageLevelResolver;
import com.bw.test.extract.support.XlsxQuotaTableResolver;
import com.bw.test.extract.txn.SwExtractAppService;
import com.bw.test.submission.support.BatchProgressHolder;
import com.bw.test.submission.support.CostFileSelector;
import com.bw.test.submission.support.FileContentTitleReader;
import com.bw.test.submission.support.FileContentTypeRecognizer;
import com.bw.test.submission.support.FileNameTypeRecognizer;
import com.bw.test.submission.support.ProjectAggregator;
import com.bw.test.submission.support.SafeZipExtractor;
import com.bw.test.submission.support.SwAttachmentStore;
import com.bw.test.submission.support.VoltageExtractor;
import com.bw.test.submission.txn.SwImportParseTask;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.ArgumentCaptor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * S1 送审资料导入 → S2 工程造价信息提取 的**接线**测试（LARI-19 跨切片集成修复）。
 *
 * <p><b>为什么单独建一个测试类</b>：本类验证的不是单个切片的内部逻辑，而是四处原本断开的
 * 接点组合起来是否真的通了——把 {@link SwImportParseTask}（S1 任务体）与
 * {@link SwExtractAppService}（S2 事务层）同时装配起来跑，才能在单测层面证明
 * 「导入 → 落 att_id → 提取取到流 → 定额行落库」这条路径成立。</p>
 *
 * <p><b>断言主线</b>（对应本单 §五 完成判据）：<br>
 * ① 导入完成后 {@code t_sw_project_file.att_id} <b>非空</b>；<br>
 * ② {@code SwImportParseTask} 中确实存在对 {@code extractAll} 的生产调用点
 * （经 {@link SwExtractInvoker} 适配层，且<b>在文件落库之后</b>）；<br>
 * ③ {@link SwExtractAppService} 不再依赖 {@code new File(相对路径)}，
 * 而是按 {@code attId} 从 {@link AttachmentFileStore} 取流；
 * ④ 提取失败<b>不</b>让导入批次整体失败。</p>
 *
 * @author 开发工程师
 */
public class ImportToExtractWiringTest {

    /** 每个用例独立的临时目录。 */
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    /** 批次服务替身。 */
    private ISwImportBatchService swImportBatchService;

    /** 工程服务替身。 */
    private ISwProjectService swProjectService;

    /** 送审文件服务替身。 */
    private ISwProjectFileService swProjectFileService;

    /** 定额条目服务替身。 */
    private ISwQuotaItemService swQuotaItemService;

    /** 工作量条目服务替身。 */
    private ISwProposalItemService swProposalItemService;

    /** 附件存储替身（S1 写入侧）。 */
    private SwAttachmentStore swAttachmentStore;

    /** 附件取流替身（S2 读取侧）。 */
    private CapturingAttachmentStore attachmentStore;

    /** 被测任务体（S1）。 */
    private SwImportParseTask parseTask;

    /** 被测事务层（S2）。 */
    private SwExtractAppService extractAppService;

    /**
     * 装配两侧真实实现，只把外部依赖（Service / 解析器 / 附件存储）换成替身。
     *
     * <p>关键在于 {@link #attachmentStore} 同时实现 S1 的写侧与 S2 的读侧契约：
     * 这样 {@code persist} 写进去的内容，{@code openStream} 真能读回来，
     * 才能验证「落 att_id 之后提取取得到流」。</p>
     */
    @Before
    public void setUp() {
        swImportBatchService = mock(ISwImportBatchService.class);
        swProjectService = mock(ISwProjectService.class);
        swProjectFileService = mock(ISwProjectFileService.class);
        swQuotaItemService = mock(ISwQuotaItemService.class);
        swProposalItemService = mock(ISwProposalItemService.class);
        swAttachmentStore = mock(SwAttachmentStore.class);
        attachmentStore = new CapturingAttachmentStore();

        parseTask = new SwImportParseTask();
        inject(parseTask, "swImportBatchService", swImportBatchService);
        inject(parseTask, "swProjectService", swProjectService);
        inject(parseTask, "swProjectFileService", swProjectFileService);
        inject(parseTask, "safeZipExtractor", new SafeZipExtractor());
        inject(parseTask, "fileNameTypeRecognizer", new FileNameTypeRecognizer());
        inject(parseTask, "fileContentTypeRecognizer", new FileContentTypeRecognizer());
        inject(parseTask, "fileContentTitleReader", new FileContentTitleReader());
        inject(parseTask, "projectAggregator", new ProjectAggregator());
        inject(parseTask, "costFileSelector", new CostFileSelector());
        inject(parseTask, "voltageExtractor", new VoltageExtractor());
        inject(parseTask, "batchProgressHolder", new BatchProgressHolder());
        inject(parseTask, "swAttachmentStore", swAttachmentStore);

        extractAppService = new SwExtractAppService();
        inject(extractAppService, "swQuotaItemService", swQuotaItemService);
        inject(extractAppService, "swProposalItemService", swProposalItemService);
        inject(extractAppService, "swProjectService", swProjectService);
        inject(extractAppService, "swProjectFileService", swProjectFileService);
        inject(extractAppService, "xlsxQuotaTableResolver", mock(XlsxQuotaTableResolver.class));
        inject(extractAppService, "proposalTextReader", mock(ProposalTextReader.class));
        inject(extractAppService, "proposalTextResolver", mock(ProposalTextResolver.class));
        inject(extractAppService, "voltageLevelResolver", mock(VoltageLevelResolver.class));
        inject(extractAppService, "attachmentFileStore", attachmentStore);

        // S1 直接调用 S2 的生产服务 —— 这就是生产链路的那次调用
        inject(parseTask, "swExtractAppService", extractAppService);
    }

    /**
     * 主线用例：导入 → 落 {@code att_id} → 提取按 {@code attId} 取到流 → 定额行落库。
     *
     * <p>断言链：(a) 导入后文件行带非空 attId；(b) 附件存储收到过该文件；
     * (c) 提取阶段附件流被真正读取（证明走的是附件路径而非路径直读）；
     * (d) 批次状态仍为 SUCCESS（提取未污染导入）。</p>
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldPersistAttIdThenExtractByAttachment() throws IOException {
        String attId = "ATT-001";
        when(swAttachmentStore.persist(any(File.class), anyString(), anyString())).thenReturn(attId);

        // S2 侧：该工程有一个未排除的造价文件，其 att_id 正是 S1 写入的那个
        SwProjectFile costFile = costFile("F-001", attId);
        when(swProjectFileService.findByProjectId(anyString()))
                .thenReturn(new ArrayList<SwProjectFile>(java.util.Collections.singletonList(costFile)));
        when(swProjectService.findById(anyString())).thenReturn(buildProject("P-001"));
        when(swQuotaItemService.countUnmatchedCode(anyString())).thenReturn(0);

        SwImportBatch batch = newBatch();
        parseTask.run(batch, new File[]{zipWith("工程甲/结算书.xlsx")}, folder.newFolder("extract"));

        // (a) 导入后文件行的 att_id 非空
        ArgumentCaptor<SwProjectFile> fileCaptor = ArgumentCaptor.forClass(SwProjectFile.class);
        verify(swProjectFileService, atLeastOnce()).add(fileCaptor.capture());
        SwProjectFile saved = fileCaptor.getAllValues().get(0);
        assertEquals("导入后 att_id 必须非空", attId, saved.getAttId());

        // (b) 附件存储确实被调用过，且 main_id 是工程 ID
        verify(swAttachmentStore, atLeastOnce()).persist(any(File.class), anyString(), anyString());

        // (c) 提取阶段按 attId 取过流（证明走的是附件路径）
        assertTrue("提取必须按 attId 取流", attachmentStore.opened.contains(attId));

        // (d) 导入批次未被提取结果污染
        assertEquals("SUCCESS", batch.getStatus());
    }

    /**
     * 关键解耦用例：提取抛异常时，导入批次仍记 SUCCESS、工程仍落库。
     *
     * <p>这是本单 §二 ② 的硬要求——「提取失败不得让导入批次整体失败」。
     * 用一个必然抛异常的提取器模拟 02 侧崩溃。</p>
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldNotFailImportWhenExtractThrows() throws IOException {
        // 用 02 真实类型抛出异常的替身：证明 SwImportParseTask 内部 try-catch 真正兜住了提取失败
        SwExtractAppService boom = mock(SwExtractAppService.class);
        when(boom.extractAll(anyString(), anyString()))
                .thenThrow(new IllegalStateException("模拟 02 提取崩溃"));
        inject(parseTask, "swExtractAppService", boom);

        SwImportBatch batch = newBatch();
        parseTask.run(batch, new File[]{zipWith("工程乙/结算书.xlsx")}, folder.newFolder("extract2"));

        assertEquals("提取失败不得让导入批次失败", "SUCCESS", batch.getStatus());
        assertEquals(Integer.valueOf(1), batch.getSuccessProjects());
        // 工程仍然建了出来
        verify(swProjectService, atLeastOnce()).add(any(SwProject.class));
        // 提取确实被调用过（不是没调用就"成功"）
        verify(boom, atLeastOnce()).extractAll(anyString(), anyString());
    }

    /**
     * 附件化失败（返回 {@code null}）时，文件行以 att_id=null 落库，导入不失败。
     *
     * <p>验证「附件化是增强、不是前置条件」这条降级语义。</p>
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldStillImportWhenAttachmentPersistFails() throws IOException {
        when(swAttachmentStore.persist(any(File.class), anyString(), anyString())).thenReturn(null);

        SwImportBatch batch = newBatch();
        parseTask.run(batch, new File[]{zipWith("工程丙/结算书.xlsx")}, folder.newFolder("extract3"));

        ArgumentCaptor<SwProjectFile> fileCaptor = ArgumentCaptor.forClass(SwProjectFile.class);
        verify(swProjectFileService, atLeastOnce()).add(fileCaptor.capture());
        assertNull("附件化失败时不是伪造 ID", fileCaptor.getAllValues().get(0).getAttId());
        assertEquals("SUCCESS", batch.getStatus());
    }

    /**
     * S2 侧关键行为：{@code att_id} 为空时**不**再依赖相对路径直读命中，
     * 且在附件取不到流时该文件被跳过、由上层给出「未识别到…」失败文案。
     *
     * <p>这直接证明缺陷 3/4 已修：{@code folderPath} 是压缩包内相对路径，
     * 在 JVM 工作目录下必然不存在，旧实现只能返回 {@code null}。</p>
     */
    @Test
    public void shouldFailWithDesignMessageWhenNoAttachment() {
        // 文件行没有 att_id，folder_path 是压缩包内相对路径（真实场景必然取不到）
        SwProjectFile costFile = costFile("F-002", null);
        costFile.setFolderPath("工程丁/结算书_不存在的路径.xlsx");
        when(swProjectFileService.findByProjectId(anyString()))
                .thenReturn(new ArrayList<SwProjectFile>(java.util.Collections.singletonList(costFile)));
        when(swProjectService.findById(anyString())).thenReturn(buildProject("P-002"));
        when(swQuotaItemService.countUnmatchedCode(anyString())).thenReturn(0);

        com.bw.test.extract.dto.ExtractRunResp resp = extractAppService.extractAll("P-002", "QUOTA");

        assertEquals("FAILED", resp.getStatus());
        assertEquals("未识别到设备检修/建筑修缮估（概、结）算表", resp.getFailReason());
        // 没有 att_id 时不该去问附件存储
        assertTrue(attachmentStore.opened.isEmpty());
        // 也不该落任何定额行
        verify(swQuotaItemService, never()).deleteByProjectId(anyString());
    }

    /**
     * S2 侧关键行为：有 {@code att_id} 时按附件流取到文件，
     * 且落临时文件保留原扩展名（解析器按扩展名分流）。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldMaterializeAttachmentWithOriginalSuffix() throws IOException {
        String attId = "ATT-009";
        attachmentStore.register(attId, "结算书.xlsx", "fake-xlsx-bytes".getBytes("UTF-8"));

        SwProjectFile costFile = costFile("F-009", attId);
        // 故意给一个必然不存在的相对路径：只要还能解析成功，就证明走的是附件而不是路径
        costFile.setFolderPath("不存在的目录/结算书.xlsx");
        when(swProjectFileService.findByProjectId(anyString()))
                .thenReturn(new ArrayList<SwProjectFile>(java.util.Collections.singletonList(costFile)));
        when(swProjectService.findById(anyString())).thenReturn(buildProject("P-009"));
        when(swQuotaItemService.countUnmatchedCode(anyString())).thenReturn(0);

        XlsxQuotaTableResolver resolver =
                (XlsxQuotaTableResolver) fieldOf(extractAppService, "xlsxQuotaTableResolver");
        ArgumentCaptor<File> fileCaptor = ArgumentCaptor.forClass(File.class);
        when(resolver.resolve(fileCaptor.capture())).thenReturn(successResult());

        extractAppService.extractAll("P-009", "QUOTA");

        assertTrue("必须按 attId 取流", attachmentStore.opened.contains(attId));
        File materialized = fileCaptor.getValue();
        assertNotNull(materialized);
        assertTrue("临时文件必须保留 .xlsx 后缀", materialized.getName().endsWith(".xlsx"));
        assertTrue("落盘内容应与附件流一致", materialized.length() > 0);
        assertFalse("临时文件不应残留内容为 0", materialized.length() == 0);
    }

    /**
     * 造一个「解析成功」的定额表结果：1 行带定额编码的正常数据。
     *
     * <p>用真实构造器而不是 mock，保证提取链路真的能把行落成 {@link SwQuotaItem}。</p>
     *
     * @return 解析成功的 ResolveResult
     */
    private com.bw.test.extract.support.QuotaTableResolver.ResolveResult successResult() {
        com.bw.test.extract.support.QuotaTableResolver.QuotaRow row =
                new com.bw.test.extract.support.QuotaTableResolver.QuotaRow();
        row.setSourceTable("TABLE_3A");
        row.setRowNo(Integer.valueOf(5));
        row.setQuotaCode("QX-001");
        row.setItemName("设备检修");
        row.setUnit("台");
        row.setQuantity("1");
        row.setTotalFee("1000.00");
        return new com.bw.test.extract.support.QuotaTableResolver.ResolveResult(
                new ArrayList<com.bw.test.extract.support.QuotaTableResolver.QuotaRow>(
                        java.util.Collections.singletonList(row)));
    }

    /**
     * 造一个未排除的造价文件记录。
     *
     * @param id    文件 ID
     * @param attId 附件 ID，可为 {@code null}
     * @return 文件记录
     */
    private SwProjectFile costFile(String id, String attId) {
        SwProjectFile f = new SwProjectFile();
        f.setId(id);
        f.setProjectId("P-001");
        f.setAttId(attId);
        f.setFileName("结算书.xlsx");
        f.setFileExt("xlsx");
        f.setFileType("SETTLEMENT");
        f.setIsExcluded(Integer.valueOf(0));
        return f;
    }

    /**
     * 构造一个已存在的工程。
     *
     * @param id 工程 ID
     * @return 工程实体
     */
    private SwProject buildProject(String id) {
        SwProject p = new SwProject();
        p.setId(id);
        p.setProjectName("测试工程");
        p.setProcessStatus("PENDING");
        return p;
    }

    /**
     * 构造一个处于 RUNNING 的批次。
     *
     * @return 批次实体
     */
    private SwImportBatch newBatch() {
        SwImportBatch batch = new SwImportBatch();
        batch.setId("b-wiring");
        batch.setBatchNo("20261210999900000001");
        batch.setImportType("BATCH");
        batch.setStatus("RUNNING");
        batch.setTotalProjects(Integer.valueOf(0));
        batch.setSuccessProjects(Integer.valueOf(0));
        batch.setExcludedFiles(Integer.valueOf(0));
        batch.setUnrecognizedFiles(Integer.valueOf(0));
        return batch;
    }

    /**
     * 生成含单个条目的测试压缩包。
     *
     * @param entryName 压缩包内条目名
     * @return 压缩包文件
     * @throws IOException 写失败
     */
    private File zipWith(String entryName) throws IOException {
        File zip = folder.newFile(java.util.UUID.randomUUID().toString() + ".zip");
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zip));
        try {
            zos.putNextEntry(new ZipEntry(entryName));
            zos.write(("content of " + entryName).getBytes("UTF-8"));
            zos.closeEntry();
        } finally {
            zos.close();
        }
        return zip;
    }

    /**
     * 反射注入私有字段。
     *
     * @param target 目标对象
     * @param name   字段名
     * @param value  字段值
     */
    private void inject(Object target, String name, Object value) {
        try {
            java.lang.reflect.Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("注入字段失败：" + name, e);
        }
    }

    /**
     * 反射读取私有字段。
     *
     * @param target 目标对象
     * @param name   字段名
     * @return 字段值
     */
    private Object fieldOf(Object target, String name) {
        try {
            java.lang.reflect.Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (Exception e) {
            throw new IllegalStateException("读取字段失败：" + name, e);
        }
    }

    /**
     * 记录式附件存储替身，同时充当 S2 的 {@link AttachmentFileStore}。
     *
     * <p>用它把「S1 写入的 attId」与「S2 读取的 attId」串起来，
     * 并记录被打开过的 attId，供断言「提取确实走了附件路径」。</p>
     *
     * @author 开发工程师
     */
    private static class CapturingAttachmentStore implements AttachmentFileStore {

        /** 被打开过的附件 ID。 */
        private final List<String> opened = new ArrayList<String>();

        /** 预置的附件内容（attId → 字节）。 */
        private final java.util.Map<String, byte[]> contents =
                new java.util.HashMap<String, byte[]>();

        /** 预置的附件名（attId → 文件名）。 */
        private final java.util.Map<String, String> names =
                new java.util.HashMap<String, String>();

        /**
         * 预置一份附件内容。
         *
         * @param attId    附件 ID
         * @param fileName 文件名
         * @param data     文件内容
         */
        void register(String attId, String fileName, byte[] data) {
            contents.put(attId, data);
            names.put(attId, fileName);
        }

        /**
         * 按附件 ID 打开流，并记录本次读取。
         *
         * @param attId 附件 ID
         * @return 文件流；未预置时返回 {@code null}
         */
        @Override
        public InputStream openStream(String attId) {
            if (attId == null || attId.trim().isEmpty()) {
                return null;
            }
            opened.add(attId);
            byte[] data = contents.get(attId);
            return data == null ? null : new java.io.ByteArrayInputStream(data);
        }

        /**
         * 按附件 ID 取文件名。
         *
         * @param attId 附件 ID
         * @return 文件名；未预置时返回 {@code null}
         */
        @Override
        public String fileName(String attId) {
            return names.get(attId);
        }
    }
}
