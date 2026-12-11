package com.bw.test.extract.txn;

import com.bw.biz.extract.model.SwProposalItem;
import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.biz.extract.service.ISwProposalItemService;
import com.bw.biz.extract.service.ISwQuotaItemService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.model.SwProjectFile;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.txn.BaseAppServiceImpl;
import com.bw.core.user.SysUser;
import com.bw.core.user.SysUserUtil;
import com.bw.test.extract.dto.ExtractOverviewVO;
import com.bw.test.extract.dto.ExtractRunResp;
import com.bw.test.extract.support.ExtractTextUtils;
import com.bw.test.extract.support.AttachmentFileStore;
import com.bw.test.extract.support.ProposalTextReader;
import com.bw.test.extract.support.ProposalTextResolver;
import com.bw.test.extract.support.QuotaTableResolver;
import com.bw.test.extract.support.XlsxQuotaTableResolver;
import com.bw.test.extract.support.VoltageLevelResolver;
import com.bw.test.submission.support.PageParamSupport;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * 工程造价信息提取应用服务（事务层），承担 UC-001 / UC-002 的用例编排
 * （设计 02 §7.1 AppService / §7.2 核心方法）。
 *
 * <p><b>职责边界</b>：本类只做「用例编排 + 事务边界 + 参数校验 + 落库」，
 * 不做具体解析算法——那在 {@code com.bw.test.extract.support} 的支撑类里
 * （{@link QuotaTableResolver} / {@link ProposalTextResolver} /
 * {@link VoltageLevelResolver}）；也不直接访问 DAO，一律经 test-biz 的 Service。</p>
 *
 * <p><b>幂等（设计 §3.3 ①/②/⑤，机制选型 = 「先删后插 + 事务」）</b>：
 * 同一工程重复提取时，先按 {@code projectId} 物理删除旧条目再插新条目，
 * 整个 {@link #extractAll} 在同一个事务内完成 → 不会产生两份数据。
 * 本模块的幂等单元是「工程」而非「请求」，故不使用唯一索引
 * （BR-003 允许同一 {@code quotaCode} 多行并存）。</p>
 *
 * <p><b>两类提取互不阻断（设计 §3.2 / §3.3 可用性）</b>：
 * {@link #extractQuota} 与 {@link #extractProposal} 各自 try-catch，
 * 一类失败只记录失败原因并把状态降为 {@code PARTIAL}，另一类照常完成；
 * 两类都失败才是 {@code FAILED}。工程整体状态由两者的最差结果决定。</p>
 *
 * <p><b>「未取到定额编码」行的承载（设计 §5.2.4 实现要点 / §14 待确认第 2 项）</b>：
 * 被排除的汇总行与无编码行<b>也落 {@code t_sw_quota_item}</b>，{@code quotaCode} 为空、
 * {@code dataIssue} 标注原因；查询时按 {@code quota_code IS NULL} 得到清单，
 * 无需为清单单开表。</p>
 *
 * <p><b>失败文案</b>逐字对齐设计 §5.2.1「失败文案」表，不在前端拼串。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwExtractAppService extends BaseAppServiceImpl<SwQuotaItem> {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(SwExtractAppService.class);

    /** 提取模式：两类都提（默认）。 */
    public static final String MODE_ALL = "ALL";

    /** 提取模式：只提定额条目。 */
    public static final String MODE_QUOTA = "QUOTA";

    /** 提取模式：只提工作量条目。 */
    public static final String MODE_PROPOSAL = "PROPOSAL";

    /** 状态：全部成功。 */
    static final String STATUS_SUCCESS = "SUCCESS";

    /** 状态：一类成功一类失败。 */
    static final String STATUS_PARTIAL = "PARTIAL";

    /** 状态：全部失败。 */
    static final String STATUS_FAILED = "FAILED";

    /** 未识别到目标表的失败文案（逐字对齐设计 §5.2.1）。 */
    static final String MSG_NO_TABLE = "未识别到设备检修/建筑修缮估（概、结）算表";

    /** 项目建议书无法解析的失败文案（逐字对齐设计 §5.2.1）。 */
    static final String MSG_PROPOSAL_UNREADABLE = "项目建议书无法解析";

    /** 50% 阈值：未取到编码的行占比达到该值即触发黄条警示（需求异常处理）。 */
    static final BigDecimal WARNING_RATIO = new BigDecimal("50.00");

    /** 批量插入的分批大小（设计 §3.3 性能要求②：每 500 行一批）。 */
    static final int BATCH_SIZE = 500;

    /** 默认每页条数（设计 §5.2.2）。 */
    static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页条数上限（设计 §5.2.2「默认 20，上限 100」）。 */
    static final int MAX_PAGE_SIZE = 100;

    /** 造价文件类型（与 01 模块 {@code SW_FILE_TYPE} 一致）。 */
    private static final String[] COST_FILE_TYPES = {"ESTIMATE", "BUDGET", "SETTLEMENT"};

    /** 项目建议书类型（与 01 模块 {@code SW_FILE_TYPE} 一致）。 */
    private static final String[] PROPOSAL_FILE_TYPES = {"PROPOSAL", "FEASIBILITY"};

    /** 定额条目服务。 */
    @Autowired
    private ISwQuotaItemService swQuotaItemService;

    /** 工作量条目服务。 */
    @Autowired
    private ISwProposalItemService swProposalItemService;

    /** 工程服务（只读引用 01 的产物）。 */
    @Autowired
    private ISwProjectService swProjectService;

    /** 送审文件服务（只读引用 01 的产物）。 */
    @Autowired
    private ISwProjectFileService swProjectFileService;

    /** 定额表解析器（扩展点，本注入默认 xlsx 实现）。 */
    @Autowired
    private XlsxQuotaTableResolver xlsxQuotaTableResolver;

    /** 项目建议书正文读取器。 */
    @Autowired
    private ProposalTextReader proposalTextReader;

    /** 项目建议书工作量提取器。 */
    @Autowired
    private ProposalTextResolver proposalTextResolver;

    /** 电压等级裁决器。 */
    @Autowired
    private VoltageLevelResolver voltageLevelResolver;

    /**
     * 附件文件读取契约（由 01 侧 {@code SwAttachmentStore} 提供实现）。
     *
     * <p>本切片只依赖这个只读抽象，不直接触碰 01 的附件写入逻辑——
     * 保证 02 不越界写 01 领地，同时拿到「按 attId 取流」的能力。</p>
     */
    @Autowired
    private AttachmentFileStore attachmentFileStore;

    /**
     * 返回基类所需的定额条目 Service。
     *
     * @return 定额条目 Service
     */
    @Override
    protected ISwQuotaItemService getBaseService() {
        return swQuotaItemService;
    }

    /**
     * 定额条目查询区的下拉数据源（设计 §5.2.3 / §6.3 数据源绑定契约）。
     *
     * <p><b>四处一致性</b>：{@code dicItems[].name = "sourceTable"} 必须等于前端字段
     * {@code prop}、{@code selectUpdate["sourceTable"]} 的键；字典编码 {@code SW_QUOTA_SOURCE}
     * <b>只出现在后端</b>，不写入前端字段配置。取值与
     * {@code docs/sql/02-dict.sql} 的 {@code code_value} 逐字一致。</p>
     *
     * @param method 调用来源方法名（add / edit / index / load），由框架传入
     * @param model  当前模型，可为 {@code null}
     * @return 字典项列表，仅含 {@code sourceTable} 一项
     */
    @Override
    public java.util.List<com.bw.core.dto.BwDicItems> getDics(String method, SwQuotaItem model) {
        java.util.List<com.bw.core.dto.BwDicItems> items =
                new java.util.ArrayList<com.bw.core.dto.BwDicItems>();

        java.util.List<java.util.Map<String, String>> values =
                new java.util.ArrayList<java.util.Map<String, String>>();
        values.add(dictValue("TABLE_3A", "设备检修单位工程估算表（表三甲）"));
        values.add(dictValue("TABLE_3B", "建筑修缮单位工程估算表（表三乙）"));
        items.add(new com.bw.core.dto.BwDicItems("sourceTable", values));

        return items;
    }

    /**
     * 构造单个字典项取值，{@code value} 落库、{@code label} 展示。
     *
     * @param value 字典值（与 SQL 的 {@code code_value} 一致）
     * @param label 展示文本（与 SQL 的 {@code code_desc} 一致）
     * @return 字典项映射
     */
    private java.util.Map<String, String> dictValue(String value, String label) {
        java.util.Map<String, String> map = new java.util.LinkedHashMap<String, String>();
        map.put("value", value);
        map.put("label", label);
        return map;
    }

    /**
     * 触发一次工程信息提取（设计 §7.2 核心方法 / §5.2.1 接口 1）。
     *
     * <p><b>处理语义</b>：按 {@code mode} 决定提哪一类；同一事务内先删旧条目再插新条目。
     * 两类提取互不阻断：一类失败只把状态降为 {@code PARTIAL} 并记录该类的失败原因。</p>
     *
     * <p><b>入参语义</b>：{@code projectId} 必填；{@code mode} 为空按 {@code ALL} 处理，
     * 非法值同样退回 {@code ALL}（不因非法枚举阻断用户操作）。</p>
     *
     * <p><b>异常语义</b>：{@code projectId} 为空或工程不存在时抛
     * {@link IllegalArgumentException}，由 Controller 转成 {@code BwResult.fail}；
     * 解析阶段的业务失败<b>不抛异常</b>，通过返回体的 {@code status} / {@code failReason}
     * 表达（设计 §3.3 统一异常处理：提取是异步链路，失败用工程状态表达）。</p>
     *
     * <p><b>幂等</b>：同一工程重复调用结果一致，不会产生重复条目。</p>
     *
     * @param projectId 工程 ID，必填
     * @param mode      提取模式：ALL（默认）/ QUOTA / PROPOSAL
     * @return 提取回执，含两类行数、未取到编码行数与状态
     * @throws IllegalArgumentException 工程ID为空或工程不存在
     */
    @Transactional(rollbackFor = Exception.class)
    public ExtractRunResp extractAll(String projectId, String mode) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        SwProject project = swProjectService.findById(projectId);
        if (project == null) {
            throw new IllegalArgumentException("工程不存在：" + projectId);
        }

        String actualMode = normalizeMode(mode);
        long begin = System.currentTimeMillis();

        String quotaFail = null;
        String proposalFail = null;
        int quotaRows = 0;
        int proposalRows = 0;

        boolean runQuota = MODE_ALL.equals(actualMode) || MODE_QUOTA.equals(actualMode);
        boolean runProposal = MODE_ALL.equals(actualMode) || MODE_PROPOSAL.equals(actualMode);

        // 两类提取各自 try-catch：一类失败不阻断另一类（设计 §3.2）
        if (runQuota) {
            try {
                quotaRows = extractQuota(projectId);
            } catch (RuntimeException e) {
                quotaFail = resolveFailReason(e, MSG_NO_TABLE);
                LOG.warn("定额信息提取失败 projectId=" + projectId + ", 原因=" + e.getMessage());
            }
        }
        if (runProposal) {
            try {
                proposalRows = extractProposal(projectId);
            } catch (RuntimeException e) {
                proposalFail = resolveFailReason(e, MSG_PROPOSAL_UNREADABLE);
                LOG.warn("项目建议书信息提取失败 projectId=" + projectId + ", 原因=" + e.getMessage());
            }
        }

        int unmatched = swQuotaItemService.countUnmatchedCode(projectId);

        ExtractRunResp resp = new ExtractRunResp();
        resp.setProjectId(projectId);
        resp.setQuotaRowCount(quotaRows);
        resp.setProposalRowCount(proposalRows);
        resp.setUnmatchedCodeCount(unmatched);

        int executed = (runQuota ? 1 : 0) + (runProposal ? 1 : 0);
        int failed = (quotaFail == null ? 0 : 1) + (proposalFail == null ? 0 : 1);
        if (failed == 0) {
            resp.setStatus(STATUS_SUCCESS);
        } else if (failed >= executed) {
            resp.setStatus(STATUS_FAILED);
        } else {
            resp.setStatus(STATUS_PARTIAL);
        }
        resp.setFailReason(quotaFail != null ? quotaFail : proposalFail);

        LOG.info("工程造价信息提取结束 projectId=" + projectId + ", mode=" + actualMode
                + ", 定额行数=" + quotaRows + ", 工作量行数=" + proposalRows
                + ", 未取到编码行数=" + unmatched + ", 状态=" + resp.getStatus()
                + ", 耗时=" + (System.currentTimeMillis() - begin) + "ms");
        return resp;
    }

    /**
     * 提取定额条目（UC-001，BR-001~BR-004）。
     *
     * <p><b>步骤</b>：① 取未排除的造价文件；② 用 SAX 解析器定位表三甲/表三乙并逐行取数；
     * ③ 先按工程删旧条目，再分批插入新条目；④ 找不到目标表时抛异常由调用方置失败。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 插入的定额条目数（含未取到编码的被排除行，与概览口径一致）
     * @throws IllegalStateException 未找到可解析的造价文件或未识别到目标表
     */
    private int extractQuota(String projectId) {
        List<SwProjectFile> costFiles = findFilesByTypes(projectId, COST_FILE_TYPES);
        if (costFiles.isEmpty()) {
            throw new IllegalStateException(MSG_NO_TABLE);
        }

        List<QuotaTableResolver.QuotaRow> collected = new ArrayList<QuotaTableResolver.QuotaRow>();
        for (SwProjectFile file : costFiles) {
            java.io.File physical = resolvePhysicalFile(file);
            if (physical == null) {
                continue;
            }
            QuotaTableResolver.ResolveResult result = xlsxQuotaTableResolver.resolve(physical);
            if (!result.isSuccess()) {
                // 单文件失败不立即中断：同一工程可能有多个造价文件，全部失败才判失败
                LOG.info("造价文件未取到定额表 projectId=" + projectId
                        + ", file=" + file.getFileName() + ", 原因=" + result.getFailReason());
                continue;
            }
            collected.addAll(result.getRows());
        }

        if (collected.isEmpty()) {
            throw new IllegalStateException(MSG_NO_TABLE);
        }

        // 先删后插：同一事务内完成，保证重复提取不产生两份数据（设计 §3.3 ①）
        swQuotaItemService.deleteByProjectId(projectId);

        Date now = new Date();
        SysUser user = currentUser();
        List<SwQuotaItem> entities = new ArrayList<SwQuotaItem>(collected.size());
        for (QuotaTableResolver.QuotaRow row : collected) {
            entities.add(toQuotaEntity(projectId, row, user, now));
        }
        batchInsertQuota(entities);

        LOG.info("定额信息提取完成 projectId=" + projectId
                + ", 来源表行数=" + collected.size()
                + ", 未取到编码行数=" + countUnmatchedIn(entities));
        return entities.size();
    }

    /**
     * 解析该工程全部造价文件，返回<b>含 BR-002 四列单价</b>的原始行
     * （设计 04 §7.2「04 直接读 02 的 {@code QuotaTableResolver} 解析结果，同一进程内传递」）。
     *
     * <p><b>存在意义</b>：{@code t_sw_quota_item} 表结构<b>不含</b>「配件单价 / 单价-未计价材料 /
     * 建筑配件单价 / 未计价材料单价」四列（02 的成本对比口径不需要它们，且本期不得改表结构）。
     * 而 04 的 BR-002 判定必须依赖这四列，故 04 不能只读库表，需经本方法回到解析层取值。</p>
     *
     * <p><b>不落库、无副作用</b>：只做「取文件 → 解析 → 返回行」，不写任何表，
     * 因此可由 04 在自身事务内安全调用。</p>
     *
     * <p><b>失败语义</b>：无造价文件或全部文件解析失败时返回<b>空列表</b>（不抛异常）——
     * 是否算失败由调用方按自身用例决定（04 侧会把「无材料行」表达为 0 行而非失败）。</p>
     *
     * <p><b>性能</b>：只在 04 触发匹配时调用一次，且复用 02 已有的 SAX 流式解析器，
     * 不重复实现解析逻辑（设计 04 §3.3 性能要求①）。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 解析出的原始行（含四列单价）；无文件或解析失败时为空列表（非 {@code null}）
     */
    public List<QuotaTableResolver.QuotaRow> resolveMaterialSourceRows(String projectId) {
        List<QuotaTableResolver.QuotaRow> collected = new ArrayList<QuotaTableResolver.QuotaRow>();
        if (projectId == null || projectId.trim().isEmpty()) {
            return collected;
        }
        List<SwProjectFile> costFiles = findFilesByTypes(projectId, COST_FILE_TYPES);
        if (costFiles.isEmpty()) {
            return collected;
        }
        for (SwProjectFile file : costFiles) {
            java.io.File physical = resolvePhysicalFile(file);
            if (physical == null) {
                continue;
            }
            QuotaTableResolver.ResolveResult result = xlsxQuotaTableResolver.resolve(physical);
            if (!result.isSuccess()) {
                LOG.info("材料匹配取源行时文件不可解析 projectId=" + projectId
                        + ", file=" + file.getFileName() + ", 原因=" + result.getFailReason());
                continue;
            }
            collected.addAll(result.getRows());
        }
        return collected;
    }

    /**
     * 提取工作量条目（UC-002，BR-005~BR-007）。
     *
     * <p><b>步骤</b>：① 取项目建议书 / 可研文件；② 读正文；③ 定位技术实施方案章节并
     * 按关键字取工作量；④ 先删后插落库。</p>
     *
     * <p><b>不阻断语义</b>：未找到技术实施方案段落时<b>不抛异常</b>，返回 0 条，
     * 由概览把 {@code hasTechPlan} 置 {@code false}（需求 UC-002「不阻断」）；
     * 只有「有文件但一字都读不出」才判为解析失败。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 插入的工作量条目数
     * @throws IllegalStateException 项目建议书文件存在但正文完全无法读取
     */
    private int extractProposal(String projectId) {
        List<SwProjectFile> proposalFiles = findFilesByTypes(projectId, PROPOSAL_FILE_TYPES);
        if (proposalFiles.isEmpty()) {
            // 无项目建议书文件不是失败：该工程本就没有 UC-002 输入
            swProposalItemService.deleteByProjectId(projectId);
            return 0;
        }

        boolean anyReadable = false;
        List<ProposalTextResolver.ProposalEntry> entries = new ArrayList<ProposalTextResolver.ProposalEntry>();
        String sourceFileId = null;

        for (SwProjectFile file : proposalFiles) {
            java.io.File physical = resolvePhysicalFile(file);
            if (physical == null) {
                continue;
            }
            List<String> paragraphs = proposalTextReader.readParagraphs(physical);
            if (paragraphs == null || paragraphs.isEmpty()) {
                LOG.info("项目建议书正文为空 projectId=" + projectId + ", file=" + file.getFileName());
                continue;
            }
            anyReadable = true;
            List<ProposalTextResolver.ProposalEntry> found = proposalTextResolver.resolve(paragraphs);
            if (!found.isEmpty() && sourceFileId == null) {
                sourceFileId = file.getId();
            }
            entries.addAll(found);
        }

        if (!anyReadable) {
            throw new IllegalStateException(MSG_PROPOSAL_UNREADABLE);
        }

        // 先删后插（设计 §3.3 ①）
        swProposalItemService.deleteByProjectId(projectId);
        if (entries.isEmpty()) {
            return 0;
        }

        Date now = new Date();
        SysUser user = currentUser();
        List<SwProposalItem> entities = new ArrayList<SwProposalItem>(entries.size());
        for (ProposalTextResolver.ProposalEntry entry : entries) {
            entities.add(toProposalEntity(projectId, sourceFileId, entry, user, now));
        }
        batchInsertProposal(entities);
        return entities.size();
    }

    /**
     * 定额条目分页查询（设计 §5.2.2，供 Controller 覆盖 {@code load} 使用）。
     *
     * <p><b>入参语义</b>：{@code query} 承载筛选条件与分页参数——
     * {@code projectId} / {@code sourceTable} / {@code quotaCode} 精确，
     * {@code itemName} 模糊；页码 {@code pageOffset} / {@code pageSize} 经基类折算为
     * {@code beginNum} / {@code pageSize} 后生效。</p>
     *
     * <p><b>关键边界</b>（R1-1）：{@code pageOffset} 小于 1 由框架 setter 归一为第 1 页，
     * 行偏移按 {@code (页码 - 1) × pageSize} 折算；{@code pageSize} 超过
     * {@link #MAX_PAGE_SIZE} 时夹到上限，避免一次拉全表（设计 §5.2.2 上限 100）。</p>
     *
     * @param query 查询条件 + 分页参数，可为 {@code null}
     * @return 分页结果，{@code items} 为视图对象列表，{@code count} 为总数
     */
    public com.bw.core.dto.PageResp<com.bw.test.extract.dto.QuotaItemVO> loadQuotaItems(SwQuotaItem query) {
        SwQuotaItem condition = query == null ? new SwQuotaItem() : query;
        applyPaging(condition);

        int count = swQuotaItemService.queryCount(condition);
        List<SwQuotaItem> rows = swQuotaItemService.queryPage(condition);

        List<com.bw.test.extract.dto.QuotaItemVO> items =
                new ArrayList<com.bw.test.extract.dto.QuotaItemVO>();
        if (rows != null) {
            for (SwQuotaItem row : rows) {
                items.add(toQuotaVO(row));
            }
        }
        com.bw.core.dto.PageResp<com.bw.test.extract.dto.QuotaItemVO> page =
                new com.bw.core.dto.PageResp<com.bw.test.extract.dto.QuotaItemVO>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 工作量条目分页查询（设计 §5.2.5，供 Controller 覆盖 {@code load} 使用）。
     *
     * <p><b>入参语义</b>：{@code projectId} 精确、{@code workItem} 模糊；
     * 分页参数语义与定额条目一致。</p>
     *
     * @param query 查询条件 + 分页参数，可为 {@code null}
     * @return 分页结果，{@code items} 为视图对象列表，{@code count} 为总数
     */
    public com.bw.core.dto.PageResp<com.bw.test.extract.dto.ProposalItemVO> loadProposalItems(
            SwProposalItem query) {
        SwProposalItem condition = query == null ? new SwProposalItem() : query;
        applyPaging(condition);

        int count = swProposalItemService.queryCount(condition);
        List<SwProposalItem> rows = swProposalItemService.queryPage(condition);

        List<com.bw.test.extract.dto.ProposalItemVO> items =
                new ArrayList<com.bw.test.extract.dto.ProposalItemVO>();
        if (rows != null) {
            for (SwProposalItem row : rows) {
                items.add(toProposalVO(row));
            }
        }
        com.bw.core.dto.PageResp<com.bw.test.extract.dto.ProposalItemVO> page =
                new com.bw.core.dto.PageResp<com.bw.test.extract.dto.ProposalItemVO>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 统一夹逼分页参数并折算 SQL 行偏移（列表查询共用）。
     *
     * <p><b>口径（LARI-10 R1-1）</b>：{@code pageOffset}（1-based 页码，框架
     * {@code BaseModel} 与前端 BwTable 的既有键名）优先折算
     * {@code (页码 - 1) × pageSize}；{@code beginNum} 仅作行偏移兜底——它在
     * {@code BaseModel} 上是 {@code @JsonIgnore}，前端绑定不到，只可能是进程内调用方
     * 直传的行偏移。与 S6 {@code SwResultAppService#normalizeBeginNum} 口径一致。</p>
     *
     * @param condition 承载分页参数的模型，非空
     */
    private void applyPaging(com.bw.core.model.BaseModel condition) {
        int pageSize = condition.getPageSize() == null
                ? DEFAULT_PAGE_SIZE : condition.getPageSize().intValue();
        if (pageSize < 1) {
            pageSize = DEFAULT_PAGE_SIZE;
        }
        if (pageSize > MAX_PAGE_SIZE) {
            pageSize = MAX_PAGE_SIZE;
        }
        // pageOffset（页码）优先折算行偏移；beginNum 只在页码停在第 1 页时作行偏移兜底
        condition.setBeginNum(Integer.valueOf(PageParamSupport.resolveRowOffset(
                condition.getPageOffset(), condition.getBeginNum(), pageSize)));
        condition.setPageSize(Integer.valueOf(pageSize));
    }

    /**
     * 定额条目实体转列表视图对象，隐藏内部列（设计 §6.2「明确不进入前端的字段」）。
     *
     * @param entity 定额条目实体，非空
     * @return 列表行视图对象
     */
    private com.bw.test.extract.dto.QuotaItemVO toQuotaVO(SwQuotaItem entity) {
        com.bw.test.extract.dto.QuotaItemVO vo = new com.bw.test.extract.dto.QuotaItemVO();
        vo.setId(entity.getId());
        vo.setSourceTable(entity.getSourceTable());
        vo.setQuotaCode(entity.getQuotaCode());
        vo.setItemName(entity.getItemName());
        vo.setUnit(entity.getUnit());
        vo.setQuantity(entity.getQuantity());
        vo.setRepairFee(entity.getRepairFee());
        vo.setLaborFee(entity.getLaborFee());
        vo.setMachineFee(entity.getMachineFee());
        vo.setDataIssue(entity.getDataIssue());
        return vo;
    }

    /**
     * 工作量条目实体转列表视图对象，隐藏 {@code keyword} 与内部关联字段。
     *
     * @param entity 工作量条目实体，非空
     * @return 列表行视图对象
     */
    private com.bw.test.extract.dto.ProposalItemVO toProposalVO(SwProposalItem entity) {
        com.bw.test.extract.dto.ProposalItemVO vo = new com.bw.test.extract.dto.ProposalItemVO();
        vo.setId(entity.getId());
        vo.setWorkItem(entity.getWorkItem());
        vo.setKeyword(entity.getKeyword());
        vo.setWorkQty(entity.getWorkQty());
        vo.setWorkUnit(entity.getWorkUnit());
        vo.setSourceText(entity.getSourceText());
        vo.setDataIssue(entity.getDataIssue());
        return vo;
    }

    /**
     * 查询提取概览（设计 §5.2.7 接口 7 / UC-001 的 50% 阈值警示）。
     *
     * <p><b>占比口径</b>：{@code unmatchedCodeCount / quotaRowCount * 100}，两位小数；
     * 分母为 0 时占比按 0 且不告警。占比 <b>≥ 50%</b> 触发黄条。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 概览对象
     * @throws IllegalArgumentException 工程ID为空
     */
    public ExtractOverviewVO overview(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }

        int quotaRows = swQuotaItemService.countByProjectId(projectId);
        int unmatched = swQuotaItemService.countUnmatchedCode(projectId);
        int proposalRows = swProposalItemService.countByProjectId(projectId);

        ExtractOverviewVO vo = new ExtractOverviewVO();
        vo.setQuotaRowCount(quotaRows);
        vo.setUnmatchedCodeCount(unmatched);
        vo.setProposalRowCount(proposalRows);

        BigDecimal ratio = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (quotaRows > 0) {
            ratio = new BigDecimal(unmatched)
                    .multiply(new BigDecimal("100"))
                    .divide(new BigDecimal(quotaRows), 2, RoundingMode.HALF_UP);
        }
        vo.setUnmatchedRatio(ratio);

        boolean warn = quotaRows > 0 && ratio.compareTo(WARNING_RATIO) >= 0;
        vo.setShowYellowWarning(warn);
        if (warn) {
            vo.setWarningText("本次有 " + unmatched + " 行未取到定额编码，请核对表格结构");
        }

        vo.setHasTechPlan(proposalRows > 0);
        return vo;
    }

    /**
     * 查询「未取到定额编码」的行清单（设计 §5.2.4 接口 4）。
     *
     * @param projectId 工程 ID，必填
     * @return 未取到编码的行列表；无数据时返回空列表
     * @throws IllegalArgumentException 工程ID为空
     */
    public List<com.bw.test.extract.dto.UnmatchedCodeVO> unmatchedCode(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        List<SwQuotaItem> rows = swQuotaItemService.queryUnmatchedCode(projectId);
        List<com.bw.test.extract.dto.UnmatchedCodeVO> items =
                new ArrayList<com.bw.test.extract.dto.UnmatchedCodeVO>();
        if (rows == null) {
            return items;
        }
        for (SwQuotaItem row : rows) {
            com.bw.test.extract.dto.UnmatchedCodeVO vo = new com.bw.test.extract.dto.UnmatchedCodeVO();
            vo.setRowNo(row.getRowNo());
            vo.setSourceTable(row.getSourceTable());
            vo.setItemName(row.getItemName());
            vo.setUnit(row.getUnit());
            vo.setQuantity(row.getQuantity());
            vo.setReason(defaultReason(row.getDataIssue()));
            items.add(vo);
        }
        return items;
    }

    /**
     * 把解析出的一行定额数据转成落库实体，并完成数值解析与异常标注。
     *
     * <p><b>标注规则（设计 §7.2 extractQuota 步骤 3~4）</b>：
     * 汇总行 / 无编码行写入 {@code data_issue} 对应原因；数值列解析失败时该列置空
     * 并追加「数值格式异常」，行保留不丢弃。定额编码归一后若与原值不同，
     * 追加「编码已规范化」（设计 §12.1 风险 5）。</p>
     *
     * @param projectId 工程 ID
     * @param row       解析行
     * @param user      当前登录用户，可为 {@code null}
     * @param now       当前时间
     * @return 定额条目实体
     */
    private SwQuotaItem toQuotaEntity(String projectId, QuotaTableResolver.QuotaRow row,
                                      SysUser user, Date now) {
        SwQuotaItem entity = new SwQuotaItem();
        entity.setId(newId());
        entity.setProjectId(projectId);
        entity.setSourceTable(row.getSourceTable());
        entity.setQuotaCode(ExtractTextUtils.truncate(row.getQuotaCode(), 100));
        entity.setItemName(ExtractTextUtils.truncate(row.getItemName(), 500));
        entity.setUnit(ExtractTextUtils.truncate(row.getUnit(), 50));
        entity.setRowNo(row.getRowNo());

        String issue = row.getRowReason();

        // 数量：解析失败置空并标注（行保留）
        BigDecimal quantity = ExtractTextUtils.parseQuantity(row.getQuantity());
        if (quantity == null && notBlank(row.getQuantity())) {
            issue = ExtractTextUtils.mergeIssue(issue, "数值格式异常");
        }
        entity.setQuantity(quantity);

        BigDecimal repairFee = ExtractTextUtils.parseAmount(row.getRepairFee());
        if (repairFee == null && notBlank(row.getRepairFee())) {
            issue = ExtractTextUtils.mergeIssue(issue, "数值格式异常");
        }
        entity.setRepairFee(repairFee);

        entity.setLaborFee(parseAmountQuietly(row.getLaborFee()));
        entity.setMaterialFee(parseAmountQuietly(row.getMaterialFee()));
        entity.setMachineFee(parseAmountQuietly(row.getMachineFee()));
        entity.setTotalFee(parseAmountQuietly(row.getTotalFee()));
        entity.setRepairUnitPrice(parseAmountQuietly(row.getRepairUnitPrice()));

        entity.setDataIssue(ExtractTextUtils.truncate(issue, 200));

        // 审计字段（步骤 6：以实际列 creator / creator_user_id / create_time / update_time 赋值）
        if (user != null) {
            entity.setCreator(ExtractTextUtils.truncate(user.getLoginName(), 50));
            entity.setCreatorUserId(ExtractTextUtils.truncate(user.getUserId(), 40));
        }
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        return entity;
    }

    /**
     * 把提取到的一条工作量条目转成落库实体。
     *
     * @param projectId    工程 ID
     * @param sourceFileId 来源文件 ID，可为 {@code null}
     * @param entry        提取条目
     * @param user         当前登录用户，可为 {@code null}
     * @param now          当前时间
     * @return 工作量条目实体
     */
    private SwProposalItem toProposalEntity(String projectId, String sourceFileId,
                                            ProposalTextResolver.ProposalEntry entry,
                                            SysUser user, Date now) {
        SwProposalItem entity = new SwProposalItem();
        entity.setId(newId());
        entity.setProjectId(projectId);
        entity.setSourceFileId(sourceFileId);
        entity.setWorkItem(ExtractTextUtils.truncate(entry.getWorkItem(), 500));
        entity.setKeyword(ExtractTextUtils.truncate(entry.getKeyword(), 200));
        entity.setWorkQty(entry.getWorkQty());
        entity.setWorkUnit(ExtractTextUtils.truncate(entry.getWorkUnit(), 50));
        entity.setSourceText(ExtractTextUtils.truncate(entry.getSourceText(), 1000));
        entity.setDataIssue(ExtractTextUtils.truncate(entry.getDataIssue(), 200));
        entity.setRowNo(entry.getRowNo());

        if (user != null) {
            entity.setCreator(ExtractTextUtils.truncate(user.getLoginName(), 50));
            entity.setCreatorUserId(ExtractTextUtils.truncate(user.getUserId(), 40));
        }
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        return entity;
    }

    /**
     * 分批插入定额条目（每 {@link #BATCH_SIZE} 行一批，设计 §3.3 性能要求②）。
     *
     * @param entities 待插入实体列表，非空
     */
    private void batchInsertQuota(List<SwQuotaItem> entities) {
        for (int from = 0; from < entities.size(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE, entities.size());
            swQuotaItemService.batchAdd(new ArrayList<SwQuotaItem>(entities.subList(from, to)));
        }
    }

    /**
     * 分批插入工作量条目。
     *
     * @param entities 待插入实体列表，非空
     */
    private void batchInsertProposal(List<SwProposalItem> entities) {
        for (int from = 0; from < entities.size(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE, entities.size());
            swProposalItemService.batchAdd(new ArrayList<SwProposalItem>(entities.subList(from, to)));
        }
    }

    /**
     * 统计实体中「未取到定额编码」的行数（仅用于日志，口径与概览一致）。
     *
     * @param entities 实体列表
     * @return 未取到编码的行数
     */
    private int countUnmatchedIn(List<SwQuotaItem> entities) {
        int count = 0;
        for (SwQuotaItem entity : entities) {
            if (entity.getQuotaCode() == null) {
                count++;
            }
        }
        return count;
    }

    /**
     * 按文件类型查询该工程中未被排除的文件（只读引用 01 的 {@code t_sw_project_file}）。
     *
     * @param projectId 工程 ID
     * @param types     文件类型编码数组
     * @return 命中的文件列表；无命中时为空列表
     */
    private List<SwProjectFile> findFilesByTypes(String projectId, String[] types) {
        List<SwProjectFile> result = new ArrayList<SwProjectFile>();
        List<SwProjectFile> all = swProjectFileService.findByProjectId(projectId);
        if (all == null) {
            return result;
        }
        for (SwProjectFile file : all) {
            // 被造价文件择一规则排除的文件不参与提取
            if (file.getIsExcluded() != null && file.getIsExcluded().intValue() == 1) {
                continue;
            }
            for (String type : types) {
                if (type.equals(file.getFileType())) {
                    result.add(file);
                    break;
                }
            }
        }
        return result;
    }

    /**
     * 定位送审文件的物理内容，供解析器读取。
     *
     * <p><b>作用</b>：把「业务表里的一行送审文件」翻译成「可读的本地文件」。
     * 实现走<b>唯一的附件路径</b>：01 在导入解析阶段已把文件写入框架附件表
     * {@code bw_attr_file}，并把附件 ID 落在 {@code t_sw_project_file.att_id}；
     * 本方法按该 {@code attId} 从 {@link AttachmentFileStore} 取流并落成临时文件。</p>
     *
     * <p><b>为什么不保留「按相对路径直读」的兜底</b>（本单核查结论）：<br>
     * {@code folder_path} 存的是<b>压缩包内相对路径</b>，相对 JVM 工作目录解析必然不存在；
     * 旧实现因此恒返回 {@code null}，导致 {@code extractAll} 恒判「未识别到造价文件」，
     * UC-001 整条路径实质失效。保留该兜底会让「取不到文件」这个故障静默地伪装成
     * 「路径没配好」，反而掩盖 {@code att_id} 未落库的真实缺陷。
     * 因此 {@code att_id} 为空即视为该文件不可提取，由上层按设计文案判失败——
     * 故障点单一且可诊断。</p>
     *
     * <p><b>关键边界</b>：{@code attId} 为空、附件不存在、取流或写盘失败
     * 都返回 {@code null}，由调用方跳过该文件，
     * <b>不因单个文件缺失而整体失败</b>（设计 02 §3.3 可用性）。</p>
     *
     * <p><b>临时文件生命周期</b>：由附件流落成的临时文件登记在
     * {@code deleteOnExit}，随 JVM 退出清理；单次提取内不重复删除，
     * 避免同一工程多个解析器复读时文件已消失。</p>
     *
     * @param file 送审文件记录，可为 {@code null}
     * @return 可读的磁盘文件；无法定位时返回 {@code null}
     */
    private java.io.File resolvePhysicalFile(SwProjectFile file) {
        if (file == null) {
            return null;
        }
        return materializeFromAttachment(file);
    }

    /**
     * 把附件流落成本地临时文件，供只认 {@code File} 的解析器读取。
     *
     * <p><b>为什么落文件而不是改解析器吃流</b>：{@code QuotaTableResolver} 与
     * {@code ProposalTextReader} 的既有契约都是 {@code File}（且已各有单测覆盖），
     * 为本次接线改造解析器签名会放大回归面；落一次临时文件是最小改动路径。</p>
     *
     * <p><b>边界</b>：{@code attId} 为空、流取不到、写盘失败都返回 {@code null} 并记日志，
     * <b>不抛异常</b>——调用方按「此文件跳过」处理。</p>
     *
     * @param file 送审文件记录，非空
     * @return 临时文件；取不到时为 {@code null}
     */
    private java.io.File materializeFromAttachment(SwProjectFile file) {
        String attId = file.getAttId();
        if (attId == null || attId.trim().isEmpty()) {
            return null;
        }

        java.io.InputStream in = null;
        java.io.OutputStream out = null;
        try {
            in = attachmentFileStore.openStream(attId);
            if (in == null) {
                LOG.info("附件流缺失，退回路径直读 attId=" + attId
                        + ", file=" + file.getFileName());
                return null;
            }

            // 临时文件后缀必须保留，解析器按扩展名分流（xlsx / xls / docx / doc）
            String suffix = resolveSuffix(file, attId);
            java.io.File temp = java.io.File.createTempFile("sw_ext_", suffix);
            temp.deleteOnExit();

            out = new java.io.FileOutputStream(temp);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
            return temp;
        } catch (java.io.IOException e) {
            LOG.warn("附件落临时文件失败 attId=" + attId + "，原因=" + e.getMessage());
            return null;
        } catch (RuntimeException e) {
            LOG.warn("附件落临时文件异常 attId=" + attId + "，原因=" + e.getMessage());
            return null;
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    /**
     * 决定临时文件的扩展名：业务表 {@code file_ext} 优先，其次附件原名，最后用空后缀。
     *
     * <p><b>边界</b>：三处都取不到时返回空串，解析器会因无法按扩展名分流而判失败——
     * 这比猜一个错误后缀更安全（猜 {@code .xlsx} 会让 docx 走 xlsx 分支报错）。</p>
     *
     * @param file  送审文件记录，非空
     * @param attId 附件 ID，非空
     * @return 带前导点的扩展名（如 {@code .xlsx}）；无法判定时返回空串
     */
    private String resolveSuffix(SwProjectFile file, String attId) {
        String ext = file.getFileExt();
        if (notBlank(ext)) {
            return "." + ext.trim().toLowerCase();
        }
        String attName = attachmentFileStore.fileName(attId);
        if (notBlank(attName)) {
            int dot = attName.lastIndexOf('.');
            if (dot >= 0 && dot < attName.length() - 1) {
                return "." + attName.substring(dot + 1).toLowerCase();
            }
        }
        return "";
    }

    /**
     * 静默关闭流，关闭失败不抛出。
     *
     * @param closeable 待关闭对象，可为 {@code null}
     */
    private void closeQuietly(java.io.Closeable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (java.io.IOException ignored) {
            // 关闭失败不影响业务结果
        }
    }

    /**
     * 把异常归一为需求规定的失败文案（设计 §5.2.1 失败文案表）。
     *
     * @param e       捕获到的异常
     * @param fallback 无明确文案时的兜底文案
     * @return 用户可见的失败原因
     */
    private String resolveFailReason(RuntimeException e, String fallback) {
        String message = e == null ? null : e.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return fallback;
        }
        // 已是我们自己抛出的需求文案时原样透出
        if (message.contains("未识别到") || message.contains("无法解析") || message.contains("无法打开")) {
            return message;
        }
        return fallback;
    }

    /**
     * 归一提取模式：空值或非法值退回 {@code ALL}。
     *
     * @param mode 原始模式
     * @return 归一后的模式
     */
    private String normalizeMode(String mode) {
        if (mode == null) {
            return MODE_ALL;
        }
        String upper = mode.trim().toUpperCase();
        if (MODE_QUOTA.equals(upper) || MODE_PROPOSAL.equals(upper)) {
            return upper;
        }
        return MODE_ALL;
    }

    /**
     * 把 {@code data_issue} 里的排除原因还原成弹窗的「原因」列。
     *
     * @param dataIssue 数据标注，可为 {@code null}
     * @return 原因文案；无法判定时返回「无定额编码」
     */
    private String defaultReason(String dataIssue) {
        if (dataIssue != null && dataIssue.contains("汇总行")) {
            return "汇总行";
        }
        return "无定额编码";
    }

    /**
     * 解析金额列，失败时返回 {@code null}（不标注异常，避免同一行重复标注）。
     *
     * @param text 原始文本
     * @return 解析出的金额或 {@code null}
     */
    private BigDecimal parseAmountQuietly(String text) {
        return ExtractTextUtils.parseAmount(text);
    }

    /**
     * 判定文本非空白。
     *
     * @param text 文本，可为 {@code null}
     * @return {@code true} 表示非空白
     */
    private boolean notBlank(String text) {
        return text != null && !text.trim().isEmpty();
    }

    /**
     * 生成 32 位主键。
     *
     * @return 主键字符串
     */
    private String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 供单元测试替换当前用户读取，避免对静态 {@link SysUserUtil} 的强依赖。
     *
     * @return 当前登录用户，可能为 {@code null}
     */
    SysUser currentUser() {
        return SysUserUtil.getUser();
    }
}
