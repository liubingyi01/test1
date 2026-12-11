package com.bw.test.result.support;

import com.bw.attachment.dto.UploadInfo;
import com.bw.attachment.service.IAttachFileInfoService;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link ExportAttachmentStore} 的单元测试，对齐设计 06 §7.2 步骤 4「导出完成后落库为附件，
 * 供下载中心取件」与其失败语义（失败返回 {@code null}、<b>不抛异常</b>）。
 *
 * <p><b>覆盖点</b>：① 上传成功返回附件 ID，且 {@link UploadInfo} 的每个字段都按约定装配：
 * 业务类型固定为 {@code SwResult-export}（{@code {实体名}-{场景名}} 规范）、描述取文件名、
 * 大小取真实文件字节数、业务主键与上传人透传；② 取不到上传人（异步线程无 Web 上下文）时
 * 用业务类型兜底而不是留空，避免附件表 {@code uploader_id} 为空；③ 超长文件名只截断<b>描述</b>
 * 字段（写库长度上限），展示文件名保持原样；④ 文件为 {@code null}、不存在或是目录时
 * 直接返回 {@code null} 且<b>不调用上传</b>（不给附件表留空记录）；⑤ 框架未返回附件 ID
 * （{@code null} / 空白）按失败处理；⑥ 上传抛 {@link IOException} 或运行时异常时降级为
 * {@code null}，异常不外抛（调用方要据此把任务置 FAILED，不能让异常穿透把任务卡在 RUNNING）。</p>
 *
 * <p><b>测试替身策略</b>：只 mock 框架 {@link IAttachFileInfoService}，文件用
 * {@link TemporaryFolder} 落真实磁盘（本类的分支判定依赖 {@code exists()/isFile()/length()}，
 * 用虚拟文件系统反而失真）；私有 {@code @Autowired} 字段用 {@link ReflectionTestUtils} 注入。</p>
 *
 * @author 开发工程师
 */
public class ExportAttachmentStoreTest {

    /** 真实临时文件目录。 */
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    /** 框架附件服务替身。 */
    private IAttachFileInfoService attachService;

    /** 被测持久化器。 */
    private ExportAttachmentStore store;

    /**
     * 装配持久化器并注入附件服务替身。
     */
    @Before
    public void setUp() {
        attachService = Mockito.mock(IAttachFileInfoService.class);
        store = new ExportAttachmentStore();
        ReflectionTestUtils.setField(store, "attachFileInfoService", attachService);
    }

    /**
     * 正常路径：返回附件 ID，且上送信息里业务类型是 {@code SwResult-export}、
     * 业务主键与上传人透传、描述取展示文件名、大小为文件真实字节数（下载中心据此显示大小）。
     *
     * @throws Exception 造文件或导出失败
     */
    @Test
    public void shouldUploadWithExportBusinessTypeAndReturnAttachmentId() throws Exception {
        File file = writeFile("作业对比汇总表_20250101.xlsx", "xlsx-bytes-内容");
        Mockito.when(attachService.upload(ArgumentMatchers.any(InputStream.class),
                ArgumentMatchers.any(UploadInfo.class))).thenReturn("ATT-0001");

        String attId = store.persist(file, "作业对比汇总表_20250101.xlsx", "P1", "u1001");

        assertEquals("附件 ID 原样返回", "ATT-0001", attId);
        ArgumentCaptor<UploadInfo> info = ArgumentCaptor.forClass(UploadInfo.class);
        ArgumentCaptor<InputStream> stream = ArgumentCaptor.forClass(InputStream.class);
        Mockito.verify(attachService).upload(stream.capture(), info.capture());
        assertNotNull("要真的把文件流交给框架", stream.getValue());
        assertEquals("业务类型逐字（bw-attachment 命名规范）", "SwResult-export", info.getValue().getFileType());
        assertEquals(ExportAttachmentStore.ATTACH_TYPE, info.getValue().getFileType());
        assertEquals("业务主键透传（单工程导出传工程 ID）", "P1", info.getValue().getMainId());
        assertEquals("上传人透传", "u1001", info.getValue().getUploaderId());
        assertEquals("展示文件名", "作业对比汇总表_20250101.xlsx", info.getValue().getFileName());
        assertEquals("描述取展示文件名", "作业对比汇总表_20250101.xlsx", info.getValue().getDesc());
        assertEquals("文件大小取真实字节数", BigDecimal.valueOf(file.length()), info.getValue().getFileSize());
    }

    /**
     * 异步导出线程取不到当前用户：上传人用业务类型兜底（附件表该列非空），
     * 批量导出没有业务主键时 {@code mainId} 保持 {@code null}（不写假主键）。
     *
     * @throws Exception 造文件或导出失败
     */
    @Test
    public void shouldFallbackToBusinessTypeAsUploaderWhenCurrentUserMissing() throws Exception {
        File file = writeFile("result.xlsx", "x");
        Mockito.when(attachService.upload(ArgumentMatchers.any(InputStream.class),
                ArgumentMatchers.any(UploadInfo.class))).thenReturn("ATT-0002");

        String byNull = store.persist(file, "result.xlsx", null, null);
        String byBlank = store.persist(file, "result.xlsx", null, "   ");

        ArgumentCaptor<UploadInfo> info = ArgumentCaptor.forClass(UploadInfo.class);
        Mockito.verify(attachService, Mockito.times(2))
                .upload(ArgumentMatchers.any(InputStream.class), info.capture());
        List<UploadInfo> sent = info.getAllValues();
        assertEquals("null 上传人用业务类型兜底", ExportAttachmentStore.ATTACH_TYPE, sent.get(0).getUploaderId());
        assertEquals("空白上传人同样兜底", ExportAttachmentStore.ATTACH_TYPE, sent.get(1).getUploaderId());
        assertNull("批量导出没有业务主键保持 null", sent.get(0).getMainId());
        assertEquals("ATT-0002", byNull);
        assertEquals("ATT-0002", byBlank);
    }

