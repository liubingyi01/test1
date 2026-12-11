package com.bw.test.result.support;

/**
 * 导出进度回调（设计 06 §7.2 步骤 5「全程更新 done/total/percent」）。
 *
 * <p><b>为什么用回调而不是直接注入 {@link ExportProgressHolder}</b>：导出器只关心
 * 「每写完一个工程分节就说一声」，不该知道进度存在哪、键怎么拼、VO 怎么组装。
 * 用回调后同步导出可以传一个空实现，异步导出传写缓存的实现，
 * 导出器只有一份实现——这正是「同步与异步共用同一条导出链路」的前提。</p>
 *
 * @author 开发工程师
 */
public interface ExportProgressListener {

    /**
     * 空实现：同步导出无需上报进度（用户正在等文件，界面已有 loading）。
     */
    ExportProgressListener NOOP = new ExportProgressListener() {
        @Override
        public void onProjectDone(int done, int total) {
            // 同步导出不上报进度
        }
    };

    /**
     * 一个工程的分节写完时回调。
     *
     * @param done  已写完的工程数（从 1 开始）
     * @param total 本次导出的工程总数
     */
    void onProjectDone(int done, int total);
}
