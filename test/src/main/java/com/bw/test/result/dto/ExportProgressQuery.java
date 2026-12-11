package com.bw.test.result.dto;

import java.io.Serializable;

/**
 * 导出任务进度查询请求 DTO（设计 06 §5.2.4 {@code POST /result/exportProgress.do} 入参）。
 *
 * <p><b>作用</b>：只承载 {@code exportBatch} 转后台时返回的 {@code taskId}。
 * 轮询是纯读操作（进度缓存在进程内），入参除任务 ID 外没有第二种条件。</p>
 *
 * <p><b>为什么不直接复用 {@link ExportProgressVO} 收参</b>：那是响应视图对象，
 * 拿它收参会让接口契约里出现 {@code status} / {@code percent} / {@code attId}
 * 等<b>服务端才会填</b>的字段，前端可伪造且极易误读为可写入参。
 * 入参与出参各自一个类，契约边界才清楚。</p>
 *
 * @author 开发工程师
 */
public class ExportProgressQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 导出任务 ID，必填；为空由 txn 层抛参数异常，未知 ID 返回「任务已失效」的失败态。 */
    private String taskId;

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }
}
