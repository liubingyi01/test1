package com.bw.biz.matchjob.service.impl;

import com.bw.biz.matchjob.dao.SwStdJobRefDaoImpl;
import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.biz.matchjob.service.ISwStdJobRefService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 标准作业条目只读映射业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把「全量加载」「按定额编码集合批量取数」「按 ID 集合取数」委托给
 * {@link SwStdJobRefDaoImpl}，供 {@code LocalRefTableProvider} 与
 * {@code SwJobMatchAppService} 编排匹配。</p>
 *
 * <p><b>边界</b>：集合入参为 {@code null} 或空集时直接返回空集合，不触发 SQL——
 * 空 {@code IN} 条件在部分数据库方言下是语法错误，必须在服务层就拦住。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwStdJobRefServiceImpl extends BaseServiceImpl<SwStdJobRef> implements ISwStdJobRefService {

    /** 标准作业条目数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwStdJobRefDaoImpl swStdJobRefDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 标准作业条目 DAO
     */
    @Override
    protected IBaseDao<SwStdJobRef> getBaseDao() {
        return swStdJobRefDao;
    }

    /**
     * 全量加载标准作业条目。
     *
     * @return 全部条目；无数据时返回空集合（不返回 {@code null}）
     */
    @Override
    public List<SwStdJobRef> loadAll() {
        List<SwStdJobRef> rows = swStdJobRefDao.selectAll();
        return rows == null ? Collections.<SwStdJobRef>emptyList() : rows;
    }

    /**
     * 按定额编码集合批量查询（BR-001 精确匹配的取数入口）。
     *
     * @param quotaCodes 去重后的定额编码集合，可为 {@code null}
     * @return 命中的条目列表；入参为空或无命中时返回空集合
     */
    @Override
    public List<SwStdJobRef> findByQuotaCodes(List<String> quotaCodes) {
        if (quotaCodes == null || quotaCodes.isEmpty()) {
            return Collections.emptyList();
        }
        return swStdJobRefDao.selectByQuotaCodes(quotaCodes);
    }

    /**
     * 按作业条目 ID 集合批量查询。
     *
     * @param jobIds 作业条目 ID 集合，可为 {@code null}
     * @return 条目列表；入参为空或无命中时返回空集合
     */
    @Override
    public List<SwStdJobRef> findByIds(List<String> jobIds) {
        if (jobIds == null || jobIds.isEmpty()) {
            return Collections.emptyList();
        }
        return swStdJobRefDao.selectByIds(jobIds);
    }
}
