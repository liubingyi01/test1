package com.bw.test.extract.support;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 提取过程中的通用规整工具：全角转半角、数值解析、文本裁剪（设计 02 §12.1 风险 5）。
 *
 * <p><b>作用</b>：把散落在解析器与落库编排里的「字符串 → 领域值」转换集中到一处，
 * 保证定额编码、数量、金额的判定口径一致——同一份文件在不同入口得到的值必须相同，
 * 否则「未取到编码」统计与 50% 阈值警示会漂移。</p>
 *
 * <p><b>输入输出语义</b>：所有方法均<b>不抛异常</b>，输入非法时返回 {@code null}，
 * 由调用方决定置空并标注 {@code data_issue}；这也符合「数值异常不阻断、行保留」的
 * 需求约定。</p>
 *
 * <p><b>关键边界</b>：数值解析容忍千分位逗号、货币符号与首尾空白；不含任何数字时返回
 * {@code null} 而非 0——0 与「没取到」在业务上完全不同（前端显示 {@code 0} 还是「—」）。</p>
 *
 * @author 开发工程师
 */
public final class ExtractTextUtils {

    /** 工具类禁止实例化。 */
    private ExtractTextUtils() {
    }

    /** 数值列精度：数量类保留 6 位小数（与 DDL 的 DECIMAL(18,6) 对齐）。 */
    public static final int QUANTITY_SCALE = 6;

    /** 金额列精度：金额类保留 2 位小数（与 DDL 的 DECIMAL(18,2) 对齐）。 */
    public static final int AMOUNT_SCALE = 2;

    /**
     * 把全角字符转半角并去除首尾空白（设计 §12.1 风险 5：定额编码含全角/半角混合）。
     *
     * <p>只转换 ASCII 可见区（U+FF01~U+FF5E）与全角空格（U+3000），
     * 中文字符不受影响。</p>
     *
     * @param text 原始文本，可为 {@code null}
     * @return 归一半角后且已 {@code trim} 的文本；入参为 {@code null} 或全空白时返回 {@code null}
     */
    public static String normalize(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\uFF01' && c <= '\uFF5E') {
                // 全角 ASCII → 半角
                sb.append((char) (c - 0xFEE0));
            } else if (c == '\u3000') {
                // 全角空格 → 半角空格
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        String result = sb.toString().trim();
        return result.isEmpty() ? null : result;
    }

    /**
     * 判定二次归一是否真的改变了文本，用于决定是否标注「编码已规范化」。
     *
     * @param original 原值，可为 {@code null}
     * @param normalized 归一后的值，可为 {@code null}
     * @return {@code true} 表示归一前后不同且两者都非空
     */
    public static boolean changed(String original, String normalized) {
        if (original == null || normalized == null) {
            return false;
        }
        return !original.trim().equals(normalized);
    }

    /**
     * 解析数量列：容忍千分位与首尾空白，按 {@link #QUANTITY_SCALE} 位小数处理。
     *
     * <p><b>边界</b>：空串、纯符号、非数字文本都返回 {@code null}；
     * 括号包裹的负数（会计写法 {@code (1,234.00)}）按负数解析。</p>
     *
     * @param text 原始文本，可为 {@code null}
     * @return 解析出的数值；无法解析时返回 {@code null}
     */
    public static BigDecimal parseQuantity(String text) {
        return parseDecimal(text, QUANTITY_SCALE);
    }

    /**
     * 解析金额列：容忍千分位、货币符号与首尾空白，按 {@link #AMOUNT_SCALE} 位小数处理。
     *
     * @param text 原始文本，可为 {@code null}
     * @return 解析出的数值；无法解析时返回 {@code null}
     */
    public static BigDecimal parseAmount(String text) {
        return parseDecimal(text, AMOUNT_SCALE);
    }

    /**
     * 按指定小数位解析数值，是所有数值解析的唯一实现。
     *
     * @param text  原始文本，可为 {@code null}
     * @param scale 保留小数位
     * @return 解析出的数值；无法解析时返回 {@code null}
     */
    static BigDecimal parseDecimal(String text, int scale) {
        String cleaned = normalize(text);
        if (cleaned == null) {
            return null;
        }

        // 会计负数写法：括号包裹表示负值
        boolean negative = cleaned.startsWith("(") && cleaned.endsWith(")");
        if (negative) {
            cleaned = cleaned.substring(1, cleaned.length() - 1);
        }

        // 去掉千分位、货币符号与单位（数值列偶尔带「元」「m3」等后缀）：
        // 先跳过货币符号等前缀，从第一个数字/正负号开始收集，遇到单位类字符即停止
        StringBuilder digits = new StringBuilder(cleaned.length());
        boolean started = false;
        for (int i = 0; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            if ((c >= '0' && c <= '9') || c == '.') {
                started = true;
                digits.append(c);
            } else if ((c == '-' || c == '+') && !started) {
                // 正负号只允许出现在数值最前
                digits.append(c);
            } else if (c == ',' || c == '\'' || c == ' ') {
                // 千分位与空白：已开始收集时跳过，未开始时不参与
                continue;
            } else if (!started) {
                // 货币符号等前缀：跳过继续找数字
                continue;
            } else {
                // 已开始收集后遇到的非数字字符（元、m3 等单位）：终止
                break;
            }
        }
        String numeric = digits.toString();
        if (numeric.isEmpty() || "-".equals(numeric) || "+".equals(numeric) || ".".equals(numeric)) {
            return null;
        }

        try {
            BigDecimal value = new BigDecimal(numeric);
            if (negative) {
                value = value.negate();
            }
            return value.setScale(scale, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 按字符数截断，避免超长值写入数据库失败。
     *
     * @param value 原值，可为 {@code null}
     * @param max   最大长度
     * @return 截断后的值；入参为 {@code null} 时返回 {@code null}
     */
    public static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    /**
     * 合并多个数据异常标注，去重后以井号分隔，避免同一行出现重复原因。
     *
     * @param existing 既有标注，可为 {@code null}
     * @param addition 新增标注，可为 {@code null}
     * @return 合并后的标注；两者皆空时返回 {@code null}
     */
    public static String mergeIssue(String existing, String addition) {
        String a = existing == null ? "" : existing.trim();
        String b = addition == null ? "" : addition.trim();
        if (b.isEmpty()) {
            return a.isEmpty() ? null : a;
        }
        if (a.isEmpty()) {
            return b;
        }
        // 已包含同一原因时不重复追加
        if (a.contains(b)) {
            return a;
        }
        return a + "；" + b;
    }
}
