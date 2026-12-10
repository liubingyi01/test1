package com.bw.test.submission.support;

import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 电压等级提取器（设计 §7.2 BR-006）。
 *
 * <p><b>作用</b>：从工程名称 / 文件夹名中提取电压等级，统一归一为
 * {@code {数值}kV} 形式（如 110kV），供工程列表的「电压等级」列与筛选项使用。</p>
 *
 * <p><b>输入输出语义</b>：输入文件名或文件夹名，输出归一值；未提取到返回 {@code null}
 * （前端显示「—」）。不抛异常——提取失败只影响展示，不阻断工程建档。</p>
 *
 * <p><b>关键边界</b>：只识别 {@code 35/66/110/220/330/500/750/1000} kV 这些国网常见等级，
 * 避免把「2024年110kV线路」以外的任意数字误判为电压等级。</p>
 *
 * @author 开发工程师
 */
@Component
public class VoltageExtractor {

    /**
     * 电压等级正则：数值 + 可选的空格 / 中划线 + kV 单位（大小写不敏感）。
     *
     * <p>数值限定为 2~4 位，覆盖 35kV 到 1000kV。</p>
     */
    private static final Pattern VOLTAGE_PATTERN =
            Pattern.compile("(\\d{2,4})\\s*[kK][vV]");

    /** 国网常见电压等级白名单，用于排除误匹配。 */
    private static final int[] STANDARD_LEVELS = {35, 66, 110, 220, 330, 500, 750, 1000};

    /**
     * 从名称中提取电压等级。
     *
     * @param text 工程名称或文件夹名，可为 {@code null}
     * @return 归一后的电压等级（如 {@code 110kV}）；未提取到返回 {@code null}
     */
    public String extract(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }

        Matcher matcher = VOLTAGE_PATTERN.matcher(text);
        while (matcher.find()) {
            try {
                int value = Integer.parseInt(matcher.group(1));
                if (isStandardLevel(value)) {
                    return value + "kV";
                }
            } catch (NumberFormatException ignored) {
                // 数字过大或非法，继续找下一个候选，不影响整体识别
            }
        }
        return null;
    }

    /**
     * 判定数值是否属国网常见电压等级。
     *
     * @param value 数值部分
     * @return {@code true} 在白名单内
     */
    private boolean isStandardLevel(int value) {
        for (int level : STANDARD_LEVELS) {
            if (level == value) {
                return true;
            }
        }
        return false;
    }
}
