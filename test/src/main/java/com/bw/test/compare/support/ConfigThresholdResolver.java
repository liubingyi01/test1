package com.bw.test.compare.support;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 基于配置的阈值解析器（设计 05 §3.3「已预留的扩展点」/ §5.2.7 阈值来源与回退）。
 *
 * <p><b>作用</b>：读取 {@code bwapp.sw.compare.threshold} 配置项作为全局默认阈值；
 * 配置缺失 / 非数值 / 小于 0 时回退 {@code 10}（需求 00-全局 §8 默认 10%），
 * 并给出设计 §5.2.7 规定的提示文案「阈值配置异常，已按默认 10% 标记」。</p>
 *
 * <p><b>为什么用 {@code @Value} 而不是 {@code Environment} 手动取</b>：
 * 设计 REG-3 明确本模块「<b>读取</b>新增配置键」，<b>不改</b> {@code application.yml}；
 * {@code @Value} 带默认值即可在键缺失时正常启动，无需触碰配置文件。</p>
 *
 * <p><b>配置值类型说明</b>：为容纳「非数值」这一需求要求的非法场景，
 * 注入为 {@link String} 后在 {@link #resolve(BigDecimal)} 内自行解析；
 * 若声明为 {@code BigDecimal}，Spring 类型转换失败会在容器启动期抛异常，
 * 反而<b>无法</b>实现需求要求的「回退默认值并提示照常产生标记」。</p>
 *
 * <p><b>线程安全</b>：本类无可变状态（配置值在注入后只读），单例安全。</p>
 *
 * @author 开发工程师
 */
@Component
public class ConfigThresholdResolver implements ThresholdResolver {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(ConfigThresholdResolver.class);

    /** 配置键：全局差异阈值（百分数）。设计 §11.1 REG-3 登记的读取目标。 */
    public static final String CONFIG_KEY = "bwapp.sw.compare.threshold";

    /** 默认阈值（百分数），对应需求 00-全局 §8。 */
    public static final BigDecimal DEFAULT_THRESHOLD = new BigDecimal("10");

    /** 回退提示文案，逐字对齐设计 §5.2.7。 */
    public static final String MSG_FALLBACK = "阈值配置异常，已按默认 10% 标记";

    /**
     * 配置原文。
     *
     * <p>特意声明为 {@link String} 并允许 {@code null}：缺键即回退，不能让容器启动失败。</p>
     */
    @Value("${" + CONFIG_KEY + ":}")
    private String configuredThreshold;

    /**
     * 解析本次对比生效的阈值。
     *
     * <p><b>优先级</b>：接口显式覆盖值 &gt; 配置值 &gt; 默认 10%。</p>
     *
     * <p><b>回退条件（需求 §6.2「阈值合法性」）</b>：配置为空串 / {@code null}、
     * 非数值、或小于 0 —— 三者任一命中即回退 {@code 10} 并置 {@code fallback=true}，
     * 同时 {@code log.warn}（设计 §3.3 日志与可观测性 ③）。</p>
     *
     * <p><b>边界</b>：阈值允许为 0（需求 UC-002 扩展流程「阈值为 0：除差异为 0 的维度外
     * 全部标记为超阈值」），故 {@code 0} <b>不</b>视为非法。</p>
     *
     * @param override 接口显式传入的覆盖阈值（百分数），可为 {@code null}
     * @return 解析结果，永不为 {@code null}
     */
    @Override
    public ThresholdResult resolve(BigDecimal override) {
        if (override != null) {
            // 接口显式指定：本身非法（负数）同样回退，避免用负阈值把全部行判成「正常」
            if (override.compareTo(BigDecimal.ZERO) < 0) {
                LOG.warn("接口覆盖阈值非法（小于 0）：" + override + "，回退默认 " + DEFAULT_THRESHOLD);
                return new ThresholdResult(DEFAULT_THRESHOLD, true, MSG_FALLBACK);
            }
            return new ThresholdResult(override, false, null);
        }

        BigDecimal parsed = parse(configuredThreshold);
        if (parsed == null) {
            LOG.warn("阈值配置缺失或非法（" + CONFIG_KEY + "=" + configuredThreshold
                    + "），已按默认 " + DEFAULT_THRESHOLD + " 标记");
            return new ThresholdResult(DEFAULT_THRESHOLD, true, MSG_FALLBACK);
        }
        return new ThresholdResult(parsed, false, null);
    }

    /**
     * 把配置原文解析为阈值：空值 / 非数值 / 小于 0 一律返回 {@code null} 表示需要回退。
     *
     * @param raw 配置原文，可为 {@code null}
     * @return 合法阈值；非法或缺失时返回 {@code null}
     */
    private BigDecimal parse(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(trimmed);
            return value.compareTo(BigDecimal.ZERO) < 0 ? null : value;
        } catch (NumberFormatException e) {
            // 非数值：需求明确要求回退而非报错，故此处吞下解析异常并交由调用方回退
            return null;
        }
    }

    /**
     * 设置阈值配置原文（配置值的程序化注入入口）。
     *
     * <p><b>为什么除了 {@code @Value} 还要这个 setter</b>：</p>
     * <ol>
     *   <li>生产环境由 Spring 的 {@code @Value} 注入，本方法不参与；</li>
     *   <li>单元测试需要在不启动容器的前提下覆盖「缺键 / 非数值 / 负数」等非法场景，
     *       这些分支正是需求 UC-002 异常处理要求的行为，必须可测；</li>
     *   <li>后续若实现「按工程差异化配置」（设计 §12.2 第 5 项登记的扩展点），
     *       可在运行时用本方法喂入工程级阈值，而不必改动 {@link #resolve} 的契约。</li>
     * </ol>
     *
     * @param configuredThreshold 配置原文，可为 {@code null}（等价于未配置，将回退默认值）
     */
    public void setConfiguredThreshold(String configuredThreshold) {
        this.configuredThreshold = configuredThreshold;
    }
}
