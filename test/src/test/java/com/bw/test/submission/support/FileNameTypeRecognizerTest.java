package com.bw.test.submission.support;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@link FileNameTypeRecognizer} 单元测试，覆盖设计 §7.2 BR-001 的两步判据。
 *
 * <p>用例来源：设计 §7.2「BR-001 两步判据实现要点」——关键字按字数降序、
 * 同字数按「结算 &gt; 概算 &gt; 估算」、其余命中写入 {@code multi_type_hit}。</p>
 *
 * @author 开发工程师
 */
public class FileNameTypeRecognizerTest {

    /** 被测对象。 */
    private final FileNameTypeRecognizer recognizer = new FileNameTypeRecognizer();

    /**
     * 单一关键字命中时返回对应类型，且无多类型命中备注。
     */
    @Test
    public void shouldRecognizeSingleKeyword() {
        FileTypeRecognizer.Result result = recognizer.recognize("XX工程概算书.xlsx", null);

        assertNotNull(result);
        assertEquals("BUDGET", result.getFileType());
        assertNull(result.getMultiTypeHit());
    }

    /**
     * 关键字字数优先：「可行性研究报告」（7 字）应压过「结算」（2 字）。
     */
    @Test
    public void shouldPreferLongerKeyword() {
        FileTypeRecognizer.Result result = recognizer.recognize("XX项目可行性研究报告-结算部分.xlsx", null);

        assertNotNull(result);
        assertEquals("FEASIBILITY", result.getFileType());
        assertNotNull(result.getMultiTypeHit());
        assertTrue(result.getMultiTypeHit().contains("结算书"));
    }

    /**
     * 同字数按「结算 &gt; 概算 &gt; 估算」：文件名同时含结算与估算时取结算。
     */
    @Test
    public void shouldPreferSettlementOverEstimateWhenSameLength() {
        FileTypeRecognizer.Result result = recognizer.recognize("XX工程结算与估算对照表.xlsx", null);

        assertNotNull(result);
        assertEquals("SETTLEMENT", result.getFileType());
        assertNotNull(result.getMultiTypeHit());
        assertTrue(result.getMultiTypeHit().contains("估算书"));
    }

    /**
     * 无任何关键字命中时返回 null，交由内容页识别器接手。
     */
    @Test
    public void shouldReturnNullWhenNoKeywordHit() {
        assertNull(recognizer.recognize("XX工程资料.xlsx", null));
    }

    /**
     * 空文件名不抛异常，直接返回 null（单文件失败不阻断整批，BR-008）。
     */
    @Test
    public void shouldReturnNullOnBlankFileName() {
        assertNull(recognizer.recognize(null, null));
        assertNull(recognizer.recognize("   ", null));
    }

    /**
     * 判据来源标识固定为 NAME，用于落库 {@code file_type_source}。
     */
    @Test
    public void shouldReportNameSource() {
        assertEquals("NAME", recognizer.getTypeSource());
    }
}
