package com.bw.biz.matchjob.dao;

import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 标准作业条目只读映射数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwStdJobRef}。
 *
 * <p><b>作用</b>：为 {@link SwStdJobRef} 提供单表 CRUD 与分页条件查询，并补充本模块专用的
 * 「全量加载」与「按定额编码集合批量查询」两类查询，分别服务于 {@code sw:stdjob:all}
 * 缓存装载与 BR-001 的批量精确匹配。</p>
 *
 * <p><b>为什么按定额编码集合批量查（设计 §3.3 性能①）</b>：单工程定额行可达 2000 行，
 * 逐行查库会产生 N+1。此处把本工程所有 {@code quota_code} 去重后一次 {@code IN} 查询，
 * 再在内存中建 {@code Map<quotaCode, List<StdJob>>} 索引，把库交互次数压到 1 次。</p>
 *
 * <p><b>输入输出语义</b>：查询无命中时返回空集合，不返回 {@code null}；
 * {@link #selectAll()} 返回全表（本期样例 ≤ 数十行，三库接入后应改为分页同步）。</p>
 *
 * <p><b>只读约束</b>：本 DAO 的写入入口仅供三库同步使用，本模块业务链路<b>不调用</b>写入方法。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwStdJobRefDaoImpl extends BaseDaoImpl<SwStdJobRef> {

    /**
     * 全量加载标准作业条目，供 {@code sw:stdjob:all} 缓存装载（设计 §3.3 缓存键 / §7.2）。
     *
     * @return 全部标准作业条目；无数据时返回空集合
     */
    public List<SwStdJobRef> selectAll() {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectAll");
    }

    /**
     * 按定额编码集合批量查询标准作业条目（BR-001 精确匹配的取数入口，设计 §3.3 性能①）。
     *
     * <p><b>边界</b>：{@code quotaCodes} 为 {@code null} 或空集时<b>不发起查询</b>直接返回
     * 空集合——避免退化成无条件全表扫描，也避免 {@code IN ()} 语法错误。</p>
     *
     * @param quotaCodes 去重后的定额编码集合，可为 {@code null}
     * @return 命中的条目列表（同一定额编码可对应多条，即多候选）；无命中时返回空集合
     */
    public List<SwStdJobRef> selectByQuotaCodes(List<String> quotaCodes) {
        if (quotaCodes == null || quotaCodes.isEmpty()) {
            return new java.util.ArrayList<SwStdJobRef>();
        }
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectByQuotaCodes", quotaCodes);
    }

    /**
     * 按标准作业条目 ID 集合批量查询（供候选查看与关键字命中后的条目装配）。
     *
     * <p><b>边界</b>：入参为空时直接返回空集合，不发起查询。</p>
     *
     * @param jobIds 作业条目 ID 集合，可为 {@code null}
     * @return 条目列表；无命中时返回空集合
     */
    public List<SwStdJobRef> selectByIds(List<String> jobIds) {
        if (jobIds == null || jobIds.isEmpty()) {
            return new java.util.ArrayList<SwStdJobRef>();
        }
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectByIds", jobIds);
    }
}
