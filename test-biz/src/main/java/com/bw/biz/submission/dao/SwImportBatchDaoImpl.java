package com.bw.biz.submission.dao;

import com.bw.biz.submission.model.SwImportBatch;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

/**
 * 送审导入批次数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwImportBatch}。
 *
 * <p><b>作用</b>：为 {@link SwImportBatch} 提供单表 CRUD 与自定义查询。基类
 * {@link BaseDaoImpl} 已按约定提供 {@code selectByPrimaryKey / insert /
 * updateByPrimaryKeySelective / deleteByPrimaryKey / selectByExample /
 * countByExample / selectByPage} 等语句的统一入口，本类仅按需追加自定义查询。</p>
 *
 * <p><b>输入输出语义</b>：所有条件均通过实体属性传递，由 Mapper XML 的
 * {@code <if>} 动态拼接，故调用方只需设置关心的字段。</p>
 *
 * <p><b>关键约束</b>：{@code batch_no} 上有唯一索引 {@code uk_batch_no}，
 * 重复插入会抛唯一键冲突异常，业务层据此做幂等返回。所有删除均按主键/完整条件，
 * 不会被框架 {@code SafeDeleteOrUpdateInterceptor} 拦截。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwImportBatchDaoImpl extends BaseDaoImpl<SwImportBatch> {

    /**
     * 按批次号查询批次，用于导入幂等判定：同一 batch_no 已存在时直接复用既有批次，
     * 不再新建（设计 §3.3 并发与幂等 ⑤）。
     *
     * @param batchNo 批次号，非空
     * @return 命中的批次实体；不存在时返回 {@code null}
     */
    public SwImportBatch findByBatchNo(String batchNo) {
        return getSqlMapClientTemplate().selectOne(getNamespace() + "selectByBatchNo", batchNo);
    }
}
