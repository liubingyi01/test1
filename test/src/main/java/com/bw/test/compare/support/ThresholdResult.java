package com.bw.test.compare.support;

import java.math.BigDecimal;

/**
 * 阈值解析结果载体（设计 05 §7.2 {@code ThresholdResolver.resolve} 的返回体）。
 *
 * <p><b>作用</b>：把「生效阈值」与「是否发生过回退」两件事一起带回调用方——
 * 前者写进 {@code t_sw_compare_detail.threshold_value} 作为快照（设计 §5.2.7 第 3 条），
 * 后者驱动 {@code /compare/threshold.do} 的 {@code fallback} 字段与
 * {@code /compare/run.do} 回执的 {@code thresholdFallback}，从而让
 * 需求 UC-002「阈值配置异常，已按默认 10% 标记」的提示有数据来源。</p>
 *
 * <p><b>不可变</b>：构造后不再变更，可安全跨线程传递。</p>
 *
 * @author 开发工程师
 */
public final class ThresholdResult {

    /** 生效阈值（百分数，如 {@code 10} 表示 10%）。 */
    private final BigDecimal threshold;

    /** 是否因配置缺失 / 非法而回退到默认值。 */
    private final boolean fallback;

    /** 回退提示文案，未回退时为 {@code null}。 */
    private final String message;

    /**
     * 构造解析结果。
     *
     * @param threshold 生效阈值，非空
     * @param fallback  是否回退
     * @param message   回退提示，未回退时传 {@code null}
     */
    public ThresholdResult(BigDecimal threshold, boolean fallback, String message) {
        this.threshold = threshold;
        this.fallback = fallback;
        this.message = message;
    }

    /**
     * 返回生效阈值。
     *
     * @return 生效阈值（百分数）
     */
    public BigDecimal getThreshold() {
        return threshold;
    }

    /**
     * 返回是否发生过回退。
     *
     * @return {@code true} 表示配置缺失 / 非法并已回退
     */
    public boolean isFallback() {
        return fallback;
    }

    /**
     * 返回回退提示文案。
     *
     * @return 回退提示；未回退时为 {@code null}
     */
    public String getMessage() {
        return message;
    }
}
