package com.bw.test.submission.txn;

import com.bw.biz.submission.model.SwProject;
import com.bw.biz.submission.service.ISwProjectFileService;
import com.bw.biz.submission.service.ISwProjectService;
import com.bw.core.dto.PageResp;
import com.bw.core.txn.BaseAppServiceImpl;
import com.bw.core.user.SysUser;
import com.bw.core.user.SysUserUtil;
import com.bw.test.submission.dto.ProjectListVO;
import com.bw.test.submission.support.PageParamSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 送审工程应用服务（事务层），承担 UC-003 的用例编排。
 *
 * <p><b>职责边界</b>：列表查询、删除（含级联）、重新处理。不负责导入编排
 * （那是 {@code SwImportAppService} 的职责）。</p>
 *
 * <p><b>分页口径</b>：页码取框架 {@code BaseModel#pageOffset}（1-based，BwTable 实际
 * 送出的键名），折算行偏移 {@code = (页码 - 1) × pageSize} 后经 {@code beginNum} 生效；
 * {@code pageSize} 默认 20、上限 100（设计 §5.2.4）；总数与列表使用同一套
 * {@code WHERE} 条件，保证分页一致。</p>
 *
 * <p><b>幂等约束</b>：重新处理只改状态、<b>不新增工程记录</b>（需求 §5 明确），
 * 并保留已排除文件标记，避免重复导入产生重复工程。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwProjectAppService extends BaseAppServiceImpl<SwProject> {

    /** 默认每页条数（设计 §5.2.4）。 */
    private static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页条数上限（设计 §5.2.4）。 */
    private static final int MAX_PAGE_SIZE = 100;

    /** 列表时间展示格式，与全局 Jackson 配置一致。 */
    private static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    @Autowired
    private ISwProjectService swProjectService;

    @Autowired
    private ISwProjectFileService swProjectFileService;

    /**
     * 返回基类所需的工程 Service。
     *
     * @return 工程 Service
     */
    @Override
    protected ISwProjectService getBaseService() {
        return swProjectService;
    }

    /**
     * 工程列表分页查询（设计 §5.2.4）。
     *
     * <p><b>入参语义</b>：{@code query} 承载筛选条件与分页参数——
     * {@code projectName} 模糊、其余精确匹配；页码取基类 {@code pageOffset}
     * （1-based，框架 {@code BaseModel} 与前端 BwTable 的既有键名），由
     * {@link PageParamSupport} 折算成基类 {@code beginNum} 行偏移后生效。</p>
     *
     * <p><b>关键边界</b>：{@code pageOffset} 缺失或小于 1（框架 setter 归一为 1）按
     * 第 1 页；{@code beginNum} 仅作行偏移兜底（{@code BaseModel} 上为
     * {@code @JsonIgnore}，前端绑定不到）；{@code pageSize} 超过 100 时夹到 100，
     * 避免一次拉全表。</p>
     *
     * @param query 查询条件 + 分页参数，非空
     * @return 分页结果，{@code items} 为视图对象列表，{@code count} 为总数
     */
    public PageResp<ProjectListVO> loadProjects(SwProject query) {
        SwProject condition = query == null ? new SwProject() : query;

        int pageSize = condition.getPageSize() == null
                ? DEFAULT_PAGE_SIZE : condition.getPageSize().intValue();
        if (pageSize < 1) {
            pageSize = DEFAULT_PAGE_SIZE;
        }
        if (pageSize > MAX_PAGE_SIZE) {
            pageSize = MAX_PAGE_SIZE;
        }
        // pageOffset（页码）优先折算行偏移；beginNum 只在页码停在第 1 页时作行偏移兜底
        condition.setBeginNum(Integer.valueOf(PageParamSupport.resolveRowOffset(
                condition.getPageOffset(), condition.getBeginNum(), pageSize)));
        condition.setPageSize(Integer.valueOf(pageSize));

        int count = swProjectService.queryCount(condition);
        List<SwProject> rows = swProjectService.queryPage(condition);

        List<ProjectListVO> items = new ArrayList<ProjectListVO>();
        if (rows != null) {
            for (SwProject p : rows) {
                items.add(toVO(p));
            }
        }

        PageResp<ProjectListVO> page = new PageResp<ProjectListVO>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 删除工程（设计 §5.2.7），并级联删除该工程的送审文件。
     *
     * <p><b>作用</b>：本模块只删自身两张表（{@code t_sw_project} /
     * {@code t_sw_project_file}）；下游 02~05 模块数据由各模块按 {@code projectId}
     * 自行处理，本方法不越界。</p>
     *
     * <p><b>边界</b>：{@code projectId} 为空时直接返回，不抛异常——删除操作应幂等，
     * 重复删除同一 ID 不产生副作用。</p>
     *
     * @param projectId 工程 ID，可为 {@code null}
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteProject(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return;
        }
        swProjectFileService.deleteByProjectId(projectId);
        swProjectService.delete(projectId);
    }

    /**
     * 覆盖基类单条删除，把框架 {@code ExtendController.delete} 的调用接到级联删除上。
     *
     * <p><b>为什么必须覆盖</b>：{@code ExtendController#delete} 只会调
     * {@code getBaseAppService().delete(id)}。若不覆盖，走接口删除时只删
     * {@code t_sw_project} 主表行，{@code t_sw_project_file} 会留下孤儿文件行
     * ——DDL 未建外键，数据库不会兜底清理。</p>
     *
     * <p><b>幂等</b>：委托给 {@link #deleteProject(String)}，空 ID 直接返回；
     * 重复删除同一 ID 不产生副作用（第二次删除影响 0 行）。</p>
     *
     * @param id 工程 ID，可为 {@code null} / 空
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String id) {
        deleteProject(id);
    }

    /**
     * 覆盖基类批量删除，逐条走级联删除，保证批量删除同样不产生孤儿文件行。
     *
     * <p><b>边界</b>：{@code ids} 为 {@code null} 或空时直接返回；单条为空串时
     * 由 {@link #deleteProject(String)} 跳过，不影响其余条目。</p>
     *
     * @param ids 工程 ID 列表，可为 {@code null}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (String id : ids) {
            deleteProject(id);
        }
    }

    /**
     * 重新处理失败的工程（设计 §5.2.8）。
     *
     * <p><b>前置校验</b>：仅 {@code process_status=FAILED} 可重跑，否则抛
     * {@link IllegalArgumentException}（避免对处理中工程重复并发执行）。</p>
     *
     * <p><b>处理语义</b>：状态置 {@code PENDING}、进度归 0、清空失败原因；
     * <b>不新增工程记录</b>；<b>不删除下游已有数据</b>（由下游模块按幂等键覆盖）。</p>
     *
     * @param projectId 工程 ID，非空
     * @throws IllegalArgumentException 工程不存在或状态不是 FAILED
     */
    @Transactional(rollbackFor = Exception.class)
    public void reprocess(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("工程ID不能为空");
        }

        SwProject project = swProjectService.findById(projectId);
        if (project == null) {
            throw new IllegalArgumentException("工程不存在：" + projectId);
        }
        if (!"FAILED".equals(project.getProcessStatus())) {
            throw new IllegalArgumentException("仅失败状态可重新处理");
        }

        project.setProcessStatus("PENDING");
        project.setProcessProgress(Integer.valueOf(0));
        // 用空串而非 null：updateByPrimaryKeySelective 以非空判断是否更新列，
        // 传 null 会导致 fail_reason 无法被清空
        project.setFailReason("");
        project.setUpdateTime(new Date());
        swProjectService.update(project);
    }

    /**
     * 查询电压等级下拉选项（设计 §5.2.6）。
     *
     * @return 去重后的电压等级列表；无数据时返回空列表（不是 {@code null}）
     */
    public List<String> voltageOptions() {
        List<String> options = swProjectService.queryVoltageOptions();
        return options == null ? new ArrayList<String>() : options;
    }

    /**
     * 首页初始化所需的字典项（设计 §5.2.5 / §6.3）。
     *
     * <p>返回 {@code costFileType} 与 {@code processStatus} 两个字典数据源；
     * {@code voltageLevel} 因是动态业务数据，由独立接口 {@code voltageOptions.do}
     * 提供，不在本方法返回（设计 §5.2.5 明确）。</p>
     *
     * @param method 调用来源方法名（add / edit / index / load），由框架传入
     * @param model  当前模型，可为 {@code null}
     * @return 字典项列表，顺序稳定
     */
    @Override
    public List<com.bw.core.dto.BwDicItems> getDics(String method, SwProject model) {
        List<com.bw.core.dto.BwDicItems> items = new ArrayList<com.bw.core.dto.BwDicItems>();

        // 造价文件类型：字典 SW_COST_FILE_TYPE
        items.add(new com.bw.core.dto.BwDicItems("costFileType", buildDictValues(new String[][]{
                {"BUDGET", "概算"},
                {"SETTLEMENT", "结算"},
                {"ESTIMATE", "估算"}
        })));

        // 处理状态：字典 SW_PROJECT_STATUS
        items.add(new com.bw.core.dto.BwDicItems("processStatus", buildDictValues(new String[][]{
                {"PENDING", "待处理"},
                {"RUNNING", "处理中"},
                {"DONE", "已完成"},
                {"FAILED", "失败"}
        })));

        return items;
    }

    /**
     * 把「值, 文本」二维数组转成框架要求的字典项格式。
     *
     * <p>{@code BwDicItems.values} 固定为 {@code List<Map<String,String>>}，
     * 前端据此渲染 {@code label}/{@code value}。</p>
     *
     * @param pairs 值文本对数组
     * @return 字典值列表
     */
    private List<java.util.Map<String, String>> buildDictValues(String[][] pairs) {
        List<java.util.Map<String, String>> values = new ArrayList<java.util.Map<String, String>>();
        for (String[] pair : pairs) {
            java.util.Map<String, String> map = new java.util.LinkedHashMap<String, String>();
            map.put("value", pair[0]);
            map.put("label", pair[1]);
            values.add(map);
        }
        return values;
    }

    /**
     * 实体转列表视图对象，隐藏 {@code folder_path} / 审计字段等内部列（设计 §6.2）。
     *
     * @param p 工程实体，非空
     * @return 列表行视图对象
     */
    private ProjectListVO toVO(SwProject p) {
        ProjectListVO vo = new ProjectListVO();
        vo.setId(p.getId());
        vo.setProjectName(p.getProjectName());
        vo.setVoltageLevel(p.getVoltageLevel());
        vo.setCostFileType(p.getCostFileType());
        vo.setFileCount(p.getFileCount());
        vo.setProcessStatus(p.getProcessStatus());
        vo.setProcessProgress(p.getProcessProgress());
        vo.setFailReason(p.getFailReason());
        vo.setBatchNo(p.getBatchNo());
        vo.setCreateTime(formatTime(p.getCreateTime()));
        return vo;
    }

    /**
     * 按统一格式格式化时间，{@code null} 返回 {@code null}（前端显示「—」）。
     *
     * @param date 时间，可为 {@code null}
     * @return 格式化字符串或 {@code null}
     */
    private String formatTime(Date date) {
        if (date == null) {
            return null;
        }
        return new SimpleDateFormat(TIME_PATTERN).format(date);
    }

    /**
     * 供单元测试替换当前用户读取，避免对静态 {@link SysUserUtil} 的强依赖。
     *
     * @return 当前登录用户，可能为 {@code null}
     */
    SysUser currentUser() {
        return SysUserUtil.getUser();
    }
}
