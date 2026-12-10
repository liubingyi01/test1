package com.bw.test.submission.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 安全 zip 解压器，负责 zip slip 与 zip bomb 防护（设计 §3.3「上传安全」）。
 *
 * <p><b>作用</b>：把上传的压缩包安全展开到临时目录，产出「相对路径 → 落盘文件」清单
 * 供 {@link ProjectAggregator} 聚合。三道防护：</p>
 * <ol>
 *   <li><b>zip slip</b>：每个 entry 的绝对路径 {@code normalize()} 后必须
 *       {@code startsWith(destRoot)}，否则丢弃该 entry 并记入忽略清单；</li>
 *   <li><b>zip bomb</b>：单包累计解压字节与 entry 声明大小均受
 *       {@link #maxUnzippedBytes} 限制，超限立即中止该压缩包；</li>
 *   <li><b>嵌套层级</b>：通过 {@link #maxNestedLevel} 限制递归展开深度，防递归攻击。</li>
 * </ol>
 *
 * <p><b>输入输出语义</b>：成功返回 {@link ExtractResult}（含解压文件清单与忽略清单）；
 * 触发防护上限时返回带 {@code aborted=true} 与原因的结果，<b>不抛异常</b>——
 * 按设计 BR-008，单个压缩包失败不应阻断整批导入。</p>
 *
 * <p><b>安全边界</b>：只处理扩展名为 {@code .zip} 的包；rar / 7z 因缺少纯 Java
 * 解压依赖，当前按「不支持嵌套解压」降级处理，由调用方记入未识别清单。</p>
 *
 * @author 开发工程师
 */
@Component
public class SafeZipExtractor {

    /** 单包累计解压体积上限（字节），默认 2GB，与需求「单次总量 ≤ 2GB」一致。 */
    @Value("${bwapp.sw.import.max-unzipped-bytes:2147483648}")
    private long maxUnzippedBytes = 2147483648L;

    /** 嵌套压缩包最大展开层级，超过即拒绝。 */
    @Value("${bwapp.sw.import.max-nested-level:5}")
    private int maxNestedLevel = 5;

    /**
     * 安全解压一个 zip 到目标目录。
     *
     * @param zipFile 待解压的 zip 文件，非空
     * @param destDir 解压目标根目录，非空且必须已存在
     * @return 解压结果，含成功文件清单、被忽略条目清单与中止原因
     */
    public ExtractResult extract(File zipFile, File destDir) {
        return extract(zipFile, destDir, 1);
    }

    /**
     * 递归解压实现，携带当前嵌套层级。
     *
     * @param zipFile 待解压的 zip 文件，非空
     * @param destDir 解压目标根目录，非空
     * @param level   当前嵌套层级，从 1 开始
     * @return 解压结果
     */
    private ExtractResult extract(File zipFile, File destDir, int level) {
        ExtractResult result = new ExtractResult();

        // 嵌套层级防护：超过上限直接拒绝该压缩包
        if (level > maxNestedLevel) {
            result.setAborted(true);
            result.setAbortReason("嵌套层数过深（超过 " + maxNestedLevel + " 层），已忽略");
            return result;
        }

        ZipFile zip = null;
        try {
            zip = openZip(zipFile);
            String destCanonical = destDir.getCanonicalPath() + File.separator;
            long totalUnzipped = 0L;

            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();

                if (entry.isDirectory()) {
                    continue;
                }

                // zip slip 防护：解压后的规范路径必须位于目标目录内
                File outFile = new File(destDir, entry.getName());
                String outCanonical = outFile.getCanonicalPath();
                if (!outCanonical.startsWith(destCanonical)) {
                    result.addIgnored(entry.getName(), "存在非法路径，已忽略");
                    continue;
                }

                // zip bomb 防护（一）：entry 声明的原始大小已超上限
                if (entry.getSize() > 0 && totalUnzipped + entry.getSize() > maxUnzippedBytes) {
                    result.setAborted(true);
                    result.setAbortReason("解压后超过 " + maxUnzippedBytes + " 字节上限，已中止");
                    return result;
                }

                long written = writeEntry(zip, entry, outFile, maxUnzippedBytes - totalUnzipped);
                if (written < 0) {
                    // zip bomb 防护（二）：实际写出字节累计超限
                    result.setAborted(true);
                    result.setAbortReason("解压后超过 " + maxUnzippedBytes + " 字节上限，已中止");
                    return result;
                }
                totalUnzipped += written;

                // 嵌套压缩包：递归展开，条目本身不计入文件清单
                if (isNestedZip(entry.getName())) {
                    ExtractResult nested = extract(outFile, destDir, level + 1);
                    result.getFiles().addAll(nested.getFiles());
                    result.getIgnored().addAll(nested.getIgnored());
                    if (nested.isAborted()) {
                        result.setAborted(true);
                        result.setAbortReason(nested.getAbortReason());
                        return result;
                    }
                    continue;
                }

                result.addFile(entry.getName(), outFile, entry.getSize() >= 0 ? entry.getSize() : written);

                // 中文文件名可能以 GBK 编码，统一在写入后按原始字节修正名称
                if (needsGbkRecode(entry.getName(), outFile)) {
                    result.addIgnored(entry.getName(), "文件名编码未知，已按原始字节保留");
                }
            }
            return result;

        } catch (IOException e) {
            // 解压失败按「该包忽略」处理，不阻断整批（BR-008）
            result.setAborted(true);
            result.setAbortReason("压缩包解压失败：" + e.getMessage());
            return result;
        } finally {
            closeQuietly(zip);
        }
    }

    /**
     * 打开 zip；UTF-8 解码失败时退回 GBK 重试，兼容中文文件名（设计 §12.2 第 5 项）。
     *
     * @param zipFile zip 文件，非空
     * @return 已打开的 {@link ZipFile}
     * @throws IOException 打开失败
     */
    private ZipFile openZip(File zipFile) throws IOException {
        try {
            return new ZipFile(zipFile, Charset.forName("UTF-8"));
        } catch (IOException utf8Error) {
            return new ZipFile(zipFile, Charset.forName("GBK"));
        }
    }

    /**
     * 写出单个 entry，并限制可写字节数，防解压炸弹。
     *
     * @param zip   已打开的 zip
     * @param entry 当前条目
     * @param out   目标文件
     * @param limit 本次允许写出的最大字节数
     * @return 实际写出字节数；超出 limit 返回 {@code -1}
     * @throws IOException 读写失败
     */
    private long writeEntry(ZipFile zip, ZipEntry entry, File out, long limit) throws IOException {
        File parent = out.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("无法创建目录：" + parent.getAbsolutePath());
        }

        InputStream in = null;
        OutputStream os = null;
        try {
            in = zip.getInputStream(entry);
            os = new FileOutputStream(out);
            byte[] buffer = new byte[8192];
            long total = 0L;
            int len;
            while ((len = in.read(buffer)) != -1) {
                total += len;
                if (total > limit) {
                    return -1L;
                }
                os.write(buffer, 0, len);
            }
            os.flush();
            return total;
        } finally {
            closeQuietly(in);
            closeQuietly(os);
        }
    }

    /**
     * 判断条目是否为嵌套压缩包（仅处理 zip）。
     *
     * @param name 条目相对路径
     * @return {@code true} 表示需要递归展开
     */
    private boolean isNestedZip(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".zip");
    }

    /**
     * 判断文件名是否需要 GBK 兜底编码修正。
     *
     * <p>当前实现仅做占位返回：UTF-8 解码已成功的条目不做二次改写，
     * 避免破坏正常中文名；真正乱码时由 {@link #openZip} 的 GBK 分支处理。</p>
     *
     * @param entryName 条目名
     * @param outFile   已落盘文件
     * @return 固定 {@code false}
     */
    private boolean needsGbkRecode(String entryName, File outFile) {
        return false;
    }

    /**
     * 静默关闭资源，避免解压失败路径上抛出二次异常。
     *
     * @param closeable 待关闭资源，可为 {@code null}
     */
    private void closeQuietly(java.io.Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException ignored) {
                // 关闭失败不影响主流程
            }
        }
    }

    /**
     * 解压结果：成功清单 + 忽略清单 + 中止标记。
     *
     * @author 开发工程师
     */
    public static class ExtractResult {

        /** 成功解压出的文件清单。 */
        private final List<ExtractedFile> files = new ArrayList<ExtractedFile>();

        /** 被忽略或被（部分）排除的条目及原因。 */
        private final List<IgnoredEntry> ignored = new ArrayList<IgnoredEntry>();

        /** 是否因防护上限中止。 */
        private boolean aborted;

        /** 中止原因，{@code aborted=false} 时为空。 */
        private String abortReason;

        void addFile(String relativePath, File file, long size) {
            files.add(new ExtractedFile(relativePath, file, size));
        }

        void addIgnored(String name, String reason) {
            ignored.add(new IgnoredEntry(name, reason));
        }

        public List<ExtractedFile> getFiles() {
            return files;
        }

        public List<IgnoredEntry> getIgnored() {
            return ignored;
        }

        public boolean isAborted() {
            return aborted;
        }

        void setAborted(boolean aborted) {
            this.aborted = aborted;
        }

        public String getAbortReason() {
            return abortReason;
        }

        void setAbortReason(String abortReason) {
            this.abortReason = abortReason;
        }
    }

    /**
     * 解压出的单个文件。
     *
     * @author 开发工程师
     */
    public static class ExtractedFile {

        /** 压缩包内的相对路径。 */
        private final String relativePath;

        /** 落盘的物理文件。 */
        private final File file;

        /** 文件大小（字节）。 */
        private final long size;

        ExtractedFile(String relativePath, File file, long size) {
            this.relativePath = relativePath;
            this.file = file;
            this.size = size;
        }

        public String getRelativePath() {
            return relativePath;
        }

        public File getFile() {
            return file;
        }

        public long getSize() {
            return size;
        }
    }

    /**
     * 被忽略的条目。
     *
     * @author 开发工程师
     */
    public static class IgnoredEntry {

        /** 条目名。 */
        private final String name;

        /** 忽略原因（会写入未识别清单）。 */
        private final String reason;

        IgnoredEntry(String name, String reason) {
            this.name = name;
            this.reason = reason;
        }

        public String getName() {
            return name;
        }

        public String getReason() {
            return reason;
        }
    }
}
