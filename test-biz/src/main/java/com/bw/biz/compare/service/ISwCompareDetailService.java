package com.bw.biz.compare.service;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.core.service.IBaseService;

import java.util.Date;
import java.util.List;

/**
 * 作业对比明细业务接口（设计 05 §7.1 Service 层）。
 *
 * <p><b>作用</b>：在通用 CRUD 之上补充本模块特有的「按工程清理」「按工程全量取」
 * 「超阈值清单」「乐观锁保存差异原因」「批量插入」五类语义，
 * 供 {@code SwCompareAppService} 与 Controller 调用。</p>
 *
 * <p><b>输入输出语义</b>：所有 {@code projectId} 入参均要求非空；返回列表无数据时为空集合，
 * 不返回 {@code null}；乐观锁更新返回受影响行数，0 表示行不存在或版本冲突。</p>
 *
 * @author 开发工程师
 */
public interface ISwCompareDetailService extends IBaseService<SwCompareDetail> {

    /**
     * 按工程 ID 删除该工程的全部对比明细，用于重算前的清理（设计 §3.3 ①）。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数；{@code projectId} 为空时返回 0
     */
    int deleteByProjectId(String projectId);

    /**
     * 查询该工程的全部对比明细（重算前快照差异原因用，BR-011）。
     *
     * @param projectId 工程 ID，非空
     * @return 明细列表；无数据时返回空集合
     */
    List<SwCompareDetail> queryByProjectId(String projectId);

    /**
     * 查询该工程的全部超阈值明细（设计 §5.2.8）。
     *
     * @param projectId 工程 ID，非空
     * @return 超阈值明细列表；无数据时返回空集合
     */
    List<SwCompareDetail> queryOverThreshold(String projectId);

    /**
     * 以乐观锁方式保存差异原因（设计 §5.2.6 / §7.2 实现要点）。
     *
     * <p><b>入参语义</b>：{@code diffReason} 传空串表示清空（需求 UC-004 扩展流程），
     * 传 {@code null} 视为非法由调用方先行拦截；{@code version} 为前端从列表带回的旧版本号。</p>
     *
     * @param detailId   明细行 ID，非空
     * @param diffReason 差异原因（空串表示清空）
     * @param editorId   修改人 ID，可为 {@code null}
     * @param editorName 修改人姓名，可为 {@code null}
     * @param editTime   修改时间，非空
     * @param version    前端回传的旧版本号，非空
     * @return 受影响行数；1 成功，0 表示行不存在或版本冲突
     */
    int saveReason(String detailId, String diffReason, String editorId,
                   String editorName, Date editTime, Integer version);

    /**
     * 批量插入对比明细（设计 §3.3 性能要求）。
     *
     * @param items 待插入明细列表，可为 {@code null} 或空集（此时不触发 SQL）
     */
    void batchAdd(List<SwCompareDetail> items);
}
