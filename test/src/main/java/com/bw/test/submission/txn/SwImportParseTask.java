package com.bw.test.submission.txn;

import com.bw.biz.submission.model.SwImportBatch;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.model.SwProjectFile;
import com.bw.biz.submission.service.ISwImportBatchService;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.test.extract.txn.SwExtractAppService;
import com.bw.test.submission.support.BatchProgressHolder;
import com.bw.test.submission.support.CostFileSelector;
import com.bw.test.submission.support.FileContentTitleReader;
import com.bw.test.submission.support.FileContentTypeRecognizer;
import com.bw.test.submission.support.FileNameTypeRecognizer;
import com.bw.test.submission.support.FileTypeRecognizer;
import com.bw.test.submission.support.ProjectAggregator;
import com.bw.test.submission.support.SafeZipExtractor;
import com.bw.test.submission.support.SwAttachmentStore;
import com.bw.test.submission.support.VoltageExtractor;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 批量导入的解析任务体（设计 §7.2「batchImport 内部步骤」第 4 条）。
 *
 * <p><b>作用</b>：从 Web 线程剥离的重活编排——安全解压 → 类型识别 → 按最小层级文件夹聚合
 * → 造价文件三档择一 → 提取电压等级 → 逐工程落库（`t_sw_project` + `t_sw_project_file`）
 * → 回写批次汇总与状态。</p>
 *
 * <p><b>与事务的关系</b>：本类<b>不标注 `@Transactional`</b>——解析是长时间后台任务，
 * 整批一个事务会让批次内任一工程失败回滚掉已成功工程，与设计「逐工程 try-catch、
 * 单工程失败不影响同批次」（§3.3 可用性）冲突。故本类逐工程独立提交，
 * 事务边界由各 Service 自身的单条写入保证。</p>
 *
 * <p><b>幂等</b>：同一批次内同一文件夹只建一条工程，靠 `uk_batch_folder`
 * （`batch_no + folder_path`）兜底；重跑时唯一键冲突的工程跳过并计入失败数。</p>
 *
 * <p><b>异常语义</b>：整体异常一律在 {@link #run(SwImportBatch, File[])} 内被捕获，
 * 批次置 `FAILED` 并写 `error_msg`，<b>不向线程池抛出</b>——否则线程池会打印堆栈且前端的
 * 进度轮询永远停在 RUNNING。单个工程异常只把该工程置 `FAILED`，批次继续。</p>
 *
 * @author 开发工程师
 */
@Component
public class SwImportParseTask {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(SwImportParseTask.class);

    /** 每工程最多保留的送审文件数，防止单工程文件爆炸式增长。 */
    private static final int MAX_FILES_PER_PROJECT = 2000;

    /** 批次服务。 */
    @Autowired
    private ISwImportBatchService swImportBatchService;

    /** 工程服务。 */
    @Autowired
    private ISwProjectService swProjectService;

    /** 送审文件服务。 */
    @Autowired
    private ISwProjectFileService swProjectFileService;

    /** 安全解压器，负责 zip slip / zip bomb 防护。 */
    @Autowired
    private SafeZipExtractor safeZipExtractor;

    /** 文件名判据识别器（BR-001 步骤 ①）。 */
    @Autowired
    private FileNameTypeRecognizer fileNameTypeRecognizer;

    /** 内容页判据识别器（BR-001 步骤 ②）。 */
    @Autowired
    private FileContentTypeRecognizer fileContentTypeRecognizer;

    /** 内容页标题读取器（配合内容页判据）。 */
    @Autowired
    private FileContentTitleReader fileContentTitleReader;

    /** 最小层级文件夹聚合器（BR-003）。 */
    @Autowired
    private ProjectAggregator projectAggregator;

    /** 造价文件三档择一器（BR-004）。 */
    @Autowired
    private CostFileSelector costFileSelector;

    /** 电压等级提取器（BR-006）。 */
    @Autowired
    private VoltageExtractor voltageExtractor;

    /** 进程内批次进度缓存。 */
    @Autowired
    private BatchProgressHolder batchProgressHolder;

    /**
     * 送审文件附件化支撑类（把物理文件写入 {@code bw_attr_file} 并回填 {@code att_id}）。
     *
     * <p>用于补齐设计 01 §6.3「附件补充契约」：文件本体归框架附件表管，
     * 业务表只存 {@code att_id}，下游（02 提取、{@code /reprocess} 重跑）按该 ID 取流。</p>
     *
     * <p><b>允许为 {@code null}</b>：生产环境由 Spring 注入；未装配时
     * {@link #persistAttachmentQuietly(File, String, String)} 直接返回 {@code null}，
     * 文件行退化为「无附件」而不是让工程解析失败。</p>
     */
    @Autowired(required = false)
    private com.bw.test.submission.support.SwAttachmentStore swAttachmentStore;

    /**
     * 02 的提取应用服务（设计 02 §3.3「提取由 01 的异步线程池在链路中顺序调用」）。
     *
     * <p><b>允许为 {@code null}</b>：生产环境由 Spring 注入；未装配时
     * {@link #runExtractQuietly(String)} 直接跳过提取，使 01 的单元测试
     * 不必装配 02 的全套解析器与 DAO。</p>
     */
    @Autowired(required = false)
    private SwExtractAppService swExtractAppService;

    /**
     * 执行一次批量导入的解析（设计 §7.2 步骤 4 的完整任务体）。
     *
     * <p><b>输入语义</b>：{@code batch} 为已落库并处于 `RUNNING` 的批次；
     * {@code sources} 为 Web 层转存到临时目录的待解析文件（压缩包或散装文件）。</p>
     *
     * <p><b>输出语义</b>：无返回值；结果全部反映在批次汇总字段与状态上——
     * 有失败工程 → `PARTIAL`；全部失败或零工程 → `FAILED`；全部成功 → `SUCCESS`。</p>
     *
     * <p><b>临时目录</b>：解压目录由调用方创建，本方法在 `finally` 中不删除
     * （调用方负责），避免异步与清理竞争。</p>
     *
     * @param batch       批次实体，非空且已落库
     * @param sources     待解析文件数组，可为空
     * @param extractRoot 解压根目录，非空
     */
    public void run(SwImportBatch batch, File[] sources, File extractRoot) {
        long begin = System.currentTimeMillis();
        int successCount = 0;
        int failCount = 0;
        int excludedFiles = 0;
        int unrecognizedFiles = 0;
        List<String> batchErrors = new ArrayList<String>();

        try {
            // 步骤 1：收集所有待识别文件（压缩包安全展开 + 散装文件直取）
            List<ProjectAggregator.AggregatedFile> allFiles =
                    new ArrayList<ProjectAggregator.AggregatedFile>();
            int ignoredCount = collectFiles(sources, extractRoot, allFiles, batchErrors);
            unrecognizedFiles += ignoredCount;

            // 步骤 2：按最小层级文件夹聚合工程（BR-003）
            Map<String, List<ProjectAggregator.AggregatedFile>> grouped =
                    projectAggregator.aggregate(allFiles);

            batch.setTotalProjects(Integer.valueOf(grouped.size()));
            batch.setStartTime(new Date());
            batchProgressHolder.init(batch.getId(), grouped.size());
            updateBatchQuietly(batch);

            LOG.info("送审导入解析开始 batchNo=" + batch.getBatchNo()
                    + ", 工程数=" + grouped.size() + ", 文件数=" + allFiles.size());

            // 步骤 3：逐工程处理（单工程失败不阻断整批，设计 §3.3 可用性）
            int done = 0;
            for (Map.Entry<String, List<ProjectAggregator.AggregatedFile>> entry : grouped.entrySet()) {
                try {
                    ProjectOutcome outcome = buildProject(batch, entry.getKey(), entry.getValue());
                    excludedFiles += outcome.excludedFiles;
                    unrecognizedFiles += outcome.unrecognizedFiles;
                    successCount++;
                } catch (RuntimeException e) {
                    failCount++;
                    batchErrors.add(entry.getKey() + "：" + e.getMessage());
                    LOG.warn("工程解析失败 batchNo=" + batch.getBatchNo()
                            + ", folder=" + entry.getKey() + ", 原因=" + e.getMessage());
                }
                done++;
                batchProgressHolder.updateDone(batch.getId(), done);
            }

            // 步骤 4：回写批次汇总与状态
            batch.setSuccessProjects(Integer.valueOf(successCount));
            batch.setExcludedFiles(Integer.valueOf(excludedFiles));
            batch.setUnrecognizedFiles(Integer.valueOf(unrecognizedFiles));
            batch.setEndTime(new Date());
            if (successCount == 0) {
                batch.setStatus("FAILED");
                batch.setErrorMsg(truncate("整批无任何工程可建：" + join(batchErrors), 500));
            } else if (failCount > 0) {
                batch.setStatus("PARTIAL");
                batch.setErrorMsg(truncate("部分工程失败：" + join(batchErrors), 500));
            } else {
                batch.setStatus("SUCCESS");
            }
            batch.setUpdateTime(new Date());
            updateBatchQuietly(batch);

            LOG.info("送审导入解析结束 batchNo=" + batch.getBatchNo()
                    + ", 成功=" + successCount + ", 失败=" + failCount
                    + ", 排除=" + excludedFiles + ", 未识别=" + unrecognizedFiles
                    + ", 耗时=" + (System.currentTimeMillis() - begin) + "ms");

        } catch (RuntimeException e) {
            // 整体异常：批次置 FAILED，不向线程池抛出
            LOG.error("送审导入解析整批失败 batchNo=" + (batch == null ? "" : batch.getBatchNo()), e);
            if (batch != null) {
                batch.setStatus("FAILED");
                batch.setErrorMsg(truncate("整批失败：" + e.getMessage(), 500));
                batch.setEndTime(new Date());
                batch.setUpdateTime(new Date());
                updateBatchQuietly(batch);
            }
        } finally {
            if (batch != null) {
                batchProgressHolder.remove(batch.getId());
            }
        }
    }

    /**
     * 收集待识别文件清单：压缩包走安全解压，散装文件原样登记。
     *
     * @param sources     上传文件数组，可为 {@code null}
     * @param extractRoot 解压根目录
     * @param target      收集目标
     * @param errors      错误收集列表，记录被忽略的压缩包条目或包
     * @return 未被识别/被忽略的条目数
     */
    private int collectFiles(File[] sources, File extractRoot, List<ProjectAggregator.AggregatedFile> target,
                             List<String> errors) {
        int unrecognized = 0;
        if (sources == null || sources.length == 0) {
            return 0;
        }

        int index = 0;
        for (File source : sources) {
            if (source == null || !source.exists()) {
                continue;
            }
            index++;
            String name = source.getName();

            if (name.toLowerCase().endsWith(".zip")) {
                // 每个压缩包解到独立子目录，避免同名文件互相覆盖
                File dest = new File(extractRoot, "zip_" + index);
                if (!dest.exists() && !dest.mkdirs()) {
                    errors.add(name + "：临时目录创建失败");
                    unrecognized++;
                    continue;
                }
                SafeZipExtractor.ExtractResult result = safeZipExtractor.extract(source, dest);
                for (SafeZipExtractor.ExtractedFile f : result.getFiles()) {
                    // 携带物理文件，供按内容页判据识别时读取首个内容页标题
                    target.add(new ProjectAggregator.AggregatedFile(
                            f.getRelativePath(), lastSegment(f.getRelativePath()),
                            Long.valueOf(f.getSize()), f.getFile()));
                }
                for (SafeZipExtractor.IgnoredEntry ignored : result.getIgnored()) {
                    errors.add(ignored.getName() + "：" + ignored.getReason());
                    unrecognized++;
                }
                if (result.isAborted()) {
                    errors.add(name + "：" + result.getAbortReason());
                    unrecognized++;
                }
            } else {
                // 散装文件：以文件名作为相对路径，归入根组；物理文件即源文件本身
                target.add(new ProjectAggregator.AggregatedFile(
                        name, name, Long.valueOf(source.length()), source));
            }
        }
        return unrecognized;
    }

    /**
     * 为一个工程执行识别、择一、电压提取与落库（设计 §7.2 步骤 4 后四小步）。
     *
     * @param batch  所属批次
     * @param folder 最小层级文件夹相对路径，作为 `folder_path` 幂等键
     * @param files  该工程下的文件清单
     * @return 本工程的排除数与未识别数
     * @throws RuntimeException 唯一键冲突等落库失败时抛出，由调用方计入失败数
     */
    private ProjectOutcome buildProject(SwImportBatch batch, String folder,
                                        List<ProjectAggregator.AggregatedFile> files) {
        ProjectOutcome outcome = new ProjectOutcome();

        // 子步 1：逐文件类型识别（先文件名、未命中再内容页，BR-001）
        List<SwProjectFile> entities = new ArrayList<SwProjectFile>();
        // 与 entities 下标一一对应：物理文件清单，供子步 5 在工程落库后按工程 ID 附件化
        List<File> physicalFiles = new ArrayList<File>();
        List<CostFileSelector.Candidate> costCandidates = new ArrayList<CostFileSelector.Candidate>();
        int sortNo = 1;

        for (ProjectAggregator.AggregatedFile f : files) {
            if (entities.size() >= MAX_FILES_PER_PROJECT) {
                break;
            }
            File physical = resolvePhysicalFile(batch, f);
            FileTypeRecognizer.Result hit = fileNameTypeRecognizer.recognize(f.getFileName(), null);
            String source = "NAME";
            if (hit == null) {
                String title = fileContentTitleReader.readTitle(physical);
                hit = fileContentTypeRecognizer.recognize(f.getFileName(), title);
                source = hit == null ? "NONE" : "CONTENT";
            }

            SwProjectFile entity = new SwProjectFile();
            entity.setFileName(truncate(f.getFileName(), 255));
            entity.setFolderPath(truncate(f.getRelativePath(), 500));
            entity.setFileExt(extractExt(f.getFileName()));
            entity.setFileSize(f.getFileSize());
            entity.setFileType(hit == null ? "OTHER" : hit.getFileType());
            entity.setFileTypeSource(hit == null ? "NONE" : source);
            entity.setMultiTypeHit(hit == null ? null : truncate(hit.getMultiTypeHit(), 200));
            entity.setIsExcluded(Integer.valueOf(0));
            entity.setSortNo(Integer.valueOf(sortNo++));
            entities.add(entity);
            // 与 entities 下标一一对应，供子步 5 在工程落库后按工程 ID 附件化
            physicalFiles.add(physical);

            if (hit == null) {
                outcome.unrecognizedFiles++;
            } else if (isCostType(hit.getFileType())) {
                costCandidates.add(new CostFileSelector.Candidate(f.getFileName(), hit.getFileType()));
            }
        }

        // 子步 2：造价文件三档择一，被排除者保留但置 is_excluded=1（BR-004）
        Map<String, CostFileSelector.Selection> selectionMap = new LinkedHashMap<String, CostFileSelector.Selection>();
        for (CostFileSelector.Selection s : costFileSelector.select(costCandidates)) {
            selectionMap.put(s.getFileName(), s);
        }
        for (SwProjectFile entity : entities) {
            CostFileSelector.Selection s = selectionMap.get(entity.getFileName());
            if (s != null && s.isExcluded()) {
                entity.setIsExcluded(Integer.valueOf(1));
                entity.setExcludeReason(truncate(s.getReason(), 200));
                outcome.excludedFiles++;
            }
        }

        // 子步 3：工程名称与电压等级（工程名取文件夹名，根组退回首个文件名主干）
        String projectName = folder.isEmpty()
                ? stripExt(entities.isEmpty() ? "未命名工程" : entities.get(0).getFileName())
                : lastSegment(folder);
        projectName = truncate(projectName, 200);

        // 子步 4：落库工程主表
        SwProject project = new SwProject();
        project.setId(newId());
        project.setBatchId(batch.getId());
        project.setBatchNo(batch.getBatchNo());
        project.setProjectName(projectName);
        project.setFolderPath(truncate(folder.isEmpty() ? projectName : folder, 500));
        project.setVoltageLevel(voltageExtractor.extract(projectName));
        project.setCostFileType(resolveCostType(costCandidates));
        project.setFileCount(Integer.valueOf(entities.size()));
        project.setProcessStatus("PENDING");
        project.setProcessProgress(Integer.valueOf(0));
        Date now = new Date();
        project.setCreateTime(now);
        project.setUpdateTime(now);
        swProjectService.add(project);

        // 子步 5：落库文件清单（一个工程的文件一次写入），并把文件本体附件化
        for (int i = 0; i < entities.size(); i++) {
            SwProjectFile entity = entities.get(i);
            entity.setId(newId());
            entity.setProjectId(project.getId());
            entity.setCreateTime(now);
            entity.setUpdateTime(now);

            // 附件实体化：把解压出的物理文件写入 bw_attr_file 并回填 att_id
            // （设计 01 §6.3 附件补充契约）。此处必须用主表的 projectId 作 main_id，
            // 使附件与工程可双向检索；失败降级为 null，不阻断本工程落库。
            File physical = i < physicalFiles.size() ? physicalFiles.get(i) : null;
            String attId = persistAttachmentQuietly(physical, project.getId(), entity.getFileName());
            if (attId != null) {
                entity.setAttId(attId);
            }

            swProjectFileService.add(entity);
        }

        // 子步 6：顺序调用 02 的工程造价信息提取（设计 02 §3.3
        // 「提取由 01 的异步线程池在链路中顺序调用」）。
        // 必须放在文件落库（含 att_id）之后，02 才能按 attId 取到文件流。
        // 提取失败只降级该工程状态，绝不让导入批次整体失败。
        runExtractQuietly(project.getId());

        return outcome;
    }

    /**
     * 把物理文件附件化，任何失败都降级为 {@code null}。
     *
     * <p><b>作用</b>：为文件行取得 {@code att_id}，同时把「附件化是增强、不是前置条件」
     * 这条语义收敛到一个空值安全的入口，避免 {@code swAttachmentStore} 未装配时 NPE。</p>
     *
     * <p><b>边界</b>：{@code swAttachmentStore} 为 {@code null}（未装配 / 单测简化）、
     * {@code physical} 为空、或支撑类内部抛异常时，均返回 {@code null} 并记日志，
     * <b>不向上抛</b>——文件行仍以 {@code att_id = null} 落库。</p>
     *
     * @param physical    物理文件，可为 {@code null}
     * @param projectId   工程 ID，作为附件的 {@code main_id}
     * @param displayName 展示文件名
     * @return 附件 ID；无法附件化时返回 {@code null}
     */
    private String persistAttachmentQuietly(File physical, String projectId, String displayName) {
        if (swAttachmentStore == null) {
            return null;
        }
        try {
            return swAttachmentStore.persist(physical, projectId, displayName);
        } catch (RuntimeException e) {
            LOG.warn("送审文件附件化失败（该文件以无附件落库）file=" + displayName
                    + "，原因=" + e.getMessage());
            return null;
        }
    }

    /**
     * 在导入链路中顺序调用 02 的提取，并保证「提取失败不污染导入批次」。
     *
     * <p><b>作用</b>：补齐 S1 → S2 的接线缺口。设计 02 §3.3 原文要求提取由 01 的异步
     * 线程池在链路中顺序调用；此前 02 只能手工打 {@code /extract/run.do}，自动链路是断的。</p>
     *
     * <p><b>解耦语义（关键）</b>：<br>
     * ① 提取抛出的<b>任何</b> {@link RuntimeException}（含 02 自身的 {@code PARTIAL}/{@code FAILED}
     * 判定异常）都在本方法内被吞掉并记日志，<b>不向 {@link #buildProject} 传播</b>——
     * 否则该工程会被外层计为「导入失败」，把模块 02 的问题变成模块 01 的批次失败；<br>
     * ② 提取状态由 02 自己写入工程状态与 {@code fail_reason}，01 不解释、不覆盖；<br>
     * ③ 调用发生在<b>文件落库（含 att_id）之后</b>，保证 02 能按附件 ID 取到流。</p>
     *
     * @param projectId 已落库的工程 ID，非空
     */
    private void runExtractQuietly(String projectId) {
        if (swExtractAppService == null) {
            // 未装配 02 事务层（如部分单元测试）时降级为不提取，不影响导入主流程
            LOG.info("未装配提取服务，跳过链路提取 projectId=" + projectId);
            return;
        }
        try {
            // 生产调用点：S1 导入链路顺序调用 S2 的提取（设计 02 §3.3）
            com.bw.test.extract.dto.ExtractRunResp resp =
                    swExtractAppService.extractAll(projectId, SwExtractAppService.MODE_ALL);
            LOG.info("链路提取完成 projectId=" + projectId
                    + ", 状态=" + (resp == null ? "UNKNOWN" : resp.getStatus())
                    + ", 定额行数=" + (resp == null ? 0 : resp.getQuotaRowCount())
                    + ", 工作量行数=" + (resp == null ? 0 : resp.getProposalRowCount()));
        } catch (RuntimeException e) {
            // 与 01 的批次状态解耦：提取失败不得让导入批次整体失败（本单 §二 ②）
            LOG.warn("链路提取失败（不影响导入批次）projectId=" + projectId
                    + "，原因=" + e.getMessage());
        }
    }

    /**
     * 取得文件的物理落盘位置，供内容页读取使用。
     *
     * <p>聚合文件已携带物理文件（压缩包条目指向解压目录、散装文件指向源文件），
     * 直接返回即可；为兼容不带物理文件的调用方，返回 {@code null} 时
     * 内容页判据降级为未识别（设计 §12.1 风险 6）。</p>
     *
     * @param batch 所属批次（保留参数，便于后续扩展定位策略）
     * @param file  聚合文件
     * @return 磁盘文件；无法定位时返回 {@code null}
     */
    private File resolvePhysicalFile(SwImportBatch batch, ProjectAggregator.AggregatedFile file) {
        if (file == null) {
            return null;
        }
        File physical = file.getPhysicalFile();
        if (physical != null && physical.exists() && physical.isFile()) {
            return physical;
        }
        return null;
    }

    /**
     * 判断是否为造价文件类型（ESTIMATE / BUDGET / SETTLEMENT）。
     *
     * @param fileType 类型编码
     * @return {@code true} 表示造价文件
     */
    private boolean isCostType(String fileType) {
        return "ESTIMATE".equals(fileType) || "BUDGET".equals(fileType) || "SETTLEMENT".equals(fileType);
    }

    /**
     * 从造价候选里取工程级造价文件类型（择一后保留的那一份的类型）。
     *
     * @param candidates 造价候选清单
     * @return 类型编码；无造价文件时返回 {@code null}
     */
    private String resolveCostType(List<CostFileSelector.Candidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        String best = null;
        int bestRank = 0;
        for (CostFileSelector.Candidate c : candidates) {
            int rank = "SETTLEMENT".equals(c.getFileType()) ? 3
                    : "BUDGET".equals(c.getFileType()) ? 2
                    : "ESTIMATE".equals(c.getFileType()) ? 1 : 0;
            if (rank > bestRank) {
                bestRank = rank;
                best = c.getFileType();
            }
        }
        return best;
    }

    /**
     * 更新批次，失败不抛（进度回写是尽力而为，不应影响主流程）。
     *
     * @param batch 批次实体
     */
    private void updateBatchQuietly(SwImportBatch batch) {
        try {
            swImportBatchService.update(batch);
        } catch (RuntimeException e) {
            LOG.warn("批次回写失败 batchNo=" + (batch == null ? "" : batch.getBatchNo())
                    + "，原因=" + e.getMessage());
        }
    }

    /**
     * 取路径最后一段。
     *
     * @param path 路径
     * @return 最后一段；空路径返回空串
     */
    private String lastSegment(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }
        int idx = path.lastIndexOf('/');
        return idx < 0 ? path : path.substring(idx + 1);
    }

    /**
     * 去掉扩展名。
     *
     * @param fileName 文件名
     * @return 主干名
     */
    private String stripExt(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    /**
     * 取小写扩展名。
     *
     * @param fileName 文件名
     * @return 扩展名；无扩展名返回空串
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
     * 生成 32 位主键。
     *
     * @return 主键字符串
     */
    private String newId() {
        return java.util.UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 按字符数截断。
     *
     * @param value 原值
     * @param max   最大长度
     * @return 截断后的值；{@code null} 转为空串
     */
    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    /**
     * 拼接错误列表，最多取前 5 条，避免 error_msg 超长。
     *
     * @param errors 错误列表
     * @return 拼接串
     */
    private String join(List<String> errors) {
        if (errors == null || errors.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(errors.size(), 5);
        for (int i = 0; i < limit; i++) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(errors.get(i));
        }
        if (errors.size() > limit) {
            sb.append("；…共 ").append(errors.size()).append(" 条");
        }
        return sb.toString();
    }

    /**
     * 单工程处理结果的小对象，用于累加汇总计数。
     *
     * @author 开发工程师
     */
    private static class ProjectOutcome {

        /** 本工程被择一排除的文件数。 */
        private int excludedFiles;

        /** 本工程未识别的文件数。 */
        private int unrecognizedFiles;
    }
}
