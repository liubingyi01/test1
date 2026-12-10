package com.bw.biz.submission.service.impl;

import com.bw.biz.submission.dao.SwImportBatchDaoImpl;
import com.bw.biz.submission.model.SwImportBatch;
import com.bw.biz.submission.service.ISwImportBatchService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 送审导入批次业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把批次维度的查询委托给 {@link SwImportBatchDaoImpl}。
 * 本类不含业务编排与事务边界——事务由 {@code SwImportAppService} 控制。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwImportBatchServiceImpl extends BaseServiceImpl<SwImportBatch> implements ISwImportBatchService {

    /** 批次数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwImportBatchDaoImpl swImportBatchDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 批次 DAO
     */
    @Override
    protected IBaseDao<SwImportBatch> getBaseDao() {
        return swImportBatchDao;
    }

    /**
     * 按批次号查询批次，用于导入幂等判定。
     *
     * @param batchNo 批次号，非空
     * @return 命中的批次；不存在时返回 {@code null}
     */
    @Override
    public SwImportBatch findByBatchNo(String batchNo) {
        return swImportBatchDao.findByBatchNo(batchNo);
    }
}
