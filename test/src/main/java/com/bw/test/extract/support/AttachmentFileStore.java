package com.bw.test.extract.support;

import java.io.InputStream;

/**
 * 附件文件读取契约（设计 02 §3.3 跨切片读契约）。
 *
 * <p><b>为什么需要这个接口</b>：02 的提取链路需要读取 01 已落库的送审文件本体，
 * 但文件本体归框架附件表 {@code bw_attr_file} 管，而 02 所属切片不具备写 01 领地的授权。
 * 因此把「按附件 ID 取流」抽成一个<b>只读、最小面</b>的接口：02 只依赖它，
 * 由 01 侧提供实现（{@code com.bw.test.submission.support.SwAttachmentStore}），
 * 依赖方向为「02 依赖抽象、01 提供实现」，不产生反向耦合。</p>
 *
 * <p><b>输入输出语义</b>：入参是 {@code t_sw_project_file.att_id}；
 * 出参是文件流（调用方必须关闭）或 {@code null}（附件缺失 / 无权限 / 框架异常）。</p>
 *
 * <p><b>异常语义</b>：实现<b>不得抛异常</b>，一律以 {@code null} 表达「取不到」——
 * 提取链路按「单个文件缺失不整体失败」处理（设计 02 §3.3 可用性）。</p>
 *
 * @author 开发工程师
 */
public interface AttachmentFileStore {

    /**
     * 按附件 ID 打开文件流。
     *
     * @param attId 附件 ID，可为 {@code null}
     * @return 文件输入流（调用方负责关闭）；无法取得时返回 {@code null}
     */
    InputStream openStream(String attId);

    /**
     * 按附件 ID 取回原始文件名，用于下游按扩展名判断格式。
     *
     * @param attId 附件 ID，可为 {@code null}
     * @return 附件原名；无法取得时返回 {@code null}
     */
    String fileName(String attId);
}
