package com.bw.biz.submission.dao;

import com.bw.biz.submission.model.SwProject;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 送审工程数据访问对象，绑定 Mapper 命名空间 {@code nameSpace_SwProject}。
 *
 * <p><b>作用</b>：为 {@link SwProject} 提供单表 CRUD、分页条件查询，以及
 * 「电压等级去重取值」等本模块专用查询。基类 {@link BaseDaoImpl} 已提供
 * {@code selectByPage / countByExample / insert / updateByPrimaryKeySelective}
 * 等标准语句入口。</p>
 *
 * <p><b>输入输出语义</b>：查询条件通过实体属性传递；返回列表在无命中时为空集合，
 * 不返回 {@code null}。</p>
 *
 * <p><b>关键约束</b>：{@code batch_no + folder_path} 上有唯一索引 {@code uk_batch_folder}，
 * 是重跑与批量导入的幂等判重依据；所有删除按主键，不会被安全删除拦截器误伤。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwProjectDaoImpl extends BaseDaoImpl<SwProject> {

    /**
     * 查询所有已导入工程中出现过的非空电压等级去重集合，供工程列表页
     * 「电压等级」下拉使用（设计 §5.2.6）。
     *
     * <p>该数据源是动态业务数据而非字典，故走独立接口而非 {@code dicItems}。</p>
     *
     * @return 去重后的电压等级字符串列表，按电压等级数值升序；无数据时返回空集合
     */
    public List<String> queryVoltageOptions() {
        return getSqlMapClientTemplate().selectList(getNamespace() + "queryVoltageOptions", null);
    }

    /**
     * 按批次 ID 查询该批次下建立的全部工程，供批次结果明细展示（设计 §5.2.9）。
     *
     * @param batchId 批次 ID，非空
     * @return 该批次的工程列表；无数据时返回空集合
     */
    public List<SwProject> findByBatchId(String batchId) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectByBatchId", batchId);
    }

    /**
     * 按工程名称精确查询已存在的工程，用于单工程导入时判断「同名工程已存在」并
     * 返回 {@code duplicated=true}（设计 §5.2.2 校验第 4 条 / BR-007）。
     *
     * <p>同名不拒绝，仅提示并新建一批次区分，故这里只做存在性探测。</p>
     *
     * @param projectName 工程名称，非空
     * @return 同名工程列表；无同名时返回空集合
     */
    public List<SwProject> findByProjectName(String projectName) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectByProjectName", projectName);
    }
}
