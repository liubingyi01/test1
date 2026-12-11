package com.bw.test.compare.controller;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.core.controller.ExtendController;
import com.bw.core.dto.IdsReq;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.compare.dto.CompareDetailVO;
import com.bw.test.compare.dto.CompareRunResp;
import com.bw.test.compare.dto.ThresholdVO;
import com.bw.test.compare.txn.SwCompareAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 作业对比明细 REST 接口层（设计 05 §5.1 接口 1/2/3/6/7/8 / §7.1 {@code SwCompareDetailController}）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load} 接口形态
 * （路径、入参、鉴权、日志注解），并按设计 §5.2.2 的逐接口契约把 {@code load} 覆盖为
 * 返回视图对象投影；另补充 {@code run}（触发对比）、{@code saveReason}（保存差异原因）、
 * {@code overThreshold}（超阈值清单）、{@code threshold}（阈值读取）四个自定义接口。</p>
 *
 * <p><b>为什么覆盖 {@code load} 而不是改 {@code findPage}</b>：父类
 * {@code BaseAppServiceImpl#findPage} 的返回类型 {@code ResponseModel<T>} 中 T 为实体，
 * 在该签名下拿不到 VO；而 {@code ExtendController#load} 是 {@code public} 非 {@code final}，
 * 覆盖它既不用改框架、也不用改前端。此做法与切片 S1~S4 的同类 Controller 保持一致。</p>
 *
 * <p><b>权限</b>：菜单权限由 {@code sw_compare} 承载（设计 §6.4）；
 * 按钮权限需求未要求（含 UC-004「保存差异原因」），故本类<b>不加</b>按钮级权限注解。
 * {@code reasonEditable} 的置灰由业务状态（{@code threshold_flag}）决定，<b>不是</b>权限控制。</p>
 *
 * <p><b>写端点治理（LARI-10 R1-2）</b>：框架基类 {@code ExtendController} 公开继承
 * {@code add / save / delete / deleteBatch / edit / update} 六个写端点（javap 实证
 * {@code bw-core-crud-3.3.0.jar}，均标注 {@code @RequestMapping(POST)}）。明细表唯一的写入口是
 * {@code /compare/run.do} 的按工程先删后插重算（设计 §3.3 ①），单行增删改会绕过批次重建语义、
 * 造出跨批次的混合数据，故本类把 6 个继承写方法<b>全部覆写为只读拒绝</b>，并把覆写路径落在
 * {@code /compare/detail/*.do} 段下——与 {@link SwCompareSummaryController} 的
 * {@code /compare/summary/*.do} 互不重叠，消除两 Controller 共用裸前缀 {@code /compare} 时
 * 继承端点同 path + 同 POST 双注册（Spring 启动期 ambiguous mapping）的风险。
 * 前端既有调用路径（{@code /compare/detail/*.do}）不受影响。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/compare")
public class SwCompareDetailController extends ExtendController<SwCompareDetail> {

    /** 对比分析应用服务（事务层）。 */
    @Autowired
    private SwCompareAppService swCompareAppService;

    /** 排序参数净化器，补齐被覆盖掉的框架 {@code checkOrderBySelf} 白名单校验。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

    /**
     * 返回框架通用接口所需的 AppService。
     *
     * @return 对比分析应用服务
     */
    @Override
    protected IBaseAppService<SwCompareDetail> getBaseAppService() {
        return swCompareAppService;
    }

    /**
     * 只读拒绝：对比明细不支持单行新增（LARI-10 R1-2 写端点治理）。
     *
     * <p>明细行只由 {@code /compare/run.do} 按工程先删后插重算产出（设计 §3.3 ①），
     * 单行写入会绕过批次重建语义。覆写同时把路径钉在 {@code /compare/detail/add.do}，
     * 与汇总 Controller 的 {@code /compare/summary/*} 段不重叠，消除双注册。</p>
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/detail/add.do")
    public BwResult add(@RequestBody SwCompareDetail request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：对比明细不支持单行保存（LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/detail/save.do")
    public BwResult save(@RequestBody SwCompareDetail mainModel) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：对比明细不支持单行删除（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/detail/delete.do")
    public BwResult delete(@RequestBody SwCompareDetail request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：对比明细不支持批量删除（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/detail/deleteBatch.do")
    public BwResult deleteBatch(@RequestBody IdsReq request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：对比明细不支持编辑初始化（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/detail/edit.do")
    public BwResult edit(@RequestBody SwCompareDetail request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：对比明细不支持单行更新；差异原因维护请走 {@code /detail/saveReason.do}
     * （LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/detail/update.do")
    public BwResult update(@RequestBody SwCompareDetail mainModel) {
        return readOnlyRejected();
    }

    /**
     * 构造「只读拒绝」统一失败态：明细由重算整体产出，不提供单行写入口。
     *
     * @return 统一失败态
     */
    private BwResult readOnlyRejected() {
        return BwResult.fail("对比明细仅由 /compare/run.do 重算写入，不支持单行新增/修改/删除");
    }

    /**
     * 触发对比分析与阈值标记（设计 §5.2.1 接口 1 / UC-001、UC-002、UC-003）。
     *
     * <p><b>入参</b>：{@code projectId} 必填；{@code threshold} 可选（百分数，
     * 不传则读配置，默认 10%）。</p>
     *
     * <p><b>返回</b>：{@code BwResult<CompareRunResp>}，含明细 / 超阈值 / 数据不足 /
     * 四类汇总行数与阈值快照。<b>失败不抛 500</b>——参数错误与业务异常统一转失败态。</p>
     *
     * <p><b>无已匹配作业</b>：返回成功态但 {@code status=EMPTY} 且
     * {@code message} 为需求规定文案（设计 §5.2.1 注：本接口不改工程状态）。</p>
     *
     * <p><b>幂等</b>：重复调用同一工程结果一致（先删后插 + 同一事务）。</p>
     *
     * @param projectId 工程 ID，必填
     * @param threshold 覆盖阈值（百分数），可为 {@code null}
     * @return 统一结果包装
     */
    @PostMapping("/run.do")
    @OperateLog(type = "update", code = "swCompareRun", name = "触发作业对比分析",
            desc = "按工程重算作业与定额的四维度差异并标记超阈值", riskLevel = RiskLevel.MID,
            eventType = EventType.SERVICE)
    public BwResult<CompareRunResp> run(@RequestParam("projectId") String projectId,
                                        @RequestParam(value = "threshold", required = false) BigDecimal threshold) {
        try {
            return BwResult.success(swCompareAppService.run(projectId, threshold));
        } catch (IllegalArgumentException e) {
            // 参数错误（工程ID为空 / 工程不存在）转失败态，文案原样透出便于用户定位
            return BwResult.fail(e.getMessage());
        } catch (RuntimeException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 对比明细分页查询（设计 §5.2.2 接口 2，覆盖框架 {@code ExtendController#load}）。
     *
     * <p><b>作用</b>：把框架直出实体的行为改为返回 §5.2.2 约定的视图对象投影——
     * 只上送 {@code id / jobName / deviceUnit / quotaCode / 四维作业侧 / 四维定额侧 /
     * 四维差异 / thresholdFlag / hitDimensions / diffReason / reasonEditable /
     * reasonOnlyArchive / reasonEditor / reasonEditTime / dataIssue / version}，
     * <b>不再上送</b> {@code projectId / jobMatchId / thresholdValue} 与审计字段
     * （设计 §6.2「明确不进入前端的字段」）。</p>
     *
     * <p><b>入参契约不变</b>：沿用 {@code @RequestBody SwCompareDetail}；
     * {@code projectId} / {@code thresholdFlag} / {@code quotaCode} 精确，
     * {@code jobName} 模糊，{@code hitDimension} 按「、」多值包含匹配。</p>
     *
     * <p><b>🔴 排序参数边界（覆盖框架方法必须显式补齐的契约）</b>：Mapper 的排序段是
     * {@code ORDER BY ${sortName} ${sortOrder}}，{@code ${}} 为原样拼接。框架原本在
     * {@code load()} 取数前经 {@code checkOrderBySelf} 做白名单校验，覆盖后该链路不再执行，
     * 故此处<b>必须</b>先经 {@link SortParamSanitizer#sanitize} 净化，非法排序参数一律返回
     * 失败态，<b>绝不透传到 Mapper</b>。</p>
     *
     * @param request 查询条件 + 分页参数 + 排序参数，可为 {@code null}
     * @return {@code BwResult<PageResp<CompareDetailVO>>}，失败时返回失败态
     */
    @Override
    @PostMapping("/detail/load.do")
    @OperateLog(type = "query", code = "swCompareDetailLoad", name = "对比明细查询",
            desc = "分页查询作业对比明细与差异标记", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult load(@RequestBody SwCompareDetail request) {
        try {
            // 先净化排序参数，再取数：补齐被覆盖掉的框架白名单校验，堵住 ORDER BY 注入面
            sortParamSanitizer.sanitize(request, SwCompareDetail.class);
            return BwResult.success(swCompareAppService.loadDetails(request));
        } catch (RuntimeException e) {
            // 查询失败不下抛，转统一失败态，避免前端拿到 500
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 对比明细初始化（下拉选项，设计 §5.2.3 接口 3，复用 {@code ExtendController#index}）。
     *
     * <p><b>返回</b>：{@code BwResult<Map<String,Object>>}，{@code dicItems} 含
     * {@code thresholdFlag}（{@code SW_DIFF_FLAG}）与
     * {@code hitDimension}（{@code SW_DIFF_DIMENSION}，多选）两组选项。</p>
     *
     * @param request 当前模型，可为 {@code null}
     * @return 统一结果包装
     */
    @Override
    @PostMapping("/detail/index.do")
    public BwResult index(@RequestBody(required = false) SwCompareDetail request) {
        return super.index(request);
    }

    /**
     * 保存差异原因（设计 §5.2.6 接口 6 / UC-004）。
     *
     * <p><b>入参复用 {@code SwCompareDetail} 模型</b>（设计 §5.3 明确要求）：
     * 只需 {@code id} / {@code diffReason} / {@code version} 三个属性。</p>
     *
     * <p><b>业务失败的错误码传递</b>：{@code SwCompareAppService.saveReason} 抛
     * {@link IllegalStateException}，消息形如 {@code 错误码|文案}；
     * 本方法拆出错误码写入 {@code BwResult.code}，文案写入 {@code BwResult.msg}——
     * 前端据此区分「行不存在」「非超阈值」「超长」「纯空白」「版本冲突」五种情形，
     * 而不是靠匹配提示文本。</p>
     *
     * @param request 含 {@code id} / {@code diffReason} / {@code version} 的模型，必填
     * @return {@code BwResult<CompareDetailVO>}（最新行数据，含新 {@code version}）
     */
    @PostMapping("/detail/saveReason.do")
    @OperateLog(type = "update", code = "swCompareDetailSaveReason", name = "保存差异原因",
            desc = "维护作业对比明细的差异原因（乐观锁）", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult<CompareDetailVO> saveReason(@RequestBody SwCompareDetail request) {
        if (request == null) {
            return BwResult.fail("请求参数不能为空");
        }
        try {
            return BwResult.success(swCompareAppService.saveReason(
                    request.getId(), request.getDiffReason(), request.getVersion()));
        } catch (IllegalStateException e) {
            return splitFail(e.getMessage());
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 阈值配置读取（设计 §5.2.7 接口 7 / UC-002）。
     *
     * <p><b>入参</b>：无。</p>
     *
     * <p><b>返回</b>：{@code BwResult<ThresholdVO>}，含 {@code threshold} /
     * {@code fallback} / {@code message}。配置非法时 {@code fallback=true} 且
     * {@code message} 为需求规定文案，供页面顶部提示条直接展示。</p>
     *
     * @return 统一结果包装
     */
    @PostMapping("/threshold.do")
    public BwResult<ThresholdVO> threshold() {
        try {
            return BwResult.success(swCompareAppService.threshold());
        } catch (RuntimeException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 超阈值明细清单（设计 §5.2.8 接口 8 / UC-002）。
     *
     * <p><b>返回</b>：{@code BwResult<List<CompareDetailVO>>}，仅
     * {@code thresholdFlag=OVER_THRESHOLD} 的行；无任何超阈值记录时返回
     * <b>空列表</b>（非 {@code null}），由前端显示空态「本工程无超阈值差异」。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 统一结果包装
     */
    @PostMapping("/detail/overThreshold.do")
    public BwResult<List<CompareDetailVO>> overThreshold(@RequestParam("projectId") String projectId) {
        try {
            return BwResult.success(swCompareAppService.overThreshold(projectId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 把 {@code 错误码|文案} 形式的业务异常拆成 {@code BwResult} 的 code 与 msg。
     *
     * <p><b>为什么不在 Controller 里判 {@code instanceof} 区分五种异常</b>：
     * AppService 用一个异常携带「码 + 文案」更简单，且新增校验项时
     * Controller 不必同步改分支；拆分逻辑集中在本方法，便于统一处理无码情形。</p>
     *
     * @param message 异常消息，格式为 {@code 错误码|文案} 或纯文案
     * @return 失败态结果
     */
    private BwResult<CompareDetailVO> splitFail(String message) {
        if (message == null) {
            return BwResult.fail();
        }
        int separator = message.indexOf('|');
        if (separator <= 0) {
            return BwResult.fail(message);
        }
        String code = message.substring(0, separator);
        String text = message.substring(separator + 1);
        BwResult<CompareDetailVO> result = BwResult.fail(text);
        result.setCode(code);
        return result;
    }
}
