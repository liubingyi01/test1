package com.bw.test.material.support;

import com.bw.biz.material.model.SwMaterialPriceRef;

import java.util.List;

/**
 * 设备材料价格库数据源适配器（设计 04 §7.1「数据源适配器（核心扩展点）」/ §7.2）。
 *
 * <p><b>作用</b>：把「价格库数据从哪来」与「怎么匹配」彻底解耦。本模块的业务层
 * {@code SwMaterialAppService} 只依赖本接口，<b>不感知</b>价格库是本地样例表、
 * 设备材料价格库（国网信息价库）还是标准作业装置性材料库。两库真正接入后，
 * 只需新增一个远程实现并替换 Spring 装配，业务层<b>零改动</b>。</p>
 *
 * <p><b>为什么本期用本地实现</b>：三维评审技经模块不在本仓库，两库的字段口径无法取证
 * （设计 §14 第 1 项「阻塞业务验收，不阻塞设计编码」）。故本期以
 * {@link LocalMaterialPriceProvider} 读本地只读映射表 {@code t_sw_material_price_ref}，
 * 真实匹配率不纳入本期验收。</p>
 *
 * <p><b>只读约束（BR-009）</b>：任何实现<b>不得</b>向两库写入。</p>
 *
 * <p><b>扩展约定</b>：新增实现必须保证 {@link #loadAll()} 返回的是「可安全缓存的全量快照」，
 * 且 {@link #isAvailable()} 在库不可用（连接失败 / 空库）时返回 {@code false} 而不是抛异常
 * ——上层据此把该工程材料匹配环节判失败并<b>不落部分结果</b>（UC-002 异常处理）。</p>
 *
 * @author 开发工程师
 */
public interface MaterialPriceProvider {

    /**
     * 全量加载价格库，供内存中的名称模糊匹配使用（设计 §3.3 性能要求②）。
     *
     * @return 全量价格库记录；库不可用或空库时返回空集合（非 {@code null}）
     */
    List<SwMaterialPriceRef> loadAll();

    /**
     * 判定价格库是否可用。
     *
     * @return {@code true} 表示价格库可读且有数据
     */
    boolean isAvailable();

    /**
     * 查询某匹配口径下的候选价格库记录（设计 §5.2.6 材料候选查看）。
     *
     * @param categoryL1 大类，非空
     * @param categoryL2 小类，可为空
     * @return 候选记录；无命中时为空集合（非 {@code null}）
     */
    List<SwMaterialPriceRef> candidates(String categoryL1, String categoryL2);
}
