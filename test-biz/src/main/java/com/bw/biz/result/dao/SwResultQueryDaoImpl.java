package com.bw.biz.result.dao;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.result.dto.CompareQueryParam;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.dto.MaterialQueryParam;
import com.bw.biz.result.dto.ProjectQueryParam;
import com.bw.biz.submission.model.SwProject;
import com.bw.core.dao.impl.BaseDaoImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 对比成果输出（模块 06）数据访问对象，把基类命名空间改指到
 * {@code nameSpace_SwResultQuery}，只执行跨表 <b>SELECT</b>。
 *
 * <p><b>作用</b>：06 模块没有自己的表，也没有自己的实体（设计 06 §4.1 / §7.1 明确
 * 「无 Model、无自建表」），数据全部来自 05 的 {@code t_sw_compare_detail}、
 * 04 的 {@code t_sw_material_item} 与 01 的 {@code t_sw_project}。为复用框架的分页、
 * 条件查询与 {@code SqlSessionTemplate} 装配，这里以 {@link SwProject} 作为泛型占位
 * （成果页的主键语义就是工程），并在构造函数里把命名空间从默认的
 * {@code nameSpace_SwProject.} 改为 {@code nameSpace_SwResultQuery.}，
 * 使本类只命中本模块自己的 Mapper（{@code mybatis/sqlmap/result/m/SwResult_SqlMap.xml}）。</p>
 *
 * <p><b>为什么不能沿用 {@code nameSpace_SwProject}</b>：01 模块的 Mapper 属于别的模块，
 * 06 一旦借用它的语句，就会随 01 的列变动而静默改变输出口径（BR-002「只读取结果表」
 * 要求 06 对上游是<b>显式只读</b>的）。独立命名空间同时带来第二道防线：
 * 该命名空间下<b>不存在</b> insert / update / delete 语句，误用继承来的写方法会在
 * MyBatis 层直接抛「Mapped Statement not found」，不可能改动上游数据。</p>
 *
 * <p><b>输入输出语义</b>：所有查询以 DTO 传参，返回 {@code List}，无命中时为空集合
 * （由 {@code SqlSessionTemplate} 保证），计数方法无行时返回 0（在 Service 层归一）。
 * 分页入参 {@code beginNum} 是<b>行偏移量</b>，由上层按 {@code (页码-1)*pageSize} 折算。</p>
 *
 * <p><b>关键约束</b>：本模块只读。除下列 select / count 方法外，
 * <b>禁止</b>在任何调用方使用从 {@link BaseDaoImpl} 继承来的 {@code create / update /
 * delete / deleteByIds / deleteByExample / batchCreate* / batchUpdate*}；
 * 这些方法在本命名空间下没有对应语句，调用即报错（设计 §11.1 只读边界）。</p>
 *
 * @author 开发工程师
 */
@Repository
public class SwResultQueryDaoImpl extends BaseDaoImpl<SwProject> {

    /**
     * 把 SQL 命名空间固定为 06 模块自己的 {@code nameSpace_SwResultQuery}。
     *
     * <p><b>边界</b>：基类 {@code setNamespace} 会在末尾补一个 {@code '.'}，
     * 因此这里传入<b>不带</b>结尾点号的命名空间；后续所有语句 id 都经
     * {@code getNamespace() + "selectXxx"} 拼接，与基类约定一致。</p>
     */
    public SwResultQueryDaoImpl() {
        setNamespace("nameSpace_SwResultQuery");
    }

