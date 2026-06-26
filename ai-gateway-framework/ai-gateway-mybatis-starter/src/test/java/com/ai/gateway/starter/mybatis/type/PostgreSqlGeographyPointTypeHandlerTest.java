package com.ai.gateway.starter.mybatis.type;

import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.PreparedStatement;
import java.sql.Types;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * PostgreSQL geography 点位处理器测试。
 *
 * <p>这里不依赖真实 PostGIS，只验证最关键的 JDBC 绑定契约：
 * 写入 geography 字段时，参数必须以 `Types.OTHER` 形式提交，避免驱动退回普通字符串绑定。</p>
 */
class PostgreSqlGeographyPointTypeHandlerTest {
    /**
     * EWKT 点位字符串写入时，应显式使用 `Types.OTHER`。
     */
    @Test
    void setParameterShouldWriteGeographyAsJdbcOther() throws Exception {
        PostgreSqlGeographyPointTypeHandler handler = new PostgreSqlGeographyPointTypeHandler();
        RecordingPreparedStatement recorder = new RecordingPreparedStatement();
        PreparedStatement preparedStatement = recorder.proxy();

        handler.setParameter(preparedStatement, 3, "SRID=4326;POINT(2.337644 48.8606111)", null);

        assertEquals(3, recorder.index);
        assertEquals("SRID=4326;POINT(2.337644 48.8606111)", recorder.value);
        assertEquals(Types.OTHER, recorder.sqlType);
    }

    /**
     * PreparedStatement 记录器，只保留当前测试需要的 JDBC 绑定信息。
     */
    private static final class RecordingPreparedStatement implements InvocationHandler {
        private Integer index;
        private Object value;
        private Integer sqlType;

        PreparedStatement proxy() {
            return (PreparedStatement) Proxy.newProxyInstance(
                    getClass().getClassLoader(),
                    new Class<?>[]{PreparedStatement.class},
                    this
            );
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            if ("setObject".equals(method.getName())) {
                index = (Integer) args[0];
                value = args[1];
                sqlType = (Integer) args[2];
                return null;
            }
            if ("setNull".equals(method.getName())) {
                index = (Integer) args[0];
                value = null;
                sqlType = (Integer) args[1];
                return null;
            }
            if ("toString".equals(method.getName())) {
                return "PreparedStatementProxy";
            }
            throw new UnsupportedOperationException("未支持的 PreparedStatement 方法: " + method.getName());
        }
    }
}
