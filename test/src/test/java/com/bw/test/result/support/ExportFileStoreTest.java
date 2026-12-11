package com.bw.test.result.support;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * {@link ExportFileStore} 单元测试，覆盖设计 06 §7.2「导出先落临时文件再出流」的
 * 落盘与文件命名口径。
 *
 * <p><b>覆盖点</b>：时间戳 14 位数字（{@code yyyyMMddHHmmss}，设计 §5.2.3 / §5.2.5 的文件名契约）；
 * 批量文件名「评审差异分析表_{ts}.xlsx」；单工程文件名「{工程名}_对比成果表_{ts}[_无对比数据].xlsx」
 * 及空表标记的写入与识别往返；工程名非法字符清洗（Windows 保留字符、控制字符、超长截断 60 字符、
 * null / 空白退化为「未命名工程」）；临时目录可用时在配置目录下建文件并补齐缺失父目录，
 * 配置目录不可用（指向普通文件 / 未配置）时退回系统临时目录而不是写到不可预期的位置；
 * {@code quietDelete} 对 null、不存在文件与真实文件的三种表现。</p>
 *
 * <p><b>测试替身策略</b>：不打桩——用 {@link TemporaryFolder} 提供真实文件系统目录，
 * 通过 {@link ReflectionTestUtils} 注入私有 {@code @Value} 字段 {@code tempDir}，
 * 从而在不启动 Spring 上下文的前提下覆盖目录选择的三条分支。</p>
 *
 * @author 开发工程师
 */
public class ExportFileStoreTest {

    /** 每个用例独立的临时目录，作为注入用的 {@code tempDir}。 */
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    /** 被测对象，{@code tempDir} 在每个用例前注入到本用例的临时目录。 */
    private ExportFileStore store;

    /** 系统临时目录绝对路径，用于断言「退回系统目录」分支。 */
    private String systemTmpDir;

    /**
     * 注入配置目录，等价于生产上配置 {@code bwapp.sw.export.temp-dir}。
     */
    @Before
    public void setUp() {
        store = new ExportFileStore();
        systemTmpDir = new File(System.getProperty("java.io.tmpdir")).getAbsolutePath();
        ReflectionTestUtils.setField(store, "tempDir", folder.getRoot().getAbsolutePath());
    }

    /**
     * 时间戳必须是 14 位纯数字（{@code yyyyMMddHHmmss}）：文件名与前端展示都依赖该定长形态。
     */
    @Test
    public void shouldFormatTimestampAsFourteenDigits() {
        String ts = ExportFileStore.timestamp();

        assertNotNull(ts);
        assertTrue("时间戳应为 14 位数字，实际=" + ts, ts.matches("^\\d{14}$"));
    }

    /**
     * 批量导出文件名符合设计 §5.2.3：前缀「评审差异分析表_」+ 时间戳 + {@code .xlsx}。
     */
    @Test
    public void shouldBuildBatchFileNameWithPrefixAndExtension() {
        String name = ExportFileStore.batchFileName("20240501123045");

        assertEquals(ExportFileStore.BATCH_PREFIX + "20240501123045" + ExportFileStore.XLSX_EXT, name);
        assertTrue(name.startsWith("评审差异分析表_"));
        assertTrue(name.endsWith(".xlsx"));
        assertFalse("批量文件名不带空表标记", ExportFileStore.isEmptyMarked(name));
    }

    /**
     * 单工程文件名含「_对比成果表_」，有数据时<b>不</b>带「_无对比数据」（UC-003 下载名口径）。
     */
    @Test
    public void shouldBuildOneFileNameWithoutEmptyMarkWhenHasData() {
        String name = ExportFileStore.oneFileName("XX工程", "20240501123045", false);

        assertEquals("XX工程_对比成果表_20240501123045.xlsx", name);
        assertTrue(name.contains("_对比成果表_"));
        assertFalse(name.contains(ExportFileStore.EMPTY_MARK));
        assertFalse(ExportFileStore.isEmptyMarked(name));
    }

