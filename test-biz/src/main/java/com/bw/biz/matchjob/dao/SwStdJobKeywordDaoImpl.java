package com.bw.biz.matchjob.dao;

import com.bw.biz.matchjob.model.SwStdJobKeyword;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 标准作业关键字数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwStdJobKeyword}。
 *
 * <p><b>作用</b>：为 {@link SwStdJobKeyword} 提供单表 CRUD 与分页条件查询，并补充
 * 「全量加载」供 {@code KeywordMatcher} 在内存中做最长关键字匹配（BR-005）。</p>
 *
 * <p><b>为什么全量加载而非逐条 SQL 模糊查</b>：BR-005 要求「多个关键字同时命中时取最长」，
 * 这一比较必须在同一上下文里对<b>全部候选</b>进行，逐条 SQL 查询拿不到全局最长解；
 * 且关键字库是小表（样例 26 条），全量入缓存后单工程 2000 行匹配可在纯内存完成。</p>
 *
 * <p><b>输入输出语义</b>：查询无命中时返回空集合，不返回 {@code null}。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwStdJobKeywordDaoImpl extends BaseDaoImpl<SwStdJobKeyword> {

    /**
     * 全量加载关键字库，供 {@code sw:stdjob:all} 缓存装载与 BR-005 内存匹配使用。
     *
     * @return 全部关键字记录；无数据时返回空集合
     */
    public List<SwStdJobKeyword> selectAll() {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectAll");
    }

    /**
     * 按作业条目 ID 集合查询其全部关键字（供候选回显与核对）。
     *
     * <p><b>边界</b>：入参为空时直接返回空集合，不发起查询。</p>
     *
     * @param jobIds 作业条目 ID 集合，可为 {@code null}
     * @return 关键字列表；无命中时返回空集合
     */
    public List<SwStdJobKeyword> selectByJobIds(List<String> jobIds) {
        if (jobIds == null || jobIds.isEmpty()) {
            return new java.util.ArrayList<SwStdJobKeyword>();
        }
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectByJobIds", jobIds);
    }
}
