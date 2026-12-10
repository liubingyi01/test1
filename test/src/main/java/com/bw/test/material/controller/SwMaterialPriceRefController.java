package com.bw.test.material.controller;

import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.biz.material.service.ISwMaterialPriceRefService;
import com.bw.core.controller.ExtendController;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.material.txn.SwMaterialAppService;
import com.bw.test.material.txn.SwMaterialPriceRefAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 设备材料价格库 REST 接口层（设计 04 §5.1 接口 7 / §7.1 {@code SwMaterialPriceRefController}）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load} 接口形态，
 * 提供价格库的<b>只读</b>查询页（设计 §6.1 场景 3「价格库查询页（只读）」）。
 * 本类不提供新增 / 编辑 / 删除端点——BR-009 明确本系统不向两库写入。</p>
 *
 * <p><b>为什么覆盖 {@code load}</b>：与 {@code SwMaterialItemController} 同理——
 * 框架直出实体，而设计 §6.2 要求 {@code materialCode} / {@code sourceLib} / {@code syncTime} /
 * {@code priceType} 不上送前端；覆盖 {@code load} 是既能投影又不动框架的路径。</p>
 *
 * <p><b>权限</b>：菜单权限由 {@code sw_price} 承载（设计 §6.4）；按钮权限未要求，不加注解。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/material/price")
public class SwMaterialPriceRefController extends ExtendController<SwMaterialPriceRef> {

    /** 价格库业务服务（只读）。 */
    @Autowired
    private ISwMaterialPriceRefService swMaterialPriceRefService;

    /** 价格库只读应用服务（框架装配层，写操作全部拒绝）。 */
    @Autowired
    private SwMaterialPriceRefAppService swMaterialPriceRefAppService;

    /** 材料匹配应用服务，承载价格库的分页投影逻辑。 */
    @Autowired
    private SwMaterialAppService swMaterialAppService;

    /** 排序参数净化器，补齐被覆盖掉的框架 {@code checkOrderBySelf} 白名单校验。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

    /**
     * 返回框架通用接口所需的 AppService。
     *
     * <p><b>设计取舍（🔴 必读）</b>：价格库在本模块内是<b>只读</b>资源（BR-009 本系统不向两库写入），
     * 没有也不应该有事务层。但框架 {@link ExtendController} 通过 {@code getBaseAppService()}
     * 装配 {@code add / edit / save / delete / update} 这些端点，若不给实例会让框架装配失败。</p>
     *
     * <p>因此本类返回 {@link SwMaterialPriceRefAppService}——一个<b>写操作全部抛异常</b>的
     * 只读实现，让「不写库」成为可执行约束；同时下方逐个覆盖
     * {@code add / save / delete / deleteBatch / edit / update} 为友好失败态，
     * 避免调用方拿到 500。读路径（{@code index / load}）均已自行实现投影。</p>
     *
     * @return 价格库只读应用服务
     */
    @Override
    protected IBaseAppService<SwMaterialPriceRef> getBaseAppService() {
        return swMaterialPriceRefAppService;
    }

    /**
     * 只读拒绝：价格库不支持新增（BR-009）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/add.do")
    public BwResult add(@RequestBody SwMaterialPriceRef request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：价格库不支持保存（BR-009）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/save.do")
    public BwResult save(@RequestBody SwMaterialPriceRef mainModel) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：价格库不支持删除（BR-009）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/delete.do")
    public BwResult delete(@RequestBody SwMaterialPriceRef request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：价格库不支持批量删除（BR-009）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/deleteBatch.do")
    public BwResult deleteBatch(@RequestBody com.bw.core.dto.IdsReq request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：价格库不支持编辑初始化（BR-009）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/edit.do")
    public BwResult edit(@RequestBody SwMaterialPriceRef request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：价格库不支持更新（BR-009）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/update.do")
    public BwResult update(@RequestBody SwMaterialPriceRef mainModel) {
        return readOnlyRejected();
    }

    /**
     * 构造「只读拒绝」统一失败态，文案为需求 BR-009 的口径。
     *
     * @return 统一失败态
     */
    private BwResult readOnlyRejected() {
        return BwResult.fail("设备材料价格库为只读引用，本系统不向两库写入");
    }

    /**
     * 价格库分页查询（设计 §5.2.7 接口 7）。
     *
     * <p><b>入参</b>：{@code categoryL1} / {@code categoryL2} 精确、{@code specModel} 精确、
     * {@code materialName} 模糊；分页默认 1 / 20，上限 100。</p>
     *
     * <p><b>🔴 排序参数边界</b>：Mapper 的排序段是 {@code ORDER BY ${sortName} ${sortOrder}}，
     * 覆盖 {@code load} 后框架的 {@code checkOrderBySelf} 白名单校验不再执行，
     * 故此处<b>必须</b>先经 {@link SortParamSanitizer#sanitize} 净化，
     * 非法排序参数一律返回失败态，<b>绝不透传到 Mapper</b>。</p>
     *
     * @param request 查询条件 + 分页参数 + 排序参数，可为 {@code null}
     * @return {@code BwResult<PageResp<MaterialPriceVO>>}，失败时返回失败态
     */
    @Override
    @PostMapping("/load.do")
    @OperateLog(type = "query", code = "swMaterialPriceLoad", name = "价格库查询",
            desc = "只读查询设备材料价格库", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult load(@RequestBody SwMaterialPriceRef request) {
        try {
            sortParamSanitizer.sanitize(request, SwMaterialPriceRef.class);
            return BwResult.success(swMaterialAppService.loadPrices(swMaterialPriceRefService, request));
        } catch (RuntimeException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 价格库初始化（下拉选项，复用 {@code ExtendController#index}）。
     *
     * <p><b>返回</b>：{@code BwResult<Map<String,Object>>}。本页三个筛选字段均为文本输入
     * （设计 §6.2 场景 3「取值域不固定，用文本」），故 {@code dicItems} 为空；
     * 仍保留本端点以满足框架形态与前端初始化链路一致。</p>
     *
     * @param request 当前模型，可为 {@code null}
     * @return 统一结果包装
     */
    @Override
    @PostMapping("/index.do")
    public BwResult index(@RequestBody(required = false) SwMaterialPriceRef request) {
        java.util.Map<String, Object> modelMap = new java.util.LinkedHashMap<String, Object>();
        // 与框架 buildIndexMain 的返回结构对齐，保持前端链路一致（dicItems 为空数组）
        modelMap.put("dicItems", new java.util.ArrayList<Object>());
        return BwResult.success(modelMap);
    }
}