    /**
     * 作业对比汇总表——分页查询（设计 §5.2.1 接口 1）。
     *
     * <p><b>边界</b>：{@code projectId} 是必填业务条件（06 的页面语境恒为单工程），
     * 由 Service 层保证非空；{@code sortName} 必须是经 {@code SortParamSanitizer}
     * 净化后的 {@code t.UPPER_SNAKE}，本层直接 {@code ${}} 拼接，不做二次校验。</p>
     *
     * @param param 查询条件（工程、差异标记、命中维度、造价文件类型、排序、分页偏移）
     * @return 当前页对比明细；无数据时为空集合
     */
    public List<SwCompareDetail> selectComparePage(CompareQueryParam param) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectComparePage", param);
    }

    /**
     * 作业对比汇总表——分页总数，条件段与 {@link #selectComparePage} 完全一致。
     *
     * @param param 与列表查询相同的筛选条件（排序与分页入参对计数无影响）
     * @return 命中行数；SQL 返回 {@code null} 时由调用方按 0 处理
     */
    public Integer countCompare(CompareQueryParam param) {
        return getSqlMapClientTemplate().selectOne(getNamespace() + "countCompare", param);
    }

    /**
     * 作业对比汇总表——单工程全量取数（导出用，设计 §5.2.3 / §5.2.5）。
     *
     * <p><b>边界</b>：不分页，返回该工程<b>全部</b>已落库明细——导出必须与页面「导出当前
     * 全部落库值」一致，不受页面筛选影响，因此调用方传入的条件应只含 {@code projectId}。
     * 一工程一次查询，内存上界为单工程明细行数。</p>
     *
     * @param param 查询条件（导出场景只用 projectId）
     * @return 该工程全部对比明细；无数据时为空集合
     */
    public List<SwCompareDetail> selectCompareByProject(CompareQueryParam param) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectCompareByProject", param);
    }

    /**
     * 装置性材料明细——分页查询（设计 §5.2.2 接口 2）。
     *
     * @param param 查询条件（工程、匹配状态、材料名称模糊、分页偏移）
     * @return 当前页材料明细；无数据时为空集合
     */
    public List<SwMaterialItem> selectMaterialPage(MaterialQueryParam param) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectMaterialPage", param);
    }

    /**
     * 装置性材料明细——分页总数，条件段与 {@link #selectMaterialPage} 完全一致。
     *
     * @param param 与列表查询相同的筛选条件
     * @return 命中行数；SQL 返回 {@code null} 时由调用方按 0 处理
     */
    public Integer countMaterial(MaterialQueryParam param) {
        return getSqlMapClientTemplate().selectOne(getNamespace() + "countMaterial", param);
    }

    /**
     * 装置性材料明细——单工程全量取数（导出用，不分页）。
     *
     * @param param 查询条件（导出场景只用 projectId）
     * @return 该工程全部材料明细；无数据时为空集合
     */
    public List<SwMaterialItem> selectMaterialByProject(MaterialQueryParam param) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectMaterialByProject", param);
    }

    /**
     * 可导出工程清单——分页查询（设计 §5.2.7 接口 7）。
     *
     * <p><b>口径</b>：{@code process_status = 'DONE'} 且 {@code t_sw_compare_detail}
     * 中存在该工程的行（等价于 {@code matchedJobCount > 0}），即需求 BR-003 的可导出条件；
     * 排序固定 {@code create_time DESC, id ASC}，不接受前端排序入参。</p>
     *
     * @param param 查询条件（工程名称模糊、分页偏移）
     * @return 当前页可导出工程行（含已匹配作业数）；无数据时为空集合
     */
    public List<ExportableProjectRow> selectExportableProjects(ProjectQueryParam param) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectExportableProjects", param);
    }

    /**
     * 可导出工程清单——分页总数。
     *
     * @param param 与列表查询相同的筛选条件
     * @return 命中工程数；SQL 返回 {@code null} 时由调用方按 0 处理
     */
    public Integer countExportableProjects(ProjectQueryParam param) {
        return getSqlMapClientTemplate().selectOne(getNamespace() + "countExportableProjects", param);
    }

    /**
     * 门禁取数——全部工程及其已匹配作业数（<b>不过滤</b>状态，不分页）。
     *
     * <p><b>为什么取全量再在 Java 层判定</b>：需求要求导出结果里列明「被排除的工程清单」，
     * 因此未完成 / 无对比结果的工程也必须被读到，才能给出排除原因；同时把 BR-003 的
     * 三条规则集中到 {@code ExportGateChecker} 一处，可单测、可复用（批量与单工程共用）。
     * 数据量级为导入上限（500 条）内的工程行，不含明细，量级可控。</p>
     *
     * @param param 查询条件（工程名称模糊，可空）
     * @return 全部工程行；无数据时为空集合
     */
    public List<ExportableProjectRow> selectAllProjectExportRows(ProjectQueryParam param) {
        return getSqlMapClientTemplate().selectList(getNamespace() + "selectAllProjectExportRows", param);
    }

    /**
     * 按主键取单个工程的导出信息（状态 + 已匹配作业数），单工程导出门禁用（设计 §5.2.5 校验 1）。
     *
     * <p><b>边界</b>：工程不存在时返回 {@code null}——由服务层转成「工程不存在」提示，
     * 不能按「无对比结果」处理，否则会给出不存在的工程生成空表。</p>
     *
     * @param projectId 工程 ID，非空
     * @return 该工程的导出信息行；不存在时 {@code null}
     */
    public ExportableProjectRow selectProjectExportRow(String projectId) {
        return getSqlMapClientTemplate().selectOne(getNamespace() + "selectProjectExportRow", projectId);
    }
}
