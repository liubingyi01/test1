package com.bw.test.compare.controller;

import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.core.controller.ExtendController;
import com.bw.core.dto.IdsReq;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.compare.txn.SwCompareSummaryAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 成本对比汇总 REST 接口层（设计 05 §5.1 接口 4/5 / §7.1 {@code SwCompareSummaryController}）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load} 接口形态，
 * 并按设计 §5.2.4 把 {@code load} 覆盖为返回 {@code CostSummaryVO} 投影。
 * 字典由 {@link SwCompareSummaryAppService#getDics} 提供，故 {@code index}
 * 直接复用父类实现，本页只会拿到 {@code summaryType} 一组选项
 * （设计 §5.2.5 / §6.3 数据源绑定契约）。</p>
 *
 * <p><b>只读边界（LARI-10 R1-2 写端点治理）</b>：本模块的汇总行只由 {@code /compare/run.do}
 * 重算产出（设计 §3.3 ①「按工程先删后插」是唯一的写入口）。父类 {@code ExtendController}
 * 会带出 {@code add/save/delete/deleteBatch/edit/update} 六个写端点，其单行增删改语义与
 * 整批重建冲突，会造出跨批次的混合数据——此前「写操作由 AppService 层拦截」的说法<b>不成立</b>
 * （{@code SwCompareSummaryAppService} 并无写拦截，仅继承通用实现），现按
 * {@code SwMaterialPriceRefController} 的既有正例，由<b>本类覆写全部 6 个继承写方法并统一拒绝</b>，
 * 把禁令落在真正生效的接口边界上。覆写路径统一落 {@code /compare/summary/*.do} 段，
 * 与 {@link SwCompareDetailController} 的 {@code /compare/detail/*.do} 互不重叠，
 * 消除两 Controller 共用裸前缀 {@code /compare} 时继承端点同 path + 同 POST 双注册
 * （Spring 启动期 ambiguous mapping）的风险；前端既有调用路径不受影响。</p>
 *
 * <p><b>权限</b>：菜单权限由 {@code sw_costs} 承载（设计 §6.4）；
 * 按钮权限需求未要求，故本类<b>不加</b>按钮级权限注解。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/compare")
public class SwCompareSummaryController extends ExtendController<SwCompareSummary> {

    /** 成本汇总应用服务（只读查询 + 字典装配）。 */
    @Autowired
    private SwCompareSummaryAppService swCompareSummaryAppService;

    /** 排序参数净化器，补齐被覆盖掉的框架 {@code checkOrderBySelf} 白名单校验。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

    /**
     * 返回框架通用接口所需的 AppService。
     *
     * @return 成本汇总应用服务
     */
    @Override
    protected IBaseAppService<SwCompareSummary> getBaseAppService() {
        return swCompareSummaryAppService;
    }

    /**
     * 只读拒绝：成本汇总不支持单行新增（LARI-10 R1-2 写端点治理）。
     *
     * <p>汇总行只由 {@code /compare/run.do} 按工程先删后插重算产出（设计 §3.3 ①），
     * 单行写入会造出跨批次的混合数据。覆写同时把路径钉在 {@code /compare/summary/add.do}，
     * 与明细 Controller 的 {@code /compare/detail/*} 段不重叠，消除双注册。</p>
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/summary/add.do")
    public BwResult add(@RequestBody SwCompareSummary request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：成本汇总不支持单行保存（LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/summary/save.do")
    public BwResult save(@RequestBody SwCompareSummary mainModel) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：成本汇总不支持单行删除（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/summary/delete.do")
    public BwResult delete(@RequestBody SwCompareSummary request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：成本汇总不支持批量删除（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/summary/deleteBatch.do")
    public BwResult deleteBatch(@RequestBody IdsReq request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：成本汇总不支持编辑初始化（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/summary/edit.do")
    public BwResult edit(@RequestBody SwCompareSummary request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：成本汇总不支持单行更新（LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/summary/update.do")
    public BwResult update(@RequestBody SwCompareSummary mainModel) {
        return readOnlyRejected();
    }

    /**
     * 构造「只读拒绝」统一失败态：汇总由重算整体产出，不提供单行写入口。
     *
     * @return 统一失败态
     */
    private BwResult readOnlyRejected() {
        return BwResult.fail("成本汇总仅由 /compare/run.do 重算写入，不支持单行新增/修改/删除");
    }

    /**
     * 成本汇总分页查询（设计 §5.2.4 接口 4，覆盖框架 {@code ExtendController#load}）。
     *
     * <p><b>作用</b>：把框架直出实体的行为改为返回 §5.2.4 约定的视图对象投影——
     * 只上送 {@code summaryType / objectKey / objectName / engineerTotal /
     * standardTotal / costDiff / diffPct / itemCount / dataIssue}，
     * <b>不再上送</b> {@code id / projectId} 与审计字段（设计 §6.2）。</p>
     *
     * <p><b>入参契约</b>：{@code projectId} / {@code summaryType} 精确，
     * {@code projectName} 通过 join {@code t_sw_project} 模糊匹配；
     * 分页默认 1/20、上限 100。</p>
     *
     * <p><b>🔴 排序参数边界（覆盖框架方法必须显式补齐的契约）</b>：Mapper 的排序段是
     * {@code ORDER BY ${sortName} ${sortOrder}}，{@code ${}} 为原样拼接。框架原本在
     * {@code load()} 取数前经 {@code checkOrderBySelf} 做白名单校验，覆盖后该链路不再执行，
     * 故此处<b>必须</b>先经 {@link SortParamSanitizer#sanitize} 净化，非法排序参数一律返回
     * 失败态，<b>绝不透传到 Mapper</b>。</p>
     *
     * @param request 查询条件 + 分页参数 + 排序参数，可为 {@code null}
     * @return {@code BwResult<PageResp<CostSummaryVO>>}，失败时返回失败态
     */
    @Override
    @PostMapping("/summary/load.do")
    @OperateLog(type = "query", code = "swCompareSummaryLoad", name = "成本汇总查询",
            desc = "分页查询四类成本对比汇总", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult load(@RequestBody SwCompareSummary request) {
        try {
            // 先净化排序参数，再取数：补齐被覆盖掉的框架白名单校验，堵住 ORDER BY 注入面
            sortParamSanitizer.sanitize(request, SwCompareSummary.class);
            return BwResult.success(swCompareSummaryAppService.loadSummaries(request));
        } catch (RuntimeException e) {
            // 查询失败不下抛，转统一失败态，避免前端拿到 500
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 成本汇总初始化（下拉选项，设计 §5.2.5 接口 5，复用 {@code ExtendController#index}）。
     *
     * <p><b>返回</b>：{@code BwResult<Map<String,Object>>}，{@code dicItems} 含
     * {@code summaryType}（{@code SW_COST_SUMMARY_TYPE}）一组选项。</p>
     *
     * <p><b>为什么可以直接复用父类</b>：父类经 {@code getBaseAppService().getDics(...)}
     * 取字典，而本条链路上的 AppService 已换成本类的
     * {@link SwCompareSummaryAppService}（泛型即 {@link SwCompareSummary}），
     * 它只返回 {@code summaryType} 一项——不会像复用明细 AppService 那样
     * 把明细的两个字典混进来。</p>
     *
     * @param request 当前模型，可为 {@code null}
     * @return 统一结果包装
     */
    @Override
    @PostMapping("/summary/index.do")
    public BwResult index(@RequestBody(required = false) SwCompareSummary request) {
        return super.index(request);
    }
}
