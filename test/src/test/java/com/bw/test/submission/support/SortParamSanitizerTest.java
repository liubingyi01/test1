package com.bw.test.submission.support;

import com.bw.biz.submission.model.SwProject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

/**
 * {@link SortParamSanitizer} 单元测试，覆盖「覆盖 {@code ExtendController#load} 后
 * 必须补齐的排序参数白名单」这条隐式契约。
 *
 * <p><b>被测风险</b>：Mapper 的排序段为 {@code ORDER BY ${sortName} ${sortOrder}}，
 * {@code ${}} 原样拼接。框架 {@code checkOrderBySelf} 原本拦截非法值，覆盖 {@code load}
 * 后该链路不再执行，故本类必须独立把它拦住。</p>
 *
 * <p>用例覆盖：注入串拒绝、非白名单字段拒绝、合法字段转换、排序方向白名单、
 * 空值放行（走默认排序）。</p>
 *
 * @author 开发工程师
 */
public class SortParamSanitizerTest {

    /** 被测对象。 */
    private final SortParamSanitizer sanitizer = new SortParamSanitizer();

    /**
     * 🔴 核心回归用例：{@code sortName} 传注入串必须被拒绝，不得透传到 Mapper。
     *
     * <p>该串若被拼进 {@code ORDER BY}，等价于执行任意 SQL。</p>
     */
    @Test
    public void shouldRejectSqlInjectionInSortName() {
        SwProject model = new SwProject();
        model.setSortName("id; DROP TABLE t_sw_project--");

        try {
            sanitizer.sanitize(model, SwProject.class);
            fail("注入串必须被拒绝");
        } catch (IllegalArgumentException expected) {
            // 期望：明确拒绝，且模型上的 sortName 保持原值不被改写成列名
            assertEquals("id; DROP TABLE t_sw_project--", model.getSortName());
        }
    }

    /**
     * 其它常见注入变体同样必须被拒绝。
     */
    @Test
    public void shouldRejectOtherInjectionVariants() {
        String[] payloads = new String[]{
                "id--",
                "(select 1)",
                "1=1",
                "create_time desc, (select sleep(5))",
                "t.id; DROP TABLE x"
        };
        for (String payload : payloads) {
            SwProject model = new SwProject();
            model.setSortName(payload);
            try {
                sanitizer.sanitize(model, SwProject.class);
                fail("注入串必须被拒绝：" + payload);
            } catch (IllegalArgumentException expected) {
                // 期望拒绝
            }
        }
    }

    /**
     * 合法字段应被转换成 {@code t.UPPER_SNAKE} 形式，与 Mapper 的表别名对齐。
     */
    @Test
    public void shouldConvertLegalFieldToColumn() {
        SwProject model = new SwProject();
        model.setSortName("createTime");
        model.setSortOrder("desc");

        sanitizer.sanitize(model, SwProject.class);

        assertEquals("t.CREATE_TIME", model.getSortName());
        assertEquals("desc", model.getSortOrder());
    }

    /**
     * 父类 {@code BaseModel} 提供的字段同样在白名单内（覆盖 {@code pageSize} 之类）。
     */
    @Test
    public void shouldAcceptFieldFromBaseModel() {
        SwProject model = new SwProject();
        model.setSortName("pageSize");

        sanitizer.sanitize(model, SwProject.class);

        assertEquals("t.PAGE_SIZE", model.getSortName());
    }

    /**
     * 排序方向只允许 asc / desc，其它值必须拒绝。
     */
    @Test
    public void shouldRejectIllegalSortOrder() {
        SwProject model = new SwProject();
        model.setSortOrder("desc; DROP TABLE x");

        try {
            sanitizer.sanitize(model, SwProject.class);
            fail("非法排序方向必须被拒绝");
        } catch (IllegalArgumentException expected) {
            // 期望拒绝
        }
    }

    /**
     * 排序方向大小写不敏感，并归一到小写。
     */
    @Test
    public void shouldNormalizeSortOrderCaseInsensitively() {
        SwProject model = new SwProject();
        model.setSortName("projectName");
        model.setSortOrder("DESC");

        sanitizer.sanitize(model, SwProject.class);

        assertEquals("desc", model.getSortOrder());
        assertEquals("t.PROJECT_NAME", model.getSortName());
    }

    /**
     * 未设置排序字段时放行：{@code sortName} 保持空，Mapper 走默认
     * {@code ORDER BY t.create_time DESC} 分支。
     *
     * <p>注意 {@code BaseModel} 构造器已把 {@code sortOrder} 预置为 {@code "asc"}，
     * 故此处只断言 {@code sortName} 为空，并对预置值做合法性归一。</p>
     */
    @Test
    public void shouldPassThroughWhenNoSortParams() {
        SwProject model = new SwProject();

        sanitizer.sanitize(model, SwProject.class);

        assertNull(model.getSortName());
        // BaseModel 默认 sortOrder = "asc"，属合法值，应被保留
        assertEquals("asc", model.getSortOrder());
    }

    /**
     * 入参模型为 {@code null} 时直接返回，不抛异常。
     */
    @Test
    public void shouldIgnoreNullModel() {
        sanitizer.sanitize(null, SwProject.class);
    }
}
