package com.bw.test.extract.support;

import com.bw.test.submission.support.VoltageExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 电压等级提取器（设计 02 §7.1「解析器（支撑）{@code VoltageLevelResolver}」/ BR-006）。
 *
 * <p><b>作用</b>：实现需求 UC-002 扩展流程的「电压等级冲突有名规则」——
 * 名称（工程名 / 文件夹名）与正文的电压等级不一致时，<b>以名称 / 文件夹名为准</b>，
 * 并把冲突记录到 {@code data_issue}：{@code 正文电压等级与名称不一致}。</p>
 *
 * <p><b>与 01 模块共享逻辑</b>：单值提取直接复用 01 的 {@link VoltageExtractor}
 * （同一套国网电压等级白名单与正则），本类只额外承担<b>冲突裁决</b>这一层，
 * 避免出现两套电压等级判定口径。</p>
 *
 * <p><b>输入输出语义</b>：输入名称文本与正文首段文本（均可为 {@code null}），
 * 输出 {@link ResolveResult}；调用方据 {@code dataIssue} 决定是否标注。
 * <b>不抛异常</b>——电压等级只影响展示与筛选，不阻断落库。</p>
 *
 * @author 开发工程师
 */
@Component
public class VoltageLevelResolver {

    /** 冲突标注文案（需求 UC-002 扩展流程规定的口径）。 */
    static final String MSG_CONFLICT = "正文电压等级与名称不一致";

    /** 01 模块的电压等级提取器（同一套判定口径）。 */
    @Autowired
    private VoltageExtractor voltageExtractor;

    /**
     * 依据名称与正文裁决电压等级。
     *
     * <p><b>裁决顺序</b>：① 名称有值 → 用名称；② 名称无值、正文有值 → 用正文；
     * ③ 都无值 → {@code null}。名称与正文都有且不同时，额外产出冲突标注。</p>
     *
     * @param nameText    工程名称 / 文件夹名，可为 {@code null}
     * @param contentText 正文首段文本，可为 {@code null}
     * @return 裁决结果，永不为 {@code null}
     */
    public ResolveResult resolve(String nameText, String contentText) {
        String fromName = voltageExtractor.extract(nameText);
        String fromContent = voltageExtractor.extract(contentText);

        ResolveResult result = new ResolveResult();
        if (fromName != null) {
            result.setVoltageLevel(fromName);
            if (fromContent != null && !fromContent.equals(fromName)) {
                result.setDataIssue(MSG_CONFLICT);
            }
        } else {
            result.setVoltageLevel(fromContent);
        }
        return result;
    }

    /**
     * 电压等级裁决结果。
     *
     * @author 开发工程师
     */
    public static class ResolveResult {

        /** 裁决后的电压等级（如 {@code 110kV}）；均未识别时为 {@code null}。 */
        private String voltageLevel;

        /** 冲突标注；无冲突时为 {@code null}。 */
        private String dataIssue;

        public String getVoltageLevel() {
            return voltageLevel;
        }

        public void setVoltageLevel(String voltageLevel) {
            this.voltageLevel = voltageLevel;
        }

        public String getDataIssue() {
            return dataIssue;
        }

        public void setDataIssue(String dataIssue) {
            this.dataIssue = dataIssue;
        }
    }
}
