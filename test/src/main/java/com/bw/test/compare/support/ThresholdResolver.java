package com.bw.test.compare.support;

import java.math.BigDecimal;

/**
 * 阈值来源扩展点（设计 05 §3.3「已预留的扩展点」/ §7.1 {@code ThresholdResolver}）。
 *
 * <p><b>作用</b>：把「阈值从哪来」与「阈值怎么被用」解耦。本期实现
 * {@link ConfigThresholdResolver} 读配置中心（{@code bwapp.sw.compare.threshold}）；
 * 后续若改为按工程差异化配置（需求 §12.2 第 5 项已登记的能力边界），
 * 只需新增一个实现而<b>不改调用方</b>。</p>
 *
 * <p><b>契约（所有实现必须遵守）</b>：</p>
 * <ol>
 *   <li>入参 {@code override} 非空时<b>优先</b>采信，不做合法性回退之外的任何改写
 *       （接口调用方显式指定的值即用户意图）；</li>
 *   <li>配置缺失 / 非数值 / 小于 0 时<b>回退默认 10%</b> 并置 {@code fallback=true}
 *       （需求 §6.2 校验规则「阈值合法性」），<b>不得抛异常中断对比</b>——
 *       需求明确「标记结果照常产生」；</li>
 *   <li>返回值永不为 {@code null}，且 {@code threshold} 永不为 {@code null}。</li>
 * </ol>
 *
 * @author 开发工程师
 */
public interface ThresholdResolver {

    /**
     * 解析本次对比生效的阈值。
     *
     * @param override 接口显式传入的覆盖阈值（百分数），可为 {@code null}
     * @return 解析结果，永不为 {@code null}
     */
    ThresholdResult resolve(BigDecimal override);
}
