package com.bw.test.matchjob.support;

import com.bw.biz.matchjob.model.SwStdJobKeyword;
import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.biz.matchjob.service.ISwStdJobKeywordService;
import com.bw.biz.matchjob.service.ISwStdJobRefService;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 基于本地映射表的 {@link StandardJobProvider} 默认实现（设计 03 §7.1 / §7.2 / §3.3）。
 *
 * <p><b>作用</b>：读 {@code t_sw_std_job_ref} 与 {@code t_sw_std_job_keyword} 两张本地只读表，
 * 为业务层提供标准作业条目。这是「三库未接入」期间的落地载体；三库口径确认后新增一个
 * 远程实现即可替换（设计 §3.2 / §14 第 1 项）。</p>
 *
 * <p><b>缓存策略（设计 §3.3 缓存键 / §7.2）</b>：两张表都是<b>只读且全仓共享</b>的小表，
 * 每次匹配都查库会在单工程 2000 行场景下放大 N 倍开销。故本类维护进程内全量快照：</p>
 * <ul>
 *   <li>快照字段 {@code jobSnapshot} / {@code keywordSnapshot} 使用 {@code volatile}，
 *       保证「写后读」的内存可见性；</li>
 *   <li>首次加载走 {@link #ensureLoaded()} 的 {@code synchronized} + 双重检查
 *       （单节点安全；多节点下各节点独立加载只读数据，幂等无副作用，见设计 §3.3 ⑥）；</li>
 *   <li>TTL 由 {@link #SNAPSHOT_TTL_MILLIS} 兜底（设计 §3.3 定 1h）：三库接入后由同步任务
 *       主动 {@code evict}，本期无同步任务故只能靠 TTL；</li>
 *   <li>快照过期或显式 {@link #evict()} 后下次调用重新装载。</li>
 * </ul>
 *
 * <p><b>不可用判定</b>：{@link #isAvailable()} 只做「快照能否装载」的轻量判定，
 * <b>不</b>做全表校验。装载抛异常即判不可用，由 {@code matchAll} 转成需求文案并整体回滚。</p>
 *
 * <p><b>幂等</b>：本类只读，不写库；重复调用结果一致。</p>
 *
 * @author 开发工程师
 */
@Component
public class LocalRefTableProvider implements StandardJobProvider {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(LocalRefTableProvider.class);

    /** 全量快照的有效期（毫秒）：1 小时（设计 §3.3 缓存键「TTL 1h」）。 */
    static final long SNAPSHOT_TTL_MILLIS = 60L * 60L * 1000L;

    /** 标准作业条目服务（只读引用）。 */
    @Autowired
    private ISwStdJobRefService swStdJobRefService;

    /** 关键字服务（只读引用）。 */
    @Autowired
    private ISwStdJobKeywordService swStdJobKeywordService;

    /** 标准作业条目全量快照；{@code volatile} 保证装载与读取的可见性。 */
    private volatile List<StdJob> jobSnapshot;

    /** 定额编码 → 条目列表 的索引（由 {@link #jobSnapshot} 派生，供 BR-001 精确匹配）。 */
    private volatile Map<String, List<StdJob>> quotaIndex;

    /** 关键字快照：按「长度降序 + priority 升序」排列，供 BR-005 取最长。 */
    private volatile List<KeywordEntry> keywordSnapshot;

    /** 快照装载时间戳（毫秒），用于 TTL 判定。 */
    private volatile long loadedAt;

    /** 装载锁：只在首次装载 / 过期重载时竞争，读路径无锁。 */
    private final Object loadLock = new Object();

    /**
     * 按定额编码精确查询标准作业条目（BR-001）。
     *
     * <p><b>实现</b>：先确保快照可用，再从 {@code quotaIndex} 取命中列表。
     * 因为同一定额编码可对应多条（多候选），返回的是<b>完整列表</b>而非单条。</p>
     *
     * @param quotaCode 定额编码，精确匹配；空白入参返回空集合
     * @return 命中的条目列表；无命中或入参为空白时返回空集合
     */
    @Override
    public List<StdJob> findByQuotaCode(String quotaCode) {
        if (isBlank(quotaCode)) {
            return Collections.emptyList();
        }
        ensureLoaded();
        Map<String, List<StdJob>> index = quotaIndex;
        if (index == null) {
            return Collections.emptyList();
        }
        List<StdJob> hit = index.get(quotaCode.trim());
        if (hit == null || hit.isEmpty()) {
            return Collections.emptyList();
        }
        // 返回副本，避免调用方修改内部快照（设计 §3.3 只读语义）
        return new ArrayList<StdJob>(hit);
    }

    /**
     * 按文本关键字模糊查询标准作业条目（BR-005）。
     *
     * <p><b>实现</b>：遍历按长度降序排列的关键字快照，收集所有「关键字被文本包含」的条目。
     * <b>不在此处取最长</b>——取舍交给 {@code KeywordMatcher}，因为它还需要感知
     * 长度相同情况下的 {@code priority} 以及多条候选的标注策略。</p>
     *
     * @param text 待匹配文本（工作事项），空白入参返回空集合
     * @return 含关键字命中的条目列表（去重，保持关键字快照顺序）；无命中返回空集合
     */
    @Override
    public List<StdJob> findByKeyword(String text) {
        if (isBlank(text)) {
            return Collections.emptyList();
        }
        ensureLoaded();
        List<KeywordEntry> keywords = keywordSnapshot;
        Map<String, List<StdJob>> index = quotaIndex;
        if (keywords == null || keywords.isEmpty() || jobSnapshot == null) {
            return Collections.emptyList();
        }

        // 按 ID 建立条目索引，供关键字 → 条目回查（避免 O(n²) 线性查找）
        Map<String, StdJob> jobById = new LinkedHashMap<String, StdJob>();
        for (StdJob job : jobSnapshot) {
            jobById.put(job.getId(), job);
        }

        // LinkedHashMap 去重并保持关键字快照的「长度降序」顺序，使首个命中的条目语义最具体
        Map<String, StdJob> matched = new LinkedHashMap<String, StdJob>();
        String haystack = text.trim();
        for (KeywordEntry entry : keywords) {
            if (haystack.contains(entry.keyword)) {
                StdJob job = jobById.get(entry.jobId);
                if (job != null && !matched.containsKey(job.getId())) {
                    // 把命中关键字长度与 priority 带出，供 KeywordMatcher 做 BR-005 取舍
                    matched.put(job.getId(), copyWithPriority(job, entry.priority));
                }
            }
        }
        // quotaIndex 不参与本方法，保留变量仅为显式表达「两个快照必须同时可用」的前置条件
        if (index == null) {
            return Collections.emptyList();
        }
        return new ArrayList<StdJob>(matched.values());
    }

    /**
     * 探测数据源是否可用。
     *
     * <p><b>实现</b>：尝试装载/复用快照，成功即视为可用；装载过程抛异常时记录错误并返回
     * {@code false}（设计 §3.3 日志要求②：标准作业库不可用时 {@code log.error} 带堆栈）。</p>
     *
     * @return {@code true} 表示可用
     */
    @Override
    public boolean isAvailable() {
        try {
            ensureLoaded();
            return jobSnapshot != null;
        } catch (RuntimeException e) {
            LOG.error("标准作业条目数据源不可用", e);
            return false;
        }
    }

    /**
     * 清空快照，强制下次调用时重新装载。
     *
     * <p><b>用途</b>：三库同步任务完成后主动失效（设计 §3.3「失效入口 = 三库同步任务完成后
     * 主动 evict」）。本期无同步任务，故仅作为预留入口与单测注入点。</p>
     */
    public void evict() {
        synchronized (loadLock) {
            jobSnapshot = null;
            quotaIndex = null;
            keywordSnapshot = null;
            loadedAt = 0L;
        }
    }

    /**
     * 确保快照已装载且未过期；过期或未装载时在锁内重新装载。
     *
     * <p><b>并发语义</b>：锁外先读 {@code volatile} 快照做快速判定，命中即返回（读路径无锁）；
     * 未命中或已过期才进锁，进锁后<b>再次</b>检查（双重检查），避免并发下重复装载。</p>
     *
     * <p><b>异常语义</b>：装载失败直接向上抛 {@link RuntimeException}，
     * 由 {@link #isAvailable()} 或调用方处理——<b>不吞异常</b>，否则会静默产生空匹配结果。</p>
     */
    private void ensureLoaded() {
        long now = System.currentTimeMillis();
        if (isFresh(now)) {
            return;
        }
        synchronized (loadLock) {
            // 双重检查：并发进入时，先拿到锁的线程已完成装载
            if (isFresh(System.currentTimeMillis())) {
                return;
            }
            loadSnapshot();
            loadedAt = System.currentTimeMillis();
        }
    }

    /**
     * 判定当前快照是否仍新鲜（已装载且未超 TTL）。
     *
     * @param now 当前时间戳（毫秒）
     * @return {@code true} 表示可直接复用现有快照
     */
    private boolean isFresh(long now) {
        return jobSnapshot != null
                && quotaIndex != null
                && keywordSnapshot != null
                && (now - loadedAt) < SNAPSHOT_TTL_MILLIS;
    }

    /**
     * 从两张本地表装载全量快照，并构建定额编码索引。
     *
     * <p><b>边界</b>：表为空时不抛异常（空库是「尚未同步」的合法状态），
     * 快照置为空列表，匹配结果全部落 {@code UNMATCHED} 并说明原因。</p>
     */
    private void loadSnapshot() {
        List<SwStdJobRef> refs = swStdJobRefService.loadAll();
        List<SwStdJobKeyword> keywords = swStdJobKeywordService.loadAll();

        List<StdJob> jobs = new ArrayList<StdJob>();
        Map<String, List<StdJob>> index = new LinkedHashMap<String, List<StdJob>>();
        if (refs != null) {
            for (SwStdJobRef ref : refs) {
                StdJob job = toStdJob(ref);
                jobs.add(job);
                // 只有带定额编码的条目才进索引，空编码无法参与精确匹配
                if (!isBlank(job.getQuotaCode())) {
                    List<StdJob> bucket = index.get(job.getQuotaCode());
                    if (bucket == null) {
                        bucket = new ArrayList<StdJob>();
                        index.put(job.getQuotaCode(), bucket);
                    }
                    bucket.add(job);
                }
            }
        }

        List<KeywordEntry> entries = new ArrayList<KeywordEntry>();
        if (keywords != null) {
            for (SwStdJobKeyword keyword : keywords) {
                if (isBlank(keyword.getKeyword()) || isBlank(keyword.getJobId())) {
                    // 脏数据（缺关键字或未挂条目）跳过并告警，不阻断整体装载
                    LOG.warn("关键字记录不完整，已跳过 id=" + keyword.getId());
                    continue;
                }
                entries.add(new KeywordEntry(keyword.getKeyword().trim(),
                        keyword.getJobId(), keyword.getPriority()));
            }
            // 长度降序 + priority 升序（null 视为最大，排在同长度末尾），与 Mapper 的 ORDERBY 同序
            Collections.sort(entries, new KeywordEntryComparator());
        }

        jobSnapshot = jobs;
        quotaIndex = index;
        keywordSnapshot = entries;
        LOG.info("标准作业条目快照装载完成 条目数=" + jobs.size()
                + ", 定额编码索引数=" + index.size()
                + ", 关键字数=" + entries.size());
    }

    /**
     * 把实体转换为业务值对象。
     *
     * @param ref 标准作业条目实体，非空
     * @return 业务值对象
     */
    private StdJob toStdJob(SwStdJobRef ref) {
        StdJob job = new StdJob();
        job.setId(ref.getId());
        job.setJobCode(ref.getJobCode());
        job.setJobName(ref.getJobName());
        job.setQuotaCode(ref.getQuotaCode());
        job.setVoltageLevel(ref.getVoltageLevel());
        job.setDeviceType(ref.getDeviceType());
        job.setJobUnit(ref.getJobUnit());
        job.setLaborQuota(ref.getLaborQuota());
        job.setMaterialQuota(ref.getMaterialQuota());
        job.setMachineQuota(ref.getMachineQuota());
        job.setTotalQuota(ref.getTotalQuota());
        return job;
    }

    /**
     * 复制条目并附加关键字排序号，供 BR-005 同长度取舍使用。
     *
     * <p><b>为什么复制</b>：{@link StdJob} 实例被多个调用方共享于快照中，
     * 就地修改会把「本次命中关键字的 priority」污染成全局状态。</p>
     *
     * @param source   原始条目，非空
     * @param priority 命中关键字的排序号，可为 {@code null}
     * @return 新的条目副本
     */
    private StdJob copyWithPriority(StdJob source, Integer priority) {
        StdJob job = new StdJob();
        job.setId(source.getId());
        job.setJobCode(source.getJobCode());
        job.setJobName(source.getJobName());
        job.setQuotaCode(source.getQuotaCode());
        job.setVoltageLevel(source.getVoltageLevel());
        job.setDeviceType(source.getDeviceType());
        job.setJobUnit(source.getJobUnit());
        job.setLaborQuota(source.getLaborQuota());
        job.setMaterialQuota(source.getMaterialQuota());
        job.setMachineQuota(source.getMachineQuota());
        job.setTotalQuota(source.getTotalQuota());
        job.setPriority(priority);
        return job;
    }

    /**
     * 判定文本为空白。
     *
     * @param text 文本，可为 {@code null}
     * @return {@code true} 表示 {@code null} 或全空白
     */
    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    /**
     * 关键字快照条目：关键字文本 + 所属条目 + 同长度排序号。
     *
     * <p>设计为静态内部类，仅供本类排序与匹配使用，不对外暴露。</p>
     */
    static final class KeywordEntry {

        /** 关键字文本（已去空白）。 */
        private final String keyword;

        /** 所属标准作业条目 ID。 */
        private final String jobId;

        /** 同长度排序号，越小越优先；{@code null} 视为最大。 */
        private final Integer priority;

        /**
         * 构造关键字快照条目。
         *
         * @param keyword  关键字文本（已去空白），非空
         * @param jobId    所属条目 ID，非空
         * @param priority 同长度排序号，可为 {@code null}
         */
        KeywordEntry(String keyword, String jobId, Integer priority) {
            this.keyword = keyword;
            this.jobId = jobId;
            this.priority = priority;
        }
    }

    /**
     * 关键字排序器：长度降序 → priority 升序（{@code null} 排最后）→ 关键字字典序。
     *
     * <p>加入第三级字典序是为了让排序结果<b>完全确定</b>，避免同长度同 priority 时
     * 依赖插入顺序导致单测与生产行为不一致。</p>
     */
    static final class KeywordEntryComparator implements java.util.Comparator<KeywordEntry> {

        @Override
        public int compare(KeywordEntry left, KeywordEntry right) {
            int byLength = Integer.compare(right.keyword.length(), left.keyword.length());
            if (byLength != 0) {
                return byLength;
            }
            int leftPriority = left.priority == null ? Integer.MAX_VALUE : left.priority.intValue();
            int rightPriority = right.priority == null ? Integer.MAX_VALUE : right.priority.intValue();
            int byPriority = Integer.compare(leftPriority, rightPriority);
            if (byPriority != 0) {
                return byPriority;
            }
            return left.keyword.compareTo(right.keyword);
        }
    }
}
