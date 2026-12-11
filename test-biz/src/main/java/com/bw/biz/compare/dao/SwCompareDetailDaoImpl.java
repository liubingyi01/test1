package com.bw.biz.compare.dao;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 作业对比明细数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwCompareDetail}。
 *
 * <p><b>作用</b>：为 {@link SwCompareDetail} 提供单表 CRUD、分页条件查询，并补充本模块专用的
 * 「按工程清理」「按工程全量取因」「超阈值清单」「乐观锁更新差异原因」四类语义。
 * 基类 {@link BaseDaoImpl} 已提供 {@code findById / findByCriteria / countByCriteria /
 * findByCriteriaPage / batchCreatePlus / deleteByExample} 等标准入口。</p>
 *
 * <p><b>输入输出语义</b>：查询条件通过实体属性传递；返回列表无命中时为空集合，
 * 不返回 {@code null}；计数类方法无行时返回 0。</p>
 *
 * <p><b>关键约束</b>：重复对比时按 {@code projectId} 先删后插
 * （{@link #deleteByProjectId}），与插入同处一个事务（由 {@code SwCompareAppService} 保证），
 * 是本模块幂等的唯一手段——本表无业务唯一键（设计 §3.3 ①）。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwCompareDetailDaoImpl extends BaseDaoImpl<SwCompareDetail> {

    /**
     * 按工程 ID 物理删除该工程的全部对比明细，用于重算前的清理
     * （设计 05 §3.3 ①「按 project_id 先删后插」）。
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
     * 查询该工程的全部对比明细，用于重算前快照差异原因（{@code ReasonPreserver}）。
     *
     * <p><b>边界</b>：不分页——单工程明细行数受设计 §3.3 的批量处理约束；
     * 无数据时返回空集合。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 该工程全部明细；无数据时为空集合
     */
    public List<SwCompareDetail> selectByProjectId(String projectId) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectByProjectId", projectId);
    }

    /**
     * 查询该工程全部超阈值明细，供 {@code /compare/detail/overThreshold.do} 使用
     * （设计 §5.2.8；需求 UC-002「筛选『超阈值』」与「无任何超阈值记录时返回空集」）。
     *
     * <p><b>边界</b>：条件固定为 {@code threshold_flag = 'OVER_THRESHOLD'}，
     * 不接收额外的状态入参，避免调用方误传导致口径漂移。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 超阈值明细列表；无数据时为空集合
     */
    public List<SwCompareDetail> selectOverThreshold(String projectId) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectOverThreshold", projectId);
    }

    /**
     * 以乐观锁方式更新差异原因（设计 §5.2.6 实现要点 / §3.3 ⑥）。
     *
     * <p><b>SQL 语义</b>：{@code update t_sw_compare_detail set diff_reason=?,
     * reason_editor_id=?, reason_editor=?, reason_edit_time=?, version=version+1,
     * update_time=? where id=? and version=?}。</p>
     *
     * <p><b>返回值语义（调用方据此区分两种失败）</b>：返回 0 表示<b>未命中</b>——
     * 可能是行不存在，也可能是版本冲突；调用方必须再按主键回查一次，才能给出
     * 设计 §5.2.6 规定的两种不同文案与错误码。</p>
     *
     * @param detailId     明细行 ID，非空
     * @param diffReason   差异原因（可为空串表示清空，{@code null} 不合法）
     * @param editorId     修改人 ID，可为 {@code null}
     * @param editorName   修改人姓名，可为 {@code null}
     * @param editTime     修改时间，非空
     * @param version      前端回传的旧版本号，非空
     * @return 更新行数；1 表示成功，0 表示行不存在或版本冲突
     */
    public int updateReason(String detailId, String diffReason, String editorId,
                            String editorName, Date editTime, Integer version) {
        Map<String, Object> param = new LinkedHashMap<String, Object>();
        param.put("detailId", detailId);
        param.put("diffReason", diffReason);
        param.put("editorId", editorId);
        param.put("editorName", editorName);
        param.put("editTime", editTime);
        param.put("version", version);
        return getSqlMapClientTemplate().update(getNamespace() + "updateReason", param);
    }
}
