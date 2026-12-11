package com.bw.test.material.txn;

import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.biz.material.service.ISwMaterialItemService;
import com.bw.biz.material.service.ISwMaterialPriceRefService;
import com.bw.core.controller.BaseController;
import com.bw.core.dto.BwDicItems;
import com.bw.core.template.service.BaseTemplateRule;
import com.bw.core.template.service.SourceTemplateAbstractService.SourceTypeEnum;
import com.bw.core.template.service.SourceTemplateProvider;
import com.bw.core.txn.BaseAppServiceImpl;
import com.bw.core.user.SysUser;
import com.bw.core.user.SysUserUtil;
import com.bw.test.extract.support.ExtractTextUtils;
import com.bw.test.extract.support.QuotaTableResolver;
import com.bw.test.extract.txn.SwExtractAppService;
import com.bw.test.material.dto.MaterialCandidateVO;
import com.bw.test.material.dto.MaterialItemVO;
import com.bw.test.material.dto.MaterialPriceVO;
import com.bw.test.material.dto.MaterialRunResp;
import com.bw.test.material.dto.MaterialSummaryVO;
import com.bw.test.material.dto.MaterialUnmatchedVO;
import com.bw.test.material.support.MaterialNameMatcher;
import com.bw.test.material.support.MaterialPriceProvider;
import com.bw.test.material.support.MaterialRowIdentifier;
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
 * 装置性材料匹配应用服务（事务层），承担 UC-001 / UC-002 的用例编排
 * （设计 04 §7.1 AppService / §7.2 核心方法 {@code run}）。
 *
 * <p><b>职责边界</b>：本类只做「用例编排 + 事务边界 + 参数校验 + 落库 + 汇总投影」，
 * 不做具体规则——识别规则在 {@link MaterialRowIdentifier}，匹配算法在
 * {@link MaterialNameMatcher}，价格库取数在 {@link MaterialPriceProvider}；
 * 也不直接访问 DAO，一律经 test-biz 的 Service。</p>
 *
 * <p><b>数据来源（设计 §14 第 3 项的实现口径）</b>：识别所需的原始行取自 02 模块已落库的
 * {@code t_sw_quota_item}。<b>已知缺口</b>：需求 BR-002 的判定依赖「配件单价 / 单价-未计价材料 /
 * 建筑配件单价 / 未计价材料单价」四列，而 02 的表结构与解析器当前<b>不含</b>这四列。
 * 本期按已存在的单价列（修缮单价 / 修复费用）尽力取值，<b>不擅自改 02 的表结构或解析器</b>
 * （跨切片写禁令）；该缺口已在 {@code self-check} 报告中登记为待确认项。</p>
 *
 * <p><b>幂等（设计 §3.3 ①，机制选型 =「按工程整体重建 + 事务」）</b>：同一工程重复执行时，
 * 先按 {@code projectId} 物理删除旧材料明细再插新行，整个 {@link #run} 在同一事务内完成 →
 * 不会产生两份数据；本表无业务唯一键（同一材料名在工程内可多行）。</p>
 *
 * <p><b>失败语义（UC-002 异常处理「不落部分匹配结果」）</b>：价格库不可用时抛
 * {@link IllegalStateException}（文案逐字对齐设计 §5.2.1：设备材料价格库不可用，材料匹配未执行），
 * 由 {@code @Transactional(rollbackFor = Exception.class)} 触发整体回滚，
 * <b>不留下部分匹配结果</b>。</p>
 *
 * <p><b>日志口径（设计 §3.3 日志与可观测性）</b>：记录工程 ID、材料行数、命中行数、
 * 未匹配行数、降级为二级匹配数、耗时；<b>不记录每行明细</b>。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwMaterialAppService extends BaseAppServiceImpl<SwMaterialItem> {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(SwMaterialAppService.class);

    /** 执行模式：识别 + 匹配（默认）。 */
    public static final String MODE_ALL = "ALL";

    /** 执行模式：只识别不匹配。 */
    public static final String MODE_IDENTIFY = "IDENTIFY";

    /** 执行模式：只匹配已识别的行。 */
    public static final String MODE_MATCH = "MATCH";

    /** 状态：成功。 */
    static final String STATUS_SUCCESS = "SUCCESS";

    /** 状态：失败。 */
    static final String STATUS_FAILED = "FAILED";

    /** 匹配状态：已匹配（字典 {@code SW_MATERIAL_MATCH_STATUS}）。 */
    public static final String MATCH_STATUS_MATCHED = "MATCHED";

    /** 匹配状态：未匹配（字典 {@code SW_MATERIAL_MATCH_STATUS}）。 */
    public static final String MATCH_STATUS_UNMATCHED = "UNMATCHED";

    /** 字典编码：材料匹配状态。 */
    static final String DICT_MATCH_STATUS = "SW_MATERIAL_MATCH_STATUS";

    /** 字典编码：定额来源表（复用 02 已定义字典）。 */
    static final String DICT_QUOTA_SOURCE = "SW_QUOTA_SOURCE";

    /** 字典取值参数模板（与框架 paraService 的约定一致）。 */
    static final String DICTPARAM = "dictEng=%s";

    /** 数据字典 Bean 名（框架固定）。 */
    static final String PARA_SERVICE = "paraService";

    /** 失败文案：价格库不可用（逐字对齐设计 §5.2.1）。 */
    static final String MSG_PRICE_UNAVAILABLE = "设备材料价格库不可用，材料匹配未执行";

    /** 标注：按二级名称匹配（BR-005 降级）。 */
    static final String ISSUE_LEVEL2 = "按二级名称匹配";

    /** 标注：存在多条候选（UC-002 扩展流程）。 */
    static final String ISSUE_MULTI_CANDIDATE = "存在多条候选";

    /** 标注：单位不一致（BR-006，不做自动换算）。 */
    static final String ISSUE_UNIT_MISMATCH = "单位不一致";

    /** 标注：数量缺失，无法计算（BR-006 / UC-002 异常处理）。 */
    static final String ISSUE_QUANTITY_MISSING = "数量缺失，无法计算";

    /** 未匹配原因：三级名称在价格库中无命中（逐字对齐设计 §5.2.4）。 */
    static final String REASON_NO_HIT = "三级名称在价格库中无命中";

    /** 未匹配原因：数量缺失，无法计算（逐字对齐设计 §5.2.4）。 */
    static final String REASON_QUANTITY_MISSING = "数量缺失，无法计算";

    /** 未匹配原因：单位不一致（逐字对齐设计 §5.2.4）。 */
    static final String REASON_UNIT_MISMATCH = "单位不一致";

    /** 默认每页条数（设计 §5.2.2）。 */
    static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页条数上限（设计 §5.2.2「默认 20，上限 100」）。 */
    static final int MAX_PAGE_SIZE = 100;

    /** 批量插入的分批大小（设计 §3.3 性能要求：材料行按 500 批处理）。 */
    static final int BATCH_SIZE = 500;

    /** 金额标度：价差与合价保留 2 位小数（设计 §4.1 列定义）。 */
    static final int AMOUNT_SCALE = 2;

    /** 单价标度：标准单价保留 4 位小数（设计 §4.1 列定义）。 */
    static final int PRICE_SCALE = 4;

    /** 百分比标度：价差百分比保留 2 位小数（设计 §4.1 注释）。 */
    static final int PERCENT_SCALE = 2;

    /** 材料明细服务。 */
    @Autowired
    private ISwMaterialItemService swMaterialItemService;

    /**
     * 价格库业务服务（只读引用，本系统不向两库写入 / BR-009）。
     *
     * <p>R1-4 依赖下沉：G3 审查第 1 轮判定「Controller 直注 biz Service 再传参给
     * AppService」违反 A1 分层边界，故取数依赖收敛到本类内部，
     * {@link #loadPrices} 不再接收外部传入的 Service。</p>
     */
    @Autowired
    private ISwMaterialPriceRefService swMaterialPriceRefService;

    /** 02 的提取应用服务：04 经它取「含 BR-002 四列单价」的解析结果（设计 04 §7.2 进程内传递）。 */
    @Autowired
    private SwExtractAppService swExtractAppService;

    /** 工程服务（只读引用 01 的产物）。 */
    @Autowired
    private ISwProjectService swProjectService;

    /** 价格库数据源适配器（核心扩展点）。 */
    @Autowired
    private MaterialPriceProvider materialPriceProvider;

    /** 材料名称匹配器（本注入默认三级模糊实现）。 */
    @Autowired
    private MaterialNameMatcher materialNameMatcher;

    /** 材料行识别器。 */
    @Autowired
    private MaterialRowIdentifier materialRowIdentifier;

    /** 数据字典选项提供者（框架组件，按 {@code dictEng} 取码值）。 */
    @Autowired
    private SourceTemplateProvider sourceTemplateProvider;

    /**
     * 返回基类所需的材料明细 Service。
     *
     * @return 材料明细 Service
     */
    @Override
    protected ISwMaterialItemService getBaseService() {
        return swMaterialItemService;
    }

    /**
     * 材料明细查询区的下拉数据源（设计 §5.2.3 / §6.3 数据源绑定契约）。
     *
     * <p><b>四处一致性</b>：{@code dicItems[].name = "matchStatus" / "sourceTable"} 必须等于
     * 前端字段 {@code prop}、{@code selectUpdate[prop]} 的键；字典编码
     * {@code SW_MATERIAL_MATCH_STATUS} / {@code SW_QUOTA_SOURCE} <b>只出现在后端</b>，
     * 不写入前端字段配置。</p>
     *
     * <p><b>为什么不加 {@code if (METHOD_ADD/EDIT)} 判断</b>：这两个字段都是<b>列表搜索项</b>
     * （设计 §6.2「搜索项 + 列表列」），按 skill {@code bw-dict-3-1-0}「条件判断规则」
     * 第 2 条，作为搜索条件时<b>不加载条件判断</b>，所有场景都返回。</p>
     *
     * @param method 调用来源方法名（add / edit / index / load），由框架传入
     * @param model  当前模型，可为 {@code null}
     * @return 字典项列表，含 {@code matchStatus} 与 {@code sourceTable} 两项
     */
    @Override
    public List<BwDicItems> getDics(String method, SwMaterialItem model) {
        List<BaseTemplateRule> templateRules = new ArrayList<BaseTemplateRule>();
        // 匹配状态：字典 SW_MATERIAL_MATCH_STATUS（本模块新增）
        templateRules.add(new BaseTemplateRule("matchStatus",
                String.format(DICTPARAM, DICT_MATCH_STATUS), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        // 来源表：字典 SW_QUOTA_SOURCE（复用 02 已定义字典，不重复 INSERT）
        templateRules.add(new BaseTemplateRule("sourceTable",
                String.format(DICTPARAM, DICT_QUOTA_SOURCE), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        return sourceTemplateProvider.getBwDicItemsList(templateRules.toArray(new BaseTemplateRule[]{}));
    }

    /**
     * 触发一次装置性材料识别与匹配（设计 §7.2 核心方法 / §5.2.1 接口 1）。
     *
     * <p><b>步骤</b>：① 取该工程 02 已解析出的原始行；② 按 BR-002 筛出材料行并取单价 / 合价；
     * ③ {@code mode != IDENTIFY} 时先校验价格库可用；④ 逐行做三级 / 二级名称匹配；
     * ⑤ 计算标准合价与价差（BR-006 / BR-007）；⑥ 先删后插落库。</p>
     *
     * <p><b>入参语义</b>：{@code projectId} 必填；{@code mode} 为空按 {@code ALL} 处理，
     * 非法值同样退回 {@code ALL}（不因非法枚举阻断用户操作）。</p>
     *
     * <p><b>异常语义</b>：{@code projectId} 为空或工程不存在时抛
     * {@link IllegalArgumentException}，由 Controller 转 {@code BwResult.fail}；
     * 价格库不可用时抛 {@link IllegalStateException} 并<b>整体回滚</b>
     * （UC-002「不落部分匹配结果」）。</p>
     *
     * <p><b>幂等</b>：同一工程重复调用结果一致，不会产生重复明细（先删后插 + 同一事务）。</p>
     *
     * @param projectId 工程 ID，必填
     * @param mode      执行模式：ALL（默认）/ IDENTIFY / MATCH
     * @return 回执，含识别 / 匹配 / 未匹配 / 二级降级行数与状态
     * @throws IllegalArgumentException 工程 ID 为空或工程不存在
     * @throws IllegalStateException    价格库不可用（触发整体回滚）
     */
    @Transactional(rollbackFor = Exception.class)
    public MaterialRunResp run(String projectId, String mode) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        SwProject project = swProjectService.findById(projectId);
        if (project == null) {
            throw new IllegalArgumentException("工程不存在：" + projectId);
        }

        String actualMode = normalizeMode(mode);
        long begin = System.currentTimeMillis();

        // ① 取 02 的解析结果（设计 04 §7.2「同一进程内传递」）：
        //    BR-002 四列单价不在 t_sw_quota_item 表里，必须回到解析层取，不能只读库表
        List<QuotaTableResolver.QuotaRow> sourceRows =
                swExtractAppService.resolveMaterialSourceRows(projectId);
        if (sourceRows == null) {
            sourceRows = new ArrayList<QuotaTableResolver.QuotaRow>();
        }

        // ② 按 BR-002 识别材料行；MATCH 模式沿用已落库明细，避免重新识别导致行号漂移
        Date now = new Date();
        SysUser user = currentUser();

        List<SwMaterialItem> pending;
        int excluded = 0;
        if (MODE_MATCH.equals(actualMode)) {
            pending = swMaterialItemService.queryPage(materialConditionOf(projectId));
            if (pending == null) {
                pending = new ArrayList<SwMaterialItem>();
            }
        } else {
            pending = new ArrayList<SwMaterialItem>();
            for (QuotaTableResolver.QuotaRow sourceRow : sourceRows) {
                if (sourceRow == null) {
                    continue;
                }
                // 跳过 02 标注「汇总行 / 无定额编码」的行（rowReason 非空）：这类行不入
                // t_sw_quota_item，原先按库表取数时 04 本就看不到，识别口径须保持一致
                if (sourceRow.getRowReason() != null) {
                    continue;
                }
                SwMaterialItem identified = identifyRow(projectId, sourceRow, user, now);
                if (identified == null) {
                    excluded++;
                    continue;
                }
                pending.add(identified);
            }
        }

        // 只识别模式：不校验价格库、不做匹配，直接落库（UC-001 独立可跑）
        if (MODE_IDENTIFY.equals(actualMode)) {
            swMaterialItemService.deleteByProjectId(projectId);
            if (!pending.isEmpty()) {
                batchInsert(pending);
            }
            MaterialRunResp identifyResp = buildResp(projectId, pending.size(), 0,
                    pending.size(), 0, excluded, STATUS_SUCCESS, null);
            LOG.info("装置性材料识别结束 projectId=" + projectId
                    + ", 材料行数=" + pending.size() + ", 排除行数=" + excluded
                    + ", 耗时=" + (System.currentTimeMillis() - begin) + "ms");
            return identifyResp;
        }

        // ③ 价格库可用性校验：不可用即整体失败，不落部分结果
        if (!materialPriceProvider.isAvailable()) {
            LOG.error("材料匹配失败：价格库不可用 projectId=" + projectId);
            throw new IllegalStateException(MSG_PRICE_UNAVAILABLE);
        }
        List<SwMaterialPriceRef> priceLib = materialPriceProvider.loadAll();
        for (SwMaterialItem item : pending) {
            applyMatch(item, priceLib);
        }

        // ④ 先删后插：同一事务内完成，保证重复执行不产生两份数据（设计 §3.3 ①）
        swMaterialItemService.deleteByProjectId(projectId);
        if (!pending.isEmpty()) {
            batchInsert(pending);
        }

        int matched = countMatched(pending);
        int unmatched = pending.size() - matched;
        int level2 = countLevel2(pending);

        MaterialRunResp resp = buildResp(projectId, pending.size(), matched, unmatched,
                level2, excluded, STATUS_SUCCESS, null);
        resp.setEngineerTotal(swMaterialItemService.sumTotalPrice(projectId));

        // 日志：只记汇总口径，不记每行明细（设计 §3.3 日志与可观测性）
        LOG.info("装置性材料匹配结束 projectId=" + projectId + ", mode=" + actualMode
                + ", 材料行数=" + pending.size() + ", 命中行数=" + matched
                + ", 未匹配行数=" + unmatched + ", 二级降级行数=" + level2
                + ", 排除行数=" + excluded
                + ", 耗时=" + (System.currentTimeMillis() - begin) + "ms");
        return resp;
    }

    /**
     * 材料明细分页查询（设计 §5.2.2，供 Controller 覆盖 {@code load} 使用）。
     *
     * <p><b>入参语义</b>：{@code query} 承载筛选条件与分页参数——{@code projectId} /
     * {@code matchStatus} / {@code sourceTable} 精确，{@code materialName} / {@code matchedName}
     * 模糊；页码 {@code pageOffset} / {@code pageSize} 经基类折算为 {@code beginNum} / {@code pageSize} 后生效。</p>
     *
     * <p><b>关键边界</b>（R1-1）：{@code pageOffset} 小于 1 由框架 setter 归一为第 1 页，
     * 行偏移按 {@code (页码 - 1) × pageSize} 折算；{@code pageSize} 超过
     * {@link #MAX_PAGE_SIZE} 时夹到上限（设计 §5.2.2 上限 100）。</p>
     *
     * @param query 查询条件 + 分页参数，可为 {@code null}
     * @return 分页结果，{@code items} 为视图对象列表，{@code count} 为总数
     */
    public com.bw.core.dto.PageResp<MaterialItemVO> loadItems(SwMaterialItem query) {
        SwMaterialItem condition = query == null ? new SwMaterialItem() : query;
        applyPaging(condition);

        int count = swMaterialItemService.queryCount(condition);
        List<SwMaterialItem> rows = swMaterialItemService.queryPage(condition);

        List<MaterialItemVO> items = new ArrayList<MaterialItemVO>();
        if (rows != null) {
            for (SwMaterialItem row : rows) {
                items.add(toItemVO(row));
            }
        }
        com.bw.core.dto.PageResp<MaterialItemVO> page = new com.bw.core.dto.PageResp<MaterialItemVO>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 价格库分页查询（设计 §5.2.7，供 {@code SwMaterialPriceRefController} 覆盖 {@code load} 使用）。
     *
     * <p><b>入参语义</b>：{@code query} 承载筛选条件与分页参数，同 {@link #loadItems}
     * （分页默认 1 / 20、上限 100，经 {@link #applyPaging} 统一夹逼折算）。</p>
     *
     * <p><b>依赖口径（R1-4）</b>：价格库 Service 由本类内部直连（见字段注释），
     * Controller 只调用本方法这一入口，不再注入或传递 biz Service（code-checker A1）。</p>
     *
     * @param query 查询条件 + 分页参数，可为 {@code null}（等价于无条件全量分页）
     * @return 分页结果，{@code items} 为视图对象列表（隐藏内部元数据列，设计 §6.2），
     *         {@code count} 为符合条件的总数
     */
    public com.bw.core.dto.PageResp<MaterialPriceVO> loadPrices(SwMaterialPriceRef query) {
        SwMaterialPriceRef condition = query == null ? new SwMaterialPriceRef() : query;
        applyPaging(condition);

        int count = swMaterialPriceRefService.queryCount(condition);
        List<SwMaterialPriceRef> rows = swMaterialPriceRefService.queryPage(condition);

        List<MaterialPriceVO> items = new ArrayList<MaterialPriceVO>();
        if (rows != null) {
            for (SwMaterialPriceRef row : rows) {
                items.add(toPriceVO(row));
            }
        }
        com.bw.core.dto.PageResp<MaterialPriceVO> page = new com.bw.core.dto.PageResp<MaterialPriceVO>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 未匹配材料清单（设计 §5.2.4 接口 4 / BR-008）。
     *
     * <p><b>返回语义</b>：无数据时返回空列表（非 {@code null}）；原因文案逐字对齐设计 §5.2.4。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 未匹配材料清单
     * @throws IllegalArgumentException 工程 ID 为空
     */
    public List<MaterialUnmatchedVO> unmatched(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        List<SwMaterialItem> rows = swMaterialItemService.queryUnmatched(projectId);
        List<MaterialUnmatchedVO> items = new ArrayList<MaterialUnmatchedVO>();
        if (rows == null) {
            return items;
        }
        for (SwMaterialItem row : rows) {
            MaterialUnmatchedVO vo = new MaterialUnmatchedVO();
            vo.setMaterialName(row.getMaterialName());
            vo.setUnit(row.getUnit());
            vo.setQuantity(row.getQuantity());
            vo.setReason(resolveReason(row));
            vo.setDataIssue(row.getDataIssue());
            items.add(vo);
        }
        return items;
    }

    /**
     * 材料匹配汇总（设计 §5.2.5 接口 5）。
     *
     * <p><b>口径</b>：{@code totalRows} 直接取库里该工程明细数（= 已匹配 + 未匹配）；
     * {@code excludedRows} 无法从库里回算（被排除的行没落库），故返回 0 并由页面文案说明，
     * 真实排除数只在 {@link #run} 的回执里给（同一批次口径）。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 汇总对象
     * @throws IllegalArgumentException 工程 ID 为空
     */
    public MaterialSummaryVO summary(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }
        MaterialSummaryVO vo = new MaterialSummaryVO();
        vo.setTotalRows(swMaterialItemService.countByProjectId(projectId));
        vo.setMatchedRows(swMaterialItemService.countByMatchStatus(projectId, MATCH_STATUS_MATCHED));
        vo.setUnmatchedRows(swMaterialItemService.countByMatchStatus(projectId, MATCH_STATUS_UNMATCHED));
        vo.setLevel2Rows(swMaterialItemService.countByMatchLevel(projectId, "L2"));
        vo.setExcludedRows(0);
        vo.setEngineerTotal(swMaterialItemService.sumTotalPrice(projectId));
        vo.setStdTotal(swMaterialItemService.sumStdTotalPrice(projectId));
        vo.setPriceDiffTotal(swMaterialItemService.sumPriceDiff(projectId));
        return vo;
    }

    /**
     * 材料候选查看（设计 §5.2.6 接口 6）。
     *
     * <p><b>作用</b>：按材料明细行回查其匹配口径（大类 / 小类）下的全部价格库候选，
     * 并标记哪条是最终选中。候选口径从 {@code priceRefId} 定位的价格库记录反推；
     * 未匹配行或价格库记录已删除时返回空列表。</p>
     *
     * @param itemId 材料明细行 ID，必填
     * @return 候选列表；无数据时为空列表（非 {@code null}）
     * @throws IllegalArgumentException {@code itemId} 为空
     */
    public List<MaterialCandidateVO> candidates(String itemId) {
        if (itemId == null || itemId.trim().isEmpty()) {
            throw new IllegalArgumentException("材料明细ID不能为空");
        }
        List<MaterialCandidateVO> items = new ArrayList<MaterialCandidateVO>();
        SwMaterialItem item = swMaterialItemService.findById(itemId);
        if (item == null || item.getPriceRefId() == null || item.getPriceRefId().trim().isEmpty()) {
            // 未匹配行没有候选源，返回空列表（BR-008：未匹配留痕由 unmatched 接口承载）
            return items;
        }
        SwMaterialPriceRef selected = findPriceRef(item.getPriceRefId());
        if (selected == null) {
            return items;
        }
        List<SwMaterialPriceRef> rows = materialPriceProvider.candidates(
                selected.getCategoryL1(), selected.getCategoryL2());
        if (rows == null) {
            return items;
        }
        for (SwMaterialPriceRef row : rows) {
            MaterialCandidateVO vo = new MaterialCandidateVO();
            vo.setPriceRefId(row.getId());
            vo.setMaterialCode(row.getMaterialCode());
            vo.setMatchedName(row.getMaterialName());
            vo.setSpecModel(row.getSpecModel());
            vo.setUnit(row.getUnit());
            vo.setStdPrice(row.getStdPrice());
            vo.setSelected(row.getId() != null && row.getId().equals(item.getPriceRefId()));
            items.add(vo);
        }
        return items;
    }

    /**
     * 识别一行原始数据是否为装置性材料行，并完成 BR-002 / BR-003 / BR-004 取数
     * （设计 §7.2 步骤 2）。
     *
     * <p><b>四列来源说明</b>：设计 04 §7.2 明文要求「02 需在解析时把四列单价一并存入材料可用的
     * 中间结构，{@code MaterialRowIdentifier} 直接读 02 的 {@code QuotaTableResolver} 解析结果」。
     * 故本方法从 {@code QuotaRow} 的四个单价字段取值，执行 BR-002 判定；
     * 四列全无值时返回 {@code null}，该行不进明细（UC-001 异常处理「该行不算装置性材料」）。</p>
     *
     * @param projectId 工程 ID
     * @param row       02 的解析结果行（含 BR-002 四列单价）
     * @param user      当前登录用户，可为 {@code null}
     * @param now       当前时间
     * @return 识别出的材料明细实体；该行无值时返回 {@code null}
     */
    private SwMaterialItem identifyRow(String projectId, QuotaTableResolver.QuotaRow row,
                                       SysUser user, Date now) {
        if (row == null) {
            return null;
        }
        // BR-002 四列：配件单价 / 单价-未计价材料 / 建筑配件单价 / 未计价材料单价
        // 由 02 的 XlsxQuotaTableResolver 按表头识别列位后填充（设计 04 §7.2 进程内契约）
        BigDecimal partsPrice = ExtractTextUtils.parseAmount(row.getPartsPrice());
        BigDecimal unvaluedMatPrice = ExtractTextUtils.parseAmount(row.getUnvaluedMatPrice());
        BigDecimal buildPartsPrice = ExtractTextUtils.parseAmount(row.getBuildPartsPrice());
        BigDecimal unvaluedMatPrice2 = ExtractTextUtils.parseAmount(row.getUnvaluedMatPrice2());

        if (!materialRowIdentifier.isMaterialRow(partsPrice, unvaluedMatPrice,
                buildPartsPrice, unvaluedMatPrice2)) {
            return null;
        }

        String sourceTable = row.getSourceTable();
        BigDecimal unitPrice = materialRowIdentifier.resolveUnitPrice(sourceTable, partsPrice,
                unvaluedMatPrice, buildPartsPrice, unvaluedMatPrice2);
        // 合价与单价同口径取值（BR-004 不补算）：配件口径的合价沿用 02 的「合价-费用金额」
        BigDecimal totalPrice = materialRowIdentifier.resolveTotalPrice(sourceTable,
                ExtractTextUtils.parseAmount(row.getRepairFee()), null,
                ExtractTextUtils.parseAmount(row.getRepairFee()), unitPrice,
                partsPrice, buildPartsPrice);

        // 数量取自 02 的解析结果（原值 String，解析失败置 null，行保留并标注）
        BigDecimal quantity = ExtractTextUtils.parseQuantity(row.getQuantity());

        SwMaterialItem item = new SwMaterialItem();
        item.setId(newId());
        item.setProjectId(projectId);
        item.setSourceTable(sourceTable);
        item.setSourceRowNo(row.getRowNo());
        item.setQuotaCode(ExtractTextUtils.truncate(row.getQuotaCode(), 100));
        item.setMaterialName(ExtractTextUtils.truncate(row.getItemName(), 500));
        item.setUnit(ExtractTextUtils.truncate(row.getUnit(), 50));
        item.setQuantity(quantity);
        item.setUnitPrice(scale(unitPrice, PRICE_SCALE));
        item.setTotalPrice(scale(totalPrice, AMOUNT_SCALE));
        item.setMatchStatus(MATCH_STATUS_UNMATCHED);
        item.setMatchLevel("NONE");
        item.setCandidateCount(Integer.valueOf(0));

        String issue = null;
        // BR-003 扩展流程：同口径两列同时有值需要标注「多列有值」
        if (materialRowIdentifier.isMultiValueRow(sourceTable, partsPrice, unvaluedMatPrice,
                buildPartsPrice, unvaluedMatPrice2)) {
            issue = MaterialRowIdentifier.ISSUE_MULTI_VALUE;
        }
        // BR-004：单价有值但对应合价为空 → 合价置空并标注，不补算
        if (unitPrice != null && totalPrice == null) {
            issue = ExtractTextUtils.mergeIssue(issue, MaterialRowIdentifier.ISSUE_TOTAL_MISSING);
        }
        if (quantity == null) {
            issue = ExtractTextUtils.mergeIssue(issue, ISSUE_QUANTITY_MISSING);
        }
        item.setDataIssue(truncateIssue(issue));

        applyAudit(item, user, now);
        return item;
    }

    /**
     * 对一行材料明细执行名称匹配并回填匹配结果（设计 §7.2 步骤 4~5）。
     *
     * <p><b>计算口径（BR-006 / BR-007）</b>：</p>
     * <ul>
     *   <li>标准合价 = 标准单价 × 工程数量；数量缺失则置空并标注「数量缺失，无法计算」；</li>
     *   <li>单位不一致 → 价差与价差百分比置空并标注「单位不一致」，<b>不做自动换算</b>；</li>
     *   <li>价差 = 工程合价 - 标准合价；工程合价为 0 时价差百分比置空；</li>
     *   <li>未命中 → {@code UNMATCHED} + {@code NONE}，标准列与价差全部置空（BR-008 不估价）。</li>
     * </ul>
     *
     * @param item     待匹配的材料明细，非空
     * @param priceLib 已预加载的价格库全量记录
     */
    private void applyMatch(SwMaterialItem item, List<SwMaterialPriceRef> priceLib) {
        MaterialNameMatcher.MatchResult result = materialNameMatcher.match(item.getMaterialName(), priceLib);
        if (!result.isMatched() || result.getPrice() == null) {
            item.setMatchStatus(MATCH_STATUS_UNMATCHED);
            item.setMatchLevel("NONE");
            item.setCandidateCount(Integer.valueOf(0));
            item.setMatchedName(null);
            item.setStdUnit(null);
            item.setStdPrice(null);
            item.setStdTotalPrice(null);
            item.setPriceDiff(null);
            item.setPriceDiffPct(null);
            item.setPriceRefId(null);
            return;
        }

        SwMaterialPriceRef price = result.getPrice();
        item.setMatchStatus(MATCH_STATUS_MATCHED);
        item.setMatchLevel(result.getMatchLevel());
        item.setCandidateCount(Integer.valueOf(result.getCandidateCount()));
        item.setMatchedName(ExtractTextUtils.truncate(price.getMaterialName(), 500));
        item.setStdUnit(ExtractTextUtils.truncate(price.getUnit(), 50));
        item.setStdPrice(scale(price.getStdPrice(), PRICE_SCALE));
        item.setPriceRefId(price.getId());

        String issue = item.getDataIssue();
        if (result.isLevel2()) {
            issue = ExtractTextUtils.mergeIssue(issue, ISSUE_LEVEL2);
        }
        if (result.isMultiCandidate()) {
            issue = ExtractTextUtils.mergeIssue(issue, ISSUE_MULTI_CANDIDATE);
        }

        // 数量缺失 → 标准合价无法计算，价差一并置空
        if (item.getQuantity() == null) {
            item.setStdTotalPrice(null);
            item.setPriceDiff(null);
            item.setPriceDiffPct(null);
            issue = ExtractTextUtils.mergeIssue(issue, ISSUE_QUANTITY_MISSING);
            item.setDataIssue(truncateIssue(issue));
            return;
        }

        BigDecimal stdTotal = price.getStdPrice() == null ? null
                : price.getStdPrice().multiply(item.getQuantity()).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
        item.setStdTotalPrice(stdTotal);

        // 单位不一致 → 价差置空 + 标注，不换算（BR-006）
        if (isUnitMismatch(item.getUnit(), price.getUnit())) {
            item.setPriceDiff(null);
            item.setPriceDiffPct(null);
            issue = ExtractTextUtils.mergeIssue(issue, ISSUE_UNIT_MISMATCH);
            item.setDataIssue(truncateIssue(issue));
            return;
        }

        if (stdTotal == null || item.getTotalPrice() == null) {
            item.setPriceDiff(null);
            item.setPriceDiffPct(null);
            item.setDataIssue(truncateIssue(issue));
            return;
        }

        BigDecimal diff = item.getTotalPrice().subtract(stdTotal).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
        item.setPriceDiff(diff);
        // 工程合价为 0 时百分比留空（BR-007）
        if (item.getTotalPrice().compareTo(BigDecimal.ZERO) == 0) {
            item.setPriceDiffPct(null);
        } else {
            item.setPriceDiffPct(diff.multiply(new BigDecimal("100"))
                    .divide(item.getTotalPrice(), PERCENT_SCALE, RoundingMode.HALF_UP));
        }
        item.setDataIssue(truncateIssue(issue));
    }

    /**
     * 判定工程单位与库中单位是否不一致（BR-006）。
     *
     * <p><b>边界</b>：任一为空时<b>不判</b>为不一致——缺单位就不做价差置空，
     * 否则会把「库没填单位」误报成「单位不一致」。</p>
     *
     * @param projectUnit 工程侧单位，可为 {@code null}
     * @param stdUnit     库中单位，可为 {@code null}
     * @return {@code true} 表示单位不一致
     */
    private boolean isUnitMismatch(String projectUnit, String stdUnit) {
        if (projectUnit == null || stdUnit == null) {
            return false;
        }
        String a = projectUnit.trim();
        String b = stdUnit.trim();
        if (a.isEmpty() || b.isEmpty()) {
            return false;
        }
        return !a.equalsIgnoreCase(b);
    }

    /**
     * 把未匹配行还原成清单的「原因」列（逐字对齐设计 §5.2.4）。
     *
     * @param row 未匹配的材料明细，非空
     * @return 原因文案
     */
    private String resolveReason(SwMaterialItem row) {
        String issue = row.getDataIssue();
        if (issue != null) {
            if (issue.contains(ISSUE_UNIT_MISMATCH)) {
                return REASON_UNIT_MISMATCH;
            }
            if (issue.contains(ISSUE_QUANTITY_MISSING)) {
                return REASON_QUANTITY_MISSING;
            }
        }
        return REASON_NO_HIT;
    }

    /**
     * 材料明细实体转列表视图对象，隐藏内部列（设计 §6.2「明确不进入前端的字段」）。
     *
     * @param entity 材料明细实体，非空
     * @return 列表行视图对象
     */
    private MaterialItemVO toItemVO(SwMaterialItem entity) {
        MaterialItemVO vo = new MaterialItemVO();
        vo.setId(entity.getId());
        vo.setSourceTable(entity.getSourceTable());
        vo.setQuotaCode(entity.getQuotaCode());
        vo.setMaterialName(entity.getMaterialName());
        vo.setUnit(entity.getUnit());
        vo.setQuantity(entity.getQuantity());
        vo.setUnitPrice(entity.getUnitPrice());
        vo.setTotalPrice(entity.getTotalPrice());
        vo.setMatchedName(entity.getMatchedName());
        vo.setStdPrice(entity.getStdPrice());
        vo.setStdTotalPrice(entity.getStdTotalPrice());
        vo.setPriceDiff(entity.getPriceDiff());
        vo.setMatchStatus(entity.getMatchStatus());
        vo.setCandidateCount(entity.getCandidateCount());
        vo.setDataIssue(entity.getDataIssue());
        return vo;
    }

    /**
     * 价格库实体转列表视图对象，隐藏内部元数据列（设计 §6.2）。
     *
     * @param entity 价格库实体，非空
     * @return 列表行视图对象
     */
    private MaterialPriceVO toPriceVO(SwMaterialPriceRef entity) {
        MaterialPriceVO vo = new MaterialPriceVO();
        vo.setId(entity.getId());
        vo.setCategoryL1(entity.getCategoryL1());
        vo.setCategoryL2(entity.getCategoryL2());
        vo.setSpecModel(entity.getSpecModel());
        vo.setMaterialName(entity.getMaterialName());
        vo.setUnit(entity.getUnit());
        vo.setStdPrice(entity.getStdPrice());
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
     * 构造回执对象（统一填充口径，避免各处字段遗漏）。
     *
     * @param projectId       工程 ID
     * @param identifiedCount 识别行数
     * @param matchedCount    已匹配行数
     * @param unmatchedCount  未匹配行数
     * @param level2Count     二级降级行数
     * @param excludedCount   排除行数
     * @param status          状态
     * @param failReason      失败原因，可为 {@code null}
     * @return 回执对象
     */
    private MaterialRunResp buildResp(String projectId, int identifiedCount, int matchedCount,
                                      int unmatchedCount, int level2Count, int excludedCount,
                                      String status, String failReason) {
        MaterialRunResp resp = new MaterialRunResp();
        resp.setProjectId(projectId);
        resp.setIdentifiedCount(identifiedCount);
        resp.setMatchedCount(matchedCount);
        resp.setUnmatchedCount(unmatchedCount);
        resp.setLevel2MatchedCount(level2Count);
        resp.setExcludedCount(excludedCount);
        resp.setStatus(status);
        resp.setFailReason(failReason);
        return resp;
    }

    /**
     * 统计已匹配行数。
     *
     * @param items 明细列表
     * @return 已匹配行数
     */
    private int countMatched(List<SwMaterialItem> items) {
        int count = 0;
        for (SwMaterialItem item : items) {
            if (MATCH_STATUS_MATCHED.equals(item.getMatchStatus())) {
                count++;
            }
        }
        return count;
    }

    /**
     * 统计二级降级匹配行数。
     *
     * @param items 明细列表
     * @return 二级降级行数
     */
    private int countLevel2(List<SwMaterialItem> items) {
        int count = 0;
        for (SwMaterialItem item : items) {
            if ("L2".equals(item.getMatchLevel())) {
                count++;
            }
        }
        return count;
    }

    /**
     * 构造「按工程查材料明细」的条件（一次性取够，避免分页截断）。
     *
     * @param projectId 工程 ID
     * @return 查询条件实体
     */
    private SwMaterialItem materialConditionOf(String projectId) {
        SwMaterialItem condition = new SwMaterialItem();
        condition.setProjectId(projectId);
        condition.setBeginNum(Integer.valueOf(0));
        condition.setPageSize(Integer.valueOf(MAX_PAGE_SIZE * 20));
        return condition;
    }

    /**
     * 按价格库记录 ID 查询价格库实体（候选查看定位口径用）。
     *
     * <p><b>为什么走 Provider 而不是另开 DAO</b>：价格库全量快照已经在
     * {@code sw:matprice:all} 缓存里，单条回查直接复用快照即可。</p>
     *
     * @param priceRefId 价格库记录 ID，非空
     * @return 价格库实体；不存在时返回 {@code null}
     */
    private SwMaterialPriceRef findPriceRef(String priceRefId) {
        List<SwMaterialPriceRef> all = materialPriceProvider.loadAll();
        if (all == null) {
            return null;
        }
        for (SwMaterialPriceRef price : all) {
            if (price.getId() != null && price.getId().equals(priceRefId)) {
                return price;
            }
        }
        return null;
    }

    /**
     * 分批插入材料明细（每 {@link #BATCH_SIZE} 行一批，设计 §3.3 性能要求）。
     *
     * @param entities 待插入实体列表，非空
     */
    private void batchInsert(List<SwMaterialItem> entities) {
        for (int from = 0; from < entities.size(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE, entities.size());
            swMaterialItemService.batchAdd(new ArrayList<SwMaterialItem>(entities.subList(from, to)));
        }
    }

    /**
     * 补齐审计字段（设计 §4.1 审计字段 4 项）。
     *
     * @param item 材料明细实体，非空
     * @param user 当前登录用户，可为 {@code null}
     * @param now  当前时间
     */
    private void applyAudit(SwMaterialItem item, SysUser user, Date now) {
        if (user != null) {
            item.setCreator(ExtractTextUtils.truncate(user.getLoginName(), 50));
            item.setCreatorUserId(ExtractTextUtils.truncate(user.getUserId(), 40));
        }
        item.setCreateTime(now);
        item.setUpdateTime(now);
    }

    /**
     * 按目标标度收敛小数位；入参为空时原样返回 {@code null}。
     *
     * @param value 原值，可为 {@code null}
     * @param scale 目标标度
     * @return 收敛后的值
     */
    private BigDecimal scale(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, RoundingMode.HALF_UP);
    }

    /**
     * 归一执行模式：空值或非法值退回 {@code ALL}。
     *
     * @param mode 原始模式
     * @return 归一后的模式
     */
    private String normalizeMode(String mode) {
        if (mode == null) {
            return MODE_ALL;
        }
        String upper = mode.trim().toUpperCase();
        if (MODE_IDENTIFY.equals(upper) || MODE_MATCH.equals(upper)) {
            return upper;
        }
        return MODE_ALL;
    }

    /**
     * 把数据标注截断到列宽上限（{@code VARCHAR(300)}，见设计 §4.1）。
     *
     * @param issue 标注文本，可为 {@code null}
     * @return 截断后的标注
     */
    private String truncateIssue(String issue) {
        return ExtractTextUtils.truncate(issue, 300);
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
