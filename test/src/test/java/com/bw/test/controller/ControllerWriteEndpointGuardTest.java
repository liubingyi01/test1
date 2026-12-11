package com.bw.test.controller;

import com.bw.biz.compare.model.SwCompareDetail;
import com.bw.biz.compare.model.SwCompareSummary;
import com.bw.biz.material.model.SwMaterialItem;
import com.bw.biz.matchjob.model.SwJobMatch;
import com.bw.biz.matchjob.model.SwStdJobRef;
import com.bw.core.dto.IdsReq;
import com.bw.framework.dto.BwResult;
import com.bw.test.compare.controller.SwCompareDetailController;
import com.bw.test.compare.controller.SwCompareSummaryController;
import com.bw.test.material.controller.SwMaterialItemController;
import com.bw.test.matchjob.controller.SwJobMatchController;
import com.bw.test.matchjob.controller.SwStdJobRefController;
import org.junit.Test;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 写端点治理守护测试（LARI-10 R1-2 完成判据 ②「静态覆写核对」的机器版）。
 *
 * <p><b>作用</b>：框架基类 {@code ExtendController}（javap 实证 bw-core-crud-3.3.0.jar）
 * 公开继承 {@code add / save / delete / deleteBatch / edit / update} 六个标注
 * {@code @RequestMapping(POST)} 的写端点。本分支 5 个引擎表 Controller 必须逐一覆写并拒绝，
 * 且覆写路径在全应用内不得互相重叠——否则同 path + 同 POST 注册到两个 bean，
 * Spring 启动期直接 ambiguous mapping。仓内没有 {@code @SpringBootTest}，该风险无法靠
 * 上下文冒烟暴露，故用反射做零依赖的静态断言，任何人回退覆写都会在本测试上失败。</p>
 *
 * <p><b>断言口径</b>：① 6 个写方法在 5 个 Controller 上均已声明（declaring class 为
 * Controller 本身而非框架基类）；② 每个覆写方法自带 {@code @PostMapping}（不依赖基类注解）；
 * ③「类级前缀 + 方法级路径」组成的有效路径 30 条全局唯一；④ compare 两个 Controller 的
 * 有效路径分别落在 {@code /compare/detail/} 与 {@code /compare/summary/} 段下，互不重叠；
 * ⑤ 拒绝方法不触达任何依赖即返回失败态。</p>
 *
 * @author 开发工程师
 */
public class ControllerWriteEndpointGuardTest {

    /** 框架基类公开继承的 6 个写方法名。 */
    private static final String[] WRITE_METHODS = {"add", "save", "delete", "deleteBatch", "edit", "update"};

    /** 治理范围内 5 个 Controller 及其泛型实体类型（deleteBatch 参数统一为 IdsReq）。 */
    private static final Class<?>[][] TARGETS = {
            {SwCompareDetailController.class, SwCompareDetail.class},
            {SwCompareSummaryController.class, SwCompareSummary.class},
            {SwJobMatchController.class, SwJobMatch.class},
            {SwStdJobRefController.class, SwStdJobRef.class},
            {SwMaterialItemController.class, SwMaterialItem.class},
    };

    /**
     * 判据①：5 Controller × 6 写方法全部声明在 Controller 自身。
     *
     * <p>declaring class 若回退为 {@code ExtendController}，该端点就会以基类实现注册成
     * 真实单行写入口（B-2 缺陷本体），本断言即失败。</p>
     */
    @Test
    public void allInheritedWriteMethodsMustBeOverriddenByController() throws Exception {
        for (Class<?>[] target : TARGETS) {
            Class<?> controller = target[0];
            Class<?> model = target[1];
            for (String name : WRITE_METHODS) {
                Class<?> paramType = "deleteBatch".equals(name) ? IdsReq.class : model;
                Method method = controller.getMethod(name, paramType);
                assertSame(controller.getSimpleName() + "." + name
                        + " 必须被本 Controller 覆写（未覆写＝框架写端点原样注册）",
                        controller, method.getDeclaringClass());
            }
        }
    }

