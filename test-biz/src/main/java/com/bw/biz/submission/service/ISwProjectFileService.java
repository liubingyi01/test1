package com.bw.biz.submission.service;

import com.bw.biz.submission.model.SwProjectFile;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 送审文件业务服务接口。
 *
 * <p><b>作用</b>：在框架通用 CRUD（{@link IBaseService}）之上，声明文件清单维度的
 * 批量查询与级联删除能力，支撑批次结果明细与工程删除。</p>
 *
 * @author 开发工程师
 */
public interface ISwProjectFileService extends IBaseService<SwProjectFile> {

    /**
     * 按工程 ID 查询该工程的全部文件（含被择一排除的行，按 {@code sort_no} 升序）。
     *
     * @param projectId 工程 ID，非空
     * @return 文件列表；无数据时返回空集合
     */
    List<SwProjectFile> findByProjectId(String projectId);

    /**
     * 按批次 ID 查询该批次下全部文件，供批次明细一次性装配排除/未识别清单。
     *
     * @param batchId 批次 ID，非空
     * @return 文件列表；无数据时返回空集合
     */
    List<SwProjectFile> findByBatchId(String batchId);

    /**
     * 按工程 ID 级联删除该工程的送审文件（工程删除时调用）。
     *
     * @param projectId 工程 ID，非空
     * @return 受影响行数
     */
    int deleteByProjectId(String projectId);
}
