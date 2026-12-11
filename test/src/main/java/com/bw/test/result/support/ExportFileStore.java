package com.bw.test.result.support;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 导出文件的临时落盘与命名支撑类（设计 06 §7.2 {@code exportBatch} 步骤 4）。
 *
 * <p><b>为什么先落临时文件再出流</b>：同步与异步两条路径共用同一份导出实现——
 * 导出器只写 {@link java.io.OutputStream}，同步路径把临时文件拷给 response、
 * 异步路径把临时文件交给框架附件表。若直接写 response，异步路径就得再造一套
 * 「写文件 + 落附件」的逻辑，两份实现必然漂移（也因此导出器不接
 * {@code HttpServletResponse}，见 {@link ResultExporter} 的说明）。</p>
 *
 * <p><b>目录选择</b>：优先配置项 {@code bwapp.sw.export.temp-dir}，未配置或不可用时
 * 退回系统临时目录（与 01 模块 {@code SwImportAppService} 的
 * {@code bwapp.sw.import.temp-dir:${java.io.tmpdir}} 同一套既有做法）。
 * 设计 §7.2 建议复用附件组件的 {@code bwapp.att.pathTemp}（本仓库
 * {@code bwdevopt/booway/test/application.yml:152} 已定义为
 * {@code /bwdata/upload/temp/}），未采用的理由是：该目录由附件组件自有清理策略管辖，
 * 导出落盘文件混进去会与上传临时件互相干扰；模块自有键便于单独改路径与单独清理，
 * 且本切片明确不改 {@code application.yml}（父单 LARI-9 约束）。运维按需配
 * {@code bwapp.sw.export.temp-dir} 即可，无需改代码。</p>
 *
 * <p><b>生命周期</b>：同步文件由调用方（Controller）在响应写完后
 * {@link #quietDelete(File)} 删除；异步文件交给附件表后同样删除。
 * 设计 §14 第 6 项已确认「首版不做定时清理任务」，进程崩溃残留由操作系统临时目录策略兜住。</p>
 *
 * @author 开发工程师
 */
@Component
public class ExportFileStore {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(ExportFileStore.class);

    /** 批量导出文件名前缀（需求源文档截图「评审差异分析.xlsx」）。 */
    public static final String BATCH_PREFIX = "评审差异分析表_";

    /** 单工程导出文件名后缀。 */
    public static final String ONE_SUFFIX = "_对比成果表_";

    /** 两表均无数据时追加到文件名的提示标记（设计 §7.2 exportOne 步骤 4「提示性文件名」）。 */
    public static final String EMPTY_MARK = "_无对比数据";

    /** xlsx 扩展名。 */
    public static final String XLSX_EXT = ".xlsx";

    /** 工程名称在文件名中的最大保留长度，防止超长名称撑破文件系统路径限制。 */
    private static final int MAX_NAME_LEN = 60;

    /** 文件名时间戳格式（设计 §5.2.3 / §5.2.5 的 {@code yyyyMMddHHmmss}）。 */
    private static final String TS_PATTERN = "yyyyMMddHHmmss";

    /**
     * 临时目录：优先 {@code bwapp.sw.export.temp-dir}，缺省退回系统临时目录。
     * 字段初值同时兜住「非 Spring 环境直接 new」的单测场景。
     */
    @Value("${bwapp.sw.export.temp-dir:${java.io.tmpdir}}")
    private String tempDir = System.getProperty("java.io.tmpdir");

    /**
     * 生成一个可用的临时导出文件（父目录已确保存在）。
     *
     * <p><b>作用</b>：为一次导出创建落盘位置，文件名由调用方给定（含中文与时间戳）。</p>
     *
     * <p><b>关键边界</b>：配置目录不存在且创建失败时退回系统临时目录；
     * 仍不可写则抛 {@link IOException}，由上层转「导出失败，请稍后重试」，
     * <b>不静默写到不可预期的位置</b>。</p>
     *
     * @param fileName 目标文件名（可含中文），非空
     * @return 可写的临时文件（父目录存在，文件可能尚未创建）
     * @throws IOException 任何目录都不可写时抛出
     */
    public File createTempFile(String fileName) throws IOException {
        File base = resolveBaseDir();
        File file = new File(base, fileName);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("导出临时目录创建失败：" + parent.getAbsolutePath());
        }
        return file;
    }

    /**
     * 当前时间戳串（同一批次内多次调用可能跨秒，故由调用方取一次复用）。
     *
     * @return {@code yyyyMMddHHmmss} 形态的时间戳
     */
    public static String timestamp() {
        return new SimpleDateFormat(TS_PATTERN).format(new Date());
    }

    /**
     * 批量导出文件名：{@code 评审差异分析表_{yyyyMMddHHmmss}.xlsx}（设计 §5.2.3）。
     *
     * @param timestamp 时间戳串，见 {@link #timestamp()}
     * @return 文件名
     */
    public static String batchFileName(String timestamp) {
        return BATCH_PREFIX + timestamp + XLSX_EXT;
    }

    /**
     * 单工程导出文件名：{@code {工程名称}_对比成果表_{yyyyMMddHHmmss}.xlsx}（设计 §5.2.5）。
     *
     * <p><b>空表标记</b>：两张表都无数据时追加 {@link #EMPTY_MARK}，
     * 前端据此提示「本工程无对比数据，已导出空表」——设计 §7.2 步骤 4 要求
     * 「响应头带提示性文件名」，文件名是唯一的同步载体（响应头无法携带额外业务字段）。</p>
     *
     * @param projectName  工程名称，可为 {@code null}（退化为「未命名工程」）
     * @param timestamp    时间戳串
     * @param emptyContent 两张表是否都无数据
     * @return 已清洗非法字符的文件名
     */
    public static String oneFileName(String projectName, String timestamp, boolean emptyContent) {
        String name = sanitize(projectName);
        if (name.isEmpty()) {
            name = "未命名工程";
        }
        return name + ONE_SUFFIX + timestamp + (emptyContent ? EMPTY_MARK : "") + XLSX_EXT;
    }

    /**
     * 判定文件名是否带空表标记。
     *
     * @param fileName 文件名，可为 {@code null}
     * @return 带标记返回 {@code true}
     */
    public static boolean isEmptyMarked(String fileName) {
        return fileName != null && fileName.contains(EMPTY_MARK);
    }

    /**
     * 清洗文件系统非法字符：Windows 下 {@code \ / : * ? " < > |} 与控制字符不可用，
     * 工程名称直接来自用户导入的文件名，必须清洗后再入文件名。
     *
     * @param raw 原始名称，可为 {@code null}
     * @return 清洗后的名称（可能为空串）
     */
    public static String sanitize(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_").trim();
        return cleaned.length() > MAX_NAME_LEN ? cleaned.substring(0, MAX_NAME_LEN) : cleaned;
    }

    /**
     * 静默删除临时文件：删除失败只记 WARN，不影响已成功的导出结果。
     *
     * @param file 待删文件，可为 {@code null}
     */
    public void quietDelete(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (!file.delete()) {
            LOG.warn("导出临时文件删除失败，将由系统临时目录策略回收：" + file.getAbsolutePath());
        }
    }

    /**
     * 解析可用的临时根目录：配置目录不可用（不存在且创建失败，或不是目录）时退回系统目录。
     *
     * @return 可用的根目录
     * @throws IOException 系统临时目录也不可用时抛出
     */
    private File resolveBaseDir() throws IOException {
        File base = new File(tempDir == null || tempDir.trim().isEmpty()
                ? System.getProperty("java.io.tmpdir") : tempDir.trim());
        if (base.isDirectory() && base.canWrite()) {
            return base;
        }
        if ((base.exists() || base.mkdirs()) && base.isDirectory() && base.canWrite()) {
            return base;
        }
        File fallback = new File(System.getProperty("java.io.tmpdir"));
        if (fallback.isDirectory() && fallback.canWrite()) {
            LOG.warn("导出临时目录不可写，退回系统临时目录：" + fallback.getAbsolutePath());
            return fallback;
        }
        throw new IOException("导出临时目录不可写：" + base.getAbsolutePath());
    }
}
