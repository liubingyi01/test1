package org.apache.ibatis.logging.stdout;

import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.logging.Log;

/**
 * 调试时打印SQL语句，屏蔽频繁执行的SQL
 */
public class StdOutImpl implements Log {
    public StdOutImpl(String logger) {
        enabled = !StringUtils.startsWithAny(logger, PREFIX_BLACK_LIST);
    }

    @Override
    public boolean isDebugEnabled() {
        return enabled;
    }

    @Override
    public boolean isTraceEnabled() {
        return enabled;
    }
    
    @Override
    public void error(String s, Throwable e) {
        System.err.println(s);
        e.printStackTrace(System.err);
    }

    @Override
    public void error(String s) {
        System.err.println(s);
    }

    @Override
    public void debug(String s) {
        System.out.println(s);
    }

    @Override
    public void trace(String s) {
        System.out.println(s);
    }

    @Override
    public void warn(String s) {
        System.out.println(s);
    }
    
    /**
     * 是否启用调试打印
     */
    private final boolean enabled;
    
    private static final String[] PREFIX_BLACK_LIST = {
        "nameSpace_QueuedTask.",
        "nameSpace_ClusterNode.",
        "org.mybatis"
    };
}
