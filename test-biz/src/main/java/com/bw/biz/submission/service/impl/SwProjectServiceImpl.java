package com.bw.biz.submission.service.impl;

import com.bw.biz.submission.dao.SwProjectDaoImpl;
import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 送审工程业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把工程维度的查询委托给 {@link SwProjectDaoImpl}，供上层
 * {@code SwProjectAppService} 编排列表查询、删除与重新处理。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwProjectServiceImpl extends BaseServiceImpl<SwProject> implements ISwProjectService {

    /** 工程数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwProjectDaoImpl swProjectDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 工程 DAO
     */
    @Override
    protected IBaseDao<SwProject> getBaseDao() {
        return swProjectDao;
    }

    /**
     * 查询已导入工程中出现过的电压等级去重值，供工程列表页下拉使用。
     *
     * @return 电压等级字符串列表；无数据时返回空集合
     */
    @Override
    public List<String> queryVoltageOptions() {
        return swProjectDao.queryVoltageOptions();
    }

    /**
     * 按批次 ID 查询该批次建立的全部工程。
     *
     * @param batchId 批次 ID，非空
     * @return 工程列表；无数据时返回空集合
     */
    @Override
    public List<SwProject> findByBatchId(String batchId) {
        return swProjectDao.findByBatchId(batchId);
    }

    /**
     * 按工程名称精确查询已存在的工程，用于判定单工程导入是否重名。
     *
     * @param projectName 工程名称，非空
     * @return 同名工程列表；无同名时返回空集合
     */
    @Override
    public List<SwProject> findByProjectName(String projectName) {
        return swProjectDao.findByProjectName(projectName);
    }
}
