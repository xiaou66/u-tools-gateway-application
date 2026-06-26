package com.ai.gateway.starter.mybatis;

import com.baomidou.mybatisplus.autoconfigure.ConfigurationCustomizer;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.ai.gateway.starter.mybatis.handler.DefaultDBFieldHandler;
import com.ai.gateway.starter.mybatis.type.PostgreSqlTimestamptzLocalDateTimeTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import java.time.LocalDateTime;

@AutoConfiguration
public class MybatisAutoConfiguration {


    /**
     * 分页插件
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor mybatisPlusInterceptor = new MybatisPlusInterceptor();
        mybatisPlusInterceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return mybatisPlusInterceptor;
    }

    /**
     * 自动填充参数类
     */
    @Bean
    public MetaObjectHandler defaultMetaObjectHandler(){
        return new DefaultDBFieldHandler();
    }

    /**
     * 注册 PostgreSQL `timestamptz` 与项目内 `LocalDateTime` 的兼容处理器。
     *
     * 资源模块的资源表和采集表都使用 `timestamp with time zone`，如果不覆盖默认
     * `LocalDateTimeTypeHandler`，JDBC 读取时会因为驱动返回 `OffsetDateTime` 而直接报错。
     */
    @Bean
    public ConfigurationCustomizer postgreSqlTimestamptzLocalDateTimeCustomizer() {
        return configuration -> {
            configuration.getTypeHandlerRegistry().register(
                    LocalDateTime.class,
                    PostgreSqlTimestamptzLocalDateTimeTypeHandler.class
            );
            configuration.getTypeHandlerRegistry().register(
                    LocalDateTime.class,
                    JdbcType.TIMESTAMP,
                    PostgreSqlTimestamptzLocalDateTimeTypeHandler.class
            );
        };
    }

}
