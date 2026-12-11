package com.bw.test.compare.txn;

import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.biz.compare.service.ISwCompareSummaryService;
import com.bw.core.dto.BwDicItems;
import com.bw.core.dto.PageResp;
import com.bw.core.template.service.BaseTemplateRule;
import com.bw.core.template.service.SourceTemplateAbstractService.SourceTypeEnum;
import com.bw.core.template.service.SourceTemplateProvider;
import com.bw.core.txn.BaseAppServiceImpl;
import com.bw.test.compare.dto.CostSummaryVO;
import com.bw.test.submission.support.PageParamSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 成本对比汇总应用服务，承担汇总维度的「只读查询 + 字典装配」
 * （设计 05 §5.1 接口 4/5 / §5.2.4 / §5.2.5 / §7.1 Controller 复用基础）。
 *
 * <p><b>为什么本类独立于 {@code SwCompareAppService}</b>：
 * 框架 {@code ExtendController<T>} 的泛型要求 {@code IBaseAppService<T>}，
 * 而 {@code SwCompareAppService} 的 T 是 {@link com.bw.biz.compare.model.SwCompareDetail}。
 * 若让汇总 Controller 强行复用明细的 AppService，就必须做未检查转换，
 * 一旦有人打到父类暴露的 {@code add/save/delete/update/edit/deleteBatch}
 * 端点便会在运行期抛 {@code ClassCastException}。
 * 故本类以真正的 {@link SwCompareSummary} 为泛型载体，让类型边界在编译期闭合。
 * 该做法与切片 S4 的 {@code SwMaterialPriceRefAppService} 同一口径（同 repo 既有先例）。</p>
 *
 * <p><b>只读边界</b>：本模块的汇总行<b>只由 {@code /compare/run.do} 重算产出</b>，
 * 不接受经本类的逐行新增 / 修改 / 删除。设计 §3.3 ① 的「按工程先删后插」是唯一的写入口，
 * 这样可以保证同一工程的四类汇总永远来自同一次计算，不会出现跨批次的混合数据。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwCompareSummaryAppService extends BaseAppServiceImpl<SwCompareSummary> {

    /** 字典编码：成本汇总维度。 */
    static final String DICT_SUMMARY_TYPE = "SW_COST_SUMMARY_TYPE";

    /** 字典取值参数模板（与框架 paraService 的约定一致）。 */
    static final String DICTPARAM = "dictEng=%s";

    /** 数据字典 Bean 名（框架固定）。 */
    static final String PARA_SERVICE = "paraService";

    /** 默认每页条数（设计 §5.2.4 沿用 §5.2.2 口径）。 */
    static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页条数上限（设计 §5.2.2「默认 20，上限 100」）。 */
    static final int MAX_PAGE_SIZE = 100;

    /** 成本汇总服务。 */
    @Autowired
    private ISwCompareSummaryService swCompareSummaryService;

    /** 数据字典选项提供者（框架组件，按 {@code dictEng} 取码值）。 */
    @Autowired
    private SourceTemplateProvider sourceTemplateProvider;

    /**
     * 返回基类所需的成本汇总 Service。
     *
     * @return 成本汇总 Service
     */
    @Override
    protected ISwCompareSummaryService getBaseService() {
        return swCompareSummaryService;
    }

    /**
     * 成本汇总查询区的下拉数据源（设计 §5.2.5 / §6.3 数据源绑定契约）。
     *
     * <p><b>四处一致性</b>：{@code dicItems[].name = "summaryType"} 必须等于前端字段
     * {@code prop}、{@code selectUpdate[prop]} 的键；字典编码 {@code SW_COST_SUMMARY_TYPE}
     * <b>只出现在后端</b>，不写入前端字段配置。</p>
     *
     * <p><b>为什么不加 {@code if (METHOD_ADD/EDIT)} 判断</b>：本字段是<b>列表搜索项</b>
     * （设计 §6.2「搜索项（必填）」），按 skill {@code bw-dict-3-1-0}「条件判断规则」
     * 第 2 条，作为搜索条件时<b>不加载条件判断</b>。</p>
     *
     * @param method 调用来源方法名（add / edit / index / load），由框架传入
     * @param model  当前模型，可为 {@code null}
     * @return 字典项列表，仅含 {@code summaryType} 一项
     */
    @Override
    public List<BwDicItems> getDics(String method, SwCompareSummary model) {
        List<BaseTemplateRule> templateRules = new ArrayList<BaseTemplateRule>();
        templateRules.add(new BaseTemplateRule("summaryType",
                String.format(DICTPARAM, DICT_SUMMARY_TYPE), PARA_SERVICE, SourceTypeEnum.BEAN_SOURCE));
        return sourceTemplateProvider.getBwDicItemsList(templateRules.toArray(new BaseTemplateRule[]{}));
    }

    /**
     * 成本汇总分页查询（设计 §5.2.4，供 Controller 覆盖 {@code load} 使用）。
     *
     * <p><b>入参语义</b>：{@code projectId} / {@code summaryType} 精确，
     * {@code projectName} 通过 join {@code t_sw_project} 模糊匹配（本表不存工程名称）；
     * 分页由 {@code pageOffset}（1-based 页码）折算为行偏移 {@code beginNum} 后与 {@code pageSize} 一起生效。</p>
     *
     * <p><b>关键边界</b>（R1-1）：{@code pageOffset} 小于 1 由框架 setter 归一为第 1 页，
     * 行偏移按 {@code (页码 - 1) × pageSize} 折算，{@code beginNum} 仅作行偏移兜底；
     * {@code pageSize} 超过 {@link #MAX_PAGE_SIZE} 时夹到上限（设计 §5.2.2 上限 100）。</p>
     *
     * @param query 查询条件 + 分页参数，可为 {@code null}
     * @return 分页结果，{@code items} 为视图对象列表，{@code count} 为总数
     */
    public PageResp<CostSummaryVO> loadSummaries(SwCompareSummary query) {
        SwCompareSummary condition = query == null ? new SwCompareSummary() : query;
        applyPaging(condition);

        int count = swCompareSummaryService.queryCount(condition);
        List<SwCompareSummary> rows = swCompareSummaryService.queryPage(condition);

        List<CostSummaryVO> items = new ArrayList<CostSummaryVO>();
        if (rows != null) {
            for (SwCompareSummary row : rows) {
                items.add(toSummaryVO(row));
            }
        }
        PageResp<CostSummaryVO> page = new PageResp<CostSummaryVO>();
        page.setItems(items);
        page.setCount(count);
        return page;
    }

    /**
     * 成本汇总实体转列表视图对象，隐藏内部列（设计 §6.2「明确不进入前端的字段」）。
     *
     * @param entity 汇总实体，非空
     * @return 列表行视图对象
     */
    private CostSummaryVO toSummaryVO(SwCompareSummary entity) {
        CostSummaryVO vo = new CostSummaryVO();
        vo.setSummaryType(entity.getSummaryType());
        vo.setObjectKey(entity.getObjectKey());
        vo.setObjectName(entity.getObjectName());
        vo.setEngineerTotal(entity.getEngineerTotal());
        vo.setStandardTotal(entity.getStandardTotal());
        vo.setCostDiff(entity.getCostDiff());
        vo.setDiffPct(entity.getDiffPct());
        vo.setItemCount(entity.getItemCount());
        vo.setDataIssue(entity.getDataIssue());
        return vo;
    }

    /**
     * 统一夹逼分页参数并折算 SQL 行偏移。
     *
     * <p><b>口径（LARI-10 R1-1）</b>：{@code pageOffset}（1-based 页码，框架
     * {@code BaseModel} 与前端 BwTable 的既有键名）优先折算
     * {@code (页码 - 1) × pageSize}；{@code beginNum} 仅作行偏移兜底——它在
     * {@code BaseModel} 上是 {@code @JsonIgnore}，前端绑定不到，只可能是进程内调用方
     * 直传的行偏移。与 S6 {@code SwResultAppService#normalizeBeginNum} 口径一致。</p>
     *
     * @param condition 承载分页参数的模型，非空
     */
    private void applyPaging(SwCompareSummary condition) {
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
    }
}
