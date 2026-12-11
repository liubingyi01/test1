package com.bw.test.matchjob.support;

import com.bw.biz.matchjob.model.SwStdJobKeyword;
import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.biz.matchjob.service.ISwStdJobKeywordService;
import com.bw.biz.matchjob.service.ISwStdJobRefService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link LocalRefTableProvider} 单元测试，覆盖设计 03 §3.3 缓存策略 / §7.2 provider 契约。
 *
 * <p><b>覆盖点</b>：定额编码精确查询（命中 / 无命中 / 空入参）；
 * 关键字模糊查询（最长在前 / 去重 / 空入参）；可用性探测；
 * 快照缓存（重复调用只装载一次）；{@code evict()} 后重新装载；
 * 脏关键字数据跳过；空库不抛异常。</p>
 *
 * @author 开发工程师
 */
public class LocalRefTableProviderTest {

    /** 标准作业条目服务替身。 */
    @Mock
    private ISwStdJobRefService swStdJobRefService;

    /** 关键字服务替身。 */
    @Mock
    private ISwStdJobKeywordService swStdJobKeywordService;

    /** 被测对象，注入替身。 */
    @InjectMocks
    private LocalRefTableProvider provider;

    /**
     * 初始化 Mockito 注解。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    /**
     * 构造标准作业条目实体。
     *
     * @param id        主键
     * @param jobName   名称
     * @param quotaCode 定额编码，可为 {@code null}
     * @return 实体
     */
    private SwStdJobRef ref(String id, String jobName, String quotaCode) {
        SwStdJobRef entity = new SwStdJobRef();
        entity.setId(id);
        entity.setJobCode("JOB-" + id);
        entity.setJobName(jobName);
        entity.setQuotaCode(quotaCode);
        entity.setVoltageLevel("110kV");
        entity.setDeviceType("隔离开关");
        entity.setJobUnit("台");
        entity.setLaborQuota(new BigDecimal("1.0"));
        entity.setTotalQuota(new BigDecimal("2.0"));
        return entity;
    }

    /**
     * 构造关键字实体。
     *
     * @param id       主键
     * @param keyword  关键字
     * @param jobId    所属条目
     * @param priority 排序号
     * @return 实体
     */
    private SwStdJobKeyword keyword(String id, String keyword, String jobId, Integer priority) {
        SwStdJobKeyword entity = new SwStdJobKeyword();
        entity.setId(id);
        entity.setKeyword(keyword);
        entity.setJobId(jobId);
        entity.setPriority(priority);
        return entity;
    }

    /**
     * 打桩两张表的内容。
     *
     * @param refs     条目列表
     * @param keywords 关键字列表
     */
    private void stub(List<SwStdJobRef> refs, List<SwStdJobKeyword> keywords) {
        when(swStdJobRefService.loadAll()).thenReturn(refs);
        when(swStdJobKeywordService.loadAll()).thenReturn(keywords);
    }

    // ---------- BR-001 精确查询 ----------

    /**
     * 命中：同一定额编码返回全部候选（多候选场景）。
     */
    @Test
    public void findByQuotaCodeShouldReturnAllCandidates() {
        stub(Arrays.asList(ref("J1", "更换隔离开关", "Q-110"), ref("J2", "隔离开关检修", "Q-110")),
                new ArrayList<SwStdJobKeyword>());

        List<StdJob> hits = provider.findByQuotaCode("Q-110");
        assertEquals(2, hits.size());
        assertEquals("J1", hits.get(0).getId());
    }

    /**
     * 无命中：返回空集合（非 {@code null}）。
     */
    @Test
    public void findByQuotaCodeShouldReturnEmptyWhenNoHit() {
        stub(Collections.singletonList(ref("J1", "条目", "Q-110")), new ArrayList<SwStdJobKeyword>());

        List<StdJob> hits = provider.findByQuotaCode("Q-NOT-EXIST");
        assertNotNull(hits);
        assertTrue(hits.isEmpty());
    }

    /**
     * 空入参：不装载、直接返回空集合。
     */
    @Test
    public void findByQuotaCodeShouldRejectBlank() {
        assertTrue(provider.findByQuotaCode(null).isEmpty());
        assertTrue(provider.findByQuotaCode("  ").isEmpty());
    }

    /**
     * 空定额编码的条目<b>不进索引</b>：无法参与精确匹配，只能做关键字匹配。
     */
    @Test
    public void refWithoutQuotaCodeShouldNotBeIndexed() {
        stub(Collections.singletonList(ref("J1", "条目", null)), new ArrayList<SwStdJobKeyword>());

        assertTrue(provider.findByQuotaCode(null).isEmpty());
        assertTrue(provider.findByQuotaCode("").isEmpty());
        assertTrue(provider.isAvailable());
    }

    // ---------- BR-005 关键字查询 ----------

