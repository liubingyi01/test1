package com.bw.biz.submission.dao;

import com.bw.biz.submission.model.SwProjectFile;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 送审文件数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwProjectFile}。
 *
 * <p><b>作用</b>：为 {@link SwProjectFile} 提供单表 CRUD 与按工程维度的批量查询，
 * 支撑「择一排除清单」「未识别清单」以及工程删除时的级联清理。</p>
 *
 * <p><b>输入输出语义</b>：按 {@code projectId} 或 {@code batchId} 查询时返回全量文件
 * （<b>含</b>被择一排除的行），是否排除由调用方按 {@code isExcluded} 过滤——这是
 * 「择一规则不丢数据」的实现前提。</p>
 *
 * <p><b>关键约束</b>：删除按工程 ID 的集合条件执行，条件完整（含 {@code project_id}
 * 等值），不会被框架安全删除拦截器判为无条件删除。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwProjectFileDaoImpl extends BaseDaoImpl<SwProjectFile> {

    /**
     * 按工程 ID 查询该工程下的全部送审文件，含被择一排除的行。
     *
     * <p>结果按 {@code sort_no} 升序，保持压缩包展开顺序（设计 §4.2 {@code sort_no}）。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 文件列表；无数据时返回空集合
     */
    public List<SwProjectFile> findByProjectId(String projectId) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectByProjectId", projectId);
    }

    /**
     * 按批次 ID 查询该批次下全部送审文件，用于批次结果明细一次性装配
     * 「择一排除清单」与「未识别清单」（设计 §5.2.9），避免按工程逐次查库。
     *
     * @param batchId 批次 ID，非空
     * @return 文件列表；无数据时返回空集合
     */
    public List<SwProjectFile> findByBatchId(String batchId) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectByBatchId", batchId);
    }

    /**
     * 按工程 ID 批量删除该工程的送审文件（级联删除，设计 §5.2.7）。
     *
     * <p>条件包含 {@code project_id} 等值判断，属「有有效条件」的删除，不会被
     * {@code SafeDeleteOrUpdateInterceptor} 拦截。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 受影响行数
     */
    public int deleteByProjectId(String projectId) {
        return getSqlMapClientTemplate().delete(getNamespace() + "deleteByProjectId", projectId);
    }
}
