package com.bw.test.compare.txn;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.biz.compare.service.ISwCompareDetailService;
import com.bw.biz.compare.service.ISwCompareSummaryService;
import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.biz.extract.service.ISwQuotaItemService;
import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.biz.matchjob.service.ISwJobMatchService;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.material.service.ISwMaterialItemService;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.BwDicItems;
import com.bw.core.dto.PageResp;
import com.bw.core.template.service.BaseTemplateRule;
import com.bw.core.template.service.SourceTemplateAbstractService.SourceTypeEnum;
import com.bw.core.template.service.SourceTemplateProvider;
import com.bw.core.txn.BaseAppServiceImpl;
import com.bw.core.user.SysUser;
import com.bw.core.user.SysUserUtil;
import com.bw.test.compare.dto.CompareDetailVO;
import com.bw.test.compare.dto.CompareRunResp;
import com.bw.test.compare.dto.ThresholdVO;
import com.bw.test.compare.support.CostSummaryContext;
import com.bw.test.compare.support.CostSummaryStrategy;
import com.bw.test.compare.support.DiffCalculator;
import com.bw.test.compare.support.ReasonPreserver;
import com.bw.test.compare.support.ThresholdMarker;
import com.bw.test.compare.support.ThresholdResolver;
import com.bw.test.compare.support.ThresholdResult;
import com.bw.test.submission.support.PageParamSupport;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 作业对比分析应用服务（事务层），承担 UC-001 / UC-002 / UC-003 / UC-004 的用例编排
 * （设计 05 §7.1 {@code SwCompareAppService} / §7.2 核心方法 {@code run}）。
 *
 * <p><b>职责边界</b>：本类只做「用例编排 + 事务边界 + 参数校验 + 落库 + 投影」，
 * 不做具体规则——差异算法在 {@link DiffCalculator}，阈值判定在 {@link ThresholdMarker}，
 * 阈值来源在 {@link ThresholdResolver}，四类汇总在 {@link CostSummaryStrategy} 的四个实现，
 * 原因回填在 {@link ReasonPreserver}；也不直接访问 DAO，一律经 test-biz 的 Service。</p>
 *
 * <p><b>幂等（设计 §3.3 ①，机制选型 =「按工程整体重建 + 事务 + 原因回填」）</b>：
 * 同一工程重复执行时，先按 {@code projectId} 删除旧明细与旧汇总再插新行，
 * 整个 {@link #run} 在同一事务内完成 → 不会产生两份数据。</p>
 *
 * <p><b>失败语义（设计 §3.3 ②/③）</b>：差异计算 + 阈值标记 + 四类汇总 + 原因回填
 * 在同一个 {@code @Transactional(rollbackFor = Exception.class)} 内，
 * 任一失败整体回滚，<b>不落部分结果</b>。</p>
 *
 * <p><b>日志口径（设计 §3.3 日志与可观测性①）</b>：记录工程 ID、明细行数、超阈值行数、
 * 四类汇总行数、耗时；<b>不记录每行明细</b>。</p>
 *
 * <p><b>本类不改工程状态</b>：设计 §5.2.1 注明确「状态由链路编排统一判定」。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwCompareAppService extends BaseAppServiceImpl<SwCompareDetail> {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(SwCompareAppService.class);

    /** 状态：成功。 */
    public static final String STATUS_SUCCESS = "SUCCESS";

    /** 状态：无已匹配作业（需求 UC-001 异常处理）。 */
    public static final String STATUS_EMPTY = "EMPTY";

    /** 状态：失败。 */
    public static final String STATUS_FAILED = "FAILED";

    /** 文案：本工程无已匹配作业（逐字对齐设计 §5.2.1 返回体示例）。 */
    public static final String MSG_NO_MATCHED_JOB = "本工程无已匹配作业，无法生成对比";

    /** 匹配状态：已匹配（03 的 {@code SW_MATCH_STATUS}）。 */
    public static final String MATCH_STATUS_MATCHED = "MATCHED";

    /** 字典编码：差异标记。 */
    static final String DICT_DIFF_FLAG = "SW_DIFF_FLAG";

    /** 字典编码：差异维度。 */
    static final String DICT_DIFF_DIMENSION = "SW_DIFF_DIMENSION";

    /** 字典编码：成本汇总维度。 */
    static final String DICT_SUMMARY_TYPE = "SW_COST_SUMMARY_TYPE";

    /** 字典取值参数模板（与框架 paraService 的约定一致）。 */
    static final String DICTPARAM = "dictEng=%s";

    /** 数据字典 Bean 名（框架固定）。 */
    static final String PARA_SERVICE = "paraService";

    /** 默认每页条数（设计 §5.2.2）。 */
    static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页条数上限（设计 §5.2.2「默认 20，上限 100」）。 */
    static final int MAX_PAGE_SIZE = 100;

    /** 批量插入的分批大小（设计 §3.3 性能要求）。 */
    static final int BATCH_SIZE = 500;

    /** 差异原因长度上限（需求 UC-004 表单字段「≤500 字」）。 */
    public static final int REASON_MAX_LENGTH = 500;

    /** 数据标注截断长度（设计 §4.1 {@code VARCHAR(300)}）。 */
    static final int ISSUE_MAX_LENGTH = 300;

    /** 标注分隔符：多条标注拼接。 */
    static final String ISSUE_SEPARATOR = "；";

    /** 标注：合计与分项不一致已按分项重算（需求 UC-001 扩展流程原文）。 */
    public static final String ISSUE_TOTAL_RECALCULATED = "合计与分项不一致已按分项重算";

    /** 标注：原因仅留档（需求 UC-004 扩展流程 / BR-012）。 */
    public static final String ISSUE_REASON_ARCHIVE = "差异已回到阈值内，原因仅留档";

    /** 错误码：明细行不存在（设计 §5.2.6 校验 1）。 */
    public static final String ERR_DETAIL_NOT_FOUND = "SW_DETAIL_NOT_FOUND";

    /** 错误码：非超阈值行不可编辑（设计 §5.2.6 校验 2 / BR-012）。 */
    public static final String ERR_NOT_OVER_THRESHOLD = "SW_NOT_OVER_THRESHOLD";

    /** 错误码：差异原因超长（设计 §5.2.6 校验 3）。 */
    public static final String ERR_REASON_TOO_LONG = "SW_REASON_TOO_LONG";

    /** 错误码：差异原因纯空白（设计 §5.2.6 校验 4）。 */
    public static final String ERR_REASON_BLANK = "SW_REASON_BLANK";

    /** 错误码：乐观锁版本冲突（设计 §5.2.6 校验 5）。 */
    public static final String ERR_VERSION_CONFLICT = "SW_REASON_VERSION_CONFLICT";

    /** 文案：明细行不存在（逐字对齐设计 §5.2.6）。 */
    public static final String MSG_DETAIL_NOT_FOUND = "该明细行已不存在，请刷新后重试";

    /** 文案：仅超阈值行可填写（逐字对齐设计 §5.2.6）。 */
    public static final String MSG_NOT_OVER_THRESHOLD = "仅超阈值行可填写差异原因";

    /** 文案：超长（逐字对齐设计 §5.2.6）。 */
    public static final String MSG_REASON_TOO_LONG = "差异原因不能超过 500 字";

    /** 文案：纯空白（逐字对齐设计 §5.2.6）。 */
    public static final String MSG_REASON_BLANK = "差异原因不能只包含空白字符";

    /** 文案：版本冲突（逐字对齐需求 UC-004 异常处理）。 */
    public static final String MSG_VERSION_CONFLICT = "该行差异原因已被他人更新，当前显示最新内容";

    /** 对比明细服务。 */
    @Autowired
    private ISwCompareDetailService swCompareDetailService;

    /** 成本汇总服务。 */
    @Autowired
    private ISwCompareSummaryService swCompareSummaryService;

    /** 作业匹配结果服务（只读引用 03 的产物）。 */
    @Autowired
    private ISwJobMatchService swJobMatchService;

    /** 定额条目服务（只读引用 02 的产物）。 */
    @Autowired
    private ISwQuotaItemService swQuotaItemService;

    /** 材料明细服务（只读引用 04 的产物）。 */
    @Autowired
    private ISwMaterialItemService swMaterialItemService;

    /** 工程服务（只读引用 01 的产物）。 */
    @Autowired
    private ISwProjectService swProjectService;

    /** 阈值来源扩展点。 */
    @Autowired
    private ThresholdResolver thresholdResolver;

    /** 四维度差异计算器。 */
    @Autowired
    private DiffCalculator diffCalculator;

    /** 阈值标记器。 */
    @Autowired
    private ThresholdMarker thresholdMarker;

    /** 四类成本汇总策略（由 Spring 注入全部实现）。 */
    @Autowired
    private List<CostSummaryStrategy> costSummaryStrategies;

    /** 数据字典选项提供者（框架组件，按 {@code dictEng} 取码值）。 */
    @Autowired
    private SourceTemplateProvider sourceTemplateProvider;

    /**
     * 返回基类所需的对比明细 Service。
     *
     * @return 对比明细 Service
     */
    @Override
    protected ISwCompareDetailService getBaseService() {
        return swCompareDetailService;
    }

    /**
     * 对比明细查询区的下拉数据源（设计 §5.2.3 / §6.3 数据源绑定契约）。
     *
     * <p><b>四处一致性</b>：{@code dicItems[].name = "thresholdFlag" / "hitDimension"} 必须等于
     * 前端字段 {@code prop}、{@code selectUpdate[prop]} 的键；字典编码
     * {@code SW_DIFF_FLAG} / {@code SW_DIFF_DIMENSION} <b>只出现在后端</b>，
     * 不写入前端字段配置。</p>
     *
     * <p><b>为什么不加 {@code if (METHOD_ADD/EDIT)} 判断</b>：这两个字段都是<b>列表搜索项</b>
     * （设计 §6.2「搜索项 + 列表列」），按 skill {@code bw-dict-3-1-0}「条件判断规则」
     * 第 2 条，作为搜索条件时<b>不加载条件判断</b>，所有场景都返回。</p>
     *
     * <p><b>注意 {@code hitDimension} 而非 {@code hitDimensions}</b>：库字段是
     * {@code hit_dimensions}（复数），但设计 §5.2.2 与 §6.3 明确筛选入参名为
     * {@code hitDimension}（单数）。本处按设计取单数，与前端 {@code prop} 逐字一致。</p>
     *
     * @param method 调用来源方法名（add / edit / index / load），由框架传入
     * @param model  当前模型，可为 {@code null}
     * @return 字典项列表，含 {@code thresholdFlag} 与 {@code hitDimension} 两项
     */
    @Override
    public List<BwDicItems> getDics(String method, SwCompareDetail model) {
        List<BaseTemplateRule> templateRules = new ArrayList<BaseTemplateRule>();
        // 差异标记：字典 SW_DIFF_FLAG（本模块新增）
        templateRules.add(new BaseTemplateRule("thresholdFlag",
                String.format(DICTPARAM, DICT_DIFF_FLAG), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        // 命中维度：字典 SW_DIFF_DIMENSION（多选，本模块新增）
        templateRules.add(new BaseTemplateRule("hitDimension",
                String.format(DICTPARAM, DICT_DIFF_DIMENSION), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        return sourceTemplateProvider.getBwDicItemsList(templateRules.toArray(new BaseTemplateRule[]{}));
    }

    /**
     * 触发一次对比分析与阈值标记（设计 §7.2 核心方法 / §5.2.1 接口 1）。
     *
     * <p><b>步骤（严格按设计 §7.2 的 10 步）</b>：① 解析阈值；② 快照差异原因；
     * ③ 先删旧明细与旧汇总；④ 取已匹配作业与对应定额；⑤ 逐条算四维差异；
     * ⑥ 逐条打阈值标记；⑦ 回填差异原因；⑧ 批量插明细；⑨ 四类成本汇总；⑩ 批量插汇总。</p>
     *
     * <p><b>入参语义</b>：{@code projectId} 必填；{@code overrideThreshold} 为空时读配置
     * （默认 10%），非空时优先采信（设计 §5.2.2 {@code threshold} 参数）。</p>
     *
     * <p><b>异常语义</b>：{@code projectId} 为空或工程不存在时抛
     * {@link IllegalArgumentException}，由 Controller 转 {@code BwResult.fail}；
     * 其余异常触发整体回滚。</p>
     *
     * <p><b>无已匹配作业</b>：返回 {@code status=EMPTY} 且<b>不生成明细</b>
     * （需求 UC-001 异常处理），旧明细已在步骤 ③ 清空——这与需求一致：
     * 本工程已无已匹配作业时不该继续展示上一轮的旧对比。</p>
     *
     * @param projectId         工程 ID，必填
     * @param overrideThreshold 覆盖阈值（百分数），可为 {@code null}
     * @return 回执，含各类计数、阈值快照与状态
     * @throws IllegalArgumentException 工程 ID 为空或工程不存在
     */
    @Transactional(rollbackFor = Exception.class)
    public CompareRunResp run(String projectId, BigDecimal overrideThreshold) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        SwProject project = swProjectService.findById(projectId);
        if (project == null) {
            throw new IllegalArgumentException("工程不存在：" + projectId);
        }

        long begin = System.currentTimeMillis();
        // ① 解析阈值：非法配置回退 10% 并置 fallback，不中断对比（需求 UC-002 异常处理）
        ThresholdResult thresholdResult = thresholdResolver.resolve(overrideThreshold);
        BigDecimal threshold = thresholdResult.getThreshold();

        // ② 重算前快照差异原因（BR-011 重算不清空），必须在删除之前取
        ReasonPreserver preserver = new ReasonPreserver();
        preserver.snapshot(swCompareDetailService.queryByProjectId(projectId));

        // ③ 先删旧明细与旧汇总：同一事务内，保证不产生两份数据（设计 §3.3 ①）
        swCompareDetailService.deleteByProjectId(projectId);
        swCompareSummaryService.deleteByProjectId(projectId);

        // ④ 取已匹配作业：未匹配条目不出现在清单中（需求 UC-001 第 6 条）
        List<SwJobMatch> matchedJobs = loadMatchedJobs(projectId);
        if (matchedJobs.isEmpty()) {
            LOG.info("作业对比分析：本工程无已匹配作业 projectId=" + projectId
                    + ", 耗时=" + (System.currentTimeMillis() - begin) + "ms");
            return buildRunResp(projectId, 0, 0, 0, 0, threshold, thresholdResult.isFallback(),
                    STATUS_EMPTY, MSG_NO_MATCHED_JOB);
        }

        // 定额侧：一次性按工程取全景，内存里按定额编码关联，避免逐行查库（设计 §3.3 性能①）
        List<SwQuotaItem> quotaItems = loadQuotaItems(projectId);
        Map<String, SwQuotaItem> quotaByCode = indexQuotaByCode(quotaItems);

        Date now = new Date();
        SysUser user = currentUser();
        List<SwCompareDetail> details = new ArrayList<SwCompareDetail>();
        int preserved = 0;
        for (SwJobMatch job : matchedJobs) {
            SwCompareDetail detail = buildDetail(projectId, job, quotaByCode, threshold, user, now);
            // ⑦ 回填差异原因：命中快照则连同修改人 / 时间一起带回（BR-011）
            if (preserver.restore(detail)) {
                preserved++;
                applyArchiveIssue(detail);
            }
            details.add(detail);
        }

        // ⑧ 批量插入明细（每 500 行一批）
        batchInsertDetails(details);

        // ⑨ 四类成本汇总：遍历注入的策略，各自产出（BR-010 四类并列）
        CostSummaryContext costContext = new CostSummaryContext(project, details, loadMaterialItems(projectId));
        List<SwCompareSummary> summaries = summarizeCosts(costContext);
        // ⑩ 批量插入汇总
        batchInsertSummaries(summaries);

        int overThreshold = countByFlag(details, ThresholdMarker.FLAG_OVER_THRESHOLD);
        int insufficient = countByFlag(details, ThresholdMarker.FLAG_INSUFFICIENT);

        // 日志：只记汇总口径，不记每行明细（设计 §3.3 日志与可观测性①）
        LOG.info("作业对比分析结束 projectId=" + projectId
                + ", 明细行数=" + details.size()
                + ", 超阈值行数=" + overThreshold
                + ", 数据不足行数=" + insufficient
                + ", 四类汇总行数=" + summaries.size()
                + ", 回填原因数=" + preserved
                + ", 阈值=" + threshold + (thresholdResult.isFallback() ? "(已回退)" : "")
                + ", 耗时=" + (System.currentTimeMillis() - begin) + "ms");

        return buildRunResp(projectId, details.size(), overThreshold, insufficient, summaries.size(),
                threshold, thresholdResult.isFallback(), STATUS_SUCCESS, null);
    }

    /**
     * 对比明细分页查询（设计 §5.2.2，供 Controller 覆盖 {@code load} 使用）。
     *
     * <p><b>入参语义</b>：{@code query} 承载筛选条件与分页参数——{@code projectId} /
     * {@code thresholdFlag} / {@code quotaCode} 精确，{@code jobName} 模糊，
     * {@code hitDimension} 按「、」分隔的多值做包含匹配；
     * 页码 {@code pageOffset} / {@code pageSize} 经基类折算为 {@code beginNum} / {@code pageSize} 后生效。</p>
     *
     * <p><b>关键边界</b>（R1-1）：{@code pageOffset} 小于 1 由框架 setter 归一为第 1 页，
     * 行偏移按 {@code (页码 - 1) × pageSize} 折算；{@code pageSize} 超过
     * {@link #MAX_PAGE_SIZE} 时夹到上限（设计 §5.2.2 上限 100）。</p>
     *
     * @param query 查询条件 + 分页参数，可为 {@code null}
     * @return 分页结果，{@code items} 为视图对象列表，{@code count} 为总数
     */
    public PageResp<CompareDetailVO> loadDetails(SwCompareDetail query) {
        SwCompareDetail condition = query == null ? new SwCompareDetail() : query;
        applyPaging(condition);

        int count = swCompareDetailService.queryCount(condition);
        List<SwCompareDetail> rows = swCompareDetailService.queryPage(condition);

        List<CompareDetailVO> items = new ArrayList<CompareDetailVO>();
        if (rows != null) {
            for (SwCompareDetail row : rows) {
                items.add(toDetailVO(row));
            }
        }
        PageResp<CompareDetailVO> page = new PageResp<CompareDetailVO>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 超阈值明细清单（设计 §5.2.8 接口 8 / 需求 UC-002）。
     *
     * <p><b>返回语义</b>：无任何超阈值记录时返回<b>空列表</b>（非 {@code null}），
     * 由前端显示空态提示「本工程无超阈值差异」，<b>不报错</b>。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 超阈值明细视图列表；无数据时为空列表
     * @throws IllegalArgumentException 工程 ID 为空
     */
    public List<CompareDetailVO> overThreshold(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        List<SwCompareDetail> rows = swCompareDetailService.queryOverThreshold(projectId);
        List<CompareDetailVO> items = new ArrayList<CompareDetailVO>();
        if (rows == null) {
            return items;
        }
        for (SwCompareDetail row : rows) {
            items.add(toDetailVO(row));
        }
        return items;
    }

    /**
     * 阈值配置读取（设计 §5.2.7 接口 7 / 需求 UC-002 异常提示）。
     *
     * <p><b>返回语义</b>：{@code fallback=true} 时 {@code message} 为需求规定文案
     * 「阈值配置异常，已按默认 10% 标记」；正常时 {@code message} 为 {@code null}。</p>
     *
     * @return 阈值视图对象，永不为 {@code null}
     */
    public ThresholdVO threshold() {
        ThresholdResult result = thresholdResolver.resolve(null);
        ThresholdVO vo = new ThresholdVO();
        vo.setThreshold(result.getThreshold());
        vo.setFallback(Boolean.valueOf(result.isFallback()));
        vo.setMessage(result.getMessage());
        return vo;
    }

    /**
     * 保存差异原因（设计 §5.2.6 接口 6 / 需求 UC-004）。
     *
     * <p><b>校验顺序（严格按设计 §5.2.6 的 5 步）</b>：① 行存在；② 该行超阈值；
     * ③ 长度 ≤ 500；④ 非纯空白（空串视为显式清空，放行）；⑤ 版本匹配。</p>
     *
     * <p><b>并发语义（设计 §3.3 ⑥）</b>：版本不匹配时<b>不覆盖</b>，
     * 返回冲突错误码 + 最新行数据，由用户决定是否重试。
     * 这比「静默覆盖」更安全，且仍满足需求「提示该行已被他人修改」。</p>
     *
     * <p><b>入参语义</b>：{@code diffReason} 传 {@code null} 视同空串（清空）；
     * 传空串表示清空（需求 UC-004 扩展流程「该行差异原因被置空，不删除该明细行」）。</p>
     *
     * @param detailId   明细行 ID，必填
     * @param diffReason 差异原因，可为 {@code null} / 空串
     * @param version    乐观锁版本，必填
     * @return 保存后的最新行视图
     * @throws IllegalStateException 业务校验失败（错误码通过 {@code BwResult.fail} 的第一参数传递）
     */
    @Transactional(rollbackFor = Exception.class)
    public CompareDetailVO saveReason(String detailId, String diffReason, Integer version) {
        if (detailId == null || detailId.trim().isEmpty()) {
            throw new IllegalArgumentException("明细行ID不能为空");
        }
        if (version == null) {
            throw new IllegalArgumentException("版本号不能为空");
        }

        // 校验 1：明细行存在（需求 UC-004 异常处理「明细行已被重新处理删除」）
        SwCompareDetail current = swCompareDetailService.findById(detailId);
        if (current == null) {
            throw new IllegalStateException(ERR_DETAIL_NOT_FOUND + "|" + MSG_DETAIL_NOT_FOUND);
        }
        // 校验 2：仅超阈值行可填写（BR-012 / 需求 §6.2 校验规则）
        if (!ThresholdMarker.FLAG_OVER_THRESHOLD.equals(current.getThresholdFlag())) {
            throw new IllegalStateException(ERR_NOT_OVER_THRESHOLD + "|" + MSG_NOT_OVER_THRESHOLD);
        }

        String normalized = normalizeReason(diffReason);
        // 校验 3：长度上限
        if (normalized.length() > REASON_MAX_LENGTH) {
            throw new IllegalStateException(ERR_REASON_TOO_LONG + "|" + MSG_REASON_TOO_LONG);
        }
        // 校验 4：非纯空白（空串是「显式清空」，不属于纯空白）
        if (!normalized.isEmpty() && normalized.trim().isEmpty()) {
            throw new IllegalStateException(ERR_REASON_BLANK + "|" + MSG_REASON_BLANK);
        }

        SysUser user = currentUser();
        String editorId = user == null ? null : truncate(user.getUserId(), 40);
        String editorName = user == null ? null : truncate(user.getLoginName(), 50);

        // 校验 5：乐观锁更新（版本不匹配时 rows=0，不覆盖）
        int rows = swCompareDetailService.saveReason(detailId, normalized, editorId, editorName,
                new Date(), version);
        SwCompareDetail latest = swCompareDetailService.findById(detailId);
        if (rows == 0) {
            // 行此刻已存在（校验 1 已确认），故只能是版本冲突；带上最新内容供前端回显
            throw new IllegalStateException(ERR_VERSION_CONFLICT + "|" + MSG_VERSION_CONFLICT);
        }
        LOG.info("差异原因已保存 detailId=" + detailId + ", editor=" + editorName
                + ", 原因长度=" + normalized.length());
        return toDetailVO(latest == null ? current : latest);
    }

    /**
     * 逐条构建对比明细：算四维差异、校验合计一致性、打阈值标记
     * （设计 §7.2 步骤 5~6）。
     *
     * <p><b>定额侧关联口径</b>：优先按定额编码精确匹配
     * （{@code t_sw_quota_item.quota_code}）；编码缺失或无命中时定额侧四维保持
     * {@code null} 并标注「定额数据缺失」——<b>不做模糊兜底</b>，
     * 因为错配的定额会让差异结论完全失真，比留空缺更危险。</p>
     *
     * <p><b>数据标注拼接</b>：一个维度可能同时产生多条标注
     * （如人工「作业值为0」+ 材料「定额数据缺失」），中间用「；」拼接后截断到 300。</p>
     *
     * @param projectId    工程 ID
     * @param job          已匹配作业
     * @param quotaByCode  定额条目索引（按 {@code quota_code}）
     * @param threshold    本次阈值（百分数）
     * @param user         当前登录用户，可为 {@code null}
     * @param now          当前时间
     * @return 已填充的对比明细实体（未落库）
     */
    private SwCompareDetail buildDetail(String projectId, SwJobMatch job,
                                        Map<String, SwQuotaItem> quotaByCode,
                                        BigDecimal threshold, SysUser user, Date now) {
        SwCompareDetail detail = new SwCompareDetail();
        detail.setId(newId());
        detail.setProjectId(projectId);
        detail.setJobMatchId(job.getId());
        detail.setJobName(truncate(job.getJobName(), 500));
        detail.setDeviceUnit(truncate(job.getJobUnit(), 50));
        detail.setQuotaCode(truncate(job.getSourceCode(), 100));

        // 作业侧四维取自 03 的冗余基准（设计 §3.3 性能①：不再回查标准作业表）
        detail.setJobLabor(job.getLaborQuota());
        detail.setJobMaterial(job.getMaterialQuota());
        detail.setJobMachine(job.getMachineQuota());

        List<String> issues = new ArrayList<String>();
        // 合计一致性校验（需求 UC-001 扩展流程）：不一致时按分项之和重算并标注
        DiffCalculator.TotalOutcome total = diffCalculator.verifyTotal(
                job.getLaborQuota(), job.getMaterialQuota(), job.getMachineQuota(), job.getTotalQuota());
        detail.setJobTotal(total.getTotal());
        if (total.isRecalculated()) {
            issues.add(ISSUE_TOTAL_RECALCULATED);
        }

        // 定额侧：按定额编码精确关联；无命中则四维留空并标注
        SwQuotaItem quota = job.getSourceCode() == null
                ? null : quotaByCode.get(job.getSourceCode());
        if (quota != null) {
            detail.setQuotaLabor(quota.getLaborFee());
            detail.setQuotaMaterial(quota.getMaterialFee());
            detail.setQuotaMachine(quota.getMachineFee());
            detail.setQuotaTotal(quota.getTotalFee());
        }

        // 逐维度算差异（BR-003 / BR-004）
        DiffCalculator.DiffOutcome labor = diffCalculator.calculate(detail.getJobLabor(), detail.getQuotaLabor());
        DiffCalculator.DiffOutcome material = diffCalculator.calculate(detail.getJobMaterial(), detail.getQuotaMaterial());
        DiffCalculator.DiffOutcome machine = diffCalculator.calculate(detail.getJobMachine(), detail.getQuotaMachine());
        DiffCalculator.DiffOutcome totalDiff = diffCalculator.calculate(detail.getJobTotal(), detail.getQuotaTotal());
        detail.setDiffLabor(labor.getValue());
        detail.setDiffMaterial(material.getValue());
        detail.setDiffMachine(machine.getValue());
        detail.setDiffTotal(totalDiff.getValue());
        collectIssues(issues, labor.getIssue());
        collectIssues(issues, material.getIssue());
        collectIssues(issues, machine.getIssue());
        collectIssues(issues, totalDiff.getIssue());

        // 阈值标记（BR-005 / BR-006）：命中维度全部记录
        ThresholdMarker.MarkerOutcome marker = thresholdMarker.mark(
                detail.getDiffLabor(), detail.getDiffMaterial(), detail.getDiffMachine(),
                detail.getDiffTotal(), threshold);
        detail.setThresholdFlag(marker.getFlag());
        detail.setHitDimensions(marker.getHitDimensions());
        // 阈值快照：保证「阈值被改过之后仍能复现本次判定」（设计 §5.2.7 第 3 条）
        detail.setThresholdValue(threshold);
        detail.setDataIssue(issues.isEmpty() ? null : truncate(join(issues), ISSUE_MAX_LENGTH));
        detail.setVersion(Integer.valueOf(0));
        applyAudit(detail, user, now);
        return detail;
    }

    /**
     * 回填原因后按 BR-012 追加「原因仅留档」标注。
     *
     * <p><b>触发条件</b>：已有原因但标记已<b>非</b>超阈值——即阈值调整后该行回落到
     * 正常 / 数据不足。此时原因转只读并保留内容，并明确标注，避免读者误以为该行仍超阈值。</p>
     *
     * @param detail 已回填原因的新明细行，非空
     */
    private void applyArchiveIssue(SwCompareDetail detail) {
        if (ThresholdMarker.FLAG_OVER_THRESHOLD.equals(detail.getThresholdFlag())) {
            return;
        }
        if (detail.getDiffReason() == null || detail.getDiffReason().trim().isEmpty()) {
            return;
        }
        String existing = detail.getDataIssue();
        String merged = existing == null || existing.trim().isEmpty()
                ? ISSUE_REASON_ARCHIVE
                : existing + ISSUE_SEPARATOR + ISSUE_REASON_ARCHIVE;
        detail.setDataIssue(truncate(merged, ISSUE_MAX_LENGTH));
    }

    /**
     * 装配成本汇总：遍历全部注入的策略，各自产出并汇总成一个列表。
     *
     * <p><b>为什么一个策略失败不影响其他三类</b>：设计 §12.1 风险 3 要求四类互不引用；
     * 单类失败若整体抛出会让另外三类也丢失。此处按类 try-catch 隔离，
     * <b>但记录 error 日志</b>而非静默——静默丢失一整类汇总比失败更危险。</p>
     *
     * @param context 汇总上下文，非空
     * @return 全部汇总行，非 {@code null}
     */
    private List<SwCompareSummary> summarizeCosts(CostSummaryContext context) {
        List<SwCompareSummary> rows = new ArrayList<SwCompareSummary>();
        if (costSummaryStrategies == null) {
            return rows;
        }
        for (CostSummaryStrategy strategy : costSummaryStrategies) {
            try {
                List<SwCompareSummary> part = strategy.summarize(context);
                if (part != null) {
                    rows.addAll(part);
                }
            } catch (RuntimeException e) {
                // 单类汇总失败不得拖垮其余三类（§12.1 风险 3），但必须留痕可查
                LOG.error("成本汇总策略执行失败 type=" + strategy.getSummaryType(), e);
            }
        }
        return rows;
    }

    /**
     * 取该工程全部已匹配作业（一次取够，避免分页截断与 N+1）。
     *
     * @param projectId 工程 ID
     * @return 已匹配作业列表；无数据时为空列表
     */
    private List<SwJobMatch> loadMatchedJobs(String projectId) {
        SwJobMatch condition = new SwJobMatch();
        condition.setProjectId(projectId);
        condition.setMatchStatus(MATCH_STATUS_MATCHED);
        condition.setBeginNum(Integer.valueOf(0));
        condition.setPageSize(Integer.valueOf(MAX_PAGE_SIZE * 20));
        List<SwJobMatch> rows = swJobMatchService.queryPage(condition);
        return rows == null ? new ArrayList<SwJobMatch>() : rows;
    }

    /**
     * 取该工程全部定额条目（定额侧一次取全景，内存里按编码关联）。
     *
     * @param projectId 工程 ID
     * @return 定额条目列表；无数据时为空列表
     */
    private List<SwQuotaItem> loadQuotaItems(String projectId) {
        SwQuotaItem condition = new SwQuotaItem();
        condition.setProjectId(projectId);
        condition.setBeginNum(Integer.valueOf(0));
        condition.setPageSize(Integer.valueOf(MAX_PAGE_SIZE * 20));
        List<SwQuotaItem> rows = swQuotaItemService.queryPage(condition);
        return rows == null ? new ArrayList<SwQuotaItem>() : rows;
    }

    /**
     * 取该工程全部装置性材料明细（04 的产物，设备成本汇总的输入）。
     *
     * @param projectId 工程 ID
     * @return 材料明细列表；无数据时为空列表
     */
    private List<SwMaterialItem> loadMaterialItems(String projectId) {
        SwMaterialItem condition = new SwMaterialItem();
        condition.setProjectId(projectId);
        condition.setBeginNum(Integer.valueOf(0));
        condition.setPageSize(Integer.valueOf(MAX_PAGE_SIZE * 20));
        List<SwMaterialItem> rows = swMaterialItemService.queryPage(condition);
        return rows == null ? new ArrayList<SwMaterialItem>() : rows;
    }

    /**
     * 把定额条目按 {@code quota_code} 建索引。
     *
     * <p><b>重复编码的取值规则</b>：同一编码出现多行时<b>保留首行</b>。
     * 02 的 BR-003 允许同一编码多行并存（如不同来源表），此时定额数值本就不唯一；
     * 取首行至少保证同一工程内重算结果稳定（可复现），并在下方
     * {@code data_issue} 之外不额外标注——真正的重复编码问题应由 02 侧清单暴露。</p>
     *
     * @param items 定额条目列表，可为 {@code null}
     * @return 编码 → 条目映射，永不为 {@code null}
     */
    private Map<String, SwQuotaItem> indexQuotaByCode(List<SwQuotaItem> items) {
        Map<String, SwQuotaItem> index = new HashMap<String, SwQuotaItem>();
        if (items == null) {
            return index;
        }
        for (SwQuotaItem item : items) {
            String code = item.getQuotaCode();
            if (code == null || code.trim().isEmpty()) {
                continue;
            }
            if (!index.containsKey(code)) {
                index.put(code, item);
            }
        }
        return index;
    }

    /**
     * 分批插入对比明细（每 {@link #BATCH_SIZE} 行一批，设计 §3.3 性能要求）。
     *
     * @param entities 待插入实体列表，非空
     */
    private void batchInsertDetails(List<SwCompareDetail> entities) {
        for (int from = 0; from < entities.size(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE, entities.size());
            swCompareDetailService.batchAdd(new ArrayList<SwCompareDetail>(entities.subList(from, to)));
        }
    }

    /**
     * 分批插入成本汇总行。
     *
     * @param entities 待插入汇总行列表，非空
     */
    private void batchInsertSummaries(List<SwCompareSummary> entities) {
        for (int from = 0; from < entities.size(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE, entities.size());
            swCompareSummaryService.batchAdd(new ArrayList<SwCompareSummary>(entities.subList(from, to)));
        }
    }

    /**
     * 对比明细实体转列表视图对象，隐藏内部列（设计 §6.2「明确不进入前端的字段」）。
     *
     * <p><b>两个可编辑性标志的判定源在此**唯一**</b>：{@code reasonEditable} 与
     * {@code reasonOnlyArchive} 都由后端算，避免前端各自判导致「按钮可点但保存被拒」。</p>
     *
     * @param entity 对比明细实体，非空
     * @return 列表行视图对象
     */
    private CompareDetailVO toDetailVO(SwCompareDetail entity) {
        CompareDetailVO vo = new CompareDetailVO();
        vo.setId(entity.getId());
        vo.setJobName(entity.getJobName());
        vo.setDeviceUnit(entity.getDeviceUnit());
        vo.setQuotaCode(entity.getQuotaCode());
        vo.setJobLabor(entity.getJobLabor());
        vo.setJobMaterial(entity.getJobMaterial());
        vo.setJobMachine(entity.getJobMachine());
        vo.setJobTotal(entity.getJobTotal());
        vo.setQuotaLabor(entity.getQuotaLabor());
        vo.setQuotaMaterial(entity.getQuotaMaterial());
        vo.setQuotaMachine(entity.getQuotaMachine());
        vo.setQuotaTotal(entity.getQuotaTotal());
        vo.setDiffLabor(entity.getDiffLabor());
        vo.setDiffMaterial(entity.getDiffMaterial());
        vo.setDiffMachine(entity.getDiffMachine());
        vo.setDiffTotal(entity.getDiffTotal());
        vo.setThresholdFlag(entity.getThresholdFlag());
        vo.setHitDimensions(entity.getHitDimensions());
        vo.setDiffReason(entity.getDiffReason());
        vo.setReasonEditor(entity.getReasonEditor());
        vo.setReasonEditTime(formatTime(entity.getReasonEditTime()));
        vo.setDataIssue(entity.getDataIssue());
        vo.setVersion(entity.getVersion());

        boolean overThreshold = ThresholdMarker.FLAG_OVER_THRESHOLD.equals(entity.getThresholdFlag());
        vo.setReasonEditable(Boolean.valueOf(overThreshold));
        boolean hasReason = entity.getDiffReason() != null && !entity.getDiffReason().trim().isEmpty();
        vo.setReasonOnlyArchive(Boolean.valueOf(!overThreshold && hasReason));
        return vo;
    }

    /**
     * 统一夹逼明细分页参数并折算 SQL 行偏移。
     *
     * <p><b>口径（LARI-10 R1-1）</b>：{@code pageOffset}（1-based 页码，框架
     * {@code BaseModel} 与前端 BwTable 的既有键名）优先折算
     * {@code (页码 - 1) × pageSize}；{@code beginNum} 仅作行偏移兜底——它在
     * {@code BaseModel} 上是 {@code @JsonIgnore}，前端绑定不到，只可能是进程内调用方
     * 直传的行偏移。与 S6 {@code SwResultAppService#normalizeBeginNum} 口径一致。</p>
     *
     * @param condition 承载分页参数的模型，非空
     */
    private void applyPaging(SwCompareDetail condition) {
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
     * 构造回执（统一填充口径，避免各处字段遗漏）。
     *
     * @param projectId           工程 ID
     * @param detailCount         明细行数
     * @param overThresholdCount  超阈值行数
     * @param insufficientCount   数据不足行数
     * @param summaryRows         四类汇总行数
     * @param thresholdUsed       本次阈值
     * @param fallback            是否回退
     * @param status              状态
     * @param message             说明文案，可为 {@code null}
     * @return 回执对象
     */
    private CompareRunResp buildRunResp(String projectId, int detailCount, int overThresholdCount,
                                        int insufficientCount, int summaryRows, BigDecimal thresholdUsed,
                                        boolean fallback, String status, String message) {
        CompareRunResp resp = new CompareRunResp();
        resp.setProjectId(projectId);
        resp.setDetailCount(Integer.valueOf(detailCount));
        resp.setOverThresholdCount(Integer.valueOf(overThresholdCount));
        resp.setInsufficientCount(Integer.valueOf(insufficientCount));
        resp.setSummaryRows(Integer.valueOf(summaryRows));
        resp.setThresholdUsed(thresholdUsed);
        resp.setThresholdFallback(Boolean.valueOf(fallback));
        resp.setStatus(status);
        resp.setMessage(message);
        return resp;
    }

    /**
     * 统计指定标记的明细行数。
     *
     * @param details 明细列表，非空
     * @param flag    差异标记
     * @return 命中行数
     */
    private int countByFlag(List<SwCompareDetail> details, String flag) {
        int count = 0;
        for (SwCompareDetail detail : details) {
            if (flag.equals(detail.getThresholdFlag())) {
                count++;
            }
        }
        return count;
    }

    /**
     * 归一差异原因：{@code null} 视同空串（清空），其余原样保留（含前后空白的判定交给校验 4）。
     *
     * @param diffReason 差异原因，可为 {@code null}
     * @return 归一后的差异原因，永不为 {@code null}
     */
    private String normalizeReason(String diffReason) {
        return diffReason == null ? "" : diffReason;
    }

    /**
     * 追加一条非空的数据标注到列表。
     *
     * @param issues 标注列表，非空
     * @param issue  待追加标注，可为 {@code null} / 空
     */
    private void collectIssues(List<String> issues, String issue) {
        if (issue == null || issue.trim().isEmpty()) {
            return;
        }
        // 同一成因多个维度命中时只记一次，避免 data_issue 被「定额数据缺失」刷满
        if (!issues.contains(issue)) {
            issues.add(issue);
        }
    }

    /**
     * 把标注列表拼成落库字符串。
     *
     * @param issues 标注列表，非空
     * @return 拼装后的字符串
     */
    private String join(List<String> issues) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < issues.size(); i++) {
            if (i > 0) {
                builder.append(ISSUE_SEPARATOR);
            }
            builder.append(issues.get(i));
        }
        return builder.toString();
    }

    /**
     * 补齐审计字段（设计 §4.1 审计字段 4 项）。
     *
     * @param detail 对比明细实体，非空
     * @param user   当前登录用户，可为 {@code null}
     * @param now    当前时间
     */
    private void applyAudit(SwCompareDetail detail, SysUser user, Date now) {
        if (user != null) {
            detail.setCreator(truncate(user.getLoginName(), 50));
            detail.setCreatorUserId(truncate(user.getUserId(), 40));
        }
        detail.setCreateTime(now);
        detail.setUpdateTime(now);
    }

    /**
     * 格式化时间为 {@code yyyy-MM-dd HH:mm:ss}（前端 tooltip 直接展示）。
     *
     * @param time 时间，可为 {@code null}
     * @return 格式化字符串；入参为空时返回 {@code null}
     */
    private String formatTime(Date time) {
        return time == null ? null : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(time);
    }

    /**
     * 把文本截断到列宽上限；入参为空时原样返回 {@code null}。
     *
     * @param text  原文，可为 {@code null}
     * @param limit 列宽上限
     * @return 截断后的文本
     */
    private String truncate(String text, int limit) {
        if (text == null) {
            return null;
        }
        return text.length() <= limit ? text : text.substring(0, limit);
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
