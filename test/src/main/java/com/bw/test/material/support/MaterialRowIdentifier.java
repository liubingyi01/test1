package com.bw.test.material.support;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

/**
 * 装置性材料识别器：实现 BR-002「四列有值判定」、BR-003「单价取数优先级」与
 * BR-004「合价取数」（设计 04 §7.1 识别器（支撑） / §7.2 步骤 2）。
 *
 * <p><b>作用</b>：把「一行表三甲 / 表三乙原始数据是否算装置性材料、单价与合价各取哪一列」
 * 这一组纯规则从 AppService 中抽出来，使其成为<b>无状态、无依赖、可单测</b>的判定单元。
 * 业务链路 {@code SwMaterialAppService} 只负责取数与落库，不承载这里的口径。</p>
 *
 * <p><b>规则口径（逐字对齐需求 §6.1）</b>：</p>
 * <ul>
 *   <li><b>BR-002</b>：配件单价 / 单价-未计价材料 / 建筑配件单价 / 未计价材料单价 四列中
 *       <b>任一列有值</b>即算装置性材料。「有值」= <b>非空且非零</b>（需求 §10 第 2 项已假设）。</li>
 *   <li><b>BR-003</b>：有配件单价则取配件单价，没有则取未计价材料单价；表三乙同理取
 *       <b>建筑配件单价</b>，没有则取未计价材料单价。两列同时有值取配件口径
 *       <b>并标注「多列有值」</b>。</li>
 *   <li><b>BR-004</b>：合价与单价口径<b>对应取值</b>；单价有值但对应合价为空时置空并标注
 *       「合价缺失」，<b>不用「单价 × 数量」补算</b>。</li>
 * </ul>
 *
 * <p><b>边界与异常语义</b>：所有入参允许为 {@code null}（该列在源表中不存在或未取到），
 * 一律按「无值」处理，<b>不抛异常</b>；非数值文本由调用方在解析阶段置为 {@code null}，
 * 本类只面对已解析的 {@link BigDecimal}。</p>
 *
 * @author 开发工程师
 */
@Component
public class MaterialRowIdentifier {

    /** 标注：同一行多列单价同时有值（BR-003 扩展流程）。 */
    public static final String ISSUE_MULTI_VALUE = "多列有值";

    /** 标注：单价列有值但对应合价列为空（BR-004，不补算）。 */
    public static final String ISSUE_TOTAL_MISSING = "合价缺失";

    /** 来源表：表三甲（设备检修单位工程表），取「配件单价」。 */
    public static final String SOURCE_TABLE_3A = "TABLE_3A";

    /**
     * 构造识别器。
     *
     * <p>无状态，可由 Spring 单例注入；单元测试可直接 {@code new} 使用。</p>
     */
    public MaterialRowIdentifier() {
    }

    /**
     * 判定一行是否为装置性材料行（BR-002）。
     *
     * <p><b>作用</b>：四列任一「非空且非零」即命中。四列全空（或全零）的行不进明细，
     * 需求 UC-001 异常处理明确「该行不算装置性材料」。</p>
     *
     * @param partsPrice         配件单价（表三甲）
     * @param unvaluedMatPrice   单价-未计价材料
     * @param buildPartsPrice    建筑配件单价（表三乙）
     * @param unvaluedMatPrice2  未计价材料单价
     * @return {@code true} 表示该行算装置性材料
     */
    public boolean isMaterialRow(BigDecimal partsPrice, BigDecimal unvaluedMatPrice,
                                 BigDecimal buildPartsPrice, BigDecimal unvaluedMatPrice2) {
        return hasValue(partsPrice) || hasValue(unvaluedMatPrice)
                || hasValue(buildPartsPrice) || hasValue(unvaluedMatPrice2);
    }

