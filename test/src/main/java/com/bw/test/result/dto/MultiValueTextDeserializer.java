package com.bw.test.result.dto;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

/**
 * 「多值 → 单串」宽松反序列化器（用于 06 的命中维度筛选字段）。
 *
 * <p><b>为什么需要它</b>：设计 §5.2.1 / §5.2.3 把 {@code hitDimension} /
 * {@code filterHitDimension} 写成 {@code String}，而需求「命中维度 <b>多选</b>」决定了
 * 前端控件（{@code BwSearch} 的 {@code type: 'select', multiple: true}）上送的是
 * <b>JSON 数组</b>。Jackson 默认不接受「数组 → String」，会在参数绑定阶段直接抛
 * {@code HttpMessageNotReadableException}（HTTP 400），前端只看到「服务器端出错」。
 * 本类把两种形态收敛成同一个串，让设计契约与前端控件同时成立。</p>
 *
 * <p><b>归一规则</b>：数组元素按原顺序用顿号「、」拼接——与库中
 * {@code hit_dimensions} 的多值分隔符、以及后端 {@code ExportFilters.splitDimensions}
 * 的拆分规则完全对称，因此全链路只有一条多值口径。空元素与空白串一律归一为
 * {@code null}，避免把「选了个空值」当成有效筛选条件带进 SQL。</p>
 *
 * <p><b>异常形态</b>：上送对象（如 {@code {"a":1}}）不是合法筛选值，跳过子节点后按
 * {@code null} 处理（即不筛选），不因单个筛选条件把整个请求打回 400。</p>
 *
 * @author 开发工程师
 */
public class MultiValueTextDeserializer extends JsonDeserializer<String> {

    /** 多值拼接符，与库中 {@code hit_dimensions} 的分隔符及后端拆分规则保持一致。 */
    static final String JOIN = "、";

    /**
     * 把 {@code String} / {@code String[]} / {@code null} 三种 JSON 形态读成一个串。
     *
     * @param parser  解析器，当前停在字段值上
     * @param context 反序列化上下文（未使用）
     * @return 顿号拼接的多值串；无有效值时 {@code null}
     * @throws IOException 读取 JSON token 失败
     */
    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        JsonToken token = parser.getCurrentToken();
        if (token == JsonToken.START_ARRAY) {
            StringBuilder joined = new StringBuilder();
            while (parser.nextToken() != JsonToken.END_ARRAY) {
                if (parser.getCurrentToken() == JsonToken.VALUE_NULL) {
                    continue;
                }
                String value = parser.getValueAsString();
                if (value == null || value.trim().isEmpty()) {
                    continue;
                }
                if (joined.length() > 0) {
                    joined.append(JOIN);
                }
                joined.append(value.trim());
            }
            return joined.length() == 0 ? null : joined.toString();
        }
        if (token == JsonToken.START_OBJECT) {
            parser.skipChildren();
            return null;
        }
        String text = parser.getValueAsString();
        return text == null || text.trim().isEmpty() ? null : text.trim();
    }
}