    /**
     * 超长文件名：只把<b>描述</b>截到 200 字符（防止写库超长失败），
     * 展示文件名保持原样，否则用户下载到本地的文件名会被截断。
     *
     * @throws Exception 造文件或导出失败
     */
    @Test
    public void shouldTruncateOnlyDescriptionForVeryLongFileName() throws Exception {
        StringBuilder longName = new StringBuilder();
        for (int i = 0; i < 30; i++) {
            longName.append("作业对比汇总表导出名称");
        }
        String name = longName.toString();
        File file = writeFile("long.xlsx", "x");
        Mockito.when(attachService.upload(ArgumentMatchers.any(InputStream.class),
                ArgumentMatchers.any(UploadInfo.class))).thenReturn("ATT-0003");

        store.persist(file, name, null, "u1");

        ArgumentCaptor<UploadInfo> info = ArgumentCaptor.forClass(UploadInfo.class);
        Mockito.verify(attachService).upload(ArgumentMatchers.any(InputStream.class), info.capture());
        assertEquals("描述截到 200 字符", 200, info.getValue().getDesc().length());
        assertTrue("描述是原文件名的前缀", name.startsWith(info.getValue().getDesc()));
        assertEquals("展示文件名不截断", name, info.getValue().getFileName());
    }

    /**
     * 文件不可用时直接失败返回：文件为 {@code null}、路径不存在、或指向目录，
     * 三种情况都返回 {@code null} 且一次都不调用上传（避免给附件表留 0 字节垃圾记录）。
     *
     * @throws Exception 造目录失败
     */
    @Test
    public void shouldReturnNullWithoutUploadingWhenFileIsAbsentOrNotAFile() throws Exception {
        File missing = new File(folder.getRoot(), "never-created.xlsx");
        File directory = folder.newFolder("export-dir");
        assertTrue("前置条件：路径确实不存在", !missing.exists());

        assertNull(store.persist(null, "a.xlsx", "P1", "u1"));
        assertNull(store.persist(missing, "a.xlsx", "P1", "u1"));
        assertNull(store.persist(directory, "a.xlsx", "P1", "u1"));

        Mockito.verify(attachService, Mockito.never()).upload(ArgumentMatchers.any(InputStream.class),
                ArgumentMatchers.any(UploadInfo.class));
    }

    /**
     * 框架没给出附件 ID 就算失败：返回 {@code null} 与空串/空白都按失败处理，
     * 调用方据此把任务置 FAILED，而不是把空附件 ID 写进任务表。
     *
     * @throws Exception 造文件或导出失败
     */
    @Test
    public void shouldTreatBlankAttachmentIdAsFailure() throws Exception {
        File file = writeFile("result.xlsx", "x");
        Mockito.when(attachService.upload(ArgumentMatchers.any(InputStream.class),
                ArgumentMatchers.any(UploadInfo.class))).thenReturn(null);
        assertNull(store.persist(file, "result.xlsx", "P1", "u1"));

        Mockito.when(attachService.upload(ArgumentMatchers.any(InputStream.class),
                ArgumentMatchers.any(UploadInfo.class))).thenReturn("   ");
        assertNull("空白附件 ID 同样算失败", store.persist(file, "result.xlsx", "P1", "u1"));
    }

    /**
     * 上传抛 IO 异常时降级为 {@code null} 且不外抛（磁盘或存储不可用时任务要能正常落到 FAILED）。
     *
     * @throws Exception 造文件失败
     */
    @Test
    public void shouldReturnNullWhenUploadFailsWithIoException() throws Exception {
        File file = writeFile("result.xlsx", "x");
        Mockito.when(attachService.upload(ArgumentMatchers.any(InputStream.class),
                ArgumentMatchers.any(UploadInfo.class))).thenThrow(new IOException("存储不可用"));

        assertNull(store.persist(file, "result.xlsx", "P1", "u1"));
    }

    /**
     * 框架抛运行时异常（如未配置存储策略）时同样降级为 {@code null} 且不外抛，
     * 与 IO 异常一致，保证调用方的任务状态机不被异常穿透打断。
     *
     * @throws Exception 造文件失败
     */
    @Test
    public void shouldReturnNullWhenFrameworkThrowsRuntimeException() throws Exception {
        File file = writeFile("result.xlsx", "x");
        Mockito.when(attachService.upload(ArgumentMatchers.any(InputStream.class),
                ArgumentMatchers.any(UploadInfo.class)))
                .thenThrow(new RuntimeException("未配置存储策略"));

        assertNull(store.persist(file, "result.xlsx", "P1", "u1"));
    }

    /**
     * 在临时目录写一个真实文件。
     *
     * @param name    文件名
     * @param content 内容
     * @return 文件
     * @throws IOException 写文件失败
     */
    private File writeFile(String name, String content) throws IOException {
        File file = folder.newFile(name);
        FileOutputStream out = new FileOutputStream(file);
        try {
            out.write(content.getBytes("UTF-8"));
        } finally {
            out.close();
        }
        return file;
    }
}
