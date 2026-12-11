package com.bw.test.result.support;

import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.test.result.dto.ExportBatchRequest;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 导出门禁：BR-003「只有已完成且已匹配作业数 &gt; 0 的工程可导出」的唯一判定处。
 *
 * <p><b>做两件事</b>：① 按导出范围收集候选工程并逐条判门禁，产出「放行清单 +
 * 被排除清单」，或整体拒绝；② 保证拒绝文案与设计 §5.2.3 逐字一致，
 * 前端无需二次判断。工程的可导出性只在这里算一次，
 * {@code /result/exportableProjects.do} 的 {@code selectable} 也复用同一口径
 * （见 {@code SwResultAppService.exportableProjects}），避免「能勾却被拒」。</p>
 *
 * <p><b>🔴 校验顺序与设计的差异（已记入自检偏差清单）</b>：设计 §5.2.3 把
 * 「MANUAL 且未勾工程 → 请至少选择一个工程」列在序号 3，实现在<b>取数之前</b>先判它。
 * 若严格按序号执行，未勾工程时候选集为空，会先命中序号 1 的文案
 * 「暂无可导出的已完成工程」——用户明明是自己没勾，却被告知系统里没有已完成工程，
 * 属文案错位。顺序前移只影响拒绝理由的措辞，不影响放行结果。</p>
 *
 * <p><b>数据口径</b>：候选集来自 {@code queryAllProjectExportRows}（全部工程 +
 * 各自在 {@code t_sw_compare_detail} 的行数），门禁所需的状态与计数一次取全，
 * 不做逐工程 N+1 查询。本类只读，不写库。</p>
 *
 * @author 开发工程师
 */
@Component
public class ExportGateChecker {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(ExportGateChecker.class);

    /** 文案：无任何已完成工程可导出（设计 §5.2.3 校验 1）。 */
    public static final String MSG_NO_EXPORTABLE = "暂无可导出的已完成工程，请先完成处理";

    /** 文案：候选工程都没有对比结果（设计 §5.2.3 校验 2）。 */
    public static final String MSG_NO_COMPARE_RESULT = "所选工程无对比结果可导出";

    /** 文案：手工勾选但未选工程（设计 §5.2.3 校验 3）。 */
    public static final String MSG_NO_PROJECT_SELECTED = "请至少选择一个工程";

    /** 文案：未选择导出范围（设计 §5.2.3 入参必填，本实现补的前置校验）。 */
    public static final String MSG_NO_SCOPE = "请选择导出范围";

    /** 工程处理状态：已完成。 */
    private static final String STATUS_DONE = "DONE";

    /** 排除原因前缀：未完成处理。 */
    private static final String REASON_NOT_DONE = "未完成处理";

    /** 排除原因：无对比结果。 */
    private static final String REASON_NO_RESULT = "无对比结果";

    /** 排除原因：工程不存在或已删除。 */
    private static final String REASON_NOT_FOUND = "工程不存在或已删除";

    /** 06 的只读查询服务。 */
    @Autowired
    private ISwResultQueryService swResultQueryService;

    /** 字典文案翻译器（排除原因里带上状态的中文名）。 */
    @Autowired
    private ExportDictTexts exportDictTexts;