    /**
     * 两表都无数据时文件名追加「_无对比数据」，且能被 {@code isEmptyMarked} 识别回来——
     * 这是设计 §7.2 步骤 4「响应头带提示性文件名」的唯一载体，往返必须一致。
     */
    @Test
    public void shouldRoundTripEmptyMarkThroughFileName() {
        String name = ExportFileStore.oneFileName("XX工程", "20240501123045", true);

        assertTrue(name.contains("_对比成果表_"));
        assertTrue(name.contains("_无对比数据"));
        assertEquals("XX工程_对比成果表_20240501123045_无对比数据.xlsx", name);
        assertTrue(ExportFileStore.isEmptyMarked(name));
    }

    /**
     * 工程名为 null 或全空白时退化为「未命名工程」，避免文件名以分隔符开头造成前端下载名异常。
     */
    @Test
    public void shouldFallbackToUnnamedProjectName() {
        assertEquals("未命名工程_对比成果表_20240501123045.xlsx",
                ExportFileStore.oneFileName(null, "20240501123045", false));
        assertEquals("未命名工程_对比成果表_20240501123045.xlsx",
                ExportFileStore.oneFileName("   ", "20240501123045", false));
    }

    /**
     * 清洗 Windows 文件系统保留字符与路径分隔符：工程名来自用户上传的压缩包目录名，
     * 直接入文件名会造成非法文件名甚至相对路径穿越。
     */
    @Test
    public void shouldSanitizeIllegalFileSystemChars() {
        assertEquals("a_b_c_d_e_f_g_h_i_j", ExportFileStore.sanitize("a/b\\c:d*e?f\"g<h>i|j"));
        assertEquals(".._.._windows_win.ini", ExportFileStore.sanitize("..\\..\\windows\\win.ini"));
        assertEquals("a__b_c", ExportFileStore.sanitize("a\r\nb\tc"));
    }

    /**
     * null 与空白名称清洗后为空串（调用方 {@code oneFileName} 据此退化为「未命名工程」），
     * 正常名称只去首尾空白、内容原样保留（中文不参与替换）。
     */
    @Test
    public void shouldSanitizeNullBlankAndNormalNames() {
        assertEquals("", ExportFileStore.sanitize(null));
        assertEquals("", ExportFileStore.sanitize("   "));
        assertEquals("110kV某某变电站工程", ExportFileStore.sanitize(" 110kV某某变电站工程 "));
    }

    /**
     * 超长工程名截断到 60 字符（文件系统路径长度上限保护），不抛异常也不保留超长尾巴。
     */
    @Test
    public void shouldTruncateOverlongProjectName() {
        StringBuilder longName = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            longName.append('甲');
        }

        String cleaned = ExportFileStore.sanitize(longName.toString());

