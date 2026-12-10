package com.bw.biz.material.dao;

import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 设备材料价格库只读映射数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwMaterialPriceRef}。
 *
 * <p><b>作用</b>：为 {@link SwMaterialPriceRef} 提供只读查询能力——价格库查询页的分页条件查询
 * 与名称模糊匹配前的<b>全量预加载</b>（设计 04 §3.3 性能要求②）。基类 {@link BaseDaoImpl}
 * 提供标准 CRUD 入口，但本模块业务链路只用到查询方法。</p>
 *
 * <p><b>只读约束（BR-009）</b>：本系统不向设备材料价格库 / 标准作业装置性材料库写入。
 * 该 DAO 在业务链路上<b>不得</b>被用于 insert / update / delete；样例数据由
 * {@code docs/sql/03-init-data.sql} 装载。</p>
 *
 * <p><b>输入输出语义</b>：查询条件通过实体属性传递；返回列表无命中时为空集合，不返回
 * {@code null}；计数无行时返回 0。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwMaterialPriceRefDaoImpl extends BaseDaoImpl<SwMaterialPriceRef> {

    /**
     * 全量加载价格库映射，供内存中的名称模糊匹配使用（设计 04 §3.3 性能要求②）。
     *
     * <p><b>为什么全量</b>：BR-005 需要按「大类 + 小类 + 规格型号」逐级做名称相似度判断，
     * 若逐行查库会产生 N 次往返；价格库是只读小表，批量预加载到内存后一次算完，
     * 是设计明确的选型。调用方 {@code LocalMaterialPriceProvider} 负责再加
     * {@code sw:matprice:all} 缓存。</p>
     *
     * <p><b>边界</b>：无数据时返回空集合（非 {@code null}），调用方据此判定价格库是否可用。</p>
     *
     * @return 全量价格库记录；无数据时为空集合
     */
    public List<SwMaterialPriceRef> selectAll() {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectAll", null);
    }

    /**
     * 统计价格库记录数，用于 {@code MaterialPriceProvider#isAvailable} 的可用性判定。
     *
     * @return 记录数；无数据返回 0
     */
    public int countAll() {
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countAll", null);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 查询指定材料明细行的全部候选价格库记录（设计 04 §5.2.6 材料候选查看）。
     *
     * <p><b>匹配口径</b>：按 {@code 大类 + 小类} 等值命中（即二级口径），
     * 由调用方在此结果上再按规格型号收敛；这样候选清单能同时覆盖
     * 「规格型号完全一致」与「仅二级命中」两种情形，符合 UC-002 扩展流程。</p>
     *
     * <p><b>边界</b>：{@code categoryL1} 为空时返回空集合，不做全表扫描。</p>
     *
     * @param categoryL1 大类，非空
     * @param categoryL2 小类，可为空（为空时不参与条件）
     * @return 候选价格库记录；无命中时为空集合
     */
    public List<SwMaterialPriceRef> selectCandidates(String categoryL1, String categoryL2) {
        if (categoryL1 == null || categoryL1.trim().isEmpty()) {
            return java.util.Collections.emptyList();
        }
        java.util.Map<String, Object> param = new java.util.LinkedHashMap<String, Object>();
        param.put("categoryL1", categoryL1);
        param.put("categoryL2", categoryL2);
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectCandidates", param);
    }
}
