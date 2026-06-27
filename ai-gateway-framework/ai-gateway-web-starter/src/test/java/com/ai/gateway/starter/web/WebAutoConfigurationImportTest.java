package com.ai.gateway.starter.web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;

/**
 * Web 自动配置导入测试，确保 starter 被应用依赖后可以进入 Spring Boot 自动配置链路。
 */
class WebAutoConfigurationImportTest {
    /**
     * 自动配置候选必须使用当前项目包名，避免包名迁移后配置类无法被 Spring Boot 加载。
     */
    @Test
    void shouldExposeAiGatewayWebAutoConfiguration() {
        ImportCandidates candidates = ImportCandidates.load(AutoConfiguration.class,
                WebAutoConfigurationImportTest.class.getClassLoader());

        assertTrue(candidates.getCandidates().contains(WebAutoConfiguration.class.getName()));
    }

    /**
     * 默认包规则必须覆盖直接位于 controller.admin 包中的接口类，这是当前业务模块的主流放置方式。
     */
    @Test
    void shouldMatchControllerPackageItself() {
        AntPathMatcher matcher = new AntPathMatcher(".");

        assertTrue(matcher.match(new com.ai.gateway.starter.web.configure.WebProperties().getAdminApi().getController(),
                "com.ai.gateway.system.users.controller.admin"));
    }

    /**
     * Web MVC 配置生效后，后台包下的控制器应由统一配置补齐 /admin 前缀。
     */
    @Test
    void shouldAddAdminPrefixForAdminControllerPackage() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(WebMvcAutoConfiguration.class, WebAutoConfiguration.class))
                .withBean(com.ai.gateway.starter.web.test.controller.admin.TestAdminController.class)
                .run(context -> {
                    RequestMappingHandlerMapping mapping = context.getBean(RequestMappingHandlerMapping.class);

                    assertTrue(mapping.getHandlerMethods().keySet().stream()
                            .anyMatch(info -> hasPattern(info, "/admin/users/login")));
                });
    }

    /**
     * 浏览器携带 Authorization 访问控制台接口时会触发 OPTIONS 预检，统一 CORS 配置必须放行。
     */
    @Test
    void shouldAllowCorsPreflightWithAuthorizationHeader() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(WebMvcAutoConfiguration.class, WebAutoConfiguration.class))
                .withBean(com.ai.gateway.starter.web.test.controller.admin.TestAdminController.class)
                .run(context -> {
                    MockMvc mockMvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context.getSourceApplicationContext())
                            .build();

                    MockHttpServletResponse response = mockMvc.perform(options("/admin/users/page")
                                    .header("Origin", "http://localhost:5173")
                                    .header("Access-Control-Request-Method", "GET")
                                    .header("Access-Control-Request-Headers", "authorization"))
                            .andReturn()
                            .getResponse();

                    assertTrue(response.getStatus() < 400);
                    assertTrue("http://localhost:5173".equals(response.getHeader("Access-Control-Allow-Origin")));
                });
    }

    private boolean hasPattern(RequestMappingInfo info, String pattern) {
        if (info.getPathPatternsCondition() != null) {
            return info.getPathPatternsCondition().getPatternValues().contains(pattern);
        }
        return info.getPatternsCondition() != null && info.getPatternsCondition().getPatterns().contains(pattern);
    }
}
