package com.bw.test.extract.support;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 项目建议书正文读取器（设计 02 §7.2 {@code extractProposal} 关键步骤 2~3）。
 *
 * <p><b>作用</b>：把项目建议书 / 可行性研究报告的正文按段落读出，供
 * {@code ProposalTextResolver} 做「技术实施方案」定位与关键字匹配。
 * 支持 {@code .docx}（POI {@code XWPFDocument}）与 {@code .doc}（POI {@code WordExtractor}）。</p>
 *
 * <p><b>输入输出语义</b>：输入磁盘文件，输出段落文本列表；文件不可读、加密、格式不支持
 * 时返回<b>空列表</b>（不抛异常）——调用方据此判定「项目建议书无法解析」并置工程失败/部分成功，
 * 由业务层决定文案，读取器本身不产出用户可见文案。</p>
 *
 * <p><b>关键边界</b>：单文件最多读取 {@link #MAX_PARAGRAPHS} 段，防止超大文档拖垮解析；
 * 空段落与纯空白段落被过滤，避免匹配阶段产生无效候选。PDF 不在本期范围
 * （设计 §12.2 第 3 项：不做 OCR，扫描件不处理）。</p>
 *
 * @author 开发工程师
 */
@Component
public class ProposalTextReader {

    /** 日志对象。 */
    private static final Log LOG = LogFactory.getLog(ProposalTextReader.class);

    /** 单文件最多读取的段落数，防止超大文档无界读取。 */
    static final int MAX_PARAGRAPHS = 20000;

    /**
     * 读取文档正文段落。
     *
     * @param file 项目建议书 / 可研报告文件，可为 {@code null}
     * @return 段落文本列表（已过滤空段落）；无法读取时返回空列表
     */
    public List<String> readParagraphs(File file) {
        List<String> paragraphs = new ArrayList<String>();
        if (file == null || !file.exists() || !file.isFile()) {
            return paragraphs;
        }

        String name = file.getName().toLowerCase();
        if (name.endsWith(".docx")) {
            readDocx(file, paragraphs);
        } else if (name.endsWith(".doc")) {
            readDoc(file, paragraphs);
        } else {
            // pdf / xlsx 等本期不读正文：返回空列表，由业务层按「无法解析」处理
            LOG.info("项目建议书正文读取跳过（格式不支持）file=" + file.getName());
        }
        return paragraphs;
    }

    /**
     * 读取 docx 段落。
     *
     * @param file       文件
     * @param paragraphs 输出列表
     */
    private void readDocx(File file, List<String> paragraphs) {
        InputStream in = null;
        XWPFDocument doc = null;
        try {
            in = new FileInputStream(file);
            doc = new XWPFDocument(in);
            for (XWPFParagraph p : doc.getParagraphs()) {
                if (paragraphs.size() >= MAX_PARAGRAPHS) {
                    break;
                }
                String text = p.getText();
                if (text != null && !text.trim().isEmpty()) {
                    paragraphs.add(text.trim());
                }
            }
        } catch (Exception e) {
            LOG.warn("docx 正文读取失败 file=" + file.getName() + ", 原因=" + e.getMessage());
            paragraphs.clear();
        } finally {
            closeQuietly(doc);
            closeQuietly(in);
        }
    }

    /**
     * 读取 doc 段落。
     *
     * @param file       文件
     * @param paragraphs 输出列表
     */
    private void readDoc(File file, List<String> paragraphs) {
        InputStream in = null;
        HWPFDocument doc = null;
        WordExtractor extractor = null;
        try {
            in = new FileInputStream(file);
            doc = new HWPFDocument(in);
            extractor = new WordExtractor(doc);
            String[] parts = extractor.getParagraphText();
            if (parts != null) {
                for (String text : parts) {
                    if (paragraphs.size() >= MAX_PARAGRAPHS) {
                        break;
                    }
                    if (text != null && !text.trim().isEmpty()) {
                        paragraphs.add(text.trim());
                    }
                }
            }
        } catch (Exception e) {
            LOG.warn("doc 正文读取失败 file=" + file.getName() + ", 原因=" + e.getMessage());
            paragraphs.clear();
        } finally {
            closeQuietly(extractor);
            closeQuietly(doc);
            closeQuietly(in);
        }
    }

    /**
     * 关闭可关闭对象且不抛出异常。
     *
     * @param closeable 待关闭对象，可为 {@code null}
     */
    private void closeQuietly(java.io.Closeable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception ignored) {
            // 关闭失败不影响已读取的段落
        }
    }
}
