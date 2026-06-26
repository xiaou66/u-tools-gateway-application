package com.ai.gateway.starter.web.auth;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 开发测试环境 Sa-Token 测试 Token 配置。
 *
 * <p>该能力用于本地联调绕过真实登录流程，必须由 profile 与显式开关共同控制，生产环境不得启用。</p>
 */
@Data
@ConfigurationProperties(prefix = "ai-gateway.web.dev-test-token")
public class DevTestSaTokenProperties {

    /**
     * 是否启用开发测试 Token 自动登录，默认关闭以避免非预期环境绕过鉴权。
     */
    private boolean enabled = false;

    /**
     * 测试 Token 前缀，例如 test1 表示 userId=1，调用方需与本地联调约定保持一致。
     */
    private String prefix = "test";
}
