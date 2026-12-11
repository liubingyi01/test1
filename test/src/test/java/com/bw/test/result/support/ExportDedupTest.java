package com.bw.test.result.support;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link ExportDedup} 单元测试，覆盖设计 06 §3.3「并发与幂等」⑥：同一用户同参数的连点只起一个后台任务。
 *
 * <p><b>覆盖点</b>：{@code tryBind} 占键成功返回<b>空</b>（源码契约：返回 {@code null} 表示「本次独占，
 * 请起任务」；返回非空则是既有任务 ID，调用方直接复用而不重复起任务）；同用户同参数在途时返回<b>已存在</b>
 * 的任务 ID；同一任务 ID 重入不被判成他人占用（幂等）；不同用户互不影响（各自一份键空间）；
 * 用户为空 / 参数哈希为空时不去重且不留键；{@code release} 释放后可再次绑定新任务，
 * 且只删自己那把键（不误删后来者）；{@code rebind} 用新任务覆盖旧键（旧任务已失败或结果失效的场景）；
 * {@code paramHash} 对同输入稳定、对不同输入不同、对参数顺序敏感、分隔符防「AB+C」与「A+BC」撞哈希、
 * null 参数按空串参与。</p>
 *
 * <p><b>测试替身策略</b>：不打桩——被测类是进程内 {@code ConcurrentHashMap}，
 * 通过「第二次占键的返回值」这一可观察结果反推键状态，不依赖反射读私有字段。</p>
 *
 * @author 开发工程师
 */
public class ExportDedupTest {

    /** 被测对象。 */
    private ExportDedup dedup;

    /** 参与哈希的导出参数示例（范围 + 工程 ID + 筛选态）。 */
    private String paramHash;

    /**
     * 每个用例使用全新的去重器实例，避免用例间共享键空间造成串扰。
     */
    @Before
    public void setUp() {
        dedup = new ExportDedup();
        paramHash = ExportDedup.paramHash("FILTERED", "P1,P2", "OVER_THRESHOLD");
    }

    /**
     * 首次占键成功：返回 {@code null}，调用方据此启动后台任务。
     */
    @Test
    public void shouldReturnNullWhenFirstBindSucceeds() {
        assertNull(dedup.tryBind("u1", paramHash, "task-1"));
    }

    /**
     * 同用户同参数仍有任务在途时，返回<b>已存在</b>的任务 ID 而不是新任务 ID——
     * 接口据此幂等返回同一 {@code taskId}，前端不会拿到两份重复文件。
     */
    @Test
    public void shouldReturnExistingTaskIdForSameUserAndParams() {
        dedup.tryBind("u1", paramHash, "task-1");

        assertEquals("task-1", dedup.tryBind("u1", paramHash, "task-2"));
    }

    /**
     * 同用户同参数下重复用<b>同一个</b>任务 ID 占键视为幂等重入（返回 {@code null}），
     * 不能被自己挡住导致任务永远起不来。
     */
    @Test
    public void shouldTreatSameTaskIdRebindAsIdempotent() {
        dedup.tryBind("u1", paramHash, "task-1");

        assertNull(dedup.tryBind("u1", paramHash, "task-1"));
    }

    /**
     * 不同用户即使参数完全相同也各自占键成功（去重键含用户维度，不跨用户屏蔽导出）。
     */
    @Test
    public void shouldNotDedupAcrossUsers() {
        dedup.tryBind("u1", paramHash, "task-1");

        assertNull(dedup.tryBind("u2", paramHash, "task-2"));
        assertEquals("task-1", dedup.tryBind("u1", paramHash, "task-3"));
        assertEquals("task-2", dedup.tryBind("u2", paramHash, "task-4"));
    }

    /**
     * 参数不同（如换了筛选条件）不视为重复任务。
     */
    @Test
    public void shouldBindDifferentParamsIndependently() {
        dedup.tryBind("u1", paramHash, "task-1");

        String otherHash = ExportDedup.paramHash("ALL");
        assertNull(dedup.tryBind("u1", otherHash, "task-2"));
    }

    /**
     * 取不到用户（非 Web 线程 / 定时任务）时不去重且<b>不留键</b>：
     * 若留键，后续同样取不到用户的导出会被永久挡住。
     */
    @Test
    public void shouldSkipDedupWhenUserMissing() {
        assertNull(dedup.tryBind(null, paramHash, "task-1"));
        assertNull(dedup.tryBind("   ", paramHash, "task-2"));
        assertNull(dedup.tryBind("", paramHash, "task-3"));
        assertNull("空白用户未留键，第三次仍应占键成功", dedup.tryBind("  ", paramHash, "task-4"));
    }

