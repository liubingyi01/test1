package com.bw.test.submission.support;

import java.util.Map;

/**
 * 送审文件类型识别器扩展点（设计 §3.3「已预留的扩展点」）。
 *
 * <p><b>作用</b>：把「文件 → 送审文件类型（字典 {@code SW_FILE_TYPE}）」这一步抽象成接口，
 * 便于后续接入 BT1 专用解析等新判据时新增实现，而不改动调用方
 * {@code SwImportAppService} 的识别编排。</p>
 *
 * <p><b>实现约定</b>：{@link #recognize} 未命中时返回 {@code null}，由调用链继续尝试
 * 下一个实现；命中时返回 {@link Result}，其中 {@code typeSource} 标识本实现的判据来源
 * （NAME / CONTENT），供 {@code t_sw_project_file.file_type_source} 留痕。</p>
 *
 * @author 开发工程师
 */
public interface FileTypeRecognizer {

    /**
     * 识别入口：根据文件名与（可选的）内容页标题判断送审文件类型。
     *
     * @param fileName     原始文件名（不含路径），非空
     * @param contentTitle 文件首个内容页的标题文本，可为 {@code null}（如压缩包、未知格式）
     * @return 识别结果；未命中返回 {@code null}
     */
    Result recognize(String fileName, String contentTitle);

    /**
     * 本识别器对应的判据来源标识，写入 {@code file_type_source}。
     *
     * @return NAME（按文件名）/ CONTENT（按首个内容页）
     */
    String getTypeSource();

    /**
     * 识别结果值对象：类型编码 + 多类型命中备注。
     *
     * <p>{@code multiTypeHit} 非空表示同一文件同时命中多种类型，仅取优先级最高的一种，
     * 其余记入备注供人工核对（设计 §7.2 BR-001 第 3 段）。</p>
     *
     * @author 开发工程师
     */
    class Result {

        /** 识别出的类型编码，字典 {@code SW_FILE_TYPE} 的 code_value。 */
        private final String fileType;

        /** 多类型命中备注，如「另命中：概算」；未命中其它类型时为 {@code null}。 */
        private final String multiTypeHit;

        /**
         * 构造识别结果。
         *
         * @param fileType     类型编码，非空
         * @param multiTypeHit 多类型命中备注，可为 {@code null}
         */
        public Result(String fileType, Map<String, String> multiTypeHit) {
            this.fileType = fileType;
            this.multiTypeHit = buildHitText(multiTypeHit);
        }

        /**
         * 把多命中映射拼成逗号分隔的中文备注串，便于人工阅读。
         *
         * @param hits 其他命中的「类型编码 → 中文名」映射，可为 {@code null} 或空
         * @return 备注串；无其他命中时返回 {@code null}
         */
        private static String buildHitText(Map<String, String> hits) {
            if (hits == null || hits.isEmpty()) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> entry : hits.entrySet()) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(entry.getValue());
            }
            return sb.toString();
        }

        public String getFileType() {
            return fileType;
        }

        public String getMultiTypeHit() {
            return multiTypeHit;
        }
    }
}
