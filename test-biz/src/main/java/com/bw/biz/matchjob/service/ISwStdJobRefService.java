package com.bw.biz.matchjob.service;

import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 标准作业条目只读映射业务接口（设计 03 §7.1）。
 *
 * <p><b>作用</b>：在通用 CRUD 之上补充本模块特有的「全量加载」「按定额编码集合批量取数」
 * 「按 ID 集合取数」三类语义，供 {@code LocalRefTableProvider} 与
 * {@code SwJobMatchAppService} 调用。</p>
 *
 * <p><b>输入输出语义</b>：返回列表无数据时为空集合，不返回 {@code null}；
 * 集合入参为 {@code null} 或空集时不发起查询，直接返回空集合。</p>
 *
 * <p><b>只读约束</b>：本接口的使用方均为只读场景；写入仅由三库同步承担，
 * 不属本模块业务链路（设计 §12.2 第 5 项）。</p>
 *
 * @author 开发工程师
 */
public interface ISwStdJobRefService extends IBaseService<SwStdJobRef> {

    /**
     * 全量加载标准作业条目，供 {@code sw:stdjob:all} 缓存装载。
     *
     * @return 全部条目；无数据时返回空集合
     */
    List<SwStdJobRef> loadAll();

    /**
     * 按定额编码集合批量查询（BR-001 精确匹配的取数入口）。
     *
     * @param quotaCodes 去重后的定额编码集合，可为 {@code null}
     * @return 命中的条目列表（同一定额编码可对应多条）；入参为空或无命中时返回空集合
     */
    List<SwStdJobRef> findByQuotaCodes(List<String> quotaCodes);

    /**
     * 按作业条目 ID 集合批量查询。
     *
     * @param jobIds 作业条目 ID 集合，可为 {@code null}
     * @return 条目列表；入参为空或无命中时返回空集合
     */
    List<SwStdJobRef> findByIds(List<String> jobIds);
}
