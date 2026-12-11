package com.bw.test.result.dto;

import com.bw.test.result.support.ExportFilters;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link MultiValueTextDeserializer} 单元测试，覆盖设计 06 §5.2.1 / §5.2.3 的
 * 「命中维度多值口径」与需求「命中维度多选」的实际前端上送形态。
 *
 * <p><b>覆盖点</b>：数组 → 顿号「、」拼接（与库中 {@code hit_dimensions} 的分隔符对称）；
 * 数组内空白元素与 {@code null} 元素被跳过（不把「选了个空值」当成有效筛选条件）；
 * 全空白数组 / 空数组 → {@code null}；对象形态不抛 400 而是按未筛选处理；
 * 普通标量 trim 后原值返回；空串 / 空白串 / JSON {@code null} → {@code null}；
 * 最后用真实 DTO（{@link ExportBatchRequest} / {@link ExportOneRequest}）验证
 * 「前端数组 → 后端 String → {@link ExportFilters#splitDimensions} 列表」全链路只有一条口径。</p>
 *
 * <p><b>测试替身策略</b>：不打桩任何组件——被测类是纯 JSON 解析逻辑，
 * 直接用 {@code new ObjectMapper()} 走 Jackson 真实绑定链路（含字段注解生效过程），
 * 因此这里验证的是「参数绑定阶段不抛 {@code HttpMessageNotReadableException}」这一设计意图本身。</p>
 *
 * @author 开发工程师
 */
public class MultiValueTextDeserializerTest {

    /** 真实 Jackson 映射器，字段上的 {@code @JsonDeserialize} 由它生效。 */
    private ObjectMapper mapper;

    /**
     * 初始化映射器：使用默认配置，与 Spring MVC 的 JSON 绑定行为保持一致的解析语义。
     */
    @Before
    public void setUp() {
        mapper = new ObjectMapper();
    }

    /**
     * 多值数组按<b>原顺序</b>用顿号拼接（BR-009 要求导出与页面所见一致，顺序不能乱）。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldJoinArrayElementsWithIdeographicComma() throws IOException {
        Carrier carrier = read("{\"dimension\":[\"MANUAL\",\"MATERIAL\",\"MECH_INCOME\"]}");

        assertEquals("MANUAL、MATERIAL、MECH_INCOME", carrier.getDimension());
    }

    /**
     * 数组元素两端空白被 trim 后拼接，避免带空白的编码在字典与 SQL 中匹配不上。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldTrimEachArrayElement() throws IOException {
        Carrier carrier = read("{\"dimension\":[\" MANUAL \",\" MATERIAL\\t\"]}");

        assertEquals("MANUAL、MATERIAL", carrier.getDimension());
    }

    /**
     * 数组中的空白元素被跳过：前端多选可能上送 {@code ["MANUAL",""]}，
     * 不能拼成「MANUAL、」这种尾部带空值的条件。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldSkipBlankElementsInArray() throws IOException {
        Carrier carrier = read("{\"dimension\":[\"MANUAL\",\"  \",\"MATERIAL\",\"\"]}");

        assertEquals("MANUAL、MATERIAL", carrier.getDimension());
    }

    /**
     * 数组中的 JSON {@code null} 元素同样跳过（{@code JsonToken.VALUE_NULL} 分支），
     * 否则 {@code getValueAsString()} 会把 null 变成字面量拼进条件里。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldSkipNullElementsInArray() throws IOException {
        Carrier carrier = read("{\"dimension\":[\"MANUAL\",null,\"MATERIAL\"]}");

        assertEquals("MANUAL、MATERIAL", carrier.getDimension());
    }

    /**
     * 全空白数组归一为 {@code null}：等价于「用户没填筛选条件」，不参与过滤。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldReturnNullWhenAllArrayElementsBlank() throws IOException {
        assertNull(read("{\"dimension\":[\" \",\"\",\"\\t\"]}").getDimension());
    }

    /**
     * 空数组（用户清空多选控件）归一为 {@code null}，而不是空串。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldReturnNullForEmptyArray() throws IOException {
        assertNull(read("{\"dimension\":[]}").getDimension());
    }

    /**
     * 对象形态不是合法筛选值：跳过子节点后按未筛选处理，<b>不</b>把整个请求打回 400。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldTolerateObjectValueWithoutFailing() throws IOException {
        Carrier carrier = read("{\"dimension\":{\"code\":\"MANUAL\",\"nested\":{\"a\":1}},\"other\":\"keep\"}");

        assertNull(carrier.getDimension());
        assertEquals("其他字段不受影响", "keep", carrier.getOther());
    }

    /**
     * 普通标量（设计契约的 {@code String} 形态）去首尾空白后原值返回。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldTrimScalarValue() throws IOException {
        assertEquals("OVER_THRESHOLD", read("{\"dimension\":\"  OVER_THRESHOLD  \"}").getDimension());
    }

    /**
     * 空串与全空白标量一律归一为 {@code null}，与「空白即未填」的空值语义一致。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldReturnNullForBlankScalar() throws IOException {
        assertNull(read("{\"dimension\":\"\"}").getDimension());
        assertNull(read("{\"dimension\":\"   \"}").getDimension());
    }

    /**
     * JSON {@code null}（字段显式传 null）返回 {@code null}，不得抛异常。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldReturnNullForJsonNull() throws IOException {
        assertNull(read("{\"dimension\":null}").getDimension());
    }

    /**
     * 请求体完全没带该字段时保持默认 {@code null}（导出走「无筛选全量」口径）。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldLeaveFieldNullWhenAbsent() throws IOException {
        Carrier carrier = mapper.readValue("{}", Carrier.class);

        assertNull(carrier.getDimension());
    }

    /**
     * 用<b>真实</b>批量导出请求 DTO 验证注解真的挂在 {@code filterHitDimension} 上：
     * 前端多选上送数组时，绑定结果为顿号串，且能被
     * {@link ExportFilters#from(ExportBatchRequest)} 拆回编码列表（全链路一条口径）。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldBindArrayOnRealBatchRequest() throws IOException {
        ExportBatchRequest req = mapper.readValue("{\"exportScope\":\"FILTERED\","
                + "\"filterThresholdFlag\":\"OVER_THRESHOLD\",\"filterHitDimension\":[\"MANUAL\",\"MATERIAL\"],"
                + "\"filterCostFileType\":\"SETTLEMENT\"}", ExportBatchRequest.class);

        assertEquals("MANUAL、MATERIAL", req.getFilterHitDimension());
        assertEquals("OVER_THRESHOLD", req.getFilterThresholdFlag());
        ExportFilters filters = ExportFilters.from(req);
        List<String> dimensions = filters.getHitDimensions();
        assertEquals(2, dimensions.size());
        assertEquals("MANUAL", dimensions.get(0));
        assertEquals("MATERIAL", dimensions.get(1));
        assertFalse(filters.isEmpty());
    }

    /**
     * 单工程导出请求同理：数组形态绑定成顿号串后，仍可被拆成两个维度编码，
     * 保证 UC-003 的材料表与汇总表用的是同一份筛选态。
     *
     * @throws IOException JSON 解析失败
     */
    @Test
    public void shouldBindArrayOnRealOneRequest() throws IOException {
        ExportOneRequest req = mapper.readValue("{\"projectId\":\"P1\","
                + "\"filterHitDimension\":[\"DEVICE_PRICE\"]}", ExportOneRequest.class);

        assertNotNull(req);
        assertEquals("DEVICE_PRICE", req.getFilterHitDimension());
        assertEquals(1, ExportFilters.from(req).getHitDimensions().size());
        assertTrue(ExportFilters.splitDimensions(req.getFilterHitDimension()).contains("DEVICE_PRICE"));
    }

    /**
     * 反序列化一段 JSON。
     *
     * @param json 请求体
     * @return 承载对象
     * @throws IOException JSON 解析失败
     */
    private Carrier read(String json) throws IOException {
        return mapper.readValue(json, Carrier.class);
    }

    /**
     * 承载类：复刻生产 DTO 的注解形态（{@code String} 字段 + 宽松反序列化器），
     * 用于隔离验证解析器本身的行为。
     */
    public static class Carrier {

        /** 命中维度字段，标注被测的宽松反序列化器。 */
        @JsonDeserialize(using = MultiValueTextDeserializer.class)
        private String dimension;

        /** 兄弟字段，用于验证「跳过子节点」不会把解析位置带到下一个字段上。 */
        private String other;

        public String getDimension() {
            return dimension;
        }

        public void setDimension(String dimension) {
            this.dimension = dimension;
        }

        public String getOther() {
            return other;
        }

        public void setOther(String other) {
            this.other = other;
        }
    }
}
