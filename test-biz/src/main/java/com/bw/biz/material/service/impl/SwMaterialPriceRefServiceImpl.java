package com.bw.biz.material.service.impl;

import com.bw.biz.material.dao.SwMaterialPriceRefDaoImpl;
import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.biz.material.service.ISwMaterialPriceRefService;
import com.bw.core.dao.IBaseDao;
import com.bw.core.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 设备材料价格库只读映射业务服务实现，基于 {@link BaseServiceImpl} 复用通用 CRUD。
 *
 * <p><b>作用</b>：把价格库维度的全量加载、可用性判定与候选查询委托给
 * {@link SwMaterialPriceRefDaoImpl}，供 {@code LocalMaterialPriceProvider} 装配缓存、
 * {@code SwMaterialAppService} 编排匹配。</p>
 *
 * <p><b>边界</b>：本实现<b>不做缓存</b>——缓存（{@code sw:matprice:all}）在
 * {@code LocalMaterialPriceProvider} 里做，这样 DAO / Service 保持无状态，
 * 便于单测直接替换。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwMaterialPriceRefServiceImpl extends BaseServiceImpl<SwMaterialPriceRef>
        implements ISwMaterialPriceRefService {

    /** 设备材料价格库数据访问对象，由 Spring 注入。 */
    @Autowired
    private SwMaterialPriceRefDaoImpl swMaterialPriceRefDao;

    /**
     * 返回基类所需的 DAO，供 {@link BaseServiceImpl} 的通用方法使用。
     *
     * @return 价格库 DAO
     */
    @Override
    protected IBaseDao<SwMaterialPriceRef> getBaseDao() {
        return swMaterialPriceRefDao;
    }

    /**
     * 全量加载价格库映射（设计 §3.3 性能要求②）。
     *
     * @return 全量价格库记录；无数据时为空集合（非 {@code null}）
     */
    @Override
    public List<SwMaterialPriceRef> loadAll() {
        List<SwMaterialPriceRef> rows = swMaterialPriceRefDao.selectAll();
        return rows == null ? Collections.<SwMaterialPriceRef>emptyList() : rows;
    }

    /**
     * 判定价格库是否可用。
     *
     * <p><b>判定口径</b>：表可读且<b>至少有一条记录</b>才算可用。实现方式为
     * {@code COUNT(*)} 而非加载全表，避免可用性探测本身成为性能负担。</p>
     *
     * @return {@code true} 表示价格库可读且有数据
     */
    @Override
    public boolean isAvailable() {
        return swMaterialPriceRefDao.countAll() > 0;
    }

    /**
     * 查询指定匹配口径下的候选价格库记录（设计 §5.2.6）。
     *
     * @param categoryL1 大类，非空；为空时返回空集合
     * @param categoryL2 小类，可为空
     * @return 候选记录；无命中时为空集合
     */
    @Override
    public List<SwMaterialPriceRef> queryCandidates(String categoryL1, String categoryL2) {
        if (categoryL1 == null || categoryL1.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<SwMaterialPriceRef> rows = swMaterialPriceRefDao.selectCandidates(categoryL1, categoryL2);
        return rows == null ? Collections.<SwMaterialPriceRef>emptyList() : rows;
    }
}
