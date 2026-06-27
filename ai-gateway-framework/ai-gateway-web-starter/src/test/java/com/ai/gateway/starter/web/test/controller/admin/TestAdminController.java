package com.ai.gateway.starter.web.test.controller.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台测试控制器，用于验证统一端前缀配置是否覆盖 controller.admin 包。
 */
@RestController
@RequestMapping("/users")
public class TestAdminController {
    /**
     * 测试登录路由，不承载业务逻辑，仅用于断言最终 MVC 映射路径。
     */
    @GetMapping("/login")
    public String login() {
        return "ok";
    }

    /**
     * 测试分页路由，用于验证带自定义请求头的浏览器预检请求可以通过统一 CORS 配置。
     */
    @GetMapping("/page")
    public String page() {
        return "ok";
    }
}
