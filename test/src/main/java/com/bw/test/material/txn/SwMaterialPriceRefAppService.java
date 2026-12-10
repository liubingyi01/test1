package com.bw.test.material.txn;

import com.bw.biz.material.model.SwMaterialPriceRef;
import com.bw.biz.material.service.ISwMaterialPriceRefService;
import com.bw.core.dto.BwDicItems;
import com.bw.core.txn.BaseAppServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 设备材料价格库只读应用服务（{@code SwMaterialPriceRefController} 的框架装配层）。
 *
 * <p><b>作用</b>：框架 {@code ExtendController<T>} 强制要求子类提供
 * {@code IBaseAppService<T>}，而价格库在本模块是<b>只读</b>资源（BR-009）。
 * 本类存在的唯一目的是满足该类型约束，并<b>把写操作全部拒绝</b>，
 * 使「不向两库写入」成为可执行约束而不是口头约定。</p>
 *
 * <p><b>读路径说明</b>：价格库的 {@code load / index} 已在
 * {@code SwMaterialPriceRefController} 中覆盖为视图投影，不走本类的 {@code findPage}；
 * 但框架的 {@code add / edit / save / delete / update} 仍会经由本类，
 * 故这些方法<b>显式抛异常</b>而非静默成功——静默成功会让调用方误以为写入了。</p>
 *
 * <p><b>并发与幂等</b>：本类全部为拒绝型写操作 + 只读查询，不涉及事务与幂等。</p>
 *
 * @author 开发工程师
 */
@Service
public class SwMaterialPriceRefAppService extends BaseAppServiceImpl<SwMaterialPriceRef> {

    /** 只读拒绝文案（BR-009 口径，与 Controller 层保持一致）。 */
    static final String MSG_READ_ONLY = "设备材料价格库为只读引用，本系统不向两库写入";

    /** 价格库只读业务服务。 */
    @Autowired
    private ISwMaterialPriceRefService swMaterialPriceRefService;

    /**
     * 返回基类所需的 Service。
     *
     * @return 价格库只读 Service
     */
    @Override
    protected ISwMaterialPriceRefService getBaseService() {
        return swMaterialPriceRefService;
    }

    /**
     * 拒绝新增：价格库为只读引用（BR-009）。
     *
     * @param mainModel 请求模型
     * @throws UnsupportedOperationException 恒定抛出，本系统不向两库写入
     */
    @Override
    public void add(SwMaterialPriceRef mainModel) {
        throw new UnsupportedOperationException(MSG_READ_ONLY);
    }

    /**
     * 拒绝更新：价格库为只读引用（BR-009）。
     *
     * @param mainModel 请求模型
     * @throws UnsupportedOperationException 恒定抛出，本系统不向两库写入
     */
    @Override
    public void update(SwMaterialPriceRef mainModel) {
        throw new UnsupportedOperationException(MSG_READ_ONLY);
    }

    /**
     * 拒绝删除：价格库为只读引用（BR-009）。
     *
     * @param id 主键
     * @throws UnsupportedOperationException 恒定抛出，本系统不向两库写入
     */
    @Override
    public void delete(String id) {
        throw new UnsupportedOperationException(MSG_READ_ONLY);
    }

    /**
     * 拒绝批量删除：价格库为只读引用（BR-009）。
     *
     * @param tIds 主键集合
     * @throws UnsupportedOperationException 恒定抛出，本系统不向两库写入
     */
    @Override
    public void delete(List<String> tIds) {
        throw new UnsupportedOperationException(MSG_READ_ONLY);
    }

    /**
     * 返回字典项：价格库查询页三个筛选字段均为文本输入（设计 §6.2 场景 3），
     * 无下拉数据源，故返回空列表（保持框架链路一致）。
     *
     * @param method 调用来源方法名
     * @param mainModel 当前模型
     * @return 空字典项列表（非 {@code null}）
     */
    @Override
    public List<BwDicItems> getDics(String method, SwMaterialPriceRef mainModel) {
        return new ArrayList<BwDicItems>();
    }
}
