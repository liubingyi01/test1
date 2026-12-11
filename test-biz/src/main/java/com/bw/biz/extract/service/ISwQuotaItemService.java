package com.bw.biz.extract.service;

import com.bw.biz.extract.model.SwQuotaItem;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 工程造价定额条目业务接口（设计 02 §7.1）。
 *
 * <p><b>作用</b>：在通用 CRUD 之上补充本模块特有的「按工程清理」「未取到编码清单」
 * 「行数统计」三类语义，供 {@code SwExtractAppService} 与 Controller 调用。</p>
 *
 * <p><b>输入输出语义</b>：所有 {@code projectId} 入参均要求非空；返回列表无数据时为空集合，
 * 不返回 {@code null}；计数类方法无数据返回 0。</p>
 *
 * @author 开发工程师
 */
public interface ISwQuotaItemService extends IBaseService<SwQuotaItem> {

    /**
     * 按工程 ID 删除该工程的全部定额条目，用于重跑提取前的清理。
     *
     * @param projectId 工程 ID，非空
     * @return 删除行数
     */
    int deleteByProjectId(String projectId);

    /**
     * 统计该工程的定额条目总数（含未取到编码的被排除行）。
     *
     * @param projectId 工程 ID，非空
     * @return 条目数；无数据返回 0
     */
    int countByProjectId(String projectId);

    /**
     * 统计该工程「未取到定额编码」的行数。
     *
     * @param projectId 工程 ID，非空
     * @return 未取到编码的行数；无数据返回 0
     */
    int countUnmatchedCode(String projectId);

    /**
     * 统计该工程「有定额编码」的正常条目数。
     *
     * @param projectId 工程 ID，非空
     * @return 有编码的条目数；无数据返回 0
     */
    int countMatchedCode(String projectId);

    /**
     * 查询该工程「未取到定额编码」的行清单，按原表行号升序。
     *
     * @param projectId 工程 ID，非空
     * @return 未取到编码的条目列表；无数据返回空集合
     */
    List<SwQuotaItem> queryUnmatchedCode(String projectId);

    /**
     * 批量插入定额条目（每批 500 行，设计 §3.3 性能要求②）。
     *
     * @param items 待插入条目列表，非空且非空集
     */
    void batchAdd(List<SwQuotaItem> items);
}