    /**
     * 关键字命中：按长度降序，最长的条目排在最前。
     */
    @Test
    public void findByKeywordShouldOrderByLongestKeyword() {
        stub(Arrays.asList(ref("J1", "更换隔离开关", "Q-1"), ref("J2", "隔离开关", "Q-2")),
                Arrays.asList(
                        keyword("K1", "隔离开关", "J2", 1),
                        keyword("K2", "更换隔离开关", "J1", 1)));

        List<StdJob> hits = provider.findByKeyword("今天需要更换隔离开关作业");
        assertEquals(2, hits.size());
        // 最长关键字「更换隔离开关」对应的 J1 必须排第一，供 BR-005 直接取首个
        assertEquals("J1", hits.get(0).getId());
        assertEquals("J2", hits.get(1).getId());
    }

    /**
     * 同一条目被多个关键字命中时只出现一次（去重）。
     */
    @Test
    public void findByKeywordShouldDeduplicateByJob() {
        stub(Collections.singletonList(ref("J1", "更换隔离开关", "Q-1")),
                Arrays.asList(
                        keyword("K1", "隔离开关", "J1", 1),
                        keyword("K2", "更换隔离开关", "J1", 1)));

        List<StdJob> hits = provider.findByKeyword("更换隔离开关");
        assertEquals(1, hits.size());
        assertEquals("J1", hits.get(0).getId());
    }

    /**
     * 空入参：返回空集合。
     */
    @Test
    public void findByKeywordShouldRejectBlank() {
        assertTrue(provider.findByKeyword(null).isEmpty());
        assertTrue(provider.findByKeyword("").isEmpty());
    }

    /**
     * 脏关键字（缺关键字或未挂条目）应被跳过，不影响其它关键字生效。
     */
    @Test
    public void dirtyKeywordShouldBeSkipped() {
        stub(Collections.singletonList(ref("J1", "更换隔离开关", "Q-1")),
                Arrays.asList(
                        keyword("K1", null, "J1", 1),
                        keyword("K2", "隔离开关", null, 2),
                        keyword("K3", "更换隔离开关", "J1", 3)));

        List<StdJob> hits = provider.findByKeyword("更换隔离开关");
        assertEquals(1, hits.size());
        assertEquals("J1", hits.get(0).getId());
    }

    /**
     * 关键字指向不存在的条目：不产生命中，也不抛异常。
     */
    @Test
    public void keywordPointingToMissingJobShouldBeIgnored() {
        stub(Collections.singletonList(ref("J1", "条目", "Q-1")),
                Collections.singletonList(keyword("K1", "隔离开关", "J-NOT-EXIST", 1)));

        assertTrue(provider.findByKeyword("更换隔离开关").isEmpty());
    }

    // ---------- 缓存 ----------

    /**
     * 快照缓存：多次查询只装载一次（设计 §3.3 缓存键的性能意图）。
     */
    @Test
    public void snapshotShouldLoadOnce() {
        stub(Collections.singletonList(ref("J1", "条目", "Q-1")), new ArrayList<SwStdJobKeyword>());

        provider.findByQuotaCode("Q-1");
        provider.findByQuotaCode("Q-1");
        provider.findByQuotaCode("Q-2");

        verify(swStdJobRefService, times(1)).loadAll();
    }

    /**
     * {@code evict()} 之后应重新装载。
     */
    @Test
    public void evictShouldForceReload() {
        stub(Collections.singletonList(ref("J1", "条目", "Q-1")), new ArrayList<SwStdJobKeyword>());

        provider.findByQuotaCode("Q-1");
        provider.evict();
        provider.findByQuotaCode("Q-1");

        verify(swStdJobRefService, times(2)).loadAll();
    }

    // ---------- 可用性 ----------

    /**
     * 空库是「尚未同步」的合法状态：应判可用，且查询返回空集合而非抛异常。
     */
    @Test
    public void emptyLibraryShouldBeAvailable() {
        stub(new ArrayList<SwStdJobRef>(), new ArrayList<SwStdJobKeyword>());

        assertTrue(provider.isAvailable());
        assertTrue(provider.findByQuotaCode("Q-1").isEmpty());
    }

    /**
     * 服务返回 {@code null} 时按空集合处理，不抛 NPE。
     */
    @Test
    public void nullServiceResultShouldBeTreatedAsEmpty() {
        when(swStdJobRefService.loadAll()).thenReturn(null);
        when(swStdJobKeywordService.loadAll()).thenReturn(null);

        assertTrue(provider.isAvailable());
        assertTrue(provider.findByQuotaCode("Q-1").isEmpty());
    }

    /**
     * 服务抛异常时 {@code isAvailable()} 返回 {@code false}（不吞异常以外的处理）。
     */
    @Test
    public void loadFailureShouldMarkUnavailable() {
        when(swStdJobRefService.loadAll()).thenThrow(new IllegalStateException("db down"));

        assertFalse(provider.isAvailable());
    }
}
