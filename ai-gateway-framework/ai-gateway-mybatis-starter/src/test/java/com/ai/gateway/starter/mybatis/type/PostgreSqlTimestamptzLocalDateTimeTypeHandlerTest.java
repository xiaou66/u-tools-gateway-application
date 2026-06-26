package com.ai.gateway.starter.mybatis.type;

import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * PostgreSQL `timestamptz` 时间处理器测试。
 *
 * 这里不依赖真实数据库，直接固定 JDBC 层最关键的读写契约：
 * 读取时必须能从 `OffsetDateTime` 还原出 `LocalDateTime`；
 * 写入时必须向驱动交付带时区的时间对象，避免再落回默认处理器。
 */
class PostgreSqlTimestamptzLocalDateTimeTypeHandlerTest {
    /**
     * `timestamptz` 结果读取时，应允许 PostgreSQL 驱动先返回 `OffsetDateTime`，
     * 再由处理器转换成业务层继续使用的 `LocalDateTime`。
     */
    @Test
    void getResultShouldConvertOffsetDateTimeToLocalDateTime() throws Exception {
        PostgreSqlTimestamptzLocalDateTimeTypeHandler handler =
                new PostgreSqlTimestamptzLocalDateTimeTypeHandler();
        ResultSet resultSet = resultSetProxy(OffsetDateTime.parse("2026-06-07T13:14:15+02:00"));

        LocalDateTime result = handler.getResult(resultSet, "create_time");

        assertEquals(LocalDateTime.of(2026, 6, 7, 13, 14, 15), result);
    }

    /**
     * 写入时必须显式包装为带时区的时间，避免 MyBatis 默认 `LocalDateTimeTypeHandler`
     * 继续按无时区时间绑定，最终在 PostgreSQL `timestamptz` 列上触发兼容问题。
     */
    @Test
    void setParameterShouldWriteOffsetDateTime() throws Exception {
        PostgreSqlTimestamptzLocalDateTimeTypeHandler handler =
                new PostgreSqlTimestamptzLocalDateTimeTypeHandler();
        RecordingPreparedStatement recorder = new RecordingPreparedStatement();
        PreparedStatement preparedStatement = recorder.proxy();

        handler.setParameter(preparedStatement, 2, LocalDateTime.of(2026, 6, 7, 21, 30, 0), null);

        assertEquals(2, recorder.index);
        assertEquals(OffsetDateTime.of(2026, 6, 7, 21, 30, 0, 0, ZoneOffset.systemDefault().getRules()
                .getOffset(LocalDateTime.of(2026, 6, 7, 21, 30, 0))), recorder.value);
    }

    /**
     * 只代理当前测试需要的 `getObject(String, Class)` 行为，避免引入额外 mock 依赖。
     */
    private ResultSet resultSetProxy(OffsetDateTime value) {
        InvocationHandler handler = (proxy, method, args) -> {
            if ("getObject".equals(method.getName()) && args.length == 2 && args[1] == OffsetDateTime.class) {
                return value;
            }
            if ("wasNull".equals(method.getName())) {
                return value == null;
            }
            if ("toString".equals(method.getName())) {
                return "ResultSetProxy";
            }
            throw new UnsupportedOperationException("未支持的 ResultSet 方法: " + method.getName());
        };
        return (ResultSet) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[]{ResultSet.class},
                handler
        );
    }

    /**
     * PreparedStatement 记录器，只关心处理器最终往 JDBC 里写了什么值。
     */
    private static final class RecordingPreparedStatement implements InvocationHandler {
        private Integer index;
        private Object value;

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
                return null;
            }
            if ("toString".equals(method.getName())) {
                return "PreparedStatementProxy";
            }
            throw new UnsupportedOperationException("未支持的 PreparedStatement 方法: " + method.getName());
        }
    }
}
