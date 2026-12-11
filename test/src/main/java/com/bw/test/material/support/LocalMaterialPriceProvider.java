package com.bw.test.material.support;

import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.biz.material.service.ISwMaterialPriceRefService;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 本地价格库数据源适配器——读 {@code t_sw_material_price_ref}，实现
 * {@link MaterialPriceProvider}（设计 04 §7.1「数据源适配器」）。
 *
 * <p><b>作用</b>：两库未接入前的默认实现。在 {@link ISwMaterialPriceRefService} 之上
 * 加一层进程内缓存 {@code sw:matprice:all}，把「每个工程都全量查库」的次数降到
 * 「每个 TTL 周期一次」（设计 §3.3 性能要求②、§11.1 缓存键行）。</p>
 *
 * <p><b>缓存设计（逐条对齐设计 §3.3「并发与幂等」⑥）</b>：</p>
 * <ul>
 *   <li><b>键名</b> {@link #CACHE_KEY_SW_MATPRICE_ALL} = {@code sw:matprice:all}，
 *       与 03 模块的 {@code sw:stdjob:all} <b>并列但不同名</b>，不覆盖既有缓存；</li>
 *   <li><b>TTL</b> 1 小时（{@link #CACHE_TTL_MILLIS}），两库接入后可由同步任务主动 evict；</li>
 *   <li><b>并发</b> 单节点语义：{@code synchronized} + 双重检查，避免并发首载重复查库；
 *       多节点各自加载只读数据，幂等无副作用。</li>
 * </ul>
 *
 * <p><b>失败语义</b>：价格库不可用（空库 / 查询异常）时 {@link #isAvailable()} 返回
 * {@code false}、{@link #loadAll()} 返回空集合，<b>不抛异常</b>；由
 * {@code SwMaterialAppService} 据此抛业务异常并回滚，保证「不落部分匹配结果」。</p>
 *
 * <p><b>缓存键常量说明</b>：项目既有 `ehCache` 能力未在本工程启用业务级 CacheManager，
 * 故本实现用<b>进程内受控缓存</b>落地同一语义（键名、TTL、并发要求逐条一致），
 * 避免为引入分布式缓存而改写 `application.yml`（本切片明令禁止改配置）。
 * 两库接入与集群化后，把本字段替换为 `ehCache` 操作即可，接口不变。</p>
 *
 * @author 开发工程师
 */
@Component
public class LocalMaterialPriceProvider implements MaterialPriceProvider {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(LocalMaterialPriceProvider.class);

    /** 缓存键：设备材料价格库全量映射（设计 §11.1 缓存键行，与 03 的 sw:stdjob:all 并列不同名）。 */
    public static final String CACHE_KEY_SW_MATPRICE_ALL = "sw:matprice:all";

    /** 缓存 TTL：1 小时（设计 §3.3 缓存键行 / §14 第 5 项）。 */
    public static final long CACHE_TTL_MILLIS = 60L * 60L * 1000L;

    /** 价格库只读服务。 */
    @Autowired
    private ISwMaterialPriceRefService swMaterialPriceRefService;

    /** 缓存快照：全量价格库记录，{@code null} 表示尚未加载。 */
    private volatile List<SwMaterialPriceRef> cachedSnapshot;

    /** 缓存过期时间戳（epoch millis），0 表示未加载。 */
    private volatile long cachedAt;

    /**
     * 全量加载价格库（带 {@code sw:matprice:all} 缓存的读取入口）。
     *
     * <p><b>并发语义</b>：双重检查加锁；命中未过期快照时直接返回，避免每次匹配都查库。
     * 返回的列表是<b>只读共享快照</b>，调用方不得修改。</p>
     *
     * <p><b>失败语义</b>：底层查询抛异常时记录告警并返回空集合，由
     * {@link #isAvailable()} 与上层共同判定价格库不可用。</p>
     *
     * @return 全量价格库记录；库不可用或空库时返回空集合
     */
    @Override
    public List<SwMaterialPriceRef> loadAll() {
        List<SwMaterialPriceRef> snapshot = cachedSnapshot;
        if (snapshot != null && !isExpired()) {
            return snapshot;
        }
        synchronized (this) {
            if (cachedSnapshot != null && !isExpired()) {
                return cachedSnapshot;
            }
            try {
                List<SwMaterialPriceRef> loaded = swMaterialPriceRefService.loadAll();
                List<SwMaterialPriceRef> safe = loaded == null
                        ? Collections.<SwMaterialPriceRef>emptyList()
                        : Collections.unmodifiableList(loaded);
                cachedSnapshot = safe;
                cachedAt = System.currentTimeMillis();
                LOG.info("价格库缓存加载完成 key=" + CACHE_KEY_SW_MATPRICE_ALL
                        + ", 记录数=" + safe.size());
                return safe;
            } catch (RuntimeException e) {
                // 价格库不可用：清空快照，避免把旧数据当可用
                cachedSnapshot = null;
                cachedAt = 0L;
                LOG.error("价格库缓存加载失败 key=" + CACHE_KEY_SW_MATPRICE_ALL
                        + ", 原因=" + e.getMessage());
                return Collections.emptyList();
            }
        }
    }

    /**
     * 判定价格库是否可用（UC-002 异常处理「设备材料价格库不可用」的判定入口）。
     *
     * <p><b>判定口径</b>：全量加载结果非空即认为可用——空库与不可用对业务是同一种后果
     * （无法匹配），故不区分，避免下游出现「可用但匹配不上」的误导性状态。</p>
     *
     * @return {@code true} 表示价格库可读且有数据
     */
    @Override
    public boolean isAvailable() {
        return !loadAll().isEmpty();
    }

    /**
     * 查询某匹配口径下的候选价格库记录（设计 §5.2.6）。
     *
     * <p><b>不使用缓存</b>：候选查看是低频人工操作，且需要与库中实时数据一致，
     * 直查数据库更合适。</p>
     *
     * @param categoryL1 大类，非空；为空时返回空集合
     * @param categoryL2 小类，可为空
     * @return 候选记录；无命中或查询异常时为空集合
     */
    @Override
    public List<SwMaterialPriceRef> candidates(String categoryL1, String categoryL2) {
        if (categoryL1 == null || categoryL1.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            List<SwMaterialPriceRef> rows = swMaterialPriceRefService.queryCandidates(categoryL1, categoryL2);
            return rows == null ? Collections.<SwMaterialPriceRef>emptyList() : rows;
        } catch (RuntimeException e) {
            LOG.error("价格库候选查询失败 categoryL1=" + categoryL1 + ", 原因=" + e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 主动清除缓存，供两库同步任务在数据变更后调用（设计 §12.1 风险 6 的缓解措施）。
     *
     * <p><b>边界</b>：只清本实例的进程内快照；多节点部署时各节点需各自调用，
     * 或按设计 §14 第 5 项缩短 TTL。</p>
     */
    public void evictCache() {
        synchronized (this) {
            cachedSnapshot = null;
            cachedAt = 0L;
            LOG.info("价格库缓存已清除 key=" + CACHE_KEY_SW_MATPRICE_ALL);
        }
    }

    /**
     * 判定缓存是否已过期。
     *
     * @return {@code true} 表示需要重新加载
     */
    private boolean isExpired() {
        return System.currentTimeMillis() - cachedAt > CACHE_TTL_MILLIS;
    }
}
