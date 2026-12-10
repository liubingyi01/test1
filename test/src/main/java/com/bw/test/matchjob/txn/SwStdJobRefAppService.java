package com.bw.test.matchjob.txn;

import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.biz.matchjob.service.ISwStdJobRefService;
import com.bw.core.dto.BwDicItems;
import com.bw.core.dto.PageResp;
import com.bw.core.txn.BaseAppServiceImpl;
import com.bw.test.matchjob.dto.StdJobVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 标准作业条目应用服务（只读），供 {@code SwStdJobRefController} 复用框架通用接口
 * （设计 03 §5.1 接口 7 / §7.1）。
 *
 * <p><b>作用</b>：为「标准作业条目查看页」提供分页查询的 VO 投影与下拉初始化。
 * 本类<b>只读</b>——标准作业条目由三库同步维护，业务侧不得改动
 * （设计 §12.2 第 5 项：三库增量同步不属本期，表结构仅预留字段）。</p>
 *
 * <p><b>为什么单独建一个 AppService 而不是复用 {@code SwJobMatchAppService}</b>：
 * {@code ExtendController<T>} 要求注入的 {@code IBaseAppService<T>} 与 T 同型。
 * 复用会需要泛型强转，而基类的 {@code findPage} 路径有强转回实体的风险
 * （{@code ClassCastException}）。单独建一个同样只有十几行的只读服务，
 * 换来类型安全与「只读不写」的显式边界，更符合框架契约。</p>
 *
 * <p><b>写操作不开放</b>：本类不自建写方法；{@code ExtendController} 的
 * {@code add / update / delete} 路径在该页面不可达（前端为只读页，无对应按钮），
 * 且菜单权限只配了查询。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwStdJobRefAppService extends BaseAppServiceImpl<SwStdJobRef> {

    /** 默认每页条数（设计 §5.2.7「同前」，即 §5.2.2 的 20）。 */
    static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页条数上限（设计 §5.2.7「同前」，即 §5.2.2 的 100）。 */
    static final int MAX_PAGE_SIZE = 100;

    /** 标准作业条目服务（只读）。 */
    @Autowired
    private ISwStdJobRefService swStdJobRefService;

    /**
     * 返回基类所需的 Service。
     *
     * @return 标准作业条目 Service
     */
    @Override
    protected ISwStdJobRefService getBaseService() {
        return swStdJobRefService;
    }

    /**
     * 标准作业条目查询区无下拉字段（设计 §6.2 场景 4：全部为单行文本，无字典数据源），
     * 故返回空列表。
     *
     * <p><b>为什么仍实现</b>：{@code ExtendController#index} 会调用 {@code getDics}，
     * 不覆盖则走父类默认实现。显式返回空列表是为了把「本页无下拉」这一设计事实
     * 写在代码里，避免后续被误认为遗漏。</p>
     *
     * @param method 调用来源方法名，由框架传入
     * @param model  当前模型，可为 {@code null}
     * @return 空列表（本页无字典数据源）
     */
    @Override
    public List<BwDicItems> getDics(String method, SwStdJobRef model) {
        return new ArrayList<BwDicItems>();
    }

    /**
     * 标准作业条目分页查询（设计 §5.2.7，供 Controller 覆盖 {@code load} 使用）。
     *
     * <p><b>入参语义</b>：{@code jobCode} 精确、{@code jobName} 模糊、{@code quotaCode} 精确、
     * {@code voltageLevel} / {@code deviceType} 精确（均为宽松文本，非字典，
     * 因取值域不固定）。</p>
     *
     * <p><b>关键边界</b>：{@code pageNo} 小于 1 按 1 处理；{@code pageSize} 超过
     * {@link #MAX_PAGE_SIZE} 夹到上限，避免一次拉全表。</p>
     *
     * @param query 查询条件 + 分页参数，可为 {@code null}
     * @return 分页结果，{@code items} 为视图对象列表，{@code count} 为总数
     */
    public PageResp<StdJobVO> loadStdJobs(SwStdJobRef query) {
        SwStdJobRef condition = query == null ? new SwStdJobRef() : query;
        applyPaging(condition);

        int count = swStdJobRefService.queryCount(condition);
        List<SwStdJobRef> rows = swStdJobRefService.queryPage(condition);

        List<StdJobVO> items = new ArrayList<StdJobVO>();
        if (rows != null) {
            for (SwStdJobRef row : rows) {
                items.add(toStdJobVO(row));
            }
        }
        PageResp<StdJobVO> page = new PageResp<StdJobVO>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 统一夹逼分页参数并折算 {@code beginNum}。
     *
     * @param condition 承载分页参数的模型，非空
     */
    private void applyPaging(com.bw.core.model.BaseModel condition) {
        int pageNo = condition.getBeginNum() == null ? 1 : condition.getBeginNum().intValue();
        if (pageNo < 1) {
            pageNo = 1;
        }
        int pageSize = condition.getPageSize() == null
                ? DEFAULT_PAGE_SIZE : condition.getPageSize().intValue();
        if (pageSize < 1) {
            pageSize = DEFAULT_PAGE_SIZE;
        }
        if (pageSize > MAX_PAGE_SIZE) {
            pageSize = MAX_PAGE_SIZE;
        }
        condition.setBeginNum(Integer.valueOf((pageNo - 1) * pageSize));
        condition.setPageSize(Integer.valueOf(pageSize));
    }

    /**
     * 标准作业条目实体转视图对象，隐藏同步元数据与审计字段（设计 §6.2 明列「不展示」）。
     *
     * @param entity 标准作业条目实体，非空
     * @return 视图对象
     */
    private StdJobVO toStdJobVO(SwStdJobRef entity) {
        StdJobVO vo = new StdJobVO();
        vo.setId(entity.getId());
        vo.setJobCode(entity.getJobCode());
        vo.setJobName(entity.getJobName());
        vo.setQuotaCode(entity.getQuotaCode());
        vo.setVoltageLevel(entity.getVoltageLevel());
        vo.setDeviceType(entity.getDeviceType());
        vo.setJobUnit(entity.getJobUnit());
        vo.setLaborQuota(entity.getLaborQuota());
        vo.setMaterialQuota(entity.getMaterialQuota());
        vo.setMachineQuota(entity.getMachineQuota());
        vo.setTotalQuota(entity.getTotalQuota());
        return vo;
    }
}
