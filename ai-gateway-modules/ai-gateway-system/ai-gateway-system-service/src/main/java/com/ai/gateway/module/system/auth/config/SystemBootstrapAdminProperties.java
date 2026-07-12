package com.ai.gateway.module.system.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 首位超级管理员引导配置，仅在系统用户表为空时由初始化器读取。
 *
 * <p>配置前缀可自动映射到 {@code AI_GATEWAY_BOOTSTRAP_ADMIN_USERNAME}、
 * {@code AI_GATEWAY_BOOTSTRAP_ADMIN_DISPLAY_NAME} 和 {@code AI_GATEWAY_BOOTSTRAP_ADMIN_PASSWORD}。</p>
 */
@Component
@ConfigurationProperties(prefix = "ai-gateway.system.bootstrap-admin")
public class SystemBootstrapAdminProperties {
    /** 创建后不可修改的管理员用户名。 */
    private String username;
    /** 管理界面和审计使用的展示名称。 */
    private String displayName;
    /** 仅在引导成功时消费的临时明文密码。 */
    private String password;

    /**
     * 返回管理员用户名。
     *
     * @return 管理员用户名
     */
    public String getUsername() {
        return username;
    }

    /**
     * 设置管理员用户名。
     *
     * @param username 管理员用户名
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * 返回管理员展示名称。
     *
     * @return 展示名称
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * 设置管理员展示名称。
     *
     * @param displayName 展示名称
     */
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    /**
     * 返回引导临时密码；非空用户表场景不得调用。
     *
     * @return 临时密码
     */
    public String getPassword() {
        return password;
    }

    /**
     * 设置引导临时密码。
     *
     * @param password 临时密码
     */
    public void setPassword(String password) {
        this.password = password;
    }
}
