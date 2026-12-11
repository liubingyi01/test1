package com.bw.biz.result.service.impl;

import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.result.dao.SwResultQueryDaoImpl;
import com.bw.biz.result.dto.CompareQueryParam;
import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.biz.result.dto.MaterialQueryParam;
import com.bw.biz.result.dto.ProjectQueryParam;
import com.bw.biz.result.service.ISwResultQueryService;
import com.bw.biz.submission.model.SwProject;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 对比成果输出（模块 06）只读查询服务实现。
 *
 * <p><b>作用</b>：把 {@link SwResultQueryDaoImpl} 的跨表 SELECT 包装成带边界保护的服务入口——
 * 空入参一律按「查不到」返回空集合 / 0，绝不退化成无工程条件的全表扫描；
 * 计数为 {@code null} 时归一成 0，让上层可以直接做除法算百分比。</p>
 *
 * <p><b>只读契约（BR-002）</b>：继承自 {@link BaseServiceImpl} 的 9 个写方法
 * （{@code add / batchAdd / batchAddPlus / update / batchUpdate / batchUpdatePlus /
 * delete(String) / delete(List) / delete(T)}）全部被显式改写为抛
 * {@link UnsupportedOperationException}。06 只读 05/04/01 的结果表，
 * 任何写入口都必须<b>在编译期与运行期都不可达</b>，而不是依赖「Mapper 里没有语句」
 * 这一隐式保护。</p>
 *
 * <p><b>事务</b>：只读查询，无需事务；故不加 {@code @Transactional}，
 * 后台导出线程多次调用本服务也不会与其外层事务纠缠。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwResultQueryServiceImpl extends BaseServiceImpl<SwProject>
        implements ISwResultQueryService {

    /** 06 模块专用只读 DAO（命名空间 nameSpace_SwResultQuery）。 */
    @Autowired
    private SwResultQueryDaoImpl swResultQueryDao;

    /**
     * 返回基类通用方法所需的 DAO。
     *
     * <p><b>注意</b>：该 DAO 的命名空间是 {@code nameSpace_SwResultQuery}，
     * 其下没有任何写语句，因此基类写方法即使被绕过本类改写也无法落库。</p>
     *
     * @return 06 模块只读 DAO
     */
    @Override
    protected IBaseDao<SwProject> getBaseDao() {
        return swResultQueryDao;
    }

    /**
     * 分页查询某工程的作业对比汇总表。
     *
     * @param param 筛选与分页条件；为 {@code null} 或工程 ID 为空时返回空集合
     * @return 当前页对比明细；无数据时为空集合
     */
    @Override
    public List<SwCompareDetail> queryComparePage(CompareQueryParam param) {
        if (param == null || isBlank(param.getProjectId())) {
            return Collections.emptyList();
        }
        List<SwCompareDetail> rows = swResultQueryDao.selectComparePage(param);
        return rows == null ? Collections.<SwCompareDetail>emptyList() : rows;
    }

    /**
     * 统计与列表同口径的作业对比总行数。
     *
     * @param param 筛选条件；为 {@code null} 或工程 ID 为空时返回 0
     * @return 命中行数
     */
    @Override
    public int countCompare(CompareQueryParam param) {
        if (param == null || isBlank(param.getProjectId())) {
            return 0;
        }
        return nullToZero(swResultQueryDao.countCompare(param));
    }

    /**
     * 取某工程全部对比明细（导出用，不分页）。
     *
     * @param projectId 工程 ID，非空
     * @return 该工程全部对比明细；{@code projectId} 为空或无数据时返回空集合
     */
    @Override
    public List<SwCompareDetail> queryCompareByProject(String projectId) {
        if (isBlank(projectId)) {
            return Collections.emptyList();
        }
        CompareQueryParam param = new CompareQueryParam();
        param.setProjectId(projectId);
        List<SwCompareDetail> rows = swResultQueryDao.selectCompareByProject(param);
        return rows == null ? Collections.<SwCompareDetail>emptyList() : rows;
    }

    /**
     * 分页查询某工程的装置性材料明细。
     *
     * @param param 筛选与分页条件；为 {@code null} 或工程 ID 为空时返回空集合
     * @return 当前页材料明细；无数据时为空集合
     */
    @Override
    public List<SwMaterialItem> queryMaterialPage(MaterialQueryParam param) {
        if (param == null || isBlank(param.getProjectId())) {
            return Collections.emptyList();
        }
        List<SwMaterialItem> rows = swResultQueryDao.selectMaterialPage(param);
        return rows == null ? Collections.<SwMaterialItem>emptyList() : rows;
    }

    /**
     * 统计与列表同口径的装置性材料总行数。
     *
     * @param param 筛选条件；为 {@code null} 或工程 ID 为空时返回 0
     * @return 命中行数
     */
    @Override
    public int countMaterial(MaterialQueryParam param) {
        if (param == null || isBlank(param.getProjectId())) {
            return 0;
        }
        return nullToZero(swResultQueryDao.countMaterial(param));
    }

    /**
     * 取某工程全部装置性材料明细（导出用，不分页）。
     *
     * @param projectId 工程 ID，非空
     * @return 该工程全部材料明细；{@code projectId} 为空或无数据时返回空集合
     */
    @Override
    public List<SwMaterialItem> queryMaterialByProject(String projectId) {
        if (isBlank(projectId)) {
            return Collections.emptyList();
        }
        MaterialQueryParam param = new MaterialQueryParam();
        param.setProjectId(projectId);
        List<SwMaterialItem> rows = swResultQueryDao.selectMaterialByProject(param);
        return rows == null ? Collections.<SwMaterialItem>emptyList() : rows;
    }

    /**
     * 分页查询可导出工程清单。
     *
     * @param param 工程名称模糊 + 分页条件；为 {@code null} 时按无条件分页处理
     * @return 当前页可导出工程行；无数据时为空集合
     */
    @Override
    public List<ExportableProjectRow> queryExportableProjects(ProjectQueryParam param) {
        ProjectQueryParam safeParam = param == null ? new ProjectQueryParam() : param;
        List<ExportableProjectRow> rows = swResultQueryDao.selectExportableProjects(safeParam);
        return rows == null ? Collections.<ExportableProjectRow>emptyList() : rows;
    }

    /**
     * 统计可导出工程总数。
     *
     * @param param 工程名称模糊条件；可为 {@code null}
     * @return 可导出工程数
     */
    @Override
    public int countExportableProjects(ProjectQueryParam param) {
        ProjectQueryParam safeParam = param == null ? new ProjectQueryParam() : param;
        return nullToZero(swResultQueryDao.countExportableProjects(safeParam));
    }

    /**
     * 取全部工程及其已匹配作业数（导出门禁判定用）。
     *
     * @param param 工程名称模糊条件；可为 {@code null}
     * @return 全部工程行；无数据时为空集合
     */
    @Override
    public List<ExportableProjectRow> queryAllProjectExportRows(ProjectQueryParam param) {
        ProjectQueryParam safeParam = param == null ? new ProjectQueryParam() : param;
        List<ExportableProjectRow> rows = swResultQueryDao.selectAllProjectExportRows(safeParam);
        return rows == null ? Collections.<ExportableProjectRow>emptyList() : rows;
    }

    /**
     * 取单个工程的导出信息（处理状态 + 已匹配作业数）。
     *
     * @param projectId 工程 ID，非空
     * @return 该工程的导出信息行；{@code projectId} 为空或工程不存在时返回 {@code null}
     */
    @Override
    public ExportableProjectRow queryProjectExportRow(String projectId) {
        if (isBlank(projectId)) {
            return null;
        }
        return swResultQueryDao.selectProjectExportRow(projectId);
    }

    /**
     * 只读模块禁用新增——见类注释「只读契约」。
     *
     * @param entity 不适用
     * @throws UnsupportedOperationException 恒定抛出
     */
    @Override
    public void add(SwProject entity) {
        throw readOnly();
    }

    /**
     * 只读模块禁用批量新增——见类注释「只读契约」。
     *
     * @param items 不适用
     * @throws UnsupportedOperationException 恒定抛出
     */
    @Override
    public void batchAdd(List<SwProject> items) {
        throw readOnly();
    }

    /**
     * 只读模块禁用批量新增（增强版）——见类注释「只读契约」。
     *
     * @param items 不适用
     * @throws UnsupportedOperationException 恒定抛出
     */
    @Override
    public void batchAddPlus(List<SwProject> items) {
        throw readOnly();
    }

    /**
     * 只读模块禁用更新——见类注释「只读契约」。差异原因的修改属于 05 模块的
     * {@code /compare/detail/saveReason.do}，06 页面不提供任何写入口。
     *
     * @param entity 不适用
     * @throws UnsupportedOperationException 恒定抛出
     */
    @Override
    public void update(SwProject entity) {
        throw readOnly();
    }

    /**
     * 只读模块禁用批量更新——见类注释「只读契约」。
     *
     * @param items 不适用
     * @throws UnsupportedOperationException 恒定抛出
     */
    @Override
    public void batchUpdate(List<SwProject> items) {
        throw readOnly();
    }

    /**
     * 只读模块禁用批量更新（增强版）——见类注释「只读契约」。
     *
     * @param items 不适用
     * @throws UnsupportedOperationException 恒定抛出
     */
    @Override
    public void batchUpdatePlus(List<SwProject> items) {
        throw readOnly();
    }

    /**
     * 只读模块禁用按 ID 删除——见类注释「只读契约」。
     *
     * @param id 不适用
     * @throws UnsupportedOperationException 恒定抛出
     */
    @Override
    public void delete(String id) {
        throw readOnly();
    }

    /**
     * 只读模块禁用批量删除——见类注释「只读契约」。
     *
     * @param ids 不适用
     * @throws UnsupportedOperationException 恒定抛出
     */
    @Override
    public void delete(List<String> ids) {
        throw readOnly();
    }

    /**
     * 只读模块禁用按实体删除——见类注释「只读契约」。
     *
     * @param entity 不适用
     * @throws UnsupportedOperationException 恒定抛出
     */
    @Override
    public void delete(SwProject entity) {
        throw readOnly();
    }

    /**
     * 构造统一的只读拒绝异常。
     *
     * @return 带明确原因说明的 {@link UnsupportedOperationException}
     */
    private UnsupportedOperationException readOnly() {
        return new UnsupportedOperationException("对比成果输出模块只读，禁止写入上游结果表（BR-002）");
    }

    /**
     * 判定文本为空白。
     *
     * @param text 文本，可为 {@code null}
     * @return {@code true} 表示 {@code null} 或纯空白
     */
    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    /**
     * 计数空值归零（{@code count(*)} 理论上不返 null，此处防御 Mapper 复用后的空结果）。
     *
     * @param count 计数值，可为 {@code null}
     * @return {@code count} 或 0
     */
    private int nullToZero(Integer count) {
        return count == null ? 0 : count;
    }
}
