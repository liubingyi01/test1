package com.bw.biz.submission.service.impl;

import com.bw.biz.submission.dao.SwProjectFileDaoImpl;
import com.bw.biz.submission.model.SwProjectFile;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 送审文件业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把文件维度的查询与级联删除委托给 {@link SwProjectFileDaoImpl}。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwProjectFileServiceImpl extends BaseServiceImpl<SwProjectFile> implements ISwProjectFileService {

    /** 送审文件数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwProjectFileDaoImpl swProjectFileDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 送审文件 DAO
     */
    @Override
    protected IBaseDao<SwProjectFile> getBaseDao() {
        return swProjectFileDao;
    }

    /**
     * 按工程 ID 查询该工程的全部文件（含被择一排除的行）。
     *
     * @param projectId 工程 ID，非空
     * @return 文件列表；无数据时返回空集合
     */
    @Override
    public List<SwProjectFile> findByProjectId(String projectId) {
        return swProjectFileDao.findByProjectId(projectId);
    }

    /**
     * 按批次 ID 查询该批次下全部文件。
     *
     * @param batchId 批次 ID，非空
     * @return 文件列表；无数据时返回空集合
     */
    @Override
    public List<SwProjectFile> findByBatchId(String batchId) {
        return swProjectFileDao.findByBatchId(batchId);
    }

    /**
     * 按工程 ID 级联删除该工程的送审文件。
     *
     * @param projectId 工程 ID，非空
     * @return 受影响行数
     */
    @Override
    public int deleteByProjectId(String projectId) {
        return swProjectFileDao.deleteByProjectId(projectId);
    }
}