    /**
     * 判定一次批量导出的可导出范围。
     *
     * <p><b>入参语义</b>：{@code req.exportScope} 必填；{@code FILTERED} 时
     * {@code filterCostFileType} 参与候选收集（造价文件类型是<b>工程级</b>属性，
     * 而差异标记 / 命中维度是<b>明细行级</b>条件，只影响写多少行、不影响选哪些工程）；
     * {@code MANUAL} 时按 {@code projectIds} 取。</p>
     *
     * <p><b>返回语义</b>：{@link ExportGateOutcome#isRejected()} 为真时调用方
     * <b>不得</b>生成任何文件；否则 {@code included} 非空，
     * {@code excluded} 可为空。</p>
     *
     * @param req 批量导出请求，非空
     * @return 门禁结果
     */
    public ExportGateOutcome check(ExportBatchRequest req) {
        String scope = req.getExportScope() == null ? "" : req.getExportScope().trim().toUpperCase();
        if (scope.isEmpty()) {
            return ExportGateOutcome.reject(MSG_NO_SCOPE);
        }
        List<String> selected = req.getProjectIds() == null
                ? new ArrayList<String>() : req.getProjectIds();
        if (ExportBatchRequest.SCOPE_MANUAL.equals(scope) && selected.isEmpty()) {
            // 前置到取数之前：否则空勾选会命中「暂无可导出的已完成工程」，把责任推给系统
            return ExportGateOutcome.reject(MSG_NO_PROJECT_SELECTED);
        }

        List<ExportableProjectRow> all = swResultQueryService.queryAllProjectExportRows(null);
        List<ExportableProjectRow> candidates = collect(scope, selected, req.getFilterCostFileType(), all);
        // 「勾了但库里已无」的工程也要出现在说明行里，否则用户会发现勾选数与文件分节数对不上却查不到原因
        List<ExportGateOutcome.Excluded> excluded = ExportBatchRequest.SCOPE_MANUAL.equals(scope)
                ? findMissing(selected, candidates) : new ArrayList<ExportGateOutcome.Excluded>();
        if (!excluded.isEmpty()) {
            LOG.info("批量导出忽略不存在的工程 " + excluded.size() + " 个");
        }
        if (candidates.isEmpty()) {
            // 勾的全是「库里已无」的工程：同样归入「无可导出工程」，此时不产文件，说明行也无从承载
            return ExportGateOutcome.reject(MSG_NO_EXPORTABLE);
        }

        List<ExportableProjectRow> included = new ArrayList<ExportableProjectRow>();
        boolean anyDone = false;
        for (ExportableProjectRow row : candidates) {
            if (row == null || row.getProjectId() == null) {
                continue;
            }
            boolean done = STATUS_DONE.equals(row.getProcessStatus());
            if (!done) {
                excluded.add(new ExportGateOutcome.Excluded(row.getProjectId(), row.getProjectName(),
                        REASON_NOT_DONE + "：" + exportDictTexts.projectStatusText(row.getProcessStatus())));
                continue;
            }
            anyDone = true;
            if (row.getMatchedJobCount() <= 0) {
                excluded.add(new ExportGateOutcome.Excluded(row.getProjectId(),
                        row.getProjectName(), REASON_NO_RESULT));
                continue;
            }
            included.add(row);
        }

        if (!included.isEmpty()) {
            return ExportGateOutcome.pass(included, excluded);
        }
        // 区分两种「全军覆没」：系统里压根没有已完成工程 vs 已完成了但没算出对比结果
        return anyDone ? ExportGateOutcome.reject(MSG_NO_COMPARE_RESULT)
                : ExportGateOutcome.reject(MSG_NO_EXPORTABLE);
    }

    /**
     * 按导出范围收集候选工程。
     *
     * @param scope        已规范化的导出范围（大写、非空）
     * @param selected     手工勾选的工程 ID 列表
     * @param costFileType 造价文件类型筛选（仅 {@code FILTERED} 生效）
     * @param all          全部工程行
     * @return 候选工程；范围未知时返回空集合（调用方按「无可导出工程」拒绝）
     */
    private List<ExportableProjectRow> collect(String scope, List<String> selected,
                                               String costFileType, List<ExportableProjectRow> all) {
        List<ExportableProjectRow> candidates = new ArrayList<ExportableProjectRow>();
        if (all == null || all.isEmpty()) {
            return candidates;
        }
        if (ExportBatchRequest.SCOPE_ALL.equals(scope)) {
            candidates.addAll(all);
            return candidates;
        }
        if (ExportBatchRequest.SCOPE_FILTERED.equals(scope)) {
            String type = costFileType == null ? "" : costFileType.trim();
            for (ExportableProjectRow row : all) {
                if (row != null && (type.isEmpty() || type.equals(row.getCostFileType()))) {
                    candidates.add(row);
                }
            }
            return candidates;
        }
        if (ExportBatchRequest.SCOPE_MANUAL.equals(scope)) {
            Set<String> wanted = new HashSet<String>();
            for (String id : selected) {
                if (id != null && !id.trim().isEmpty()) {
                    wanted.add(id.trim());
                }
            }
            for (ExportableProjectRow row : all) {
                if (row != null && row.getProjectId() != null && wanted.contains(row.getProjectId())) {
                    candidates.add(row);
                }
            }
            return candidates;
        }
        // 未知范围：不猜语义，交由调用方拒绝（设计只定义 ALL / FILTERED / MANUAL）
        return candidates;
    }

    /**
     * 找出「勾了但库里已经没有」的工程，用于日志与说明行的缺失提示。
     *
     * @param selected   勾选的工程 ID 列表
     * @param candidates 已匹配到的候选工程
     * @return 缺失工程清单（可能为空）
     */
    private List<ExportGateOutcome.Excluded> findMissing(List<String> selected,
                                                         List<ExportableProjectRow> candidates) {
        Set<String> found = new HashSet<String>();
        for (ExportableProjectRow row : candidates) {
            if (row != null && row.getProjectId() != null) {
                found.add(row.getProjectId());
            }
        }
        List<ExportGateOutcome.Excluded> missing = new ArrayList<ExportGateOutcome.Excluded>();
        for (String id : selected) {
            String key = id == null ? "" : id.trim();
            if (!key.isEmpty() && !found.contains(key)) {
                missing.add(new ExportGateOutcome.Excluded(key, key, REASON_NOT_FOUND));
            }
        }
        return missing;
    }
}