    /**
     * 判据②③：覆写方法自带 {@code @PostMapping}，且 30 条有效路径全局唯一。
     *
     * <p>有效路径 = 类级 {@code @RequestMapping} 前缀 + 方法级 {@code @PostMapping} 值。
     * 唯一性即等价于「不存在同 path + 同 POST 的双注册」，直接对应启动期
     * ambiguous mapping 风险的消除证明。</p>
     */
    @Test
    public void writeEndpointEffectivePathsMustBeGloballyUnique() throws Exception {
        Set<String> effectivePaths = new LinkedHashSet<String>();
        for (Class<?>[] target : TARGETS) {
            Class<?> controller = target[0];
            Class<?> model = target[1];
            String prefix = controller.getAnnotation(RequestMapping.class).value()[0];
            for (String name : WRITE_METHODS) {
                Class<?> paramType = "deleteBatch".equals(name) ? IdsReq.class : model;
                Method method = controller.getMethod(name, paramType);
                PostMapping postMapping = method.getAnnotation(PostMapping.class);
                assertNotNull(controller.getSimpleName() + "." + name
                        + " 覆写后必须自带 @PostMapping（不依赖基类注解路径）", postMapping);
                assertTrue("覆写路径必须唯一，否则 Spring 启动期 ambiguous mapping："
                                + prefix + postMapping.value()[0],
                        effectivePaths.add(prefix + postMapping.value()[0]));
            }
        }
        assertTrue("5 Controller × 6 写方法应恰有 30 条有效路径", effectivePaths.size() == 30);
    }

    /**
     * 判据④：{@code /compare} 前缀下两个 Controller 的写路径必须分段隔离。
     *
     * <p>B-2 的启动风险专指明细与汇总两个 Controller 共用裸前缀 {@code /compare} 的场景：
     * 覆写后明细必须全部落在 {@code /compare/detail/}、汇总必须全部落在
     * {@code /compare/summary/}，任何一条漂回裸 {@code /compare/xxx.do} 都会复活双注册。</p>
     */
    @Test
    public void compareWritePathsMustBeSplitIntoDisjointSegments() throws Exception {
        assertWritePathSegment(SwCompareDetailController.class, SwCompareDetail.class, "/compare/detail/");
        assertWritePathSegment(SwCompareSummaryController.class, SwCompareSummary.class, "/compare/summary/");
    }

    /**
     * 判据⑤：拒绝方法不触达任何注入依赖即返回失败态（不抛 500）。
     *
     * <p>用未注入任何协作者的裸实例直接调用：若实现误走了 AppService / Mapper 链路，
     * 这里会 NPE 而不是统一失败态，说明「拒绝」没有真正挡在接口边界。</p>
     */
    @Test
    public void rejectionMethodsMustReturnFailStateWithoutAnyDependency() throws Exception {
        for (Class<?>[] target : TARGETS) {
            Class<?> controller = target[0];
            Class<?> model = target[1];
            Object instance = controller.getDeclaredConstructor().newInstance();
            for (String name : WRITE_METHODS) {
                Class<?> paramType = "deleteBatch".equals(name) ? IdsReq.class : model;
                Method method = controller.getMethod(name, paramType);
                BwResult result = (BwResult) method.invoke(instance, new Object[]{null});
                assertNotNull(controller.getSimpleName() + "." + name + " 必须返回统一结果包装", result);
                assertNotEquals(controller.getSimpleName() + "." + name + " 必须是失败态",
                        BwResult.SUCCESS, result.getCode());
            }
        }
    }

    /**
     * 断言指定 Controller 的 6 个覆写写端点有效路径全部以约定段前缀开头。
     *
     * @param controller 被测 Controller 类型
     * @param model      泛型实体类型（deleteBatch 除外）
     * @param segment    约定的段前缀（如 {@code /compare/detail/}）
     * @throws Exception 反射失败
     */
    private void assertWritePathSegment(Class<?> controller, Class<?> model, String segment) throws Exception {
        String prefix = controller.getAnnotation(RequestMapping.class).value()[0];
        for (String name : WRITE_METHODS) {
            Class<?> paramType = "deleteBatch".equals(name) ? IdsReq.class : model;
            Method method = controller.getMethod(name, paramType);
            String path = prefix + method.getAnnotation(PostMapping.class).value()[0];
            assertTrue(controller.getSimpleName() + " 的写端点路径应隔离在 " + segment + " 段下: " + path,
                    path.startsWith(segment));
        }
    }
}
