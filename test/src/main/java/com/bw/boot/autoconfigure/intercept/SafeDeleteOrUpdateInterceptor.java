package com.bw.boot.autoconfigure.intercept;

import static com.alibaba.druid.sql.visitor.SQLEvalVisitor.EVAL_VALUE;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.Duration;
import java.util.List;
import java.util.Properties;

import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Plugin;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.alibaba.druid.DbType;
import com.alibaba.druid.sql.SQLUtils;
import com.alibaba.druid.sql.ast.SQLExpr;
import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.ast.expr.SQLBinaryOpExpr;
import com.alibaba.druid.sql.ast.expr.SQLBooleanExpr;
import com.alibaba.druid.sql.ast.expr.SQLCharExpr;
import com.alibaba.druid.sql.ast.expr.SQLLiteralExpr;
import com.alibaba.druid.sql.ast.expr.SQLNCharExpr;
import com.alibaba.druid.sql.ast.expr.SQLNumericLiteralExpr;
import com.alibaba.druid.sql.ast.statement.SQLDeleteStatement;
import com.alibaba.druid.sql.ast.statement.SQLJoinTableSource;
import com.alibaba.druid.sql.ast.statement.SQLUpdateStatement;
import com.alibaba.druid.sql.dialect.mysql.ast.statement.MySqlDeleteStatement;
import com.alibaba.druid.sql.visitor.SQLEvalVisitorUtils;
import com.bw.framework.exception.BaseRuntimeException;
import com.bw.framework.util.SpringContextConfig;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.google.common.hash.Hashing;

/**
 * 不安全更新或删除语句拦截器
 */
