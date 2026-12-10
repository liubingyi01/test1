package com.bw.biz.submission.service;

import com.bw.biz.submission.model.SwProject;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 送审工程业务服务接口。
 *
 * <p><b>作用</b>：在框架通用 CRUD（{@link IBaseService}）之上，声明工程列表页
 * 所需的业务查询能力（电压等级选项、按批次取工程、同名工程探测）。
 * 事务边界由 {@code SwProjectAppService} / {@code SwImportAppService} 控制。</p>
 *
 * @author 开发工程师
 */
public interface ISwProjectService extends IBaseService<SwProject> {

    /**
     * 查询已导入工程中出现过的电压等级去重值，供工程列表页下拉使用。
     *
     * @return 电压等级字符串列表；无数据时返回空集合
     */
    List<String> queryVoltageOptions();

    /**
     * 按批次 ID 查询该批次建立的全部工程。
     *
     * @param batchId 批次 ID，非空
     * @return 工程列表；无数据时返回空集合
     */
    List<SwProject> findByBatchId(String batchId);

    /**
     * 按工程名称精确查询已存在的工程，用于判定单工程导入是否重名（BR-007：重名不拒绝）。
     *
     * @param projectName 工程名称，非空
     * @return 同名工程列表；无同名时返回空集合
     */
    List<SwProject> findByProjectName(String projectName);
}
