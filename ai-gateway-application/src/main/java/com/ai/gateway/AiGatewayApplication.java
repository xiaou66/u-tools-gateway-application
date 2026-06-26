package com.ai.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ai-gateway 后端启动入口，负责聚合 framework starter 并加载当前 profile 的运行配置。
 *
 * <p>首版不承载业务逻辑，后续业务模块应通过 Maven 依赖接入，避免启动层与领域实现耦合。</p>
 */
@SpringBootApplication
public class AiGatewayApplication {
    /**
     * 应用进程入口，交由 Spring Boot 完成自动配置、Bean 装配和 Web 容器启动。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(AiGatewayApplication.class, args);
    }
}
