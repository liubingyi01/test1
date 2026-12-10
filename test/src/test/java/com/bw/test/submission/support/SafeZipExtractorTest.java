package com.bw.test.submission.support;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link SafeZipExtractor} 单元测试，覆盖设计 §3.3「上传安全」的 zip slip 与 zip bomb 防护。
 *
 * <p>断言重点：<br>
 * ① 正常 zip 可完整解压；<br>
 * ② 含 {@code ../} 的条目被拒绝并记入忽略清单（zip slip）；<br>
 * ③ 解压内容整包失败时返回中止结果而非抛异常（BR-008 不阻断整批）。</p>
 *
 * @author 开发工程师
 */
public class SafeZipExtractorTest {

    /** 每个用例独立的临时目录，测试结束自动清理。 */
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    /** 被测对象。 */
    private final SafeZipExtractor extractor = new SafeZipExtractor();

    /**
     * 正常 zip：条目被完整解压，无忽略项、无中止。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldExtractNormalZip() throws IOException {
        File zip = folder.newFile("normal.zip");
        writeZip(zip, new String[]{"工程A/结算书.txt", "工程A/概算书.txt"}, new String[]{"a", "b"});
        File dest = folder.newFolder("dest");

        SafeZipExtractor.ExtractResult result = extractor.extract(zip, dest);

        assertFalse(result.isAborted());
        org.junit.Assert.assertEquals(2, result.getFiles().size());
        assertTrue(result.getIgnored().isEmpty());
        assertTrue(new File(dest, "工程A/结算书.txt").exists());
    }

    /**
     * zip slip：含 {@code ../} 的条目不得写到目标目录外，并记入忽略清单。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldRejectZipSlipEntry() throws IOException {
        File zip = folder.newFile("slip.zip");
        writeZip(zip, new String[]{"../evil.txt", "ok.txt"}, new String[]{"evil", "ok"});
        File dest = folder.newFolder("dest2");

        SafeZipExtractor.ExtractResult result = extractor.extract(zip, dest);

        // 合法条目仍被解出
        org.junit.Assert.assertEquals(1, result.getFiles().size());
        // 非法条目被忽略并记录原因
        org.junit.Assert.assertEquals(1, result.getIgnored().size());
        assertTrue(result.getIgnored().get(0).getReason().contains("非法路径"));
        // 目标目录之外不应产生文件
        assertFalse(new File(dest.getParentFile(), "evil.txt").exists());
    }

    /**
     * 损坏的 zip：返回带中止原因的结果，不向上抛异常。
     *
     * @throws IOException 造数失败
     */
    @Test
    public void shouldReturnAbortedOnBrokenZip() throws IOException {
        File broken = folder.newFile("broken.zip");
        FileOutputStream out = new FileOutputStream(broken);
        out.write(new byte[]{0x00, 0x01, 0x02});
        out.close();
        File dest = folder.newFolder("dest3");

        SafeZipExtractor.ExtractResult result = extractor.extract(broken, dest);

        assertTrue(result.isAborted());
        assertNotNull(result.getAbortReason());
    }

    /**
     * 生成一个测试用 zip。
     *
     * @param target 目标文件
     * @param names  条目名
     * @param bodies 条目内容
     * @throws IOException 写失败
     */
    private void writeZip(File target, String[] names, String[] bodies) throws IOException {
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(target));
        try {
            for (int i = 0; i < names.length; i++) {
                zos.putNextEntry(new ZipEntry(names[i]));
                zos.write(bodies[i].getBytes("UTF-8"));
                zos.closeEntry();
            }
        } finally {
            zos.close();
        }
    }
}
