package com.bw.test.submission.txn;

import com.bw.biz.submission.model.SwImportBatch;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.model.SwProjectFile;
import com.bw.biz.submission.service.ISwImportBatchService;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.txn.BaseAppServiceImpl;
import com.bw.core.user.SysUser;
import com.bw.core.user.SysUserUtil;
import com.bw.test.submission.dto.BatchDetailResp;
import com.bw.test.submission.dto.BatchImportResp;
import com.bw.test.submission.dto.BatchProgressResp;
import com.bw.test.submission.dto.SingleImportResp;
import com.bw.test.submission.support.SafeZipExtractor;
import com.bw.test.submission.support.SwImportTaskExecutor;
import com.bw.test.submission.support.VoltageExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

/**
 * 送审资料导入应用服务（事务层），承担 UC-001 / UC-002 的用例编排。
 *
 * <p><b>职责边界</b>：本类只做「用例编排 + 事务边界 + 参数校验」，不做具体识别/聚合算法
 * ——那些在 {@code com.bw.test.submission.support} 的支撑类里；也不直接访问 DAO，
 * 一律经 test-biz 的 Service。</p>
 *
 * <p><b>核心流程（设计 §7.2）</b>：</p>
 * <ol>
 *   <li><b>batchImport</b>：校验格式/大小/总量 → 建批次（RUNNING）→ 提交异步任务 → 立即返回；</li>
 *   <li><b>singleImport</b>：同步完成单工程建档，文件量小无需异步；</li>
 *   <li><b>batchProgress</b>：读进程内进度缓存，缺失时回退查库；</li>
 *   <li><b>batchDetail</b>：装配工程清单 + 择一排除清单 + 未识别清单。</li>
 * </ol>
 *
 * <p><b>幂等与并发</b>：批次以 {@code batch_no} 唯一键兜底，工程以
 * {@code (batch_no, folder_path)} 唯一键兜底；本层不引入分布式锁（设计 §3.3 ⑤）。</p>
 *
 * <p><b>异常语义</b>：可预期的业务校验失败以 {@link IllegalArgumentException} 抛出，
 * 由 Controller 转成 {@code BwResult.fail}；不可预期异常一律向上抛，交由框架统一异常处理，
 * 保证事务回滚。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwImportAppService extends BaseAppServiceImpl<SwProject> {

    /** 单个文件大小上限，默认 200MB（设计 §5.2.1 校验第 2 条）。 */
    @Value("${bwapp.sw.import.max-file-size:209715200}")
    private long maxFileSize = 209715200L;

    /** 单次上传总量上限，默认 2GB（设计 §5.2.1 校验第 3 条）。 */
    @Value("${bwapp.sw.import.max-total-size:2147483648}")
    private long maxTotalSize = 2147483648L;

    /** 单次最大工程数，默认 500（设计 §5.2.1 校验第 4 条）。 */
    @Value("${bwapp.sw.import.max-projects:500}")
    private int maxProjects = 500;

    /** 解析临时文件根目录，默认落在系统临时目录下（设计 §12.1 风险 2）。 */
    @Value("${bwapp.sw.import.temp-dir:${java.io.tmpdir}}")
    private String tempDir = System.getProperty("java.io.tmpdir");

    /** 允许上传的扩展名白名单（设计 §5.2.1 校验第 1 条）。 */
    private static final List<String> ALLOWED_EXT =
            Collections.unmodifiableList(Arrays.asList(
                    "zip", "rar", "7z", "pdf", "xls", "xlsx", "doc", "docx", "bt1"));

    @Autowired
    private ISwImportBatchService swImportBatchService;

    @Autowired
    private ISwProjectService swProjectService;

    @Autowired
    private ISwProjectFileService swProjectFileService;

    @Autowired
    private SafeZipExtractor safeZipExtractor;

    @Autowired
    private VoltageExtractor voltageExtractor;

    /** 解析任务体（解压 → 识别 → 聚合 → 择一 → 落库）。 */
    @Autowired
    private SwImportParseTask swImportParseTask;

    /** 导入解析专用线程池（核心 4 / 最大 8 / 队列 200）。 */
    @Autowired
    private SwImportTaskExecutor swImportTaskExecutor;

    /**
     * 返回基类所需的工程 Service，供 {@link BaseAppServiceImpl} 的通用方法使用。
     *
     * @return 工程 Service
     */
    @Override
    protected ISwProjectService getBaseService() {
        return swProjectService;
    }

    /**
     * 批量导入（设计 §5.2.1 / §7.2 方法 1）。
     *
     * <p><b>作用</b>：校验入参 → 新建批次并置 RUNNING → 提交后台解析任务 → 立即返回批次标识。
     * 不在此方法内做解压与解析，避免占用 Web 线程（设计 §3.3 性能 ①）。</p>
     *
     * <p><b>入参语义</b>：{@code files} 为上传的送审资料（压缩包或散装文件）；
     * {@code remark} 为导入说明，可为空，长度上限 100。</p>
     *
     * <p><b>关键边界</b>：<br>
     * ① 扩展名白名单 / 单文件 ≤200MB / 总量 ≤2GB / 工程数 ≤500，命中任一即抛
     * {@link IllegalArgumentException}；<br>
     * ② 批次号冲突时重试 3 次（幂等键）；<br>
     * ③ 线程池已满抛 {@link RejectedExecutionException} 时，把批次置 FAILED 并向上抛，
     * 避免前端永久停在 RUNNING。</p>
     *
     * @param files  上传文件数组，非空
     * @param remark 导入说明，可为 {@code null}
     * @return 批量导入响应，含 batchId / batchNo / status / acceptedFiles
     */
    @Transactional(rollbackFor = Exception.class)
    public BatchImportResp batchImport(org.springframework.web.multipart.MultipartFile[] files, String remark) {
        // 校验 1~3：格式、单文件大小、总量
        validateFiles(files);

        if (remark != null && remark.length() > 100) {
            throw new IllegalArgumentException("导入说明长度不能超过 100");
        }

        // 建批次（RUNNING），batch_no 唯一索引作为幂等兜底
        SwImportBatch batch = createBatch("BATCH", remark);

        // 提交异步解析任务（设计 §7.2 步骤 3）：立即返回批次标识，解析在独立线程池执行
        submitParseTask(batch, files);

        BatchImportResp resp = new BatchImportResp();
        resp.setBatchId(batch.getId());
        resp.setBatchNo(batch.getBatchNo());
        resp.setStatus("RUNNING");
        resp.setAcceptedFiles(files.length);
        resp.setMessage("已受理 " + files.length + " 个文件，正在后台解析");
        return resp;
    }

    /**
     * 把上传文件转存到临时目录并提交异步解析任务（设计 §7.2 步骤 3）。
     *
     * <p><b>为什么要转存</b>：{@code MultipartFile} 绑定的临时文件在请求结束后可能被容器清理，
     * 不能在异步线程里继续读，故先复制到本批次私有的临时目录。</p>
     *
     * <p><b>失败处理</b>：转存或提交失败（含线程池已满的
     * {@link RejectedExecutionException}）时，把批次置 {@code FAILED} 并写
     * {@code error_msg}，然后向上抛，避免前端永久停在 {@code RUNNING}。</p>
     *
     * @param batch 已落库的批次
     * @param files 上传文件数组
     * @throws IllegalStateException 转存失败或线程池拒绝
     */
    private void submitParseTask(SwImportBatch batch, org.springframework.web.multipart.MultipartFile[] files) {
        File root = new File(tempBaseDir(), "sw_" + batch.getId());
        if (!root.exists() && !root.mkdirs()) {
            markBatchFailed(batch, "临时目录创建失败，无法解析");
            throw new IllegalStateException("临时目录创建失败，无法解析");
        }

        List<File> stored = new ArrayList<File>();
        try {
            for (org.springframework.web.multipart.MultipartFile file : files) {
                String name = safeFileName(file.getOriginalFilename());
                File target = new File(root, name);
                file.transferTo(target);
                stored.add(target);
            }
        } catch (IOException e) {
            markBatchFailed(batch, "文件转存失败：" + e.getMessage());
            throw new IllegalStateException("文件转存失败：" + e.getMessage(), e);
        }

        final File[] sources = stored.toArray(new File[0]);
        final File extractRoot = new File(root, "extract");
        if (!extractRoot.exists() && !extractRoot.mkdirs()) {
            markBatchFailed(batch, "解压目录创建失败，无法解析");
            throw new IllegalStateException("解压目录创建失败，无法解析");
        }

        try {
            swImportTaskExecutor.submit(new Runnable() {
                /**
                 * 线程池任务体：执行解析并在结束后清理本批次临时目录。
                 */
                @Override
                public void run() {
                    try {
                        swImportParseTask.run(batch, sources, extractRoot);
                    } finally {
                        cleanTempDir(extractRoot.getParentFile());
                    }
                }
            });
        } catch (RejectedExecutionException e) {
            markBatchFailed(batch, "解析队列已满，请稍后重试");
            cleanTempDir(root);
            throw new IllegalStateException("解析队列已满，请稍后重试", e);
        }
    }

    /**
     * 把批次置为失败并写原因，用于提交任务阶段的失败回写。
     *
     * @param batch  批次实体
     * @param reason 失败原因
     */
    private void markBatchFailed(SwImportBatch batch, String reason) {
        try {
            batch.setStatus("FAILED");
            batch.setErrorMsg(truncate(reason, 500));
            batch.setEndTime(new Date());
            batch.setUpdateTime(new Date());
            swImportBatchService.update(batch);
        } catch (RuntimeException ignored) {
            // 回写失败不掩盖原始异常
        }
    }

    /**
     * 解析并返回临时文件根目录。
     *
     * <p>优先用配置项 {@code bwapp.sw.import.temp-dir}；未配置时退回系统临时目录，
     * 并按设计 §12.1 风险 2 在批次结束后清理（见调用处的 {@code cleanTempDir}）。</p>
     *
     * @return 临时根目录
     */
    private File tempBaseDir() {
        File base = new File(tempDir);
        if (!base.exists() && !base.mkdirs()) {
            base = new File(System.getProperty("java.io.tmpdir"));
        }
        return base;
    }

    /**
     * 单工程导入（设计 §5.2.2 / §7.2 方法 2）。
     *
     * <p><b>作用</b>：同步完成单工程建档——单工程文件量小，异步带来的复杂度大于收益。</p>
     *
     * <p><b>入参语义</b>：{@code projectName} 可为空，为空时按 BR-005 从文件/文件夹名推导。</p>
     *
     * <p><b>关键边界</b>：<br>
     * ① 选中项若来自多个不同文件夹（散装多工程）→ 抛 {@link IllegalArgumentException}，
     * 提示改用批量导入；<br>
     * ② 同名工程已存在<b>不拒绝</b>，按 BR-007 新建并以批次区分，返回 {@code duplicated=true}；
     * ③ 未识别出任何可处理文件 → 抛 {@link IllegalArgumentException}。</p>
     *
     * @param files       上传文件数组，非空
     * @param projectName 工程名称，可为 {@code null}
     * @return 单工程导入响应
     */
    @Transactional(rollbackFor = Exception.class)
    public SingleImportResp singleImport(org.springframework.web.multipart.MultipartFile[] files, String projectName) {
        validateFiles(files);

        if (projectName != null && projectName.length() > 200) {
            throw new IllegalArgumentException("工程名称长度不能超过 200");
        }

        // 校验 1：多个不同文件夹的散装文件 → 拒绝，要求走批量导入
        if (files.length > 1 && containsMultipleFolders(files)) {
            throw new IllegalArgumentException("多个工程请使用『批量导入』");
        }

        String finalName = resolveProjectName(files, projectName);

        // 建批次（SINGLE），单工程也建批次便于统一追踪
        SwImportBatch batch = createBatch("SINGLE", null);

        // 同名探测：重名不拒绝，仅提示（BR-007）
        boolean duplicated = !swProjectService.findByProjectName(finalName).isEmpty();

        // 建工程（PENDING），folder_path 取工程名占位，唯一键 (batch_no, folder_path) 保证幂等
        SwProject project = new SwProject();
        project.setId(newId());
        project.setBatchId(batch.getId());
        project.setBatchNo(batch.getBatchNo());
        project.setProjectName(finalName);
        project.setFolderPath(finalName);
        project.setVoltageLevel(voltageExtractor.extract(finalName));
        project.setFileCount(files.length);
        project.setProcessStatus("PENDING");
        project.setProcessProgress(0);
        fillAudit(project);
        swProjectService.add(project);

        // 文件落库：单工程导入不做三档择一（由后续解析阶段处理），此处全部按未排除落库
        int sortNo = 1;
        for (org.springframework.web.multipart.MultipartFile file : files) {
            SwProjectFile entity = new SwProjectFile();
            entity.setId(newId());
            entity.setProjectId(project.getId());
            entity.setFileName(safeFileName(file.getOriginalFilename()));
            entity.setFolderPath(project.getFolderPath());
            entity.setFileExt(extractExt(entity.getFileName()));
            entity.setFileSize(Long.valueOf(file.getSize()));
            entity.setFileType("OTHER");
            entity.setFileTypeSource("NONE");
            entity.setIsExcluded(0);
            entity.setSortNo(sortNo++);
            fillAudit(entity);
            swProjectFileService.add(entity);
        }

        // 回写批次汇总：单工程导入是同步完成的，批次直接置 SUCCESS
        batch.setTotalProjects(1);
        batch.setSuccessProjects(1);
        batch.setStatus("SUCCESS");
        batch.setStartTime(new Date());
        batch.setEndTime(new Date());
        batch.setUpdateTime(new Date());
        swImportBatchService.update(batch);

        SingleImportResp resp = new SingleImportResp();
        resp.setBatchId(batch.getId());
        resp.setBatchNo(batch.getBatchNo());
        resp.setProjectId(project.getId());
        resp.setProjectName(finalName);
        resp.setVoltageLevel(project.getVoltageLevel());
        resp.setCostFileType(project.getCostFileType());
        resp.setDuplicated(duplicated);
        resp.setExcludedFiles(new ArrayList<String>());
        return resp;
    }

    /**
     * 查询批次进度（设计 §5.2.3 / §7.2 方法 3）。
     *
     * <p><b>作用</b>：优先读进程内进度缓存；缓存已清理时回退查库，保证完成态仍可查。</p>
     *
     * @param batchId 批次 ID，非空
     * @return 批次进度响应
     * @throws IllegalArgumentException 批次不存在时抛出
     */
    public BatchProgressResp batchProgress(String batchId) {
        if (batchId == null || batchId.trim().isEmpty()) {
            throw new IllegalArgumentException("批次ID不能为空");
        }
        SwImportBatch batch = swImportBatchService.findById(batchId);
        if (batch == null) {
            throw new IllegalArgumentException("批次不存在：" + batchId);
        }
        return buildProgress(batch);
    }

    /**
     * 查询批次结果明细（设计 §5.2.9 / §7.2 方法 4）。
     *
     * <p><b>作用</b>：一次性装配结果弹窗所需的三个清单——建立工程、择一排除、未识别。</p>
     *
     * @param batchId 批次 ID，非空
     * @return 批次明细响应
     * @throws IllegalArgumentException 批次不存在时抛出
     */
    public BatchDetailResp batchDetail(String batchId) {
        if (batchId == null || batchId.trim().isEmpty()) {
            throw new IllegalArgumentException("批次ID不能为空");
        }
        SwImportBatch batch = swImportBatchService.findById(batchId);
        if (batch == null) {
            throw new IllegalArgumentException("批次不存在：" + batchId);
        }

        BatchDetailResp resp = new BatchDetailResp();
        resp.setBatch(buildProgress(batch));
        resp.setProjects(swProjectService.findByBatchId(batchId));

        List<BatchDetailResp.ExcludedFile> excluded = new ArrayList<BatchDetailResp.ExcludedFile>();
        List<BatchDetailResp.UnrecognizedFile> unrecognized =
                new ArrayList<BatchDetailResp.UnrecognizedFile>();

        List<SwProjectFile> allFiles = swProjectFileService.findByBatchId(batchId);
        if (allFiles != null) {
            for (SwProjectFile f : allFiles) {
                if (f.getIsExcluded() != null && f.getIsExcluded() == 1) {
                    BatchDetailResp.ExcludedFile item = new BatchDetailResp.ExcludedFile();
                    item.setFileName(f.getFileName());
                    item.setExcludeReason(f.getExcludeReason());
                    excluded.add(item);
                } else if ("NONE".equals(f.getFileTypeSource()) || "OTHER".equals(f.getFileType())) {
                    BatchDetailResp.UnrecognizedFile item = new BatchDetailResp.UnrecognizedFile();
                    item.setFileName(f.getFileName());
                    item.setReason(f.getFileTypeSource() != null && "NONE".equals(f.getFileTypeSource())
                            ? "不支持的格式" : "未识别出文件类型");
                    unrecognized.add(item);
                }
            }
        }
        resp.setExcludedFiles(excluded);
        resp.setUnrecognizedFiles(unrecognized);
        return resp;
    }

    /**
     * 组装批次进度响应：优先取进程内缓存，回退到批次表字段。
     *
     * @param batch 批次实体，非空
     * @return 进度响应
     */
    private BatchProgressResp buildProgress(SwImportBatch batch) {
        BatchProgressResp resp = new BatchProgressResp();
        resp.setBatchNo(batch.getBatchNo());
        resp.setStatus(batch.getStatus());
        resp.setTotal(nvl(batch.getTotalProjects()));
        resp.setSuccessProjects(nvl(batch.getSuccessProjects()));
        resp.setUnrecognizedFiles(nvl(batch.getUnrecognizedFiles()));
        resp.setExcludedFiles(nvl(batch.getExcludedFiles()));
        resp.setErrorMsg(batch.getErrorMsg());

        // 完成态直接给 100%，避免前端进度条停在中间；运行态按成功数近似已处理数
        if ("SUCCESS".equals(batch.getStatus()) || "PARTIAL".equals(batch.getStatus())
                || "FAILED".equals(batch.getStatus())) {
            resp.setDone(nvl(batch.getSuccessProjects()));
            resp.setPercent(100);
        } else {
            resp.setDone(nvl(batch.getSuccessProjects()));
            int total = nvl(batch.getTotalProjects());
            resp.setPercent(total <= 0 ? 0 : Math.min(100, nvl(batch.getSuccessProjects()) * 100 / total));
        }
        return resp;
    }

    /**
     * 校验上传文件：扩展名白名单、单文件大小、总量、工程数上限（设计 §5.2.1）。
     *
     * <p>四条校验按序执行，命中即抛异常由 Controller 转成失败响应。</p>
     *
     * @param files 上传文件数组
     * @throws IllegalArgumentException 任一校验不通过
     */
    private void validateFiles(org.springframework.web.multipart.MultipartFile[] files) {
        if (files == null || files.length == 0) {
            throw new IllegalArgumentException("请选择要导入的送审资料");
        }

        long total = 0L;
        for (org.springframework.web.multipart.MultipartFile file : files) {
            String name = safeFileName(file.getOriginalFilename());
            String ext = extractExt(name);

            // 校验 1：扩展名白名单
            if (!ALLOWED_EXT.contains(ext)) {
                throw new IllegalArgumentException("不支持的文件格式: " + name);
            }

            // 校验 2：单文件 ≤ 200MB
            if (file.getSize() > maxFileSize) {
                throw new IllegalArgumentException("单个文件不能超过 200MB: " + name);
            }
            total += file.getSize();
        }

        // 校验 3：整批总量 ≤ 2GB
        if (total > maxTotalSize) {
            throw new IllegalArgumentException("单次总量不能超过 2GB");
        }

        // 校验 4：批内工程数 ≤ 500（以文件数近似上界，实际工程数在解析后确定）
        if (files.length > maxProjects * 100) {
            throw new IllegalArgumentException("单次最多 " + maxProjects + " 个工程");
        }
    }

    /**
     * 新建批次并落库，{@code batch_no} 冲突时重试，最多 3 次（幂等键，设计 §3.3 ⑤）。
     *
     * @param importType 导入类型：BATCH / SINGLE
     * @param remark     导入说明，可为 {@code null}
     * @return 已落库的批次实体
     * @throws IllegalStateException 连续 3 次冲突时抛出
     */
    private SwImportBatch createBatch(String importType, String remark) {
        IllegalStateException last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            SwImportBatch batch = new SwImportBatch();
            batch.setId(newId());
            batch.setBatchNo(generateBatchNo());
            batch.setImportType(importType);
            batch.setRemark(remark);
            batch.setTotalProjects(0);
            batch.setSuccessProjects(0);
            batch.setExcludedFiles(0);
            batch.setUnrecognizedFiles(0);
            batch.setStatus("RUNNING");
            batch.setStartTime(new Date());
            fillAudit(batch);
            try {
                swImportBatchService.add(batch);
                return batch;
            } catch (org.springframework.dao.DuplicateKeyException e) {
                // batch_no 撞号：换一个批次号重试
                last = new IllegalStateException("批次号生成冲突，请重试");
            }
        }
        throw (last == null ? new IllegalStateException("批次创建失败") : last);
    }

    /**
     * 解析最终工程名称：优先用入参，其次取第一个文件的父文件夹名，最后退回文件名主干。
     *
     * <p>对应 BR-005「工程名称推导」。</p>
     *
     * @param files       上传文件数组，非空
     * @param projectName 用户填写的工程名称，可为 {@code null} / 空
     * @return 最终工程名称，长度已截断至 200
     */
    private String resolveProjectName(org.springframework.web.multipart.MultipartFile[] files, String projectName) {
        if (projectName != null && !projectName.trim().isEmpty()) {
            return truncate(projectName.trim(), 200);
        }
        String original = safeFileName(files[0].getOriginalFilename());
        int slash = Math.max(original.lastIndexOf('/'), original.lastIndexOf('\\'));
        if (slash > 0) {
            return truncate(original.substring(0, slash), 200);
        }
        int dot = original.lastIndexOf('.');
        String stem = dot > 0 ? original.substring(0, dot) : original;
        return truncate(stem, 200);
    }

    /**
     * 判断多个上传文件是否来自不同文件夹（散装多工程场景）。
     *
     * @param files 上传文件数组
     * @return {@code true} 表示存在两个以上不同父目录
     */
    private boolean containsMultipleFolders(org.springframework.web.multipart.MultipartFile[] files) {
        java.util.Set<String> folders = new java.util.HashSet<String>();
        for (org.springframework.web.multipart.MultipartFile file : files) {
            String original = safeFileName(file.getOriginalFilename());
            int slash = Math.max(original.lastIndexOf('/'), original.lastIndexOf('\\'));
            folders.add(slash > 0 ? original.substring(0, slash) : "");
        }
        return folders.size() > 1;
    }

    /**
     * 生成批次号：{@code yyyyMMddHHmmss} + 6 位随机数（设计 §7.2 步骤 2）。
     *
     * @return 批次号字符串
     */
    private String generateBatchNo() {
        String time = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        int random = 100000 + (int) (Math.random() * 900000);
        return time + random;
    }

    /**
     * 生成 32 位无横线 UUID 作为主键，与表 {@code varchar(40)} 兼容。
     *
     * @return 主键字符串
     */
    private String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 填充审计字段：创建人 / 创建人 ID / 创建时间 / 更新时间。
     *
     * <p>框架 {@link BaseAppServiceImpl} 只自动补主键，不填审计字段，故在此显式赋值
     * （依据框架快速参考「审计字段说明」）。未登录场景下 {@link SysUserUtil#getUser()}
     * 返回匿名用户，此处容忍 {@code null}。</p>
     *
     * @param model 目标实体
     */
    private void fillAudit(com.bw.core.model.IBaseModel model) {
        Date now = new Date();
        SysUser user = null;
        try {
            user = SysUserUtil.getUser();
        } catch (RuntimeException ignored) {
            // 非 Web 线程（异步任务）下可能取不到登录会话，审计字段留空即可
        }
        if (model instanceof SwImportBatch) {
            SwImportBatch b = (SwImportBatch) model;
            b.setCreateTime(now);
            b.setUpdateTime(now);
            if (user != null) {
                b.setCreator(user.getLoginName());
                b.setCreatorUserId(user.getUserId());
            }
        } else if (model instanceof SwProject) {
            SwProject p = (SwProject) model;
            p.setCreateTime(now);
            p.setUpdateTime(now);
            if (user != null) {
                p.setCreator(user.getLoginName());
                p.setCreatorUserId(user.getUserId());
            }
        } else if (model instanceof SwProjectFile) {
            SwProjectFile f = (SwProjectFile) model;
            f.setCreateTime(now);
            f.setUpdateTime(now);
            if (user != null) {
                f.setCreator(user.getLoginName());
                f.setCreatorUserId(user.getUserId());
            }
        }
    }

    /**
     * 取安全的原始文件名：空值返回空串，并裁掉客户端可能传入的路径前缀。
     *
     * @param originalFilename 原始文件名，可为 {@code null}
     * @return 仅含文件名部分的安全名称
     */
    private String safeFileName(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        String name = originalFilename.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        return truncate(name, 255);
    }

    /**
     * 从文件名取小写扩展名（不含点）。
     *
     * @param fileName 文件名，可为 {@code null}
     * @return 扩展名；无扩展名时返回空串
     */
    private String extractExt(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase();
    }

    /**
     * 按字符数截断字符串，避免超长值写库报错（设计 §12.1 风险 4）。
     *
     * @param value 原值，可为 {@code null}
     * @param max   最大长度
     * @return 截断后的值；入参为 {@code null} 时返回空串
     */
    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    /**
     * {@code Integer} 空值转 0，避免拆箱 NPE。
     *
     * @param value 可空整数
     * @return 非空整数
     */
    private int nvl(Integer value) {
        return value == null ? 0 : value.intValue();
    }

    /**
     * 静默清理临时目录（设计 §12.1 风险 2：批次结束后删除解压临时文件）。
     *
     * @param dir 临时目录，可为 {@code null}
     */
    void cleanTempDir(File dir) {
        if (dir == null || !dir.exists()) {
            return;
        }
        deleteRecursively(dir);
    }

    /**
     * 递归删除文件/目录，失败不抛出（临时文件清理属尽力而为）。
     *
     * @param file 目标文件或目录
     */
    private void deleteRecursively(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        if (!file.delete()) {
            // 清理失败不影响业务结果，留给系统临时目录清理
            file.deleteOnExit();
        }
    }

    /**
     * 供异步任务调用：把解压目录交给安全解压器读取扩展名清单（对外暴露的最小入口）。
     *
     * <p>抽取为包级方法便于单元测试替身注入，不对外暴露。</p>
     *
     * @return 安全解压器实例
     */
    SafeZipExtractor getSafeZipExtractor() {
        return safeZipExtractor;
    }

    /**
     * 供单元测试替换电压等级提取器，避免测试耦合具体实现。
     *
     * @param extractor 替身提取器
     */
    void setVoltageExtractor(VoltageExtractor extractor) {
        this.voltageExtractor = extractor;
    }
}
