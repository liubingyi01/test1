package com.bw.biz.matchjob.service;

import com.bw.biz.matchjob.model.SwStdJobKeyword;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 标准作业关键字业务接口（设计 03 §7.1）。
 *
 * <p><b>作用</b>：在通用 CRUD 之上补充「全量加载」与「按作业条目 ID 集合取数」两类语义，
 * 前者是 {@code KeywordMatcher} 做 BR-005 最长关键字匹配的数据来源。</p>
 *
 * <p><b>输入输出语义</b>：返回列表无数据时为空集合，不返回 {@code null}；
 * 集合入参为 {@code null} 或空集时不发起查询，直接返回空集合。</p>
 *
 * @author 开发工程师
 */
public interface ISwStdJobKeywordService extends IBaseService<SwStdJobKeyword> {

    /**
     * 全量加载关键字库，供 BR-005 内存匹配与缓存装载。
     *
     * @return 全部关键字；无数据时返回空集合
     */
    List<SwStdJobKeyword> loadAll();

    /**
     * 按作业条目 ID 集合查询其关键字。
     *
     * @param jobIds 作业条目 ID 集合，可为 {@code null}
     * @return 关键字列表；入参为空或无命中时返回空集合
     */
    List<SwStdJobKeyword> findByJobIds(List<String> jobIds);
}
