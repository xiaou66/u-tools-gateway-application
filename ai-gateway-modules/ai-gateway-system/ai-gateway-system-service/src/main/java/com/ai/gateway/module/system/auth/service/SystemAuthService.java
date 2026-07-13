package com.ai.gateway.module.system.auth.service;

import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginReqVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginRespVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemChangePasswordReqVO;

/**
 * 控制台认证服务，负责凭据校验、登录态和个人密码生命周期。
 */
public interface SystemAuthService {
    /** 登录并返回当前身份摘要。 */
    SystemAuthLoginRespVO login(SystemAuthLoginReqVO req, String sourceIp);

    /** 注销当前 Token。 */
    void logout();

    /** 获取当前身份摘要。 */
    SystemAuthLoginRespVO getCurrentUser(Long userId);

    /** 修改当前用户密码。 */
    void changePassword(Long userId, SystemChangePasswordReqVO req);
}
