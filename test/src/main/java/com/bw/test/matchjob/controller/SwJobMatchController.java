package com.bw.test.matchjob.controller;

import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.core.controller.ExtendController;
import com.bw.core.dto.IdsReq;
import com.bw.core.dto.PageResp;
import com.bw.core.txn.IBaseAppService;
import com.bw.framework.dto.BwResult;
import com.bw.log.annotation.OperateLog;
import com.bw.log.constant.EventType;
import com.bw.log.constant.RiskLevel;
import com.bw.test.matchjob.dto.CandidateVO;
import com.bw.test.matchjob.dto.JobMatchVO;
import com.bw.test.matchjob.dto.MatchRunResp;
import com.bw.test.matchjob.dto.MatchSummaryVO;
import com.bw.test.matchjob.dto.UnmatchedVO;
import com.bw.test.matchjob.txn.SwJobMatchAppService;
import com.bw.test.submission.support.SortParamSanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 作业匹配 REST 接口层（设计 03 §5.1 接口 1~6 / §7.1 {@code SwJobMatchController}）。
 *
 * <p><b>作用</b>：复用框架 {@link ExtendController} 的 {@code index / load} 接口形态
 * （路径、入参、鉴权、日志注解），并按设计 §5.2.2 的逐接口契约把 {@code load} 覆盖为
 * 返回视图对象投影；另提供 {@code run}（触发匹配）、{@code unmatched}（未匹配清单）、
 * {@code candidates}（候选查看）、{@code summary}（匹配汇总）四个自定义接口。</p>
 *
 * <p><b>为什么覆盖 {@code load} 而不是改 {@code findPage}</b>：父类
 * {@code BaseAppServiceImpl#findPage} 的返回类型 {@code ResponseModel<T>} 中 T 为实体
 * （泛型已固定），在该签名下拿不到 VO；而 {@code ExtendController#load} 是
 * {@code public} 非 {@code final}，覆盖它既不用改框架、也不用改前端。
 * 此做法与切片 S1 的 {@code SwProjectController#load}、S2 的 {@code SwQuotaController#load}
 * 保持一致。</p>
 *
 * <p><b>路径约定</b>：类级 {@code /matchjob}；{@code load} / {@code index} 落在
 * {@code /matchjob/match/**}（设计 §5.1 接口 2、3）。</p>
 *
 * <p><b>权限</b>：菜单权限由 {@code sw_matchjob} / {@code sw_unmatched} / {@code sw_stdjob}
 * 承载（§6.4）；按钮权限需求未要求，故本类<b>不加</b>按钮级权限注解。</p>
 *
 * <p><b>写端点治理（LARI-10 R1-2）</b>：框架基类 {@code ExtendController} 公开继承
 * {@code add / save / delete / deleteBatch / edit / update} 六个写端点。匹配表唯一的写入口是
 * {@code /matchjob/run.do} 的按工程先删后插重算（两类匹配同事务重建），单行增删改会绕过
 * 批次重建语义、与 {@code match_status} 口径失真，故本类把 6 个继承写方法<b>全部覆写为
 * 只读拒绝</b>，路径保持 {@code /matchjob/{add|save|delete|deleteBatch|edit|update}.do}，
 * 不与其他 Controller 的注册路径重叠。</p>
 *
 * @author 开发工程师
 */
@RestController
@RequestMapping("/matchjob")
public class SwJobMatchController extends ExtendController<SwJobMatch> {

    /** 作业匹配应用服务（事务层）。 */
    @Autowired
    private SwJobMatchAppService swJobMatchAppService;

    /** 排序参数净化器，补齐被覆盖掉的框架 {@code checkOrderBySelf} 白名单校验。 */
    @Autowired
    private SortParamSanitizer sortParamSanitizer;

    /**
     * 返回框架通用接口所需的 AppService。
     *
     * @return 作业匹配应用服务
     */
    @Override
    protected IBaseAppService<SwJobMatch> getBaseAppService() {
        return swJobMatchAppService;
    }

    /**
     * 只读拒绝：匹配结果不支持单行新增（LARI-10 R1-2 写端点治理）。
     *
     * <p>匹配行只由 {@code /matchjob/run.do} 按工程先删后插重算产出，单行写入会让
     * {@code match_status} 与统计口径失真；触发匹配请走 {@code /matchjob/run.do}。</p>
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/add.do")
    public BwResult add(@RequestBody SwJobMatch request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：匹配结果不支持单行保存（LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/save.do")
    public BwResult save(@RequestBody SwJobMatch mainModel) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：匹配结果不支持单行删除（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/delete.do")
    public BwResult delete(@RequestBody SwJobMatch request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：匹配结果不支持批量删除（LARI-10 R1-2 写端点治理）。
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
     * 只读拒绝：匹配结果不支持编辑初始化（LARI-10 R1-2 写端点治理）。
     *
     * @param request 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/edit.do")
    public BwResult edit(@RequestBody SwJobMatch request) {
        return readOnlyRejected();
    }

    /**
     * 只读拒绝：匹配结果不支持单行更新（LARI-10 R1-2 写端点治理）。
     *
     * @param mainModel 请求参数，忽略
     * @return 统一失败态
     */
    @Override
    @PostMapping("/update.do")
    public BwResult update(@RequestBody SwJobMatch mainModel) {
        return readOnlyRejected();
    }

    /**
     * 构造「只读拒绝」统一失败态：匹配结果由重算整体产出，不提供单行写入口。
     *
     * @return 统一失败态
     */
    private BwResult readOnlyRejected() {
        return BwResult.fail("匹配结果仅由 /matchjob/run.do 重算写入，不支持单行新增/修改/删除");
    }

    /**
     * 触发作业匹配（设计 §5.2.1 接口 1 / UC-001、UC-002）。
     *
     * <p><b>作用</b>：按工程重算两类匹配（先删后插），返回本轮的已匹配 / 未匹配 / 多候选计数。</p>
     *
     * <p><b>入参语义</b>：{@code projectId} 必填；{@code mode} 可为
     * {@code ALL}（默认）/ {@code QUOTA} / {@code PROPOSAL}，非法值退回 {@code ALL}。</p>
     *
     * <p><b>异常语义</b>：参数问题（工程ID为空、工程不存在）转 {@code BwResult.fail}；
     * 数据源不可用时 {@code matchAll} 抛异常 → 事务已回滚 → 此处把需求文案原样透出，
     * <b>不包装成通用「系统繁忙」</b>，否则用户无法判断是库不可用还是真的没匹配上。</p>
     *
     * @param projectId 工程 ID，必填
     * @param mode      匹配模式，可为 {@code null}
     * @return {@code BwResult<MatchRunResp>}
     */
    @PostMapping("/run.do")
    @OperateLog(type = "update", code = "swJobMatchRun", name = "触发作业匹配",
            desc = "按工程重算标准作业条目匹配结果", riskLevel = RiskLevel.MID,
            eventType = EventType.SERVICE)
    public BwResult<MatchRunResp> run(@RequestParam("projectId") String projectId,
                                      @RequestParam(value = "mode", required = false) String mode) {
        try {
            return BwResult.success(swJobMatchAppService.matchAll(projectId, mode));
        } catch (IllegalStateException e) {
            // 数据源不可用：文案为需求规定文案（设计 §5.2.1 失败文案表），原样透出
            return BwResult.fail(e.getMessage());
        } catch (RuntimeException e) {
            // 参数问题与其它运行期异常统一转失败态，避免前端拿到 500
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 匹配结果分页查询（设计 §5.2.2 接口 2，覆盖框架 {@code ExtendController#load}）。
     *
     * <p><b>作用</b>：把框架直出实体的行为改为返回 §5.2.2 约定的视图对象投影——
     * 只上送 {@code id / sourceType / sourceCode / sourceName / sourceQty / sourceUnit /
     * matchStatus / jobName / candidateCount / matchedKeyword / unmatchReason / dataIssue}，
     * <b>不再上送</b> {@code projectId / sourceId / jobId / jobUnit / 四维基准 /
     * candidateIds / 审计字段}（设计 §6.2「明确不进入前端的字段」）。</p>
     *
     * <p><b>入参契约不变</b>：沿用 {@code @RequestBody SwJobMatch}，前端 URL 与入参不受影响；
     * {@code projectId} / {@code sourceType} / {@code matchStatus} / {@code sourceCode} 精确，
     * {@code sourceName} 模糊，{@code candidateMoreThanOne=true} 时只看多候选行。</p>
     *
     * <p><b>🔴 排序参数边界（覆盖框架方法必须显式补齐的契约）</b>：Mapper 的排序段是
     * {@code ORDER BY ${sortName} ${sortOrder}}，{@code ${}} 为原样拼接。框架原本在
     * {@code load()} 取数前经 {@code checkOrderBySelf} 做白名单校验，覆盖后该链路不再执行，
     * 故此处<b>必须</b>先经 {@link SortParamSanitizer#sanitize} 净化：
     * {@code sortOrder} 仅允许 {@code asc} / {@code desc}；{@code sortName} 必须命中
     * {@link SwJobMatch} 的字段名（含父类），命中后转成 {@code t.UPPER_SNAKE}，
     * 不命中即拒绝。非法排序参数一律返回失败态，<b>绝不透传到 Mapper</b>。</p>
     *
     * @param request 查询条件 + 分页参数 + 排序参数，可为 {@code null}
     * @return {@code BwResult<PageResp<JobMatchVO>>}，失败时返回失败态
     */
    @Override
    @PostMapping("/match/load.do")
    @OperateLog(type = "query", code = "swJobMatchLoad", name = "作业匹配结果查询",
            desc = "分页查询工程作业匹配结果", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult load(@RequestBody SwJobMatch request) {
        try {
            // 先净化排序参数，再取数：补齐被覆盖掉的框架白名单校验，堵住 ORDER BY 注入面
            sortParamSanitizer.sanitize(request, SwJobMatch.class);
            PageResp<JobMatchVO> page = swJobMatchAppService.loadMatches(request);
            return BwResult.success(page);
        } catch (RuntimeException e) {
            // 查询失败不下抛，转统一失败态，避免前端拿到 500
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 匹配结果初始化（下拉选项，设计 §5.2.3 接口 3 / §6.3 数据源绑定，覆盖框架 {@code ExtendController#index}）。
     *
     * <p><b>作用</b>：返回 {@code BwResult<Map<String,Object>>}，其 {@code dicItems} 含
     * {@code sourceType}（字典 {@code SW_MATCH_SOURCE}）与 {@code matchStatus}
     * （字典 {@code SW_MATCH_STATUS}）两组选项，供前端两个页签共用的查询区注入
     * {@code selectUpdate}。字典构造在 {@link SwJobMatchAppService#getDics}，
     * 本方法只做路径映射，<b>不重写</b>字典逻辑。</p>
     *
     * <p><b>🔴 为什么必须覆盖（DP-03-API-3 缺陷根因）</b>：本类覆盖了 {@code load} 并显式
     * 映射到 {@code /match/load.do}，使该接口落在三段路径 {@code /matchjob/match/load.do}；
     * 但框架 {@code ExtendController#index} 的注解值是裸 {@code index}（无 {@code /match/} 段），
     * 若不覆盖，{@code index} 会注册成<b>两段</b> {@code /matchjob/index}，与前端
     * {@code api/matchjob.js} 调用的三段 {@code /matchjob/match/index.do} <b>段数不同</b>。</p>
     *
     * <p>Spring 的 {@code useSuffixPatternMatch} 只能把 {@code .do} 这类后缀裁掉
     * （例如 S1 的 {@code /submission/project/index} 可响应 {@code /submission/project/index.do}），
     * <b>无法跨路径段补全</b>，故该错位必然 404，并连带使 DP-03-BIND-1/2/3 三个数据源绑定
     * 全部失效（两个页面的匹配状态、来源类型下拉均为空）。</p>
     *
     * <p><b>为什么不在前端把 URL 改成 {@code /matchjob/index.do}</b>：设计 §5.1 接口 3 与
     * §6.3 逐次明写 {@code /matchjob/match/index.do}，改前端 URL 会让实现偏离设计契约，
     * 而覆盖方法只需三行且与 S1/S2「类级前缀 + load 覆盖」的既有写法同构。
     * 本覆盖使 {@code load} 与 {@code index} 重新回到同一 {@code /match/} 段下，语义自洽。</p>
     *
     * <p><b>入参/出参</b>：沿用 {@code @RequestBody SwJobMatch}（可为 {@code null}），
     * 直接委托 {@code super.index(request)}，行为与框架原实现完全一致。</p>
     *
     * @param request 当前模型（用于构建下拉上下文），可为 {@code null}
     * @return {@code BwResult<Map<String,Object>>}，{@code dicItems} 含两组字典选项
     */
    @Override
    @PostMapping("/match/index.do")
    @OperateLog(type = "query", code = "swJobMatchIndex", name = "作业匹配结果初始化",
            desc = "获取匹配结果查询区的匹配状态与来源类型下拉选项", riskLevel = RiskLevel.LOW,
            eventType = EventType.SERVICE)
    public BwResult index(@RequestBody SwJobMatch request) {
        // 委托框架实现：buildIndexMain → getDics 已由 SwJobMatchAppService 实现，此处只补路径
        return super.index(request);
    }

    /**
     * 未匹配条目清单（设计 §5.2.4 接口 4 / UC-003）。
     *
     * <p><b>作用</b>：返回该工程 {@code match_status='UNMATCHED'} 的条目的原因清单，
     * 是 BR-003「未匹配零静默」的用户可见出口。</p>
     *
     * <p><b>返回</b>：{@code BwResult<List<UnmatchedVO>>}，无数据时为空列表（非 null）。</p>
     *
     * @param projectId  工程 ID，必填
     * @param sourceType 来源类型过滤，可为 {@code null}
     * @return 统一结果包装
     */
    @PostMapping("/match/unmatched.do")
    public BwResult<List<UnmatchedVO>> unmatched(
            @RequestParam("projectId") String projectId,
            @RequestParam(value = "sourceType", required = false) String sourceType) {
        try {
            return BwResult.success(swJobMatchAppService.unmatched(projectId, sourceType));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 候选条目查看（设计 §5.2.5 接口 5 / UC-001、UC-002 候选数 &gt;1 场景）。
     *
     * <p><b>返回</b>：{@code BwResult<List<CandidateVO>>}，含每条候选的四维基准与
     * {@code selected} 标记；匹配结果不存在时返回失败态。</p>
     *
     * @param matchId 匹配结果 ID，必填
     * @return 统一结果包装
     */
    @PostMapping("/match/candidates.do")
    public BwResult<List<CandidateVO>> candidates(@RequestParam("matchId") String matchId) {
        try {
            return BwResult.success(swJobMatchAppService.candidates(matchId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }

    /**
     * 匹配汇总（设计 §5.2.6 接口 6 / UC-001）。
     *
     * <p><b>返回</b>：{@code BwResult<MatchSummaryVO>}，含两类匹配的总数 / 已匹配 / 未匹配
     * 与多候选数。</p>
     *
     * @param projectId 工程 ID，必填
     * @return 统一结果包装
     */
    @PostMapping("/summary.do")
    public BwResult<MatchSummaryVO> summary(@RequestParam("projectId") String projectId) {
        try {
            return BwResult.success(swJobMatchAppService.summary(projectId));
        } catch (IllegalArgumentException e) {
            return BwResult.fail(e.getMessage());
        }
    }
}