    /**
     * 判定某个值是否算「有值」（BR-002 的口径：非空且非零）。
     *
     * @param value 待判定值，可为 {@code null}
     * @return {@code true} 表示非空且不等于 0
     */
    public boolean hasValue(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) != 0;
    }

    /**
     * 按 BR-003 的优先级取单价。
     *
     * <p><b>取数顺序</b>：表三乙取建筑配件单价 → 表三甲取配件单价 → 未计价材料单价。
     * 之所以按来源表分流，是因为表三甲没有「建筑配件单价」列、表三乙没有「配件单价」列，
     * 若不分流会在跨表数据上取到语义错误的列。</p>
     *
     * @param sourceTable        来源表：{@code TABLE_3A} / {@code TABLE_3B}
     * @param partsPrice         配件单价（表三甲）
     * @param unvaluedMatPrice   单价-未计价材料
     * @param buildPartsPrice    建筑配件单价（表三乙）
     * @param unvaluedMatPrice2  未计价材料单价
     * @return 命中的单价；四列均无值时返回 {@code null}
     */
    public BigDecimal resolveUnitPrice(String sourceTable, BigDecimal partsPrice,
                                       BigDecimal unvaluedMatPrice, BigDecimal buildPartsPrice,
                                       BigDecimal unvaluedMatPrice2) {
        if (SOURCE_TABLE_3A.equals(sourceTable)) {
            if (hasValue(partsPrice)) {
                return partsPrice;
            }
            if (hasValue(unvaluedMatPrice)) {
                return unvaluedMatPrice;
            }
            return hasValue(unvaluedMatPrice2) ? unvaluedMatPrice2 : null;
        }
        // 表三乙（及默认分支）：建筑配件单价优先，其次未计价材料单价
        if (hasValue(buildPartsPrice)) {
            return buildPartsPrice;
        }
        if (hasValue(unvaluedMatPrice)) {
            return unvaluedMatPrice;
        }
        return hasValue(unvaluedMatPrice2) ? unvaluedMatPrice2 : null;
    }

    /**
     * 按 BR-004 取与单价口径<b>对应</b>的合价（不补算）。
     *
     * <p><b>关键约束</b>：合价必须与单价同口径——单价取的是配件口径，合价就必须取配件合价；
     * 对应合价列为空时返回 {@code null}，由调用方标注「合价缺失」，
     * <b>绝不</b>用「单价 × 数量」自行补算。</p>
     *
     * @param sourceTable        来源表：{@code TABLE_3A} / {@code TABLE_3B}
     * @param partsTotal         配件合价（表三甲）
     * @param unvaluedMatTotal   未计价材料合价
     * @param buildPartsTotal    建筑配件合价（表三乙）
     * @param unitPrice          已按 BR-003 选定的单价，用于判定走了哪条口径
     * @param partsPrice         配件单价（表三甲）
     * @param buildPartsPrice    建筑配件单价（表三乙）
     * @return 对应口径的合价；对应列为空时返回 {@code null}
     */
    public BigDecimal resolveTotalPrice(String sourceTable, BigDecimal partsTotal,
                                        BigDecimal unvaluedMatTotal, BigDecimal buildPartsTotal,
                                        BigDecimal unitPrice, BigDecimal partsPrice,
                                        BigDecimal buildPartsPrice) {
        if (unitPrice == null) {
            return null;
        }
        boolean buildPartsBranch = SOURCE_TABLE_3A.equals(sourceTable)
                ? hasValue(partsPrice) && unitPrice.compareTo(partsPrice) == 0
                : hasValue(buildPartsPrice) && unitPrice.compareTo(buildPartsPrice) == 0;
        if (buildPartsBranch) {
            return SOURCE_TABLE_3A.equals(sourceTable) ? partsTotal : buildPartsTotal;
        }
        return unvaluedMatTotal;
    }

    /**
     * 判定该行是否命中「多列有值」（BR-003 要求两列同时有值时标注）。
     *
     * <p><b>判定口径</b>：同口径的「配件列」与「未计价材料列」同时非空且非零。
     * 表三甲看配件单价与单价-未计价材料，表三乙看建筑配件单价与未计价材料单价。</p>
     *
     * @param sourceTable        来源表
     * @param partsPrice         配件单价（表三甲）
     * @param unvaluedMatPrice   单价-未计价材料
     * @param buildPartsPrice    建筑配件单价（表三乙）
     * @param unvaluedMatPrice2  未计价材料单价
     * @return {@code true} 表示需要标注「多列有值」
     */
    public boolean isMultiValueRow(String sourceTable, BigDecimal partsPrice,
                                   BigDecimal unvaluedMatPrice, BigDecimal buildPartsPrice,
                                   BigDecimal unvaluedMatPrice2) {
        if (SOURCE_TABLE_3A.equals(sourceTable)) {
            return hasValue(partsPrice) && hasValue(unvaluedMatPrice);
        }
        return hasValue(buildPartsPrice) && hasValue(unvaluedMatPrice2);
    }
}
