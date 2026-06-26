package com.ai.gateway.starter.mybatis.type;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * PostgreSQL `timestamptz` 与 `LocalDateTime` 的兼容处理器。
 *
 * 资源模块当前延续项目里通用的 `LocalDateTime` 领域表达，但 PostgreSQL 资源表采用
 * `timestamp with time zone`。PostgreSQL JDBC 驱动在读取该列时会优先返回
 * `OffsetDateTime`，默认 MyBatis `LocalDateTimeTypeHandler` 会因此抛出类型转换异常。
 *
 * 这里统一做两件事：
 * 1. 读取时先按 `OffsetDateTime` 取值，再转换成 `LocalDateTime`；
 * 2. 写入时显式补上当前 JVM 时区偏移，避免再次落回无时区绑定。
 */
@MappedTypes(LocalDateTime.class)
@MappedJdbcTypes(JdbcType.TIMESTAMP)
public class PostgreSqlTimestamptzLocalDateTimeTypeHandler extends BaseTypeHandler<LocalDateTime> {
    @Override
    public void setNonNullParameter(
            PreparedStatement ps,
            int i,
            LocalDateTime parameter,
            JdbcType jdbcType
    ) throws SQLException {
        ps.setObject(i, parameter.atZone(ZoneId.systemDefault()).toOffsetDateTime());
    }

    @Override
    public LocalDateTime getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toLocalDateTime(rs.getObject(columnName, OffsetDateTime.class));
    }

    @Override
    public LocalDateTime getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toLocalDateTime(rs.getObject(columnIndex, OffsetDateTime.class));
    }

    @Override
    public LocalDateTime getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toLocalDateTime(cs.getObject(columnIndex, OffsetDateTime.class));
    }

    /**
     * JDBC 层允许返回空值，调用方继续沿用项目里既有的 `null` 语义。
     */
    private LocalDateTime toLocalDateTime(OffsetDateTime value) {
        return value == null ? null : value.toLocalDateTime();
    }
}
