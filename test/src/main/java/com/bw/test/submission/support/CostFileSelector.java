package com.bw.test.submission.support;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 造价文件三档择一器（设计 §7.2 BR-004）。
 *
 * <p><b>作用</b>：同一工程下若存在多份造价文件（估算 / 概算 / 结算），按业务优先级
 * 只保留一份参与后续对比，其余标记为已排除但<b>保留在文件清单中</b>。</p>
 *
 * <p><b>优先级</b>：结算 &gt; 概算 &gt; 估算。即同一工程同时存在结算书与概算书时，
 * 保留<b>结算书</b>，概算书置 {@code is_excluded=1}。这与 BR-001 的同字数排序规则同向，
 * 但语义不同：BR-001 是「一个文件同时命中多词」的取舍，BR-004 是「多份文件」的取舍。</p>
 *
 * <p><b>输入输出语义</b>：入参为同一工程下的文件列表（元素只读类型 + 文件名），
 * 返回每份文件是否被排除及原因；调用方据此回写 {@code is_excluded} 与
 * {@code exclude_reason}。不修改入参对象，保证幂等可重入。</p>
 *
 * <p><b>边界</b>：工程内无造价文件时返回空列表（不是 {@code null}），
 * 由调用方决定后续「未识别出可处理的送审文件」的业务分支。</p>
 *
 * @author 开发工程师
 */
@Component
public class CostFileSelector {

    /** 结算权重，最大者优先保留。 */
    private static final int RANK_SETTLEMENT = 3;

    /** 概算权重。 */
    private static final int RANK_BUDGET = 2;

    /** 估算权重，最小。 */
    private static final int RANK_ESTIMATE = 1;

    /**
     * 对同一工程下的候选文件执行三档择一。
     *
     * @param candidates 同一工程下的造价文件描述列表，可为 {@code null}
     * @return 每份造价文件的取舍结论，顺序与入参一致；无候选时返回空列表
     */
    public List<Selection> select(List<Candidate> candidates) {
        List<Selection> result = new ArrayList<Selection>();
        if (candidates == null || candidates.isEmpty()) {
            return result;
        }

        // 第一步：找出本工程中优先级最高的类型（结算 > 概算 > 估算）
        int bestRank = 0;
        for (Candidate c : candidates) {
            int rank = rankOf(c.getFileType());
            if (rank > bestRank) {
                bestRank = rank;
            }
        }

        if (bestRank == 0) {
            // 无任何造价类型，全部不参与择一（交调用方按「未识别」分支处理）
            return result;
        }

        // 第二步：优先级等于最高者保留一份，其余排除；同类型多份时保留第一份并记原因
        boolean kept = false;
        for (Candidate c : candidates) {
            int rank = rankOf(c.getFileType());
            if (rank == bestRank && !kept) {
                result.add(new Selection(c.getFileName(), false, null));
                kept = true;
            } else if (rank == bestRank) {
                result.add(new Selection(c.getFileName(), true,
                        "择一排除：同类造价文件已保留一份（" + typeName(bestRank) + "）"));
            } else {
                result.add(new Selection(c.getFileName(), true,
                        "择一排除：存在更高优先级类型（" + typeName(bestRank) + "）"));
            }
        }
        return result;
    }

    /**
     * 类型编码 → 权重；非造价类型返回 0（不参与择一）。
     *
     * @param fileType 字典 {@code SW_FILE_TYPE} 的类型编码，可为 {@code null}
     * @return 权重值，0 表示非造价类型
     */
    private int rankOf(String fileType) {
        if ("SETTLEMENT".equals(fileType)) {
            return RANK_SETTLEMENT;
        }
        if ("BUDGET".equals(fileType)) {
            return RANK_BUDGET;
        }
        if ("ESTIMATE".equals(fileType)) {
            return RANK_ESTIMATE;
        }
        return 0;
    }

    /**
     * 权重 → 中文类型名，用于拼装排除原因。
     *
     * @param rank 权重值
     * @return 中文名；未知权重返回「造价文件」
     */
    private String typeName(int rank) {
        if (rank == RANK_SETTLEMENT) {
            return "结算书";
        }
        if (rank == RANK_BUDGET) {
            return "概算书";
        }
        if (rank == RANK_ESTIMATE) {
            return "估算书";
        }
        return "造价文件";
    }

    /**
     * 候选文件描述（只读入参），调用方用识别结果填充。
     *
     * @author 开发工程师
     */
    public static class Candidate {

        /** 文件名。 */
        private final String fileName;

        /** 已识别出的类型编码。 */
        private final String fileType;

        /**
         * 构造候选。
         *
         * @param fileName 文件名，非空
         * @param fileType 类型编码，可为 {@code null}（未识别）
         */
        public Candidate(String fileName, String fileType) {
            this.fileName = fileName;
            this.fileType = fileType;
        }

        public String getFileName() {
            return fileName;
        }

        public String getFileType() {
            return fileType;
        }
    }

    /**
     * 择一结论（只读出参）。
     *
     * @author 开发工程师
     */
    public static class Selection {

        /** 文件名。 */
        private final String fileName;

        /** 是否被排除：{@code true} 表示置 {@code is_excluded=1}。 */
        private final boolean excluded;

        /** 排除原因；未排除时为 {@code null}。 */
        private final String reason;

        /**
         * 构造结论。
         *
         * @param fileName 文件名，非空
         * @param excluded 是否排除
         * @param reason   排除原因，未排除时传 {@code null}
         */
        public Selection(String fileName, boolean excluded, String reason) {
            this.fileName = fileName;
            this.excluded = excluded;
            this.reason = reason;
        }

        public String getFileName() {
            return fileName;
        }

        public boolean isExcluded() {
            return excluded;
        }

        public String getReason() {
            return reason;
        }
    }
}
