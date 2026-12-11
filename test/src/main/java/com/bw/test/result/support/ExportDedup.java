package com.bw.test.result.support;

import org.springframework.stereotype.Component;

import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 导出任务防重（设计 06 §3.3「并发与幂等」⑥、§7.1 {@code ExportDedup}）。
 *
 * <p><b>要解决的问题</b>：同一用户连续点击「批量导出」且参数相同（同一筛选态），
 * 会产出多份内容一致的文件，既浪费内存与磁盘，也让下载中心出现重复件。</p>
 *
 * <p><b>机制</b>：以 {@code userId + 参数哈希} 为键绑定<b>正在执行</b>的后台任务 ID；
 * 命中且任务仍存活时直接返回既有 {@code taskId}（幂等），不重复起任务。
 * 任务结束（成功或失败）后由调用方 {@link #release} 释放键，
 * <b>下一次同样的请求会重新导出</b>——这是刻意选择：设计要防的是「并发重复」，
 * 不是「禁止用户重复导出」；若永久占键，用户导出一次后就再也导不出同参数文件了。</p>
 *
 * <p><b>只对异步任务生效</b>：同步导出在请求线程内完成，不存在并发占键问题
 * （前端按钮 loading + 禁用已覆盖连点，见 §3.3 ⑥「前端防重」）。</p>
 *
 * <p><b>单节点语义</b>：进程内 {@link ConcurrentHashMap}，多节点下各自去重
 * （与 §3.3 ⑦ 同源问题，由 §14 第 2 项承接）。进程重启后键自然消失。</p>
 *
 * @author 开发工程师
 */
@Component
public class ExportDedup {

    /** UTF-8 字符集（参数哈希要稳定，不能依赖平台默认字符集）。 */
    private static final Charset UTF8 = Charset.forName("UTF-8");

    /** 参数拼接的分隔符，避免「AB + C」与「A + BC」撞哈希。 */
    private static final char SEP = '|';

    /** 去重键 → 正在执行的任务 ID。 */
    private final Map<String, String> keyToTaskId = new ConcurrentHashMap<String, String>();

    /**
     * 尝试为一次导出占键。
     *
     * @param userId     当前用户 ID，可为 {@code null}（非 Web 线程取不到用户时不去重）
     * @param paramHash  参数哈希，见 {@link #paramHash(String...)}
     * @param newTaskId  本次新生成的任务 ID
     * @return 已有任务 ID（说明同参数任务正在执行，应直接复用）；占键成功返回 {@code null}
     */
    public String tryBind(String userId, String paramHash, String newTaskId) {
        if (userId == null || userId.trim().isEmpty() || paramHash == null) {
            return null;
        }
        String previous = keyToTaskId.putIfAbsent(key(userId, paramHash), newTaskId);
        return newTaskId.equals(previous) ? null : previous;
    }

    /**
     * 重新占键：既有任务已结束（失败或结果已失效）时，用新任务覆盖旧键。
     *
     * @param userId    当前用户 ID，可为 {@code null}
     * @param paramHash 参数哈希
     * @param newTaskId 新任务 ID
     */
    public void rebind(String userId, String paramHash, String newTaskId) {
        if (userId == null || userId.trim().isEmpty() || paramHash == null) {
            return;
        }
        keyToTaskId.put(key(userId, paramHash), newTaskId);
    }

    /**
     * 释放键：只在该键仍指向本任务时删除，避免误删后来者刚占的键。
     *
     * @param userId    当前用户 ID，可为 {@code null}
     * @param paramHash 参数哈希
     * @param taskId    任务 ID
     */
    public void release(String userId, String paramHash, String taskId) {
        if (userId == null || userId.trim().isEmpty() || paramHash == null || taskId == null) {
            return;
        }
        keyToTaskId.remove(key(userId, paramHash), taskId);
    }

    /**
     * 把参与导出的参数拼成稳定哈希（SHA-256 十六进制）。
     *
     * <p><b>参与项</b>：导出范围 + 排序后的工程 ID + 筛选条件。工程 ID 由调用方先排序再传入，
     * 使「勾选顺序不同」不产生不同键。取不到 {@code MessageDigest}（理论上不会发生）时
     * 退回 {@code String.hashCode()} 串，宁可去重变弱也不让导出失败。</p>
     *
     * @param parts 参与哈希的参数（{@code null} 视作空串）
     * @return 哈希串；无参数时返回固定串
     */
    public static String paramHash(String... parts) {
        StringBuilder raw = new StringBuilder();
        if (parts != null) {
            for (String part : parts) {
                raw.append(part == null ? "" : part).append(SEP);
            }
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.toString().getBytes(UTF8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String unit = Integer.toHexString(b & 0xFF);
                if (unit.length() == 1) {
                    hex.append('0');
                }
                hex.append(unit);
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(raw.toString().hashCode());
        }
    }

    /**
     * 拼出去重键。
     *
     * @param userId    用户 ID
     * @param paramHash 参数哈希
     * @return 去重键
     */
    private String key(String userId, String paramHash) {
        return userId + ":" + paramHash;
    }
}
