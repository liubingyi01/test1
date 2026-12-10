package com.bw.biz.material.dao;

import com.bw.biz.material.model.SwMaterialItem;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 装置性材料明细数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwMaterialItem}。
 *
 * <p><b>作用</b>：为 {@link SwMaterialItem} 提供单表 CRUD、分页条件查询，并补充本模块专用的
 * 「按工程清理」「未匹配清单」「匹配汇总」三类查询。基类 {@link BaseDaoImpl} 已提供
 * {@code selectByPage / countByExample / insert / batchInsert / deleteByExample} 等标准入口。</p>
 *
 * <p><b>输入输出语义</b>：查询条件通过实体属性传递；返回列表无命中时为空集合，不返回
 * {@code null}；计数与合计类方法无行时返回 0（合计返回 {@code null}，由调用方兜底为 0）。</p>
 *
 * <p><b>关键约束</b>：重复匹配时按 {@code projectId} 先删后插（{@link #deleteByProjectId}），
 * 与插入同处一个事务（由 {@code SwMaterialAppService} 保证），是本模块幂等的唯一手段——
 * 本表无业务唯一键（同一材料名在工程内可多行）。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwMaterialItemDaoImpl extends BaseDaoImpl<SwMaterialItem> {

    /**
     * 按工程 ID 物理删除该工程的全部材料明细，用于重跑识别与匹配前的清理
     * （设计 04 §3.3 ①「按 project_id 先删后插」）。
     *
     * <p><b>边界</b>：{@code projectId} 为空时返回 0，不做无条件的全表删除；
     * 本方法必须与后续插入同处一个事务，否则中途失败会留下空明细的工程。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数
     */
    public int deleteByProjectId(String projectId) {
        return getSqlMapClientTemplate().delete(getNamespace() + "deleteByProjectId", projectId);
    }

    /**
     * 按工程统计材料明细总行数（含已匹配与未匹配），供匹配汇总使用（设计 §5.2.5）。
     *
     * @param projectId 工程 ID，非空
     * @return 明细行数；无数据返回 0
     */
    public int countByProjectId(String projectId) {
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countByProjectId", projectId);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 按工程与匹配状态统计行数，供匹配汇总的已匹配 / 未匹配两栏使用（设计 §5.2.5）。
     *
     * @param projectId   工程 ID，非空
     * @param matchStatus 匹配状态，字典 {@code SW_MATERIAL_MATCH_STATUS}
     * @return 命中行数；无数据返回 0
     */
    public int countByMatchStatus(String projectId, String matchStatus) {
        java.util.Map<String, Object> param = new java.util.LinkedHashMap<String, Object>();
        param.put("projectId", projectId);
        param.put("matchStatus", matchStatus);
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countByMatchStatus", param);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 按工程与匹配级别统计行数，供匹配汇总的「二级降级匹配」一栏使用（设计 §5.2.5）。
     *
     * @param projectId  工程 ID，非空
     * @param matchLevel 匹配级别，字典 {@code SW_MATCH_LEVEL}
     * @return 命中行数；无数据返回 0
     */
    public int countByMatchLevel(String projectId, String matchLevel) {
        java.util.Map<String, Object> param = new java.util.LinkedHashMap<String, Object>();
        param.put("projectId", projectId);
        param.put("matchLevel", matchLevel);
        Integer count = (Integer) getSqlMapClientTemplate().selectOne(getNamespace() + "countByMatchLevel", param);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 查询该工程的未匹配材料清单（{@code match_status = UNMATCHED}），
     * 按来源表与行号升序（设计 04 §5.2.4 未匹配材料清单接口）。
     *
     * @param projectId 工程 ID，非空
     * @return 未匹配明细列表；无数据返回空集合
     */
    public List<SwMaterialItem> selectUnmatched(String projectId) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectUnmatched", projectId);
    }

    /**
     * 汇总该工程的工程侧合价合计（{@code SUM(total_price)}），供匹配汇总使用（设计 §5.2.5）。
     *
     * <p><b>边界</b>：无行或全为 {@code null} 时返回 {@code null}，由调用方兜底为 0；
     * 本方法只累加非空值，与前端「—」语义一致。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 工程侧合价合计，可能为 {@code null}
     */
    public java.math.BigDecimal sumTotalPrice(String projectId) {
        return (java.math.BigDecimal) getSqlMapClientTemplate()
                .selectOne(getNamespace() + "sumTotalPrice", projectId);
    }

    /**
     * 汇总该工程的标准侧合价合计（{@code SUM(std_total_price)}），供匹配汇总使用（设计 §5.2.5）。
     *
     * <p><b>边界</b>：未匹配行该列为 {@code null}，不参与累加；无行时返回 {@code null}。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 标准侧合价合计，可能为 {@code null}
     */
    public java.math.BigDecimal sumStdTotalPrice(String projectId) {
        return (java.math.BigDecimal) getSqlMapClientTemplate()
                .selectOne(getNamespace() + "sumStdTotalPrice", projectId);
    }

    /**
     * 汇总该工程的价差合计（{@code SUM(price_diff)}），供匹配汇总使用（设计 §5.2.5）。
     *
     * <p><b>边界</b>：未匹配与单位不一致的行该列为 {@code null}，不参与累加；
     * 无行时返回 {@code null}。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 价差合计，可能为 {@code null}
     */
    public java.math.BigDecimal sumPriceDiff(String projectId) {
        return (java.math.BigDecimal) getSqlMapClientTemplate()
                .selectOne(getNamespace() + "sumPriceDiff", projectId);
    }

    /**
     * 按主键查询单条材料明细（供候选查看定位所属工程的匹配口径）。
     *
     * @param id 主键，非空
     * @return 材料明细实体；不存在时返回 {@code null}
     */
    public SwMaterialItem selectById(String id) {
        return (SwMaterialItem) getSqlMapClientTemplate()
                .selectOne(getNamespace() + "selectByPrimaryKey", id);
    }
}
