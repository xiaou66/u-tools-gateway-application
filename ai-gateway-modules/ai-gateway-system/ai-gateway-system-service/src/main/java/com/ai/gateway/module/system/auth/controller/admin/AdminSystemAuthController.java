package com.ai.gateway.module.system.auth.controller.admin;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.system.auth.service.SystemAuthService;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginReqVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginRespVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemChangePasswordReqVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 控制台认证接口，提供匿名登录及登录后的身份和密码自助能力。
 */
@RestController
@RequestMapping("/system/auth")
@RequiredArgsConstructor
public class AdminSystemAuthController {
    /** 认证业务服务。 */
    private final SystemAuthService authService;
    /** 当前会话读取边界。 */
    private final SystemAuthSessionManager sessionManager;

    /** 用户名密码登录。 */
    @PostMapping("/login")
    public CommonResult<SystemAuthLoginRespVO> login(
            @Valid @RequestBody SystemAuthLoginReqVO req, HttpServletRequest request) {
        return CommonResult.success(authService.login(req, request.getRemoteAddr()));
    }

    /** 注销当前客户端 Token。 */
    @PostMapping("/logout")
    public CommonResult<Boolean> logout() {
        authService.logout();
        return CommonResult.success(true);
    }

    /** 获取当前数据库身份与实时授权。 */
    @GetMapping("/me")
    public CommonResult<SystemAuthLoginRespVO> me() {
        return CommonResult.success(authService.getCurrentUser(sessionManager.currentUserId()));
    }

    /** 验证当前密码并修改本人密码。 */
    @PutMapping("/change-password")
    public CommonResult<Boolean> changePassword(@Valid @RequestBody SystemChangePasswordReqVO req) {
        authService.changePassword(sessionManager.currentUserId(), req);
        return CommonResult.success(true);
    }
}
