package com.bw.test.submission.support;

import com.bw.core.model.BaseModel;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 排序参数净化器，复现框架 {@code ExtendController#checkOrderBySelf} 的入参白名单校验。
 *
 * <p><b>为什么需要它</b>：Mapper 的排序段是 {@code ORDER BY ${sortName} ${sortOrder}}，
 * {@code ${}} 为原样拼接（非 {@code #{}} 预编译）。框架原本在 {@code load()} 取数前调用
 * {@code buildQueryInfo} → {@code checkOrderBySelf} 完成两道白名单校验；一旦子类覆盖了
 * {@code load} 并直接委托业务层，这条校验链就被绕过，{@code sortName} 可被拼进任意 SQL 片段。
 * 因此覆盖方必须显式补齐这道契约——本类即该契约的载体。</p>
 *
 * <p><b>校验规则（与框架一致）</b>：</p>
 * <ol>
 *   <li>{@code sortOrder} 非空时必须为 {@code asc} / {@code desc}（大小写不敏感），否则拒绝；</li>
 *   <li>{@code sortName} 非空时必须命中实体（含父类）的反射字段名，否则拒绝；</li>
 *   <li>命中后按框架同款规则转成 {@code t.UPPER_SNAKE} 形式（如 {@code createTime} →
 *       {@code t.CREATE_TIME}），与 Mapper 中的表别名 {@code t} 对齐。</li>
 * </ol>
 *
 * <p><b>拒绝方式</b>：抛 {@link IllegalArgumentException} 并给出明确原因，由调用方转成
 * {@code BwResult.fail}。选择抛异常而非静默置空，是为了让非法入参可被审计发现——
 * 静默置空会让攻击尝试在日志里彻底消失。</p>
 *
 * <p><b>已知边界</b>：白名单是「实体字段名」而非「真实数据库列」。因此像
 * {@code qcStr} 这类仅存于 {@code BaseModel} 的辅助字段也能通过校验，最终拼出
 * 不存在的列并在 SQL 层报错。这与框架原行为一致，属功能性问题而非注入面，
 * 本类不额外收窄以免偏离框架语义。</p>
 *
 * <p><b>线程安全</b>：字段名缓存使用 {@link ConcurrentHashMap}，按实体类型缓存，
 * 首次计算后复用。</p>
 *
 * @author 开发工程师
 */
@Component
public class SortParamSanitizer {

    /** 允许的升序取值。 */
    private static final String ORDER_ASC = "asc";

    /** 允许的降序取值。 */
    private static final String ORDER_DESC = "desc";

    /** 排序字段前缀，与 Mapper 中的表别名一致。 */
    private static final String COLUMN_PREFIX = "t.";

    /** 实体类型 → 字段名集合（含父类），避免每次请求重复做反射。 */
    private final Map<Class<?>, List<String>> fieldCache = new ConcurrentHashMap<Class<?>, List<String>>();

    /**
     * 就地净化模型的排序参数。
     *
     * <p><b>作用</b>：校验通过后把 {@code sortName} 改写为 {@code t.UPPER_SNAKE} 形式，
     * 使 Mapper 的 {@code ${sortName}} 只可能拼出合法列名；校验不通过的参数直接拒绝。</p>
     *
     * <p><b>边界</b>：{@code model} 为 {@code null} 或不是 {@link BaseModel} 时直接返回；
     * 两个参数都为空时不改动（Mapper 会走默认排序分支）。</p>
     *
     * @param model 承载排序参数的模型，可为 {@code null}
     * @throws IllegalArgumentException {@code sortOrder} 非 asc/desc，或 {@code sortName} 不在字段集内
     */
    public void sanitize(BaseModel model) {
        if (model == null) {
            return;
        }
        sanitize(model, model.getClass());
    }

    /**
     * 就地净化模型排序参数，字段白名单按指定实体类型计算。
     *
     * @param model       承载排序参数的模型，可为 {@code null}
     * @param entityClass 用于计算字段白名单的实体类型，非空
     * @throws IllegalArgumentException 排序参数不合法
     */
    public void sanitize(BaseModel model, Class<?> entityClass) {
        if (model == null) {
            return;
        }
        String order = model.getSortOrder();
        if (order != null && !order.trim().isEmpty()) {
            if (!ORDER_ASC.equalsIgnoreCase(order.trim()) && !ORDER_DESC.equalsIgnoreCase(order.trim())) {
                throw new IllegalArgumentException("排序方向仅支持 asc / desc: " + order);
            }
            model.setSortOrder(order.trim().toLowerCase());
        }

        String name = model.getSortName();
        if (name == null || name.trim().isEmpty()) {
            return;
        }
        String trimmed = name.trim();
        if (!getFieldNames(entityClass).contains(trimmed)) {
            // 明确拒绝注入串：不落库、不进 Mapper
            throw new IllegalArgumentException("不支持的排序字段: " + trimmed);
        }
        // 与框架同款转换：camelCase → t.UPPER_SNAKE
        model.setSortName(COLUMN_PREFIX + trimmed.replaceAll("[A-Z]", "_$0").toUpperCase());
    }

    /**
     * 取实体（含全部父类）的字段名集合，结果按类型缓存。
     *
     * @param entityClass 实体类型，非空
     * @return 字段名列表，不会为 {@code null}
     */
    private List<String> getFieldNames(Class<?> entityClass) {
        List<String> cached = fieldCache.get(entityClass);
        if (cached != null) {
            return cached;
        }

        List<String> names = new ArrayList<String>();
        Class<?> current = entityClass;
        // 逐级上溯父类，覆盖 BaseModel 提供的 beginNum / pageSize / sortName 等字段
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                names.add(field.getName());
            }
            current = current.getSuperclass();
        }
        fieldCache.put(entityClass, names);
        return names;
    }
}
