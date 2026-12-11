package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareDetail;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 差异原因保留器（设计 05 §7.1 {@code ReasonPreserver} / §7.2 步骤 2、7 / BR-011）。
 *
 * <p><b>作用</b>：解决「重算差异时不清空已填写内容」这一硬要求。
 * 重算采用「按工程先删后插」，旧明细行连同其差异原因会被物理删除；
 * 若不做任何处理，用户填过的原因会在每次「重新对比」后丢失。
 * 本类通过在删除前快照、插入后回填，把原因原样带过一轮重算。</p>
 *
 * <p><b>键的选择（{@code job_match_id}）</b>：设计 §7.2 步骤 2 原文即
 * 「把现有 {@code (job_match_id) → (diffReason, ...)} 缓存到内存」。
 * 选它而不是 {@code id}（每次重算都重新生成 UUID）或
 * {@code (project_id, source_id, source_type)}（那是 {@code t_sw_job_match} 的键），
 * 因为 03 模块的 {@code t_sw_job_match.id} 在同一工程内重算后<b>会</b>重建——
 * 故回填失败是可能发生的（见 {@link #restore} 的兜底说明）。</p>
 *
 * <p><b>作用域</b>：单次 {@code run} 调用内的请求级内存，<b>不是</b>跨请求缓存
 * （设计 §11.2 第 6 类「缓存与缓存失效点」明确「{@code ReasonPreserver} 用请求内内存，
 * 非跨请求缓存」）。因此本类不做线程安全设计，但每次使用必须新建实例或先
 * {@link #clear()}，避免上一个工程的快照泄漏到下一个工程。</p>
 *
 * @author 开发工程师
 */
public class ReasonPreserver {

    /** 快照：{@code job_match_id → 差异原因留存}。 */
    private final Map<String, ReasonSnapshot> snapshots = new HashMap<String, ReasonSnapshot>();

    /**
     * 快照该工程现有明细的差异原因（重算前调用，设计 §7.2 步骤 2）。
     *
     * <p><b>入参语义</b>：{@code details} 为删除前的明细行；仅
     * {@code diffReason} 非空（{@code trim()} 后）的行进入快照——
     * 空原因无需保留，跳过也让回填阶段的判断更简单。</p>
     *
     * <p><b>边界</b>：{@code details} 为 {@code null} 或空集合时清空快照，不报错。</p>
     *
     * @param details 重算前的明细行，可为 {@code null}
     */
    public void snapshot(List<SwCompareDetail> details) {
        clear();
        if (details == null) {
            return;
        }
        for (SwCompareDetail detail : details) {
            if (detail.getJobMatchId() == null) {
                continue;
            }
            if (detail.getDiffReason() == null || detail.getDiffReason().trim().isEmpty()) {
                continue;
            }
            snapshots.put(detail.getJobMatchId(), new ReasonSnapshot(
                    detail.getDiffReason(), detail.getReasonEditorId(), detail.getReasonEditor(),
                    detail.getReasonEditTime()));
        }
    }

    /**
     * 按 {@code job_match_id} 回填差异原因（重算后调用，设计 §7.2 步骤 7）。
     *
     * <p><b>语义</b>：命中快照时把 {@code diffReason} / {@code reasonEditorId} /
     * {@code reasonEditor} / {@code reasonEditTime} 四项原样写回新行——
     * <b>连同修改人一起保留</b>，否则 BR-011「记录最后修改人与修改时间」在重算后即失效。</p>
     *
     * <p><b>未命中时的兜底</b>：返回 {@code false}，新行保持空原因。
     * 这种情况在上游 03 重算导致 {@code job_match_id} 全量变化时会发生；
     * 设计 §12.2 第 4 项「不保留历史版本链」意味着无额外手段可恢复，
     * 故<b>不静默</b>——由调用方把它计入 {@code preservedReasonCount} 并在回执中暴露。</p>
     *
     * @param detail 重建后的明细行，非空
     * @return {@code true} 表示已回填，{@code false} 表示快照中无对应原因
     */
    public boolean restore(SwCompareDetail detail) {
        if (detail == null || detail.getJobMatchId() == null) {
            return false;
        }
        ReasonSnapshot snapshot = snapshots.get(detail.getJobMatchId());
        if (snapshot == null) {
            return false;
        }
        detail.setDiffReason(snapshot.diffReason);
        detail.setReasonEditorId(snapshot.editorId);
        detail.setReasonEditor(snapshot.editorName);
        detail.setReasonEditTime(snapshot.editTime);
        return true;
    }

    /**
     * 返回当前快照条数（回执与日志用）。
     *
     * @return 已快照的差异原因条数
     */
    public int size() {
        return snapshots.size();
    }

    /**
     * 清空快照（幂等重算前调用，避免上一次工程的数据残留）。
     */
    public void clear() {
        snapshots.clear();
    }

    /**
     * 单条差异原因快照。
     *
     * <p><b>不可变</b>：构造后不再变更。</p>
     *
     * @author 开发工程师
     */
    private static final class ReasonSnapshot {

        /** 差异原因。 */
        private final String diffReason;

        /** 最后修改人 ID。 */
        private final String editorId;

        /** 最后修改人姓名。 */
        private final String editorName;

        /** 最后修改时间。 */
        private final Date editTime;

        /**
         * 构造快照。
         *
         * @param diffReason 差异原因，非空
         * @param editorId   修改人 ID，可为 {@code null}
         * @param editorName 修改人姓名，可为 {@code null}
         * @param editTime   修改时间，可为 {@code null}
         */
        private ReasonSnapshot(String diffReason, String editorId, String editorName, Date editTime) {
            this.diffReason = diffReason;
            this.editorId = editorId;
            this.editorName = editorName;
            this.editTime = editTime;
        }
    }
}
