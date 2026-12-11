package com.bw.test.matchjob.txn;

import com.bw.biz.extract.model.SwProposalItem;
import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.biz.extract.service.ISwProposalItemService;
import com.bw.biz.extract.service.ISwQuotaItemService;
import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.biz.matchjob.service.ISwJobMatchService;
import com.bw.biz.matchjob.service.ISwStdJobRefService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.BwDicItems;
import com.bw.core.dto.PageResp;
import com.bw.core.txn.BaseAppServiceImpl;
import com.bw.core.user.SysUser;
import com.bw.core.user.SysUserUtil;
import com.bw.test.matchjob.dto.CandidateVO;
import com.bw.test.matchjob.dto.JobMatchVO;
import com.bw.test.matchjob.dto.MatchRunResp;
import com.bw.test.matchjob.dto.MatchSummaryVO;
import com.bw.test.matchjob.dto.UnmatchedVO;
import com.bw.test.matchjob.support.KeywordMatcher;
import com.bw.test.matchjob.support.QuotaCodeMatcher;
import com.bw.test.matchjob.support.StdJob;
import com.bw.test.matchjob.support.StandardJobProvider;
import com.bw.test.submission.support.PageParamSupport;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 标准作业条目匹配应用服务（事务层），承担 UC-001 / UC-002 / UC-003 的用例编排
 * （设计 03 §7.1 AppService / §7.2 核心方法）。
 *
 * <p><b>职责边界</b>：本类只做「用例编排 + 事务边界 + 参数校验 + 落库 + VO 投影」，
 * 不做匹配算法——那在 {@code com.bw.test.matchjob.support} 的
 * {@link QuotaCodeMatcher} / {@link KeywordMatcher}；也不直接访问 DAO，
 * 一律经 test-biz 的 Service。数据源经 {@link StandardJobProvider} 抽象，
 * 业务层<b>不知道</b>条目来自本地表还是未来的三库直连。</p>
 *
 * <h3>幂等（设计 §3.3 ①/②/⑤，机制选型 = 「先删后插 + 事务」）</h3>
 * <p>同一工程重复匹配时，先按 {@code projectId} 物理删除旧匹配结果再插新结果，
 * 整个 {@link #matchAll} 在同一个事务内完成 → 不会产生两份数据。
 * 本表的幂等单元是「工程」而非「请求」，故不使用唯一索引
 * （{@code (project_id, source_type, source_id)} 不建 UK，因为源条目本身可重算）。
 * 两类匹配也<b>共用同一个事务</b>，任一失败整体回滚——同时满足 BR-008
 * 「不落部分结果」与需求异常处理「标准作业库不可用时该工程整体失败」。</p>
 *
 * <h3>库不可用 = 整体失败（设计 §3.3 可用性 / §5.2.1 失败文案）</h3>
 * <p>{@code provider.isAvailable()} 为 {@code false} 时抛 {@link IllegalStateException}
 * 并带需求文案，事务回滚，工程无任何匹配结果落库。<b>不降级为</b>「全部标 UNMATCHED」——
 * 那会把「库不可用」伪装成「真的没匹配上」，让人误判数据质量问题。</p>
 *
 * <h3>BR-004「缺电压等级不过滤」</h3>
 * <p>工程 {@code voltageLevel} 为空时，{@link QuotaCodeMatcher} 的第一级取舍直接跳过，
 * <b>不</b>据此判未匹配。本类只负责把工程电压等级透传下去，判定在匹配器内。
 * 设备类型当前无来源列（{@code t_sw_project} 无该字段），故传 {@code null} 同理跳过第二级。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwJobMatchAppService extends BaseAppServiceImpl<SwJobMatch> {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(SwJobMatchAppService.class);

    /** 匹配模式：两类都匹配（默认）。 */
    public static final String MODE_ALL = "ALL";

    /** 匹配模式：只匹配定额条目。 */
    public static final String MODE_QUOTA = "QUOTA";

    /** 匹配模式：只匹配工作量条目。 */
    public static final String MODE_PROPOSAL = "PROPOSAL";

    /** 来源类型：定额条目（字典 {@code SW_MATCH_SOURCE}）。 */
    public static final String SOURCE_QUOTA = "QUOTA";

    /** 来源类型：技术实施方案（字典 {@code SW_MATCH_SOURCE}）。 */
    public static final String SOURCE_PROPOSAL = "PROPOSAL";

    /** 匹配状态：已匹配（字典 {@code SW_MATCH_STATUS}）。 */
    public static final String STATUS_MATCHED = "MATCHED";

    /** 匹配状态：未匹配（字典 {@code SW_MATCH_STATUS}）。 */
    public static final String STATUS_UNMATCHED = "UNMATCHED";

    /** 执行状态：成功。 */
    static final String RUN_SUCCESS = "SUCCESS";

    /** 执行状态：失败。 */
    static final String RUN_FAILED = "FAILED";

    /** 失败文案：标准作业价库不可用（逐字对齐设计 §5.2.1 失败文案表）。 */
    public static final String MSG_QUOTA_LIB_DOWN = "标准作业价库不可用，匹配未执行";

    /** 失败文案：标准作业库不可用（逐字对齐设计 §5.2.1 失败文案表）。 */
    public static final String MSG_PROPOSAL_LIB_DOWN = "标准作业库不可用，工作量匹配未执行";

    /** 批量插入的分批大小（设计 §3.3 性能要求③：每 500 条一批）。 */
    static final int BATCH_SIZE = 500;

    /** 默认每页条数（设计 §5.2.2）。 */
    static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页条数上限（设计 §5.2.2「默认 20，上限 100」）。 */
    static final int MAX_PAGE_SIZE = 100;

    /** 匹配结果服务。 */
    @Autowired
    private ISwJobMatchService swJobMatchService;

    /** 标准作业条目服务（只读引用，供候选回查与标准条目查询）。 */
    @Autowired
    private ISwStdJobRefService swStdJobRefService;

    /** 定额条目服务（只读引用 02 的产物）。 */
    @Autowired
    private ISwQuotaItemService swQuotaItemService;

    /** 工作量条目服务（只读引用 02 的产物）。 */
    @Autowired
    private ISwProposalItemService swProposalItemService;

    /** 工程服务（只读引用 01 的产物，取电压等级）。 */
    @Autowired
    private ISwProjectService swProjectService;

    /** 标准作业条目数据源适配器（核心扩展点）。 */
    @Autowired
    private StandardJobProvider standardJobProvider;

    /** 定额编码匹配器（BR-001 / BR-002）。 */
    @Autowired
    private QuotaCodeMatcher quotaCodeMatcher;

    /** 关键字匹配器（BR-005 / BR-006）。 */
    @Autowired
    private KeywordMatcher keywordMatcher;

    /**
     * 返回基类所需的匹配结果 Service。
     *
     * @return 匹配结果 Service
     */
    @Override
    protected ISwJobMatchService getBaseService() {
        return swJobMatchService;
    }

    /**
     * 匹配结果查询区的下拉数据源（设计 §5.2.3 / §6.3 数据源绑定契约）。
     *
     * <p><b>四处一致性</b>：{@code dicItems[].name} 必须等于前端字段 {@code prop} 与
     * {@code selectUpdate[prop]} 的键，即 {@code sourceType} 与 {@code matchStatus}；
     * 字典编码 {@code SW_MATCH_SOURCE} / {@code SW_MATCH_STATUS} <b>只出现在后端</b>
     * 与 {@code docs/sql/02-dict.sql}，不写入前端字段配置。取值与字典
     * {@code code_value} 逐字一致。</p>
     *
     * @param method 调用来源方法名（add / edit / index / load），由框架传入
     * @param model  当前模型，可为 {@code null}
     * @return 字典项列表，含 sourceType 与 matchStatus 两项
     */
    @Override
    public List<BwDicItems> getDics(String method, SwJobMatch model) {
        List<BwDicItems> items = new ArrayList<BwDicItems>();

        List<Map<String, String>> sourceTypeValues = new ArrayList<Map<String, String>>();
        sourceTypeValues.add(dictValue(SOURCE_QUOTA, "定额条目"));
        sourceTypeValues.add(dictValue(SOURCE_PROPOSAL, "技术实施方案"));
        items.add(new BwDicItems("sourceType", sourceTypeValues));

        List<Map<String, String>> matchStatusValues = new ArrayList<Map<String, String>>();
        matchStatusValues.add(dictValue(STATUS_MATCHED, "已匹配"));
        matchStatusValues.add(dictValue(STATUS_UNMATCHED, "未匹配"));
        items.add(new BwDicItems("matchStatus", matchStatusValues));

        return items;
    }

    /**
     * 构造单个字典项取值，{@code value} 落库、{@code label} 展示。
     *
     * @param value 字典值（与 SQL 的 {@code code_value} 一致）
     * @param label 展示文本（与 SQL 的 {@code code_desc} 一致）
     * @return 字典项映射
     */
    private Map<String, String> dictValue(String value, String label) {
        Map<String, String> map = new LinkedHashMap<String, String>();
        map.put("value", value);
        map.put("label", label);
        return map;
    }

    /**
     * 触发一次工程作业匹配（设计 §7.2 核心方法 / §5.2.1 接口 1）。
     *
     * <p><b>处理语义</b>：① 探库可用性，不可用即抛异常（整体回滚，不落部分结果）；
     * ② 按 {@code mode} 决定匹配哪一类；③ 按工程先删后插；④ 两类结果在同一事务内落库；
     * ⑤ 汇总计数返回。</p>
     *
     * <p><b>入参语义</b>：{@code projectId} 必填；{@code mode} 为空或非法值一律退回
     * {@link #MODE_ALL}（不因非法枚举阻断用户操作）。</p>
     *
     * <p><b>异常语义</b>：{@code projectId} 为空或工程不存在时抛
     * {@link IllegalArgumentException}（参数问题，由 Controller 转失败态）；
     * 数据源不可用时抛 {@link IllegalStateException} 带需求文案，事务回滚。
     * 匹配过程中的单条数据问题（编码格式异常、工作量缺失）<b>不抛异常</b>，
     * 通过 {@code matchStatus} / {@code unmatchReason} / {@code dataIssue} 表达。</p>
     *
     * <p><b>幂等</b>：同一工程重复调用结果一致，不会产生重复匹配结果（先删后插 + 事务）。</p>
     *
     * @param projectId 工程 ID，必填
     * @param mode      匹配模式：ALL（默认）/ QUOTA / PROPOSAL
     * @return 匹配回执，含已匹配/未匹配/多候选计数与状态
     * @throws IllegalArgumentException 工程 ID 为空或工程不存在
     * @throws IllegalStateException    标准作业条目数据源不可用
     */
    @Transactional(rollbackFor = Exception.class)
    public MatchRunResp matchAll(String projectId, String mode) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        SwProject project = swProjectService.findById(projectId);
        if (project == null) {
            throw new IllegalArgumentException("工程不存在：" + projectId);
        }

        String actualMode = normalizeMode(mode);
        long begin = System.currentTimeMillis();

        // ① 库可用性探测：不可用直接抛，事务回滚，不落任何结果（设计 §3.3 可用性）
        boolean runQuota = MODE_ALL.equals(actualMode) || MODE_QUOTA.equals(actualMode);
        boolean runProposal = MODE_ALL.equals(actualMode) || MODE_PROPOSAL.equals(actualMode);

        if (!standardJobProvider.isAvailable()) {
            // 文案按实际执行的那一类给出：只跑工作量时给「标准作业库不可用」更准确
            String message = (runProposal && !runQuota) ? MSG_PROPOSAL_LIB_DOWN : MSG_QUOTA_LIB_DOWN;
            LOG.error("标准作业条目数据源不可用，匹配终止 projectId=" + projectId + ", mode=" + actualMode);
            throw new IllegalStateException(message);
        }

        LOG.info("作业匹配开始 projectId=" + projectId + ", mode=" + actualMode);

        // ② 先删后插：同一事务内完成（设计 §3.3 ①）
        swJobMatchService.deleteByProjectId(projectId);

        Date now = new Date();
        SysUser user = currentUser();
        List<SwJobMatch> results = new ArrayList<SwJobMatch>();

        // ③ 定额匹配（UC-001）
        if (runQuota) {
            results.addAll(matchQuota(projectId, project, user, now));
        }
        // ④ 工作量匹配（UC-002）
        if (runProposal) {
            results.addAll(matchProposal(projectId, user, now));
        }

        // ⑤ 分批落库（每 500 条一批）
        batchInsert(results);

        // ⑥ 汇总计数
        MatchRunResp resp = buildRunResp(projectId, results);
        LOG.info("作业匹配结束 projectId=" + projectId + ", mode=" + actualMode
                + ", 已匹配=" + resp.getMatchedCount()
                + ", 未匹配=" + resp.getUnmatchedCount()
                + ", 多候选=" + resp.getMultiCandidateCount()
                + ", 耗时=" + (System.currentTimeMillis() - begin) + "ms");
        return resp;
    }

    /**
     * 定额条目匹配（UC-001，BR-001 / BR-002 / BR-004）。
     *
     * <p><b>取数（设计 §3.3 性能①）</b>：本工程的定额条目一次取出 → 去重 {@code quotaCode}
     * → 逐个查 provider。<b>注意</b>：{@code StandardJobProvider} 的契约为单编码查询，
     * 由 {@code LocalRefTableProvider} 内部用内存索引实现 O(1) 命中，故此处不会产生 N+1
     * （库交互已在 {@link com.bw.test.matchjob.support.LocalRefTableProvider} 的全量快照里压到 0 次）。</p>
     *
     * <p><b>单条结论</b>：编码为空/格式异常 → {@code UNMATCHED} + 「定额编码格式异常」；
     * 无候选 → {@code UNMATCHED} + 「定额编码在全库无命中」；否则按 BR-002 取舍。</p>
     *
     * @param projectId 工程 ID，非空
     * @param project   工程实体（取电压等级供 BR-002 一级取舍），非空
     * @param user      当前登录用户，可为 {@code null}
     * @param now       当前时间
     * @return 定额侧匹配结果列表（含未匹配行），非空
     */
    private List<SwJobMatch> matchQuota(String projectId, SwProject project, SysUser user, Date now) {
        List<SwJobMatch> results = new ArrayList<SwJobMatch>();

        SwQuotaItem query = new SwQuotaItem();
        query.setProjectId(projectId);
        List<SwQuotaItem> quotaItems = swQuotaItemService.queryList(query);
        if (quotaItems == null || quotaItems.isEmpty()) {
            LOG.info("工程无定额条目，定额匹配跳过 projectId=" + projectId);
            return results;
        }

        // BR-004：工程电压等级为空时，匹配器内部跳过第一级取舍（此处只负责透传）
        String projectVoltageLevel = project.getVoltageLevel();

        for (SwQuotaItem item : quotaItems) {
            SwJobMatch match = new SwJobMatch();
            match.setId(newId());
            match.setProjectId(projectId);
            match.setSourceType(SOURCE_QUOTA);
            match.setSourceId(item.getId());
            match.setSourceName(truncate(item.getItemName(), 500));
            match.setSourceCode(truncate(item.getQuotaCode(), 100));
            match.setSourceQty(item.getQuantity());
            match.setSourceUnit(truncate(item.getUnit(), 50));
            applyAudit(match, user, now);

            List<StdJob> candidates = standardJobProvider.findByQuotaCode(item.getQuotaCode());
            // 设备类型在 t_sw_project 中无对应列，传 null 使 BR-002 第二级同样「视为不可判」跳过
            QuotaCodeMatcher.MatchResult result = quotaCodeMatcher.match(
                    item.getQuotaCode(), item.getItemName(),
                    projectVoltageLevel, null, candidates);

            if (result.isMatched()) {
                bindMatched(match, result.getSelected(), result.getCandidateCount(),
                        result.getCandidateIds(), null, result.getDataIssue());
            } else {
                bindUnmatched(match, result.getUnmatchReason(), item.getDataIssue());
            }
            results.add(match);
        }
        return results;
    }

    /**
     * 工作量条目匹配（UC-002，BR-005 / BR-006）。
     *
     * <p><b>单条结论</b>：无关键字命中 → {@code UNMATCHED} + 「关键字无命中」；
     * 命中 → 绑定最长关键字对应的条目；工作量缺失时<b>仍判已匹配</b>并标注「工作量缺失」。</p>
     *
     * <p><b>不阻断语义</b>：工程无工作量条目时返回空列表，<b>不抛异常</b>——
     * UC-002 的输入本就可能不存在（无项目建议书），这属正常状态。</p>
     *
     * @param projectId 工程 ID，非空
     * @param user      当前登录用户，可为 {@code null}
     * @param now       当前时间
     * @return 工作量侧匹配结果列表（含未匹配行），非空
     */
    private List<SwJobMatch> matchProposal(String projectId, SysUser user, Date now) {
        List<SwJobMatch> results = new ArrayList<SwJobMatch>();

        List<SwProposalItem> proposalItems = swProposalItemService.queryByProjectId(projectId);
        if (proposalItems == null || proposalItems.isEmpty()) {
            LOG.info("工程无工作量条目，工作量匹配跳过 projectId=" + projectId);
            return results;
        }

        for (SwProposalItem item : proposalItems) {
            SwJobMatch match = new SwJobMatch();
            match.setId(newId());
            match.setProjectId(projectId);
            match.setSourceType(SOURCE_PROPOSAL);
            match.setSourceId(item.getId());
            match.setSourceName(truncate(item.getWorkItem(), 500));
            // PROPOSAL 侧无定额编码（设计 §4.2 source_code「PROPOSAL 时为空」）
            match.setSourceCode(null);
            match.setSourceQty(item.getWorkQty());
            match.setSourceUnit(truncate(item.getWorkUnit(), 50));
            applyAudit(match, user, now);

            List<StdJob> candidates = standardJobProvider.findByKeyword(item.getWorkItem());
            KeywordMatcher.KeywordMatchResult result = keywordMatcher.match(
                    item.getWorkItem(), item.getWorkQty(), item.getWorkUnit(), candidates);

            if (result.isMatched()) {
                // 命中关键字取来源条目已记录的关键字（02 模块提取时写入），缺失时置空
                bindMatched(match, result.getSelected(), result.getCandidateCount(),
                        result.getCandidateIds(), truncate(item.getKeyword(), 200),
                        mergeIssue(result.getDataIssue(), item.getDataIssue()));
            } else {
                bindUnmatched(match, result.getUnmatchReason(),
                        mergeIssue(result.getDataIssue(), item.getDataIssue()));
            }
            results.add(match);
        }
        return results;
    }

    /**
     * 填充「已匹配」行：绑定作业条目、四维基准、候选信息与标注。
     *
     * <p><b>四维基准冗余</b>：设计 §4.2 冗余设计说明——把作业侧四维基准复制到匹配结果，
     * 让 05 模块不依赖 {@code t_sw_std_job_ref}（该表三库接入后可能被替换或停用）。</p>
     *
     * @param match          待填充的匹配结果，非空
     * @param selected       选中的作业条目，非空
     * @param candidateCount 候选条数
     * @param candidateIds   候选 ID 串，可为 {@code null}
     * @param matchedKeyword 命中关键字，可为 {@code null}
     * @param dataIssue      数据标注，可为 {@code null}
     */
    private void bindMatched(SwJobMatch match, StdJob selected, int candidateCount,
                             String candidateIds, String matchedKeyword, String dataIssue) {
        match.setMatchStatus(STATUS_MATCHED);
        match.setJobId(selected.getId());
        match.setJobName(truncate(selected.getJobName(), 500));
        match.setJobUnit(truncate(selected.getJobUnit(), 50));
        match.setLaborQuota(selected.getLaborQuota());
        match.setMaterialQuota(selected.getMaterialQuota());
        match.setMachineQuota(selected.getMachineQuota());
        match.setTotalQuota(selected.getTotalQuota());
        match.setCandidateCount(Integer.valueOf(Math.max(candidateCount, 1)));
        match.setCandidateIds(truncate(candidateIds, 1000));
        match.setMatchedKeyword(matchedKeyword);
        match.setUnmatchReason(null);
        match.setDataIssue(truncate(dataIssue, 300));
    }

    /**
     * 填充「未匹配」行（BR-003 未匹配零静默：不丢弃、不补占位）。
     *
     * <p>{@code candidateCount} 置 0 而非 {@code null}，与 DDL 默认值一致，
     * 避免列表页出现空白格；{@code dataIssue} 承载来源侧已有的数据问题标注。</p>
     *
     * @param match         待填充的匹配结果，非空
     * @param unmatchReason 未匹配原因，非空
     * @param dataIssue     数据标注，可为 {@code null}
     */
    private void bindUnmatched(SwJobMatch match, String unmatchReason, String dataIssue) {
        match.setMatchStatus(STATUS_UNMATCHED);
        match.setCandidateCount(Integer.valueOf(0));
        match.setUnmatchReason(truncate(unmatchReason, 300));
        match.setDataIssue(truncate(dataIssue, 300));
        // 未匹配时清空作业侧信息，保证「已匹配才有作业侧数据」的不变式
        match.setJobId(null);
        match.setJobName(null);
        match.setJobUnit(null);
        match.setLaborQuota(null);
        match.setMaterialQuota(null);
        match.setMachineQuota(null);
        match.setTotalQuota(null);
        match.setMatchedKeyword(null);
    }

    /**
     * 依据本轮实际落库的结果构造回执（不重复查库，口径与落库内容必然一致）。
     *
     * @param projectId 工程 ID，非空
     * @param results   本轮落库的全部匹配结果，非空
     * @return 匹配回执
     */
    private MatchRunResp buildRunResp(String projectId, List<SwJobMatch> results) {
        int matched = 0;
        int unmatched = 0;
        int multiCandidate = 0;
        for (SwJobMatch match : results) {
            if (STATUS_MATCHED.equals(match.getMatchStatus())) {
                matched++;
            } else {
                unmatched++;
            }
            Integer count = match.getCandidateCount();
            if (count != null && count.intValue() > 1) {
                multiCandidate++;
            }
        }

        MatchRunResp resp = new MatchRunResp();
        resp.setProjectId(projectId);
        resp.setMatchedCount(matched);
        resp.setUnmatchedCount(unmatched);
        resp.setMultiCandidateCount(multiCandidate);
        resp.setStatus(RUN_SUCCESS);
        return resp;
    }

    /**
     * 匹配结果分页查询（设计 §5.2.2，供 Controller 覆盖 {@code load} 使用）。
     *
     * <p><b>入参语义</b>：{@code projectId} 精确、{@code sourceType} 精确、
     * {@code matchStatus} 精确、{@code sourceCode} 精确（前端「定额编码」搜索项）、
     * {@code sourceName} 模糊（前端「项目名称」/「工作事项」搜索项）、
     * {@code candidateMoreThanOne=true} 时只看多候选行。</p>
     *
     * <p><b>关键边界</b>（R1-1）：{@code pageOffset} 小于 1 由框架 setter 归一为第 1 页，
     * 行偏移按 {@code (页码 - 1) × pageSize} 折算；{@code pageSize} 超过
     * {@link #MAX_PAGE_SIZE} 夹到上限，避免一次拉全表（设计 §5.2.2 上限 100）。</p>
     *
     * @param query 查询条件 + 分页参数，可为 {@code null}
     * @return 分页结果，{@code items} 为视图对象列表，{@code count} 为总数
     */
    public PageResp<JobMatchVO> loadMatches(SwJobMatch query) {
        SwJobMatch condition = query == null ? new SwJobMatch() : query;
        applyPaging(condition);

        int count = swJobMatchService.queryCount(condition);
        List<SwJobMatch> rows = swJobMatchService.queryPage(condition);

        List<JobMatchVO> items = new ArrayList<JobMatchVO>();
        if (rows != null) {
            for (SwJobMatch row : rows) {
                items.add(toJobMatchVO(row));
            }
        }
        PageResp<JobMatchVO> page = new PageResp<JobMatchVO>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 未匹配条目清单（设计 §5.2.4 / UC-003）。
     *
     * <p><b>口径</b>：{@code match_status = 'UNMATCHED'}，可按来源类型过滤；
     * 原因是落库时写入的 {@code unmatch_reason}，<b>原样透出</b>，不在展示层重新推断
     * （避免「库里写的是格式异常、界面显示无命中」这类口径漂移）。</p>
     *
     * @param projectId  工程 ID，必填
     * @param sourceType 来源类型过滤，可为 {@code null}
     * @return 未匹配清单；无数据时为空列表
     * @throws IllegalArgumentException 工程 ID 为空
     */
    public List<UnmatchedVO> unmatched(String projectId, String sourceType) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        List<SwJobMatch> rows = swJobMatchService.queryUnmatched(projectId, sourceType);
        List<UnmatchedVO> items = new ArrayList<UnmatchedVO>();
        if (rows == null) {
            return items;
        }
        for (SwJobMatch row : rows) {
            UnmatchedVO vo = new UnmatchedVO();
            vo.setSourceType(row.getSourceType());
            vo.setSourceCode(row.getSourceCode());
            vo.setSourceName(row.getSourceName());
            vo.setUnmatchReason(row.getUnmatchReason());
            vo.setDataIssue(row.getDataIssue());
            items.add(vo);
        }
        return items;
    }

    /**
     * 候选条目查看（设计 §5.2.5 / §6.1 场景 3）。
     *
     * <p><b>两条取数路径（设计 §14 第 6 项）</b>：</p>
     * <ol>
     *   <li>首选 {@code candidate_ids}：正常情况候选 ID 已随匹配结果落库，直接按 ID 回查；</li>
     *   <li>兜底按 {@code source_code} 重查：候选数超过 {@code candidate_ids} 上限
     *       （约 25 个 ID）时该列被截断，此时按定额编码向 provider 实时重查全量候选。</li>
     * </ol>
     *
     * <p><b>{@code selected} 标记</b>：与 {@code t_sw_job_match.job_id} 相等者为最终选中；
     * 若该行未匹配（{@code job_id} 为空）则全部为 {@code false}。</p>
     *
     * @param matchId 匹配结果 ID，必填
     * @return 候选列表；匹配结果不存在或无候选时为空列表
     * @throws IllegalArgumentException 匹配结果 ID 为空
     */
    public List<CandidateVO> candidates(String matchId) {
        if (matchId == null || matchId.trim().isEmpty()) {
            throw new IllegalArgumentException("匹配结果ID不能为空");
        }
        SwJobMatch match = swJobMatchService.findMatchById(matchId);
        if (match == null) {
            throw new IllegalArgumentException("匹配结果不存在：" + matchId);
        }

        List<SwStdJobRef> refs = resolveCandidateRefs(match);
        List<CandidateVO> items = new ArrayList<CandidateVO>();
        for (SwStdJobRef ref : refs) {
            CandidateVO vo = new CandidateVO();
            vo.setJobId(ref.getId());
            vo.setJobCode(ref.getJobCode());
            vo.setJobName(ref.getJobName());
            vo.setVoltageLevel(ref.getVoltageLevel());
            vo.setDeviceType(ref.getDeviceType());
            vo.setLaborQuota(ref.getLaborQuota());
            vo.setMaterialQuota(ref.getMaterialQuota());
            vo.setMachineQuota(ref.getMachineQuota());
            vo.setTotalQuota(ref.getTotalQuota());
            vo.setSelected(ref.getId() != null && ref.getId().equals(match.getJobId()));
            items.add(vo);
        }
        return items;
    }

    /**
     * 解析候选条目的实体列表：优先用落库的 {@code candidate_ids}，截断或为空时按来源编码重查。
     *
     * @param match 匹配结果，非空
     * @return 候选实体列表；无候选时返回空列表
     */
    private List<SwStdJobRef> resolveCandidateRefs(SwJobMatch match) {
        List<SwStdJobRef> refs = new ArrayList<SwStdJobRef>();

        List<String> ids = splitIds(match.getCandidateIds());
        if (!ids.isEmpty()) {
            refs = swStdJobRefService.findByIds(ids);
            if (refs != null && !refs.isEmpty()) {
                return refs;
            }
        }

        // 兜底：candidate_ids 因长度上限被截断（或旧数据未写）时，按来源编码实时重查
        if (SOURCE_QUOTA.equals(match.getSourceType())
                && match.getSourceCode() != null && !match.getSourceCode().trim().isEmpty()) {
            List<StdJob> candidates = standardJobProvider.findByQuotaCode(match.getSourceCode());
            List<String> candidateIds = new ArrayList<String>();
            for (StdJob candidate : candidates) {
                candidateIds.add(candidate.getId());
            }
            List<SwStdJobRef> requery = swStdJobRefService.findByIds(candidateIds);
            return requery == null ? refs : requery;
        }
        return refs;
    }

    /**
     * 匹配汇总（设计 §5.2.6 / UC-001）。
     *
     * <p><b>口径</b>：六项计数由「来源类型 × 匹配状态」交叉统计得出，
     * {@code multiCandidateCount} 为候选数 &gt;1 的行数。因为未匹配条目同样落库，
     * 故 {@code total = matched + unmatched} 必然自洽，可与列表分页总数对账。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 汇总对象
     * @throws IllegalArgumentException 工程 ID 为空
     */
    public MatchSummaryVO summary(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }

        MatchSummaryVO vo = new MatchSummaryVO();
        int quotaMatched = swJobMatchService.countByTypeAndStatus(projectId, SOURCE_QUOTA, STATUS_MATCHED);
        int quotaUnmatched = swJobMatchService.countByTypeAndStatus(projectId, SOURCE_QUOTA, STATUS_UNMATCHED);
        int proposalMatched = swJobMatchService.countByTypeAndStatus(projectId, SOURCE_PROPOSAL, STATUS_MATCHED);
        int proposalUnmatched = swJobMatchService.countByTypeAndStatus(projectId, SOURCE_PROPOSAL, STATUS_UNMATCHED);

        vo.setQuotaMatched(quotaMatched);
        vo.setQuotaUnmatched(quotaUnmatched);
        vo.setQuotaTotal(quotaMatched + quotaUnmatched);
        vo.setProposalMatched(proposalMatched);
        vo.setProposalUnmatched(proposalUnmatched);
        vo.setProposalTotal(proposalMatched + proposalUnmatched);
        vo.setMultiCandidateCount(swJobMatchService.countMultiCandidate(projectId));
        return vo;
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
     * 匹配结果实体转列表视图对象，隐藏内部列（设计 §6.2「明确不进入前端的字段」）。
     *
     * @param entity 匹配结果实体，非空
     * @return 列表行视图对象
     */
    private JobMatchVO toJobMatchVO(SwJobMatch entity) {
        JobMatchVO vo = new JobMatchVO();
        vo.setId(entity.getId());
        vo.setSourceType(entity.getSourceType());
        vo.setSourceCode(entity.getSourceCode());
        vo.setSourceName(entity.getSourceName());
        vo.setSourceQty(entity.getSourceQty());
        vo.setSourceUnit(entity.getSourceUnit());
        vo.setMatchStatus(entity.getMatchStatus());
        vo.setJobName(entity.getJobName());
        vo.setCandidateCount(entity.getCandidateCount());
        vo.setMatchedKeyword(entity.getMatchedKeyword());
        vo.setUnmatchReason(entity.getUnmatchReason());
        vo.setDataIssue(entity.getDataIssue());
        return vo;
    }

    /**
     * 匹配结果实体转列表视图对象，隐藏内部列（设计 §6.2「明确不进入前端的字段」）。
     *
     * @param entities 待插入列表，非空
     */
    private void batchInsert(List<SwJobMatch> entities) {
        for (int from = 0; from < entities.size(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE, entities.size());
            swJobMatchService.batchAdd(new ArrayList<SwJobMatch>(entities.subList(from, to)));
        }
    }

    /**
     * 填充审计字段（设计 §4.2 审计字段 4 项）。
     *
     * @param match 匹配结果，非空
     * @param user  当前登录用户，可为 {@code null}
     * @param now   当前时间
     */
    private void applyAudit(SwJobMatch match, SysUser user, Date now) {
        if (user != null) {
            match.setCreator(truncate(user.getLoginName(), 50));
            match.setCreatorUserId(truncate(user.getUserId(), 40));
        }
        match.setCreateTime(now);
        match.setUpdateTime(now);
    }

    /**
     * 合并两段数据标注，去重并以「；」连接（避免同一原因重复展示）。
     *
     * @param first  第一段标注，可为 {@code null}
     * @param second 第二段标注，可为 {@code null}
     * @return 合并结果；两段皆空时返回 {@code null}
     */
    private String mergeIssue(String first, String second) {
        LinkedHashSet<String> parts = new LinkedHashSet<String>();
        addIssueParts(parts, first);
        addIssueParts(parts, second);
        if (parts.isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (builder.length() > 0) {
                builder.append('；');
            }
            builder.append(part);
        }
        return builder.toString();
    }

    /**
     * 把一段标注按「；」拆开并加入集合（保持首次出现顺序）。
     *
     * @param parts 结果集合，非空
     * @param issue 标注文本，可为 {@code null}
     */
    private void addIssueParts(LinkedHashSet<String> parts, String issue) {
        if (issue == null || issue.trim().isEmpty()) {
            return;
        }
        for (String part : issue.split("；|;")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                parts.add(trimmed);
            }
        }
    }

    /**
     * 拆分逗号分隔的 ID 串，忽略空白项。
     *
     * @param ids 逗号分隔串，可为 {@code null}
     * @return ID 列表，永不为 {@code null}
     */
    private List<String> splitIds(String ids) {
        List<String> result = new ArrayList<String>();
        if (ids == null || ids.trim().isEmpty()) {
            return result;
        }
        for (String id : ids.split(",")) {
            String trimmed = id.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    /**
     * 截断文本到指定长度，{@code null} 原样返回（写入列前统一收敛，避免超长报错）。
     *
     * @param text   文本，可为 {@code null}
     * @param maxLen 最大长度
     * @return 截断后的文本；入参为 {@code null} 时返回 {@code null}
     */
    private String truncate(String text, int maxLen) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        if (trimmed.length() <= maxLen) {
            return trimmed;
        }
        return trimmed.substring(0, maxLen);
    }

    /**
     * 归一匹配模式：空值或非法值退回 {@link #MODE_ALL}。
     *
     * @param mode 原始模式，可为 {@code null}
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
     * 生成 32 位主键（与 01/02 模块一致，去连字符的 UUID）。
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
