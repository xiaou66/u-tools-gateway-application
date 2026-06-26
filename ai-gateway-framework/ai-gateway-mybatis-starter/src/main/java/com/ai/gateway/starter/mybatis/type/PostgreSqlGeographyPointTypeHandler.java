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
 * PostgreSQL geography 点位字符串处理器。
 *
 * <p>资源采集链路会先把经纬度整理成 EWKT（Extended Well-Known Text，带 SRID 的点位字符串），
 * 再写入 PostGIS `geography` 列。若按默认字符串参数绑定，PostgreSQL 会把参数当成 `varchar`，
 * 最终在插入 `geography` 列时触发类型不兼容异常，因此这里统一按 `OTHER` 类型提交给驱动。</p>
 */
@MappedJdbcTypes(JdbcType.OTHER)
@MappedTypes(String.class)
public class PostgreSqlGeographyPointTypeHandler implements TypeHandler<String> {
    @Override
    public void setParameter(PreparedStatement ps, int i, String parameter, JdbcType jdbcType) throws SQLException {
        if (parameter == null || parameter.isBlank()) {
            ps.setNull(i, Types.OTHER);
            return;
        }
        ps.setObject(i, parameter, Types.OTHER);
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