    /**
     * 参数哈希为空时不去重（无法构造稳定键），且不抛异常。
     */
    @Test
    public void shouldSkipDedupWhenParamHashNull() {
        assertNull(dedup.tryBind("u1", null, "task-1"));
        assertNull(dedup.tryBind("u1", null, "task-2"));
    }

    /**
     * 任务结束后释放键，下一次同参数请求可重新导出——设计要防的是「并发重复」，
     * 不是「禁止用户重复导出」。
     */
    @Test
    public void shouldAllowNewTaskAfterRelease() {
        dedup.tryBind("u1", paramHash, "task-1");
        dedup.release("u1", paramHash, "task-1");

        assertNull(dedup.tryBind("u1", paramHash, "task-2"));
    }

    /**
     * 释放时只删仍指向自己任务的键：任务 ID 不匹配（别人已重新占键）时不得误删，
     * 否则去重在并发下失效。
     */
    @Test
    public void shouldNotReleaseKeyOwnedByAnotherTask() {
        dedup.tryBind("u1", paramHash, "task-1");

        dedup.release("u1", paramHash, "other-task");

        assertEquals("task-1", dedup.tryBind("u1", paramHash, "task-2"));
    }

    /**
     * 关键参数缺失（用户为空 / 任务 ID 为空）时释放操作是空操作，不会凭空改动键状态。
     */
    @Test
    public void shouldIgnoreIncompleteReleaseArguments() {
        dedup.tryBind("u1", paramHash, "task-1");

        dedup.release(null, paramHash, "task-1");
        dedup.release("  ", paramHash, "task-1");
        dedup.release("u1", null, "task-1");
        dedup.release("u1", paramHash, null);

        assertEquals("task-1", dedup.tryBind("u1", paramHash, "task-2"));
    }

    /**
     * 旧任务已失败或结果已失效时用 {@code rebind} 覆盖为新任务，之后的连点复用新任务 ID。
     */
    @Test
    public void shouldOverrideExistingKeyOnRebind() {
        dedup.tryBind("u1", paramHash, "task-1");

        dedup.rebind("u1", paramHash, "task-2");

        assertEquals("task-2", dedup.tryBind("u1", paramHash, "task-3"));
    }

    /**
     * 用户或参数哈希缺失时 {@code rebind} 是空操作（与 {@code tryBind} 的「不去重」口径一致）。
     */
    @Test
    public void shouldIgnoreRebindWithoutUserOrHash() {
        dedup.rebind(null, paramHash, "task-1");
        dedup.rebind("  ", paramHash, "task-2");
        dedup.rebind("u1", null, "task-3");

        assertNull(dedup.tryBind("u1", paramHash, "task-4"));
    }

    /**
     * 参数哈希对同一组输入稳定（同一连点序列必然算出同一个键）。
     */
    @Test
    public void shouldProduceStableParamHash() {
        assertEquals(ExportDedup.paramHash("ALL", "P1", "OVER"),
                ExportDedup.paramHash("ALL", "P1", "OVER"));
        assertTrue("SHA-256 十六进制串应为 64 位小写",
                ExportDedup.paramHash("ALL").matches("^[0-9a-f]{64}$"));
    }

    /**
     * 不同输入必须算出不同哈希，否则不同筛选条件的导出会被误判为重复任务而返回错文件。
     */
    @Test
    public void shouldProduceDifferentHashForDifferentParams() {
        assertNotEquals(ExportDedup.paramHash("ALL", "P1"), ExportDedup.paramHash("ALL", "P2"));
    }

    /**
     * 参数顺序敏感：调用方对「勾选顺序」需自行排序后再传入，本类不负责归一顺序。
     * 这里固化「顺序不同即不同键」的口径，提醒排序责任在调用方。
     */
    @Test
    public void shouldBeSensitiveToParameterOrder() {
        assertNotEquals(ExportDedup.paramHash("P1", "P2"), ExportDedup.paramHash("P2", "P1"));
    }

    /**
     * 参数之间存在分隔符，避免「AB + C」与「A + BC」拼出同一个原始串而撞哈希。
     */
    @Test
    public void shouldNotCollideAcrossParameterBoundaries() {
        assertNotEquals(ExportDedup.paramHash("AB", "C"), ExportDedup.paramHash("A", "BC"));
    }

    /**
     * null 参数的语义：整个数组为 null 等价于「无参数」，单个 null 元素等价于空串——
     * 缺失的筛选条件不参与去重键时不能让同一请求算出两个键。
     */
    @Test
    public void shouldTreatNullPartsAsEmpty() {
        assertEquals(ExportDedup.paramHash((String[]) null), ExportDedup.paramHash());
        assertEquals(ExportDedup.paramHash((String) null), ExportDedup.paramHash(""));
    }
}
