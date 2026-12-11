package com.bw.test.compare.support;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.submission.model.SwProject;

import java.util.Collections;
import java.util.List;

/**
 * 成本汇总上下文（{@link CostSummaryStrategy#summarize(CostSummaryContext)} 的入参）。
 *
 * <p><b>作用</b>：把四类汇总策略共同需要的数据一次性装配好，<b>避免每个策略各自查库</b>
 * （设计 §3.3 性能与容量①「避免 N+1」）。上游数据在进入本上下文前已由编排方
 * 一次性取全，策略实现只做内存计算。</p>
 *
 * <p><b>为什么不让策略自己注入 Service</b>：设计 §7.1 要求四类汇总「各自独立、
 * 互不引用」；若每个策略都注入 Service，汇总口径会随注入链路扩散，
 * 且单测需要为每个策略重复搭桩。统一上下文既保持解耦，也让策略成为纯函数。</p>
 *
 * <p><b>不可变</b>：构造后引用与集合均不再变更（集合为只读视图）。</p>
 *
 * @author 开发工程师
 */
public final class CostSummaryContext {

    /** 工程实体（提供工程名称与所属批次等展示信息），可为 {@code null}。 */
    private final SwProject project;

    /** 本次重算产出的对比明细（内存快照，未落库），非空。 */
    private final List<SwCompareDetail> details;

    /** 该工程的装置性材料明细（04 的产物，只读引用），非空但可为空集。 */
    private final List<SwMaterialItem> materialItems;

    /**
     * 构造上下文。
     *
     * @param project       工程实体，可为 {@code null}（工程缺失时各策略按空集返回）
     * @param details       对比明细，可为 {@code null}（按空集处理）
     * @param materialItems 材料明细，可为 {@code null}（按空集处理）
     */
    public CostSummaryContext(SwProject project, List<SwCompareDetail> details,
                              List<SwMaterialItem> materialItems) {
        this.project = project;
        this.details = details == null ? Collections.<SwCompareDetail>emptyList() : details;
        this.materialItems = materialItems == null
                ? Collections.<SwMaterialItem>emptyList() : materialItems;
    }

    /**
     * 返回工程实体。
     *
     * @return 工程实体，可能为 {@code null}
     */
    public SwProject getProject() {
        return project;
    }

    /**
     * 返回工程 ID。
     *
     * @return 工程 ID；工程缺失时为 {@code null}
     */
    public String getProjectId() {
        return project == null ? null : project.getId();
    }

    /**
     * 返回工程名称。
     *
     * @return 工程名称；工程缺失时为 {@code null}
     */
    public String getProjectName() {
        return project == null ? null : project.getProjectName();
    }

    /**
     * 返回对比明细快照。
     *
     * @return 对比明细列表，非 {@code null}
     */
    public List<SwCompareDetail> getDetails() {
        return details;
    }

    /**
     * 返回该工程的材料明细。
     *
     * @return 材料明细列表，非 {@code null}
     */
    public List<SwMaterialItem> getMaterialItems() {
        return materialItems;
    }
}
