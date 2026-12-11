package com.bw.biz.result.service;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.result.dto.CompareQueryParam;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.dto.MaterialQueryParam;
import com.bw.biz.result.dto.ProjectQueryParam;
import com.bw.biz.submission.model.SwProject;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 对比成果输出（模块 06）只读查询服务。
 *
 * <p><b>作用</b>：把「跨表读成果」这件事收敛成一个明确的服务面——作业对比汇总表、
 * 装置性材料明细、可导出工程清单三组查询，每组都提供「分页 + 计数」两个入口，
 * 导出另给「单工程全量」入口。上层 {@code SwResultAppService} 只依赖本接口，
 * 不接触 DAO 与 Mapper 语句 id。</p>
 *
 * <p><b>泛型说明</b>：继承 {@code IBaseService<SwProject>} 只为复用框架服务的装配方式，
 * 本接口<b>不</b>暴露任何写操作；请只调用下列方法。</p>
 *
 * <p><b>边界</b>：所有方法的 {@code param} 允许为 {@code null}——此时按「条件不成立」
 * 返回空集合 / 0，而不是抛异常，也不退化成无条件全表扫描（除
 * {@link #queryAllProjectExportRows} 本身就是全量取数外）。</p>
 *
 * @author 开发工程师
 */
public interface ISwResultQueryService extends IBaseService<SwProject> {

    /**
     * 分页查询某工程的作业对比汇总表。
     *
     * @param param 筛选与分页条件；为 {@code null} 或工程 ID 为空时返回空集合
     * @return 当前页对比明细；无数据时为空集合
     */
    List<SwCompareDetail> queryComparePage(CompareQueryParam param);

    /**
     * 统计与 {@link #queryComparePage} 同口径的总行数。
     *
     * @param param 筛选条件；为 {@code null} 或工程 ID 为空时返回 0
     * @return 命中行数
     */
    int countCompare(CompareQueryParam param);

    /**
     * 取某工程全部对比明细（导出用，不分页）。
     *
     * @param projectId 工程 ID，非空
     * @return 该工程全部对比明细；{@code projectId} 为空或无数据时返回空集合
     */
    List<SwCompareDetail> queryCompareByProject(String projectId);

    /**
     * 分页查询某工程的装置性材料明细。
     *
     * @param param 筛选与分页条件；为 {@code null} 或工程 ID 为空时返回空集合
     * @return 当前页材料明细；无数据时为空集合
     */
    List<SwMaterialItem> queryMaterialPage(MaterialQueryParam param);

    /**
     * 统计与 {@link #queryMaterialPage} 同口径的总行数。
     *
     * @param param 筛选条件；为 {@code null} 或工程 ID 为空时返回 0
     * @return 命中行数
     */
    int countMaterial(MaterialQueryParam param);

    /**
     * 取某工程全部装置性材料明细（导出用，不分页）。
     *
     * @param projectId 工程 ID，非空
     * @return 该工程全部材料明细；{@code projectId} 为空或无数据时返回空集合
     */
    List<SwMaterialItem> queryMaterialByProject(String projectId);

    /**
     * 分页查询可导出工程清单（已完成且有对比结果，BR-003）。
     *
     * @param param 工程名称模糊 + 分页条件；为 {@code null} 时按无条件分页处理
     * @return 当前页可导出工程行；无数据时为空集合
     */
    List<ExportableProjectRow> queryExportableProjects(ProjectQueryParam param);

    /**
     * 统计与 {@link #queryExportableProjects} 同口径的可导出工程总数。
     *
     * @param param 工程名称模糊条件；可为 {@code null}
     * @return 可导出工程数
     */
    int countExportableProjects(ProjectQueryParam param);

    /**
     * 取全部工程及其已匹配作业数（导出门禁判定用，不过滤状态）。
     *
     * @param param 工程名称模糊条件；可为 {@code null}
     * @return 全部工程行；无数据时为空集合
     */
    List<ExportableProjectRow> queryAllProjectExportRows(ProjectQueryParam param);

    /**
     * 取单个工程的导出信息（处理状态 + 已匹配作业数），单工程导出门禁用。
     *
     * @param projectId 工程 ID，非空
     * @return 该工程的导出信息行；{@code projectId} 为空或工程不存在时返回 {@code null}
     */
    ExportableProjectRow queryProjectExportRow(String projectId);
}
