package com.bw.test.matchjob.support;

import java.util.List;

/**
 * 标准作业条目数据源适配器（核心扩展点，设计 03 §7.1 / §7.2 / §3.3）。
 *
 * <p><b>作用</b>：把「标准作业条目从哪里来」与「怎么匹配」彻底解耦。业务层
 * （{@code QuotaCodeMatcher} / {@code KeywordMatcher} / {@code SwJobMatchAppService}）
 * 只依赖本接口，<b>不依赖任何具体表或远程调用</b>。</p>
 *
 * <p><b>为什么现在就要这层抽象</b>：需求 §4.4 第 1 项规定「三个基础库的数据来源、字段口径与
 * 维护方式未定义」（设计 §14 第 1 项，需求侧标记为阻塞业务验收）。若业务代码直接读
 * {@code t_sw_std_job_ref}，三库接入时要改遍匹配链路；有了本接口，只需新增
 * {@code RemoteStdJobProvider}（REST/DB 直连）一个实现类即可切换，业务代码零改动。</p>
 *
 * <p><b>契约边界</b>：</p>
 * <ul>
 *   <li>{@link #findByQuotaCode} 与 {@link #findByKeyword} 在无命中时<b>返回空集合</b>，
 *       不返回 {@code null}、<b>不抛异常</b>——「查不到」是正常业务态，由调用方落
 *       {@code UNMATCHED} 并说明原因（BR-003 未匹配零静默）；</li>
 *   <li>仅在数据源<b>真正不可用</b>（连接失败、库表缺失等）时抛
 *       {@link IllegalStateException}，由 {@code matchAll} 转成需求规定的失败文案并整体回滚
 *       （设计 §3.3 可用性：不落部分结果）；</li>
 *   <li>{@link #isAvailable()} 是<b>轻量探测</b>，不得产生全表扫描，用于在匹配开始前
 *       快速判定库可用性。</li>
 * </ul>
 *
 * <p><b>线程安全</b>：实现须是线程安全的（默认实现为无状态 + 只读缓存）。</p>
 *
 * @author 开发工程师
 */
public interface StandardJobProvider {

    /**
     * 按定额编码精确查询标准作业条目（BR-001）。
     *
     * <p><b>入参语义</b>：{@code quotaCode} 为空的调用方不应到达这里（格式异常在业务层
     * 已判为 {@code UNMATCHED}）；实现可对空白入参返回空集合。</p>
     *
     * <p><b>返回语义</b>：返回<b>全部</b>命中的条目，因为同一定额编码可对应多条
     * （BR-002 多候选场景，{@code uk_job_code} 之外的 {@code idx_quota_code} 刻意非唯一）。
     * 无命中返回空集合。</p>
     *
     * @param quotaCode 定额编码，精确匹配；可为 {@code null}
     * @return 命中的条目列表；无命中时为空集合，不为 {@code null}
     */
    List<StdJob> findByQuotaCode(String quotaCode);

    /**
     * 按文本关键字模糊查询标准作业条目（BR-005）。
     *
     * <p><b>返回语义</b>：返回所有与 {@code text} 存在关键字包含关系的条目，
     * <b>不在此处做「取最长」取舍</b>——那是 {@code KeywordMatcher} 的职责，
     * 因为最长判定需要看到同一次匹配的全部候选。</p>
     *
     * @param text 待匹配文本（工作事项），可为 {@code null}
     * @return 命中的条目列表（每条可能对应多个命中关键字）；无命中时为空集合
     */
    List<StdJob> findByKeyword(String text);

    /**
     * 探测数据源是否可用（设计 §3.3 可用性 / §5.2.1 失败文案）。
     *
     * <p><b>实现约束</b>：必须是轻量探测（如取少量行、ping），不得全表扫描，
     * 因为它在每次匹配开始时都会被调用。</p>
     *
     * @return {@code true} 表示可用；{@code false} 表示不可用，调用方据此抛业务异常并整体回滚
     */
    boolean isAvailable();
}
