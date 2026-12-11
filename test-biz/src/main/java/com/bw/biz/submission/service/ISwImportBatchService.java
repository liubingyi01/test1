package com.bw.biz.submission.service;

import com.bw.biz.submission.model.SwImportBatch;
import com.bw.core.service.IBaseService;

/**
 * 送审导入批次业务服务接口。
 *
 * <p><b>作用</b>：在框架通用 CRUD（{@link IBaseService}）之上，声明批次维度的
 * 业务查询能力。事务边界由调用它的 {@code SwImportAppService} 控制，本层不含事务注解。</p>
 *
 * <p><b>输入输出语义</b>：查询类方法在无命中时返回 {@code null} 或空集合，
 * 不抛异常；调用方负责据此决定业务分支。</p>
 *
 * @author 开发工程师
 */
public interface ISwImportBatchService extends IBaseService<SwImportBatch> {

    /**
     * 按批次号查询批次，用于导入幂等判定。
     *
     * @param batchNo 批次号，非空
     * @return 命中的批次；不存在时返回 {@code null}
     */
    SwImportBatch findByBatchNo(String batchNo);
}
