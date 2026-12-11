package com.bw.biz.material.service;

import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.core.service.IBaseService;

import java.util.List;

/**
 * 设备材料价格库只读映射业务接口（设计 04 §7.1 Service 层）。
 *
 * <p><b>作用</b>：在通用 CRUD 之上补充本模块特有的「全量预加载」「可用性判定」
 * 「候选查询」三类语义，供 {@code LocalMaterialPriceProvider} 与
 * {@code SwMaterialAppService} 调用。</p>
 *
 * <p><b>只读约束（BR-009）</b>：本接口的消费者只做读操作；本系统不向两库写入。</p>
 *
 * <p><b>输入输出语义</b>：返回列表无数据时为空集合，不返回 {@code null}；计数无数据返回 0。</p>
 *
 * @author 开发工程师
 */
public interface ISwMaterialPriceRefService extends IBaseService<SwMaterialPriceRef> {

    /**
     * 全量加载价格库映射，供内存中的名称模糊匹配使用（设计 §3.3 性能要求②）。
     *
     * @return 全量价格库记录；无数据时为空集合
     */
    List<SwMaterialPriceRef> loadAll();

    /**
     * 判定价格库是否可用（设计 §5.2.1 失败文案「设备材料价格库不可用」的判定入口）。
     *
     * @return {@code true} 表示价格库可读且有数据
     */
    boolean isAvailable();

    /**
     * 查询指定匹配口径下的候选价格库记录（设计 §5.2.6 材料候选查看）。
     *
     * @param categoryL1 大类，非空
     * @param categoryL2 小类，可为空
     * @return 候选记录；无命中时为空集合
     */
    List<SwMaterialPriceRef> queryCandidates(String categoryL1, String categoryL2);
}
