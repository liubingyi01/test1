package com.bw.test.material.controller;

import com.bw.biz.material.model.SwMaterialItem;
import com.bw.core.controller.ExtendController;
import com.bw.core.dto.IdsReq;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.material.dto.MaterialCandidateVO;
import com.bw.test.material.dto.MaterialRunResp;
import com.bw.test.material.dto.MaterialSummaryVO;
import com.bw.test.material.dto.MaterialUnmatchedVO;
import com.bw.test.material.txn.SwMaterialAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 装置性材料明细 REST 接口层（设计 04 §5.1 接口 1~6 / §7.1 {@code SwMaterialItemController}）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load} 接口形态
 * （路径、入参、鉴权、日志注解），并按设计 §5.2.2 的逐接口契约把 {@code load} 覆盖为
 * 返回视图对象投影；另补充 {@code run} / {@code unmatched} / {@code summary} /
 * {@code candidates} 四个自定义接口。</p>
 *
 * <p><b>为什么覆盖 {@code load} 而不是改 {@code findPage}</b>：父类
 * {@code BaseAppServiceImpl#findPage} 的返回类型 {@code ResponseModel<T>} 中 T 为实体，
 * 在该签名下拿不到 VO；而 {@code ExtendController#load} 是 {@code public} 非 {@code final}，
 * 覆盖它既不用改框架、也不用改前端。此做法与切片 S1 / S2 的同类 Controller 保持一致。</p>
 *
 * <p><b>权限</b>：菜单权限由 {@code sw_material} 承载（设计 §6.4）；按钮权限需求未要求，
 * 故本类<b>不加</b>按钮级权限注解。</p>
 *
 * <p><b>写端点治理（LARI-10 R1-2）</b>：框架基类 {@code ExtendController} 公开继承
 * {@code add / save / delete / deleteBatch / edit / update} 六个写端点。材料明细唯一的写入口是
 * {@code /material/run.do} 的按工程识别＋匹配重算（先删后插，同一事务），单行增删改会绕过
 * 批次重建与价格库快照口径，故本类把 6 个继承写方法<b>全部覆写为只读拒绝</b>，路径保持
 * {@code /material/{add|save|delete|deleteBatch|edit|update}.do}，与
 * {@link SwMaterialPriceRefController} 的 {@code /material/price/*.do} 段互不重叠。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/material")
public class SwMaterialItemController extends ExtendController<SwMaterialItem> {

    /** 材料匹配应用服务（事务层）。 */
    @Autowired
    private SwMaterialAppService swMaterialAppService;

    /** 排序参数净化器，补齐被覆盖掉的框架 {@code checkOrderBySelf} 白名单校验。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

    /**
     * 返回框架通用接口所需的 AppService。
     *
     * @return 材料匹配应用服务
     */
    @Override
    protected IBaseAppService<SwMaterialItem> getBaseAppService() {
        return swMaterialAppService;
    }

    /**
     * 只读拒绝：材料明细不支持单行新增（LARI-10 R1-2 写端点治理）。
     *
     * <p>明细行只由 {@code /material/run.do} 按工程识别＋匹配重算产出（先删后插同事务），
     * 单行写入会绕过价格库快照与批次口径；触发识别/匹配请走 {@code /material/run.do}。</p>
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/add.do")
    public BwResult add(@RequestBody SwMaterialItem request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：材料明细不支持单行保存（LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/save.do")
    public BwResult save(@RequestBody SwMaterialItem mainModel) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：材料明细不支持单行删除（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/delete.do")
    public BwResult delete(@RequestBody SwMaterialItem request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：材料明细不支持批量删除（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/deleteBatch.do")
    public BwResult deleteBatch(@RequestBody IdsReq request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：材料明细不支持编辑初始化（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/edit.do")
    public BwResult edit(@RequestBody SwMaterialItem request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：材料明细不支持单行更新（LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/update.do")
    public BwResult update(@RequestBody SwMaterialItem mainModel) {
        return readOnlyRejected();
    }

    /**
     * 构造「只读拒绝」统一失败态：材料明细由重算整体产出，不提供单行写入口。
     *
     * @return 统一失败态
     */
    private BwResult readOnlyRejected() {
        return BwResult.fail("材料明细仅由 /material/run.do 重算写入，不支持单行新增/修改/删除");
    }

    /**
     * 触发材料识别与匹配（设计 §5.2.1 接口 1）。
     *
     * <p><b>入参</b>：{@code projectId} 必填；{@code mode} 可选（ALL 默认 / IDENTIFY / MATCH）。</p>
     *
     * <p><b>返回</b>：{@code BwResult<MaterialRunResp>}，含识别 / 已匹配 / 未匹配 /
     * 二级降级行数与状态。<b>失败不抛 500</b>——价格库不可用时返回失败态并给出
     * 需求规定的文案（设计 §5.2.1 失败文案「设备材料价格库不可用，材料匹配未执行」），
     * 事务已回滚，不落部分结果。</p>
     *
     * <p><b>幂等</b>：重复调用同一工程结果一致（先删后插 + 同一事务）。</p>
     *
     * @param projectId 工程 ID，必填
     * @param mode      执行模式，可为 {@code null}
     * @return 统一结果包装
     */
    @PostMapping("/run.do")
    @OperateLog(type = "update", code = "swMaterialRun", name = "材料识别与匹配",
            desc = "触发装置性材料识别与价格库匹配", riskLevel = RiskLevel.MID,
            eventType = EventType.SERVICE)
    public BwResult<MaterialRunResp> run(@RequestParam("projectId") String projectId,
                                         @RequestParam(value = "mode", required = false) String mode) {
        try {
            return BwResult.success(swMaterialAppService.run(projectId, mode));
        } catch (IllegalArgumentException | IllegalStateException e) {
            // 参数错误与业务失败统一转失败态：失败原因多为需求规定文案，直接透出
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 材料明细分页查询（设计 §5.2.2，覆盖框架 {@code ExtendController#load}）。
     *
     * <p><b>作用</b>：把框架直出实体的行为改为返回 §5.2.2 约定的视图对象投影——
     * 只上送设计 §6.2 允许的字段，<b>不再上送</b> {@code projectId} / {@code sourceRowNo} /
     * {@code priceRefId} / {@code stdUnit} / {@code priceDiffPct} / {@code matchLevel}
     * 与审计字段。</p>
     *
     * <p><b>入参契约不变</b>：沿用 {@code @RequestBody SwMaterialItem}，
     * {@code projectId} / {@code matchStatus} / {@code sourceTable} 精确，
     * {@code materialName} / {@code matchedName} 模糊，分页语义与覆盖前一致。</p>
     *
     * <p><b>🔴 排序参数边界（覆盖框架方法必须显式补齐的契约）</b>：Mapper 的排序段是
     * {@code ORDER BY ${sortName} ${sortOrder}}，{@code ${}} 为原样拼接。框架原本在
     * {@code load()} 取数前经 {@code checkOrderBySelf} 做白名单校验，覆盖后该链路不再执行，
     * 故此处<b>必须</b>先经 {@link SortParamSanitizer#sanitize} 净化，非法排序参数一律返回
     * 失败态，<b>绝不透传到 Mapper</b>。</p>
     *
     * @param request 查询条件 + 分页参数 + 排序参数，可为 {@code null}
     * @return {@code BwResult<PageResp<MaterialItemVO>>}，失败时返回失败态
     */
    @Override
    @PostMapping("/item/load.do")
    @OperateLog(type = "query", code = "swMaterialItemLoad", name = "材料明细查询",
            desc = "分页查询装置性材料明细与匹配结果", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult load(@RequestBody SwMaterialItem request) {
        try {
            // 先净化排序参数，再取数：补齐被覆盖掉的框架白名单校验，堵住 ORDER BY 注入面
            sortParamSanitizer.sanitize(request, SwMaterialItem.class);
            return BwResult.success(swMaterialAppService.loadItems(request));
        } catch (RuntimeException e) {
            // 查询失败不下抛，转统一失败态，避免前端拿到 500
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 材料明细初始化（下拉选项，设计 §5.2.3 接口 3，复用 {@code ExtendController#index}）。
     *
     * <p><b>返回</b>：{@code BwResult<Map<String,Object>>}，{@code dicItems} 含
     * {@code matchStatus}（{@code SW_MATERIAL_MATCH_STATUS}）与
     * {@code sourceTable}（{@code SW_QUOTA_SOURCE}）两组选项。</p>
     *
     * @param request 当前模型，可为 {@code null}
     * @return 统一结果包装
     */
    @Override
    @PostMapping("/item/index.do")
    public BwResult index(@RequestBody(required = false) SwMaterialItem request) {
        return super.index(request);
    }

    /**
     * 未匹配材料清单（设计 §5.2.4 接口 4 / BR-008）。
     *
     * <p><b>作用</b>：返回该工程 {@code match_status = UNMATCHED} 的行，供明细页
     * 「未匹配材料清单」弹窗展示。清单是 BR-008「未匹配留痕、不估价」的承载点。</p>
     *
     * <p><b>返回</b>：{@code BwResult<List<MaterialUnmatchedVO>>}，无数据时为空列表（非 null）。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 统一结果包装
     */
    @PostMapping("/item/unmatched.do")
    public BwResult<List<MaterialUnmatchedVO>> unmatched(@RequestParam("projectId") String projectId) {
        try {
            return BwResult.success(swMaterialAppService.unmatched(projectId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 材料匹配汇总（设计 §5.2.5 接口 5）。
     *
     * <p><b>口径</b>：{@code totalRows} = 已匹配 + 未匹配；{@code excludedRows} 需由
     * {@code /material/run.do} 的回执提供（被排除行不落库），本接口固定返回 0。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 统一结果包装
     */
    @PostMapping("/summary.do")
    public BwResult<MaterialSummaryVO> summary(@RequestParam("projectId") String projectId) {
        try {
            return BwResult.success(swMaterialAppService.summary(projectId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 材料候选查看（设计 §5.2.6 接口 6）。
     *
     * <p><b>作用</b>：按材料明细行回查同匹配口径下的全部价格库候选，并标记最终选中项，
     * 供「材料候选弹窗」展示（UC-002 扩展流程「存在多条候选」的人工复核入口）。</p>
     *
     * @param itemId 材料明细行 ID，必填
     * @return {@code BwResult<List<MaterialCandidateVO>>}，无候选时为空列表（非 null）
     */
    @PostMapping("/item/candidates.do")
    public BwResult<List<MaterialCandidateVO>> candidates(@RequestParam("itemId") String itemId) {
        try {
            return BwResult.success(swMaterialAppService.candidates(itemId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }
}
