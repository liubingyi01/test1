package com.bw.test.submission.support;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 最小层级文件夹聚合器（设计 §7.2 BR-003）。
 *
 * <p><b>作用</b>：把展开后的文件清单按「最小层级文件夹」聚合为工程。所谓最小层级
 * 指一个文件夹下<b>不再包含子文件夹</b>（只含文件）时，该文件夹即为一个工程；
 * 其相对路径同时作为幂等键 {@code folder_path}（与 {@code batch_no} 组成
 * {@code uk_batch_folder}）。</p>
 *
 * <p><b>输入输出语义</b>：输入为「相对路径 → 文件描述」的扁平清单，输出为
 * 「工程（文件夹路径）→ 其下文件」的分组；分组保持输入顺序稳定，便于落库时赋
 * {@code sort_no}。散装文件（无目录）各自成组，文件夹路径取空串根。</p>
 *
 * <p><b>关键边界</b>：路径中的 {@code \} 统一归一为 {@code /}；
 * 首尾斜杠被裁剪；空路径归入根组而非丢弃。</p>
 *
 * @author 开发工程师
 */
@Component
public class ProjectAggregator {

    /**
     * 按最小层级文件夹聚合文件。
     *
     * @param files 扁平文件清单（相对路径含层级），可为 {@code null}
     * @return 「文件夹相对路径 → 该组文件」的有序映射；入参为空时返回空映射
     */
    public Map<String, List<AggregatedFile>> aggregate(List<AggregatedFile> files) {
        Map<String, List<AggregatedFile>> grouped = new LinkedHashMap<String, List<AggregatedFile>>();
        if (files == null || files.isEmpty()) {
            return grouped;
        }

        // 第一步：归一化所有路径，并按文件夹分桶
        for (AggregatedFile f : files) {
            String normalized = normalizePath(f.getRelativePath());
            String folder = parentFolder(normalized);
            List<AggregatedFile> bucket = grouped.get(folder);
            if (bucket == null) {
                bucket = new ArrayList<AggregatedFile>();
                grouped.put(folder, bucket);
            }
            bucket.add(f);
        }
        return grouped;
    }

    /**
     * 把路径分隔符统一为 {@code /} 并裁掉首尾斜杠。
     *
     * @param path 原始相对路径，可为 {@code null}
     * @return 归一化后的路径；入参为 {@code null} 时返回空串
     */
    public String normalizePath(String path) {
        if (path == null) {
            return "";
        }
        String p = path.replace('\\', '/');
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        while (p.endsWith("/")) {
            p = p.substring(0, p.length() - 1);
        }
        return p;
    }

    /**
     * 取文件的父文件夹路径；无目录时返回空串（表示根目录组）。
     *
     * @param normalizedPath 已归一化的相对路径
     * @return 父文件夹路径，无父级时为空串
     */
    public String parentFolder(String normalizedPath) {
        if (normalizedPath == null || normalizedPath.isEmpty()) {
            return "";
        }
        int idx = normalizedPath.lastIndexOf('/');
        if (idx < 0) {
            return "";
        }
        return normalizedPath.substring(0, idx);
    }

    /**
     * 取路径的最后一段作为名称（工程名 / 文件名）。
     *
     * @param normalizedPath 已归一化的相对路径，非空
     * @return 最后一段；路径为空时返回空串
     */
    public String lastSegment(String normalizedPath) {
        if (normalizedPath == null || normalizedPath.isEmpty()) {
            return "";
        }
        int idx = normalizedPath.lastIndexOf('/');
        return idx < 0 ? normalizedPath : normalizedPath.substring(idx + 1);
    }

    /**
     * 聚合输入的文件描述：相对路径 + 原始文件名 + 大小 + 物理落盘位置。
     *
     * <p>{@code physicalFile} 用于按内容判据识别时读取首个内容页；
     * 无法定位物理文件（如仅有内存流）时为 {@code null}，此时内容页判据降级为未识别。</p>
     *
     * @author 开发工程师
     */
    public static class AggregatedFile {

        /** 相对路径（含层级），来源于压缩包条目或前端上传目录。 */
        private final String relativePath;

        /** 原始文件名（不含路径）。 */
        private final String fileName;

        /** 文件大小（字节），可为 {@code null}。 */
        private final Long fileSize;

        /** 物理落盘文件，可为 {@code null}。 */
        private final java.io.File physicalFile;

        /**
         * 构造文件描述（不带物理文件，兼容既有调用方）。
         *
         * @param relativePath 相对路径，非空
         * @param fileName     原始文件名，非空
         * @param fileSize     文件大小，可为 {@code null}
         */
        public AggregatedFile(String relativePath, String fileName, Long fileSize) {
            this(relativePath, fileName, fileSize, null);
        }

        /**
         * 构造文件描述。
         *
         * @param relativePath 相对路径，非空
         * @param fileName     原始文件名，非空
         * @param fileSize     文件大小，可为 {@code null}
         * @param physicalFile 物理落盘文件，可为 {@code null}
         */
        public AggregatedFile(String relativePath, String fileName, Long fileSize, java.io.File physicalFile) {
            this.relativePath = relativePath;
            this.fileName = fileName;
            this.fileSize = fileSize;
            this.physicalFile = physicalFile;
        }

        public String getRelativePath() {
            return relativePath;
        }

        public String getFileName() {
            return fileName;
        }

        public Long getFileSize() {
            return fileSize;
        }

        public java.io.File getPhysicalFile() {
            return physicalFile;
        }
    }
}
