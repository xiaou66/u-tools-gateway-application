package com.ai.gateway.starter.mybatis.type;

import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;
import org.apache.ibatis.type.TypeHandler;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * PostgreSQL jsonb 字符串类型处理器。
 *
 * 资源采集链路里存在“上层业务直接持有 JSON 字符串、数据库列定义为 jsonb”的场景。
 * 如果直接按普通 varchar 绑定，PostgreSQL 会拒绝插入，因此这里统一把字符串包装成
 * jsonb 参数对象，避免每个 Mapper 手写 cast 片段。
 */
@MappedJdbcTypes(JdbcType.OTHER)
@MappedTypes(String.class)
public class JsonbStringTypeHandler implements TypeHandler<String> {
    private static final String EMPTY_JSON_OBJECT = "{}";

    @Override
    public void setParameter(PreparedStatement ps, int i, String parameter, JdbcType jdbcType) throws SQLException {
        ps.setObject(i, parameter == null || parameter.isBlank() ? EMPTY_JSON_OBJECT : parameter, Types.OTHER);
    }

    @Override
    public String getResult(ResultSet rs, String columnName) throws SQLException {
        return rs.getString(columnName);
    }

    @Override
    public String getResult(ResultSet rs, int columnIndex) throws SQLException {
        return rs.getString(columnIndex);
    }

    @Override
    public String getResult(CallableStatement cs, int columnIndex) throws SQLException {
        return cs.getString(columnIndex);
    }
}
