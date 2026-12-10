package com.bw.biz.matchjob.service.impl;

import com.bw.biz.matchjob.dao.SwStdJobKeywordDaoImpl;
import com.bw.biz.matchjob.model.SwStdJobKeyword;
import com.bw.biz.matchjob.service.ISwStdJobKeywordService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 标准作业关键字业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把关键字库的全量加载与按条目取数委托给 {@link SwStdJobKeywordDaoImpl}，
 * 全量结果是 {@code KeywordMatcher} 做 BR-005 最长关键字匹配的数据来源。</p>
 *
 * <p><b>边界</b>：集合入参为 {@code null} 或空集时直接返回空集合，不触发 SQL。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwStdJobKeywordServiceImpl extends BaseServiceImpl<SwStdJobKeyword>
        implements ISwStdJobKeywordService {

    /** 关键字数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwStdJobKeywordDaoImpl swStdJobKeywordDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 关键字 DAO
     */
    @Override
    protected IBaseDao<SwStdJobKeyword> getBaseDao() {
        return swStdJobKeywordDao;
    }

    /**
     * 全量加载关键字库。
     *
     * @return 全部关键字；无数据时返回空集合（不返回 {@code null}）
     */
    @Override
    public List<SwStdJobKeyword> loadAll() {
        List<SwStdJobKeyword> rows = swStdJobKeywordDao.selectAll();
        return rows == null ? Collections.<SwStdJobKeyword>emptyList() : rows;
    }

    /**
     * 按作业条目 ID 集合查询其关键字。
     *
     * @param jobIds 作业条目 ID 集合，可为 {@code null}
     * @return 关键字列表；入参为空或无命中时返回空集合
     */
    @Override
    public List<SwStdJobKeyword> findByJobIds(List<String> jobIds) {
        if (jobIds == null || jobIds.isEmpty()) {
            return Collections.emptyList();
        }
        return swStdJobKeywordDao.selectByJobIds(jobIds);
    }
}
