package com.bw.test.material.support;

import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.biz.material.service.ISwMaterialPriceRefService;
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
 * {@link LocalMaterialPriceProvider} 单元测试，覆盖设计 04 §3.3「缓存键 / 并发与幂等」
 * 与 §11.1 的 {@code sw:matprice:all} 缓存口径。
 *
 * <p><b>覆盖点</b>：缓存键名与 TTL 常量口径、首次加载后命中缓存不再查库、
 * {@link LocalMaterialPriceProvider#evictCache()} 后重新加载、空库判定为不可用、
 * 查询异常时降级为空集合不抛出、候选查询的入参守卫。</p>
 *
 * @author 开发工程师
 */
public class LocalMaterialPriceProviderTest {

    /** 价格库只读服务替身。 */
    @Mock
    private ISwMaterialPriceRefService swMaterialPriceRefService;

    /** 被测对象（Mockito 注入 mock 服务）。 */
    @InjectMocks
    private LocalMaterialPriceProvider provider;

    /**
     * 初始化 Mockito 注解。
     */
    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    /**
     * 缓存键与 TTL 必须与设计 §3.3 / §11.1 逐字一致，且不与 03 的 sw:stdjob:all 同名。
     */
    @Test
    public void shouldKeepCacheKeyAndTtlAlignedWithDesign() {
        assertEquals("缓存键必须为 sw:matprice:all", "sw:matprice:all",
                LocalMaterialPriceProvider.CACHE_KEY_SW_MATPRICE_ALL);
        assertEquals("TTL 必须为 1 小时", 60L * 60L * 1000L,
                LocalMaterialPriceProvider.CACHE_TTL_MILLIS);
    }

    /**
     * 首次加载查一次库，第二次命中缓存不再查库（设计 §3.3 性能要求②）。
     */
    @Test
    public void shouldCacheSnapshotAcrossCalls() {
        List<SwMaterialPriceRef> lib = Collections.singletonList(price("变压器", "油浸式", "35kV"));
        when(swMaterialPriceRefService.loadAll()).thenReturn(lib);

        List<SwMaterialPriceRef> first = provider.loadAll();
        List<SwMaterialPriceRef> second = provider.loadAll();

        assertEquals("首次加载应返回库内容", 1, first.size());
        assertEquals("第二次应命中缓存", 1, second.size());
        verify(swMaterialPriceRefService, times(1)).loadAll();
    }

    /**
     * {@code evictCache()} 后再加载必须重新查库（两库同步后主动失效的口径）。
     */
    @Test
    public void shouldReloadAfterEvict() {
        when(swMaterialPriceRefService.loadAll()).thenReturn(
                Collections.singletonList(price("变压器", "油浸式", "35kV")));

        provider.loadAll();
        provider.evictCache();
        provider.loadAll();

        verify(swMaterialPriceRefService, times(2)).loadAll();
    }

    /**
     * 空库判定为不可用（UC-002「价格库不可用」的判定入口）。
     */
    @Test
    public void shouldReportUnavailableWhenLibEmpty() {
        when(swMaterialPriceRefService.loadAll()).thenReturn(new ArrayList<SwMaterialPriceRef>());

        assertFalse("空库应判定为不可用", provider.isAvailable());
    }

    /**
     * 有数据时判定为可用。
     */
    @Test
    public void shouldReportAvailableWhenLibHasRows() {
        when(swMaterialPriceRefService.loadAll()).thenReturn(
                Collections.singletonList(price("变压器", "油浸式", "35kV")));

        assertTrue("有数据应判定为可用", provider.isAvailable());
    }

    /**
     * 查询异常时降级为空集合且不抛出——保证「不落部分结果」由上层事务回滚控制，
     * 而不是让异常冒到 Controller 变成 500。
     */
    @Test
    public void shouldDegradeToEmptyWhenLoadFails() {
        when(swMaterialPriceRefService.loadAll())
                .thenThrow(new IllegalStateException("数据库连接失败"));

        List<SwMaterialPriceRef> actual = provider.loadAll();

        assertNotNull("异常时不得返回 null", actual);
        assertTrue("异常时应降级为空集合", actual.isEmpty());
        assertFalse("降级后应判定为不可用", provider.isAvailable());
    }

    /**
     * 候选查询：大类为空时直接返回空集合，不查库。
     */
    @Test
    public void shouldSkipCandidatesWhenCategoryL1Blank() {
        assertTrue(provider.candidates(null, "油浸式").isEmpty());
        assertTrue(provider.candidates("  ", "油浸式").isEmpty());
        verify(swMaterialPriceRefService, times(0)).queryCandidates(null, "油浸式");
    }

    /**
     * 候选查询：正常委托给服务层。
     */
    @Test
    public void shouldDelegateCandidatesToService() {
        List<SwMaterialPriceRef> rows = Arrays.asList(
                price("变压器", "油浸式", "35kV"), price("变压器", "油浸式", "110kV"));
        when(swMaterialPriceRefService.queryCandidates("变压器", "油浸式")).thenReturn(rows);

        List<SwMaterialPriceRef> actual = provider.candidates("变压器", "油浸式");

        assertEquals("应返回两条候选", 2, actual.size());
        verify(swMaterialPriceRefService, times(1)).queryCandidates("变压器", "油浸式");
    }

    /**
     * 构造价格库记录。
     *
     * @param l1   大类
     * @param l2   小类
     * @param spec 规格型号
     * @return 价格库记录
     */
    private SwMaterialPriceRef price(String l1, String l2, String spec) {
        SwMaterialPriceRef ref = new SwMaterialPriceRef();
        ref.setId("id-" + spec);
        ref.setCategoryL1(l1);
        ref.setCategoryL2(l2);
        ref.setSpecModel(spec);
        ref.setMaterialName(l1 + " / " + l2 + " / " + spec);
        ref.setUnit("台");
        ref.setStdPrice(new BigDecimal("1000"));
        return ref;
    }
}