@Component
@ConditionalOnProperty(name = "bwapp.sys.safeSql.enable", havingValue = "true")
@Intercepts({ @Signature(type = StatementHandler.class, method = "prepare", args = { Connection.class, Integer.class }) })
public class SafeDeleteOrUpdateInterceptor implements Interceptor {
    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        doValidate((StatementHandler) invocation.getTarget());
        return invocation.proceed();
    }

    private void doValidate(StatementHandler statementHandler) {
        statementHandler = realTarget(statementHandler);
        MetaObject metaObj = SystemMetaObject.forObject(statementHandler);
        MappedStatement mappedStatement = (MappedStatement) metaObj.getValue("delegate.mappedStatement");
        SqlCommandType cmdType = mappedStatement.getSqlCommandType();
        if ((cmdType == SqlCommandType.UPDATE || cmdType == SqlCommandType.DELETE) && !excludeMethod.contains(mappedStatement.getId())) {
            validateSql(statementHandler.getBoundSql().getSql());
            LOG.debug("global safe delete/update validata prepared");
        }
    }

    private static void validateSql(String sql) {
        String cacheKey = Hashing.goodFastHash(128).newHasher().putString(sql, StandardCharsets.UTF_8).hash().toString();
        String dbType = SpringContextConfig.getProp("sys.mybatis.mapdir");
        DbType db = "pg".equals(dbType) ? DbType.postgresql : DbType.mysql;
        SQLStatement stat = CACHE.get(cacheKey, key -> SQLUtils.parseSingleStatement(sql, db, false));
        if (stat instanceof SQLDeleteStatement) {
            checkDelete((SQLDeleteStatement) stat);
        } else if (stat instanceof SQLUpdateStatement) {
            checkUpdate((SQLUpdateStatement) stat);
        }
    }

    @Override
    public Object plugin(Object target) {
        return target instanceof StatementHandler ? Plugin.wrap(target, this) : target;
    }

    @Override
    public void setProperties(Properties properties) {
        // DO NOTHING
    }

    /**
     * 获得被代理对象
     * @param <T>
     * @param target 被代理对象，可能被多次代理
     * @return
     */
    @SuppressWarnings("unchecked")
    private static <T> T realTarget(Object target) {
        while (Proxy.isProxyClass(target.getClass())) {
            MetaObject metaObject = SystemMetaObject.forObject(target);
            target = metaObject.getValue("h.target");
        }
        return (T) target;
    }

    /**
     * 检查删除语句
     * @param expr
     * @return
     */
    private static void checkDelete(SQLDeleteStatement expr) {
        boolean hasUsing = false;
        if (expr instanceof MySqlDeleteStatement) {
            hasUsing = expr.getUsing() != null;
        }
        SQLExpr where = expr.getWhere();
        boolean isJoinTableSource = expr.getTableSource() instanceof SQLJoinTableSource;
        if (where == null && (!hasUsing) && !isJoinTableSource) {
            throw new BaseRuntimeException("禁止无条件删除语句：".concat(expr.toString()));
        }
        if (isRisky(where)) {
            throw new BaseRuntimeException("禁止恒真条件删除语句：".concat(expr.toString()));
        }
    }

    /**
     * 检查删除语句
     * @param expr
     * @return
     */
    private static void checkUpdate(SQLUpdateStatement expr) {
        SQLExpr where = expr.getWhere();
        if (where == null) {
            throw new BaseRuntimeException("禁止无条件更新语句：".concat(expr.toString()));
        }
        if (isRisky(where)) {
            throw new BaseRuntimeException("禁止恒真条件更新语句：".concat(expr.toString()));
        }
    }

    /**
     * 判断危险条件
     * @param expr
     * @return
     */
    private static boolean isRisky(SQLExpr expr) {
        if (checkEvalValue(expr)) {
            return true;
        }
        if (expr instanceof SQLBinaryOpExpr) {
            SQLBinaryOpExpr binaryOpExpr = (SQLBinaryOpExpr) expr;
            SQLExpr leftExpr = binaryOpExpr.getLeft();
            SQLExpr rightExpr = binaryOpExpr.getRight();
            switch(binaryOpExpr.getOperator()) {
                case Equality:
                    return leftExpr.equals(rightExpr);
                case LessThan:
                case GreaterThan:
                case LessThanOrEqual:
                case GreaterThanOrEqual:
                    return leftExpr instanceof SQLLiteralExpr && rightExpr instanceof SQLLiteralExpr;
                case NotEqual:
                    return leftExpr instanceof SQLLiteralExpr && rightExpr instanceof SQLLiteralExpr && !leftExpr.equals(rightExpr);
                case BooleanAnd:
                    return isRisky(leftExpr) && isRisky(rightExpr);
                case BooleanOr:
                    return isRisky(leftExpr) || isRisky(rightExpr);
                default:
                    return false;
            }
        }
        return false;
    }

    private static boolean checkEvalValue(SQLExpr expr) {
        Object evalValue = expr.getAttribute(EVAL_VALUE);
        if (evalValue == null) {
            if (expr instanceof SQLBooleanExpr) {
                evalValue = ((SQLBooleanExpr) expr).getBooleanValue();
            } else if (expr instanceof SQLNumericLiteralExpr) {
                evalValue = ((SQLNumericLiteralExpr) expr).getNumber();
            } else if (expr instanceof SQLCharExpr) {
                evalValue = ((SQLCharExpr) expr).getText();
            } else if (expr instanceof SQLNCharExpr) {
                evalValue = ((SQLNCharExpr) expr).getText();
            }
        }
        Boolean result = SQLEvalVisitorUtils.castToBoolean(evalValue);
        return result != null && result;
    }

    @Value("#{'${bwapp.sys.safeSql.excludeMethod}'.split(',')}")
    private List<String> excludeMethod;

    private static final Cache<String, SQLStatement> CACHE = Caffeine.newBuilder()
            // 访问 20分钟 后失效
            .expireAfterAccess(Duration.ofMinutes(20))
            // 设置总权重为 100MB 字符长
            .maximumWeight(100L * 1024 * 1024)
            // 以 SQL 字符长度作为权重
            .weigher((String sql, SQLStatement ast) -> sql.length())
            // OOM 之前垃圾回收会强制回收
            .softValues().build();

    private static final Logger LOG = LoggerFactory.getLogger(SafeDeleteOrUpdateInterceptor.class);
}