/*
 * 业务定位：为 Web Starter 集成测试提供带权限注解的真实管理端路由。
 */
package com.ai.gateway.starter.web.test.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ai.gateway.framework.common.pojo.CommonResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理端安全测试 Controller，仅用于验证真实 Spring MVC 拦截器链。 */
@RestController
@RequestMapping("/system/auth")
public class TestSecurityController {
    /** 匿名登录白名单测试入口。 */
    @PostMapping("/login")
    public CommonResult<Boolean> login() {
        return CommonResult.success(true);
    }

    /** 只要求全局登录门禁的测试入口。 */
    @GetMapping("/plain")
    public CommonResult<Boolean> plain() {
        return CommonResult.success(true);
    }

    /** 同时要求登录状态与具体权限的测试入口。 */
    @GetMapping("/permission")
    @SaCheckPermission("test:read")
    public CommonResult<Boolean> permission() {
        return CommonResult.success(true);
    }
}
