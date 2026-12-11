package com.bw.test.submission.support;

/**
 * 分页口径统一工具：把「页码」折算成 SQL 行偏移（{@code beginNum}），供 S1~S5 各列表
 * AppService 复用（LARI-10 R1-1 整改；S6 侧 {@code SwResultAppService#normalizeBeginNum}
 * / {@code #pickPage} 为口径基准，本类与其语义一致，S6 保持原样不迁移）。
 *
 * <p><b>落点说明</b>：与 {@link SortParamSanitizer} 同属「分页契约守卫」且被多业务域
 * 共用，按仓内既有惯例（跨域技术工具放归属域 {@code {域}.support}，如
 * {@code submission.support.SortParamSanitizer} 被全部下游域引用）放在
 * {@code com.bw.test.submission.support}，不新设工程未约定的顶层包。</p>
 *
 * <p><b>为什么必须折算</b>：前端 {@code BwTable#urlFetch}
 * （web/src/components/system/BwTable/index.vue）只上送 {@code pageOffset}（1-based
 * 页码）+ {@code pageSize}，从不送 {@code beginNum}；框架
 * {@code com.bw.core.model.BaseModel} 还把 {@code beginNum} 标了
 * {@code @JsonIgnore}，JSON 绑定根本填不进来。把 {@code beginNum} 当页码读会恒得
 * {@code null} → 归一第 1 页 → 行偏移恒 0 → 翻页永远返回第 1 页。</p>
 *
 * <p><b>键名口径</b>：{@code pageOffset} 是框架 {@code BaseModel} 与 BwTable 的既有
 * 键名（S1~S5 实体模型上没有设计文档的 {@code pageNo} 键名，故本类不承载它）；
 * {@code beginNum} 的字段语义是 <b>SQL 行偏移</b>，与 Mapper
 * {@code LIMIT #{beginNum},#{pageSize}} 一致，只在页码停在第 1 页时作兜底
 * （供进程内调用方直传行偏移，前端不可能触发）。</p>
 *
 * @author 开发工程师
 */
public final class PageParamSupport {

    /**
     * 工具类禁止实例化。
     */
    private PageParamSupport() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    /**
     * 折算 SQL 行偏移——{@code pageOffset}（页码）优先，{@code beginNum} 仅作行偏移兜底。
     *
     * <p><b>优先级</b>：① {@code pageOffset > 1} 必然是前端 BwTable 的真实翻页 →
     * 行偏移 {@code = (pageOffset - 1) × pageSize}，此时 {@code beginNum} 被忽略；
     * ② 页码停在第 1 页（未传、或被框架 setter 归一为 1）时，{@code beginNum} 若给值
     * 则视为调用方直传的行偏移；③ 两者皆无给值 → 第 1 页，行偏移 0。
     * 非法值（负数）一律归 0，不允许把负偏移透传给 {@code LIMIT}。</p>
     *
     * @param pageOffset 框架页码（1-based），可为 {@code null}（{@code BaseModel}
     *                   默认值为 1，运行期通常非空）
     * @param beginNum   承载模型上已有的行偏移值，可为 {@code null}
     * @param pageSize   页大小（已由调用方归一到合法区间）
     * @return 非负 SQL 行偏移
     */
    public static int resolveRowOffset(Integer pageOffset, Integer beginNum, int pageSize) {
        if (pageOffset != null && pageOffset.intValue() > 1) {
            return (pageOffset.intValue() - 1) * pageSize;
        }
        if (beginNum == null || beginNum.intValue() < 0) {
            return 0;
        }
        return beginNum.intValue();
    }
}
