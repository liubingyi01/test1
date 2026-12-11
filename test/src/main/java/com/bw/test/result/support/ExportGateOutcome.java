package com.bw.test.result.support;

import com.bw.biz.result.dto.ExportableProjectRow;

import java.util.ArrayList;
import java.util.List;

/**
 * 导出门禁的判定结果（设计 06 §7.2 {@code exportBatch} 步骤 1 的产物）。
 *
 * <p><b>三块内容</b>：① {@code rejectedMessage} 非空即整体拒绝（文案逐字取
 * 设计 §5.2.3 的约定，前端直接 toast）；② {@code included} 是真正进文件的工程；
 * ③ {@code excluded} 是<b>被排除但要说给用户听</b>的工程清单——需求 UC-002 扩展流程
 * 要求「导出结果里列明被排除的工程清单」，只在前端弹一下不够，必须进文件说明行。</p>
 *
 * @author 开发工程师
 */
public class ExportGateOutcome {

    /** 排除清单在说明行中的最大展示条数，超出折叠为「等 N 个」，防止单元格超长。 */
    private static final int MAX_DISPLAY = 20;

    /** 拒绝文案；非空表示本次导出被整体拒绝。 */
    private final String rejectedMessage;

    /** 通过门禁、要写入文件的工程（顺序即文件中的分节顺序）。 */
    private final List<ExportableProjectRow> included;

    /** 被排除的工程与原因（仅用于说明行与日志，不进数据区）。 */
    private final List<Excluded> excluded;

    /**
     * 构造判定结果。
     *
     * @param rejectedMessage 拒绝文案，可为 {@code null}
     * @param included        通过门禁的工程，可为 {@code null}
     * @param excluded        被排除清单，可为 {@code null}
     */
    private ExportGateOutcome(String rejectedMessage, List<ExportableProjectRow> included,
                              List<Excluded> excluded) {
        this.rejectedMessage = rejectedMessage;
        this.included = included == null ? new ArrayList<ExportableProjectRow>() : included;
        this.excluded = excluded == null ? new ArrayList<Excluded>() : excluded;
    }

    /**
     * 构造「整体拒绝」结果。
     *
     * @param message 拒绝文案（设计 §5.2.3 三条校验的约定文案）
     * @return 结果
     */
    public static ExportGateOutcome reject(String message) {
        return new ExportGateOutcome(message, null, null);
    }

    /**
     * 构造「放行」结果。
     *
     * @param included 通过门禁的工程
     * @param excluded 被排除的工程清单
     * @return 结果
     */
    public static ExportGateOutcome pass(List<ExportableProjectRow> included, List<Excluded> excluded) {
        return new ExportGateOutcome(null, included, excluded);
    }

    /**
     * 是否被整体拒绝。
     *
     * @return 是返回 {@code true}
     */
    public boolean isRejected() {
        return rejectedMessage != null && !rejectedMessage.trim().isEmpty();
    }

    /**
     * 生成写入 Sheet 说明行的被排除清单文本（需求 UC-002 扩展流程）。
     *
     * @return 「被排除工程：甲（未完成处理：处理中）、乙（无对比结果）」；无排除项返回 {@code null}
     */
    public String describeExcluded() {
        if (excluded.isEmpty()) {
            return null;
        }
        StringBuilder text = new StringBuilder("被排除工程：");
        int limit = Math.min(excluded.size(), MAX_DISPLAY);
        for (int i = 0; i < limit; i++) {
            Excluded item = excluded.get(i);
            if (i > 0) {
                text.append('、');
            }
            text.append(item.getProjectName()).append('（').append(item.getReason()).append('）');
        }
        if (excluded.size() > limit) {
            text.append(" 等 ").append(excluded.size()).append(" 个");
        }
        return text.toString();
    }

    public String getRejectedMessage() {
        return rejectedMessage;
    }

    public List<ExportableProjectRow> getIncluded() {
        return included;
    }

    public List<Excluded> getExcluded() {
        return excluded;
    }

    /**
     * 被排除的工程与原因。
     *
     * @author 开发工程师
     */
    public static class Excluded {

        /** 工程 ID。 */
        private final String projectId;

        /** 工程名称（说明行展示）。 */
        private final String projectName;

        /** 排除原因（中文，面向用户）。 */
        private final String reason;

        /**
         * 构造排除项。
         *
         * @param projectId   工程 ID
         * @param projectName 工程名称
         * @param reason      排除原因
         */
        public Excluded(String projectId, String projectName, String reason) {
            this.projectId = projectId;
            this.projectName = projectName;
            this.reason = reason;
        }

        public String getProjectId() {
            return projectId;
        }

        public String getProjectName() {
            return projectName;
        }

        public String getReason() {
            return reason;
        }
    }
}