        assertEquals(60, cleaned.length());
        assertTrue(ExportFileStore.oneFileName(longName.toString(), "20240501123045", false)
                .startsWith(cleaned + ExportFileStore.ONE_SUFFIX));
    }

    /**
     * 在配置目录下创建导出文件：父目录就是配置的临时目录（同步与异步两条路径共用该落盘位置）。
     *
     * @throws IOException 造数或落盘失败
     */
    @Test
    public void shouldCreateFileUnderConfiguredTempDir() throws IOException {
        File created = store.createTempFile(ExportFileStore.batchFileName(ExportFileStore.timestamp()));

        assertNotNull(created);
        assertEquals(folder.getRoot().getAbsolutePath(), created.getParentFile().getAbsolutePath());
        assertTrue(created.getParentFile().isDirectory());
        assertTrue(created.getName().startsWith(ExportFileStore.BATCH_PREFIX));
    }

    /**
     * 文件名带子目录时补齐缺失父目录（附件名带层级或配置目录被清理后仍能落盘）。
     *
     * @throws IOException 落盘失败
     */
    @Test
    public void shouldCreateMissingParentDirectory() throws IOException {
        File created = store.createTempFile("sub1/sub2/out.xlsx");

        assertTrue(created.getParentFile().isDirectory());
        assertEquals("out.xlsx", created.getName());
    }

    /**
     * 配置目录不存在时应自行创建并使用它，而不是静默退回系统目录（否则运维无法定位导出文件）。
     *
     * @throws IOException 落盘失败
     */
    @Test
    public void shouldCreateConfiguredDirWhenAbsent() throws IOException {
        File configured = new File(folder.getRoot(), "not-created-yet");
        ReflectionTestUtils.setField(store, "tempDir", configured.getAbsolutePath());

        File created = store.createTempFile("x.xlsx");

        assertTrue(configured.isDirectory());
        assertEquals(configured.getAbsolutePath(), created.getParentFile().getAbsolutePath());
    }

    /**
     * 配置项为空串（未配置）时退回系统临时目录，保证非 Spring 环境与配置缺失时仍可导出。
     *
     * @throws IOException 落盘失败
     */
    @Test
    public void shouldFallBackToSystemTempWhenTempDirBlank() throws IOException {
        ReflectionTestUtils.setField(store, "tempDir", "   ");

        File created = store.createTempFile("x.xlsx");

        assertTrue(created.getAbsolutePath().startsWith(systemTmpDir));
    }

    /**
     * 配置目录不可用（路径被同名普通文件占用、无法创建为目录）时退回系统临时目录，
     * <b>不</b>抛异常也不写到不可预期的相对路径。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldFallBackToSystemTempWhenConfiguredPathIsFile() throws IOException {
        File blocking = folder.newFile("blocking.txt");
        ReflectionTestUtils.setField(store, "tempDir", blocking.getAbsolutePath());

        File created = store.createTempFile("x.xlsx");

        assertTrue(created.getAbsolutePath().startsWith(systemTmpDir));
    }

    /**
     * 删除真实存在的临时文件后 {@code exists()} 为 false（同步路径写完响应、异步路径落附件后都要清）。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldDeleteExistingTempFile() throws IOException {
        File file = folder.newFile("导出.xlsx");
        writeSomeBytes(file);
        assertTrue(file.exists());

        store.quietDelete(file);

        assertFalse(file.exists());
    }

    /**
     * null 与「文件已不存在」都不抛异常：清理是尽力而为，不能把已成功的导出改成失败。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldQuietDeleteTolerateNullAndMissingFile() throws IOException {
        store.quietDelete(null);

        File gone = folder.newFile("gone.xlsx");
        assertTrue(gone.delete());
        store.quietDelete(gone);

        assertFalse(gone.exists());
    }

    /**
     * 配置目录指向<b>不可创建</b>的路径（父位置是普通文件）时，
     * {@code createTempFile} 仍会走系统目录兜底而不是抛 {@link IOException}。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldNotThrowWhenNestedConfiguredDirImpossible() throws IOException {
        File blocking = folder.newFile("block-dir-parent.txt");
        ReflectionTestUtils.setField(store, "tempDir", new File(blocking, "deep/export").getAbsolutePath());

        try {
            File created = store.createTempFile("x.xlsx");
            assertTrue(created.getAbsolutePath().startsWith(systemTmpDir));
        } catch (IOException e) {
            fail("系统临时目录可用时不应抛异常：" + e.getMessage());
        }
    }

    /**
     * 往文件写入少量字节，模拟导出器已写出的成果文件。
     *
     * @param file 目标文件
     * @throws IOException 写入失败
     */
    private void writeSomeBytes(File file) throws IOException {
        RandomAccessFile raf = new RandomAccessFile(file, "rw");
        try {
            raf.write(new byte[]{1, 2, 3});
        } finally {
            raf.close();
        }
    }
}
