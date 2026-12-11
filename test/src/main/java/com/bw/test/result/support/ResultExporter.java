package com.bw.test.result.support;

import com.bw.biz.result.dto.ExportableProjectRow;
import com.bw.test.result.dto.ExportBatchRequest;
import com.bw.test.result.dto.ExportOneRequest;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * 成果导出扩展点（设计 06 §7.1「导出器（扩展点）」、§3.3「已预留的扩展点」）。
 *
 * <p><b>扩展方式</b>：将来加 PDF 或客户定制模板时，新增一个实现类即可，
 * 编排层（{@code SwResultAppService}）与门禁、进度、防重全部复用。</p>
 *
 * <p><b>🔴 与设计 §7.2 字面签名的差异（已记入自检偏差清单）</b>：设计写的是
 * {@code exportBatch(ExportBatchRequest, HttpServletResponse)}，本接口改为
 * {@code (req, 工程清单, 说明行, OutputStream, 进度回调)}。三点理由：<br>
 * ① 异步导出在后台线程里<b>没有 response</b>（请求早已返回），直写 response 的实现
 * 无法复用到后台路径，只能再造一份「写文件 + 落附件」的逻辑，两份实现必然漂移；<br>
 * ② 本仓库 {@code com.bw.test.package-info} 要求导出等 Web 契约细节留在 Controller，
 * 服务层接 {@code OutputStream}（纯 {@code java.io}）即可同时满足同步出流与异步落盘；<br>
 * ③ 导出器不碰 servlet，可用临时文件流直接做单元测试。</p>
 *
 * <p><b>失败语义</b>：实现应让异常直接抛出（{@link IOException} 或运行时异常），
 * 由编排层转「导出失败，请稍后重试」；<b>不得</b>在实现里吞异常返回半成品文件
 * （设计 §3.2「导出失败不留半成品」）。调用方在异常时负责删除半成品文件。</p>
 *
 * @author 开发工程师
 */
public interface ResultExporter {

    /**
     * 批量导出：一个文件、两个 Sheet、各自按工程分节（BR-004 / BR-005 / BR-007）。
     *
     * @param req      批量导出请求（取筛选条件）
     * @param projects 通过门禁的工程清单（顺序即文件中的分节顺序）
     * @param notes    Sheet 第二行的说明文本（筛选条件 + 被排除清单），可为 {@code null}
     * @param out      目标流（同步为 response 流，异步为临时文件流），由调用方负责关闭
     * @param listener 进度回调（每个工程分节写完回调一次），非空
     * @return 本次导出的行数统计，用于日志与空表判定
     * @throws IOException 取数或写流失败
     */
    ExportSummary exportBatch(ExportBatchRequest req, List<ExportableProjectRow> projects,
                             ExportSheetNotes notes, OutputStream out,
                             ExportProgressListener listener) throws IOException;

    /**
     * 单工程导出：两张表各占一个工作表，勾选哪项生成哪个 Sheet，0 行也只写表头
     * （BR-006 / BR-007）。
     *
     * @param req     单工程导出请求（取工程 ID、导出内容勾选项与筛选条件）
     * @param project 工程信息（名称用于分节与文件名）
     * @param notes   Sheet 第二行的说明文本，可为 {@code null}
     * @param out     目标流，由调用方负责关闭
     * @return 本次导出的行数统计（{@code emptyContent} 决定文件名是否加空表标记）
     * @throws IOException 取数或写流失败
     */
    ExportSummary exportOne(ExportOneRequest req, ExportableProjectRow project,
                            ExportSheetNotes notes, OutputStream out) throws IOException;
}
