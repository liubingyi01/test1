package com.bw.biz.extract.service;

import com.bw.biz.extract.model.SwProposalItem;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 项目建议书工作量条目业务接口（设计 02 §7.1）。
 *
 * <p><b>作用</b>：在通用 CRUD 之上补充本模块特有的「按工程清理」「按工程统计 / 列表」
 * 语义，供 {@code SwExtractAppService} 与 Controller 调用。</p>
 *
 * <p><b>输入输出语义</b>：所有 {@code projectId} 入参均要求非空；返回列表无数据时为空集合，
 * 不返回 {@code null}；计数无数据返回 0。</p>
 *
 * @author 开发工程师
 */
public interface ISwProposalItemService extends IBaseService<SwProposalItem> {

    /**
     * 按工程 ID 删除该工程的全部工作量条目，用于重跑提取前的清理。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数
     */
    int deleteByProjectId(String projectId);

    /**
     * 统计该工程的工作量条目数。
     *
     * @param projectId 工程 ID，非空
     * @return 条目数；无数据返回 0
     */
    int countByProjectId(String projectId);

    /**
     * 查询该工程的工作量条目清单，按原文序号升序。
     *
     * @param projectId 工程 ID，非空
     * @return 条目列表；无数据返回空集合
     */
    List<SwProposalItem> queryByProjectId(String projectId);

    /**
     * 批量插入工作量条目。
     *
     * @param items 待插入条目列表，非空且非空集
     */
    void batchAdd(List<SwProposalItem> items);
}
