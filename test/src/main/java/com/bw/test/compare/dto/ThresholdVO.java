package com.bw.test.compare.dto;

import java.math.BigDecimal;

/**
 * 阈值配置读取结果（设计 05 §5.2.7 返回体）。
 *
 * <p><b>作用</b>：把「当前生效阈值」与「是否回退」一起回给页面，
 * 支撑需求 UC-002 异常处理「阈值配置异常，已按默认 10% 标记」的顶部提示条。</p>
 *
 * <p><b>为什么带 {@code message}</b>：提示文案由后端统一给出，
 * 避免前端各自拼一句导致与需求原文不一致（需求原文即固定一句）。</p>
 *
 * @author 开发工程师
 */
public class ThresholdVO {

    /** 当前生效阈值（百分数）。 */
    private BigDecimal threshold;

    /** 是否已回退到默认值。 */
    private Boolean fallback;

    /** 回退时的提示文案；未回退时为 {@code null}。 */
    private String message;

    /**
     * 返回当前生效阈值。
     *
     * @return 阈值（百分数）
     */
    public BigDecimal getThreshold() {
        return threshold;
    }

    /**
     * 设置当前生效阈值。
     *
     * @param threshold 阈值（百分数）
     */
    public void setThreshold(BigDecimal threshold) {
        this.threshold = threshold;
    }

    /**
     * 返回是否已回退。
     *
     * @return {@code true} 表示配置异常并已回退
     */
    public Boolean getFallback() {
        return fallback;
    }

    /**
     * 设置是否已回退。
     *
     * @param fallback 是否已回退
     */
    public void setFallback(Boolean fallback) {
        this.fallback = fallback;
    }

    /**
     * 返回提示文案。
     *
     * @return 提示文案；未回退时为 {@code null}
     */
    public String getMessage() {
        return message;
    }

    /**
     * 设置提示文案。
     *
     * @param message 提示文案
     */
    public void setMessage(String message) {
        this.message = message;
    }
}
