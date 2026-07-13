/*
 * 业务定位：验证系统管理接口中的明文凭据不会被 Lombok 生成的 toString 泄露。
 * 适用于日志、断言失败与调试输出等隐式字符串化场景。
 */
package com.ai.gateway.module.system;

import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditClearReqVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginReqVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginRespVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemChangePasswordReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserAssignRolesReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateRespVO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** 明文密码字段字符串化脱敏契约测试。 */
class SensitiveSystemVoToStringTest {
    /** 登录密码不得出现在请求对象字符串中。 */
    @Test
    void loginRequest_shouldExcludePasswordFromToString() {
        SystemAuthLoginReqVO request = new SystemAuthLoginReqVO();
        request.setPassword("login-secret-91");
        assertExcludes(request, "login-secret-91");
    }

    /** 登录响应 Token 不得出现在响应对象字符串中。 */
    @Test
    void loginResponse_shouldExcludeTokenFromToString() {
        SystemAuthLoginRespVO response = new SystemAuthLoginRespVO();
        response.setToken("login-token-secret-98");
        assertExcludes(response, "login-token-secret-98");
    }

    /** 当前密码和新密码都不得出现在改密请求字符串中。 */
    @Test
    void changePasswordRequest_shouldExcludeBothPasswordsFromToString() {
        SystemChangePasswordReqVO request = new SystemChangePasswordReqVO();
        request.setCurrentPassword("current-secret-92");
        request.setNewPassword("new-secret-93");
        assertExcludes(request, "current-secret-92");
        assertExcludes(request, "new-secret-93");
    }

    /** 高风险用户管理请求中的二次认证密码不得进入字符串输出。 */
    @Test
    void userManagementRequests_shouldExcludeCurrentPasswordFromToString() {
        SystemUserAssignRolesReqVO assignRoles = new SystemUserAssignRolesReqVO();
        assignRoles.setCurrentPassword("assign-secret-94");
        SystemUserCreateReqVO createUser = new SystemUserCreateReqVO();
        createUser.setCurrentPassword("create-secret-95");
        assertExcludes(assignRoles, "assign-secret-94");
        assertExcludes(createUser, "create-secret-95");
    }

    /** 一次性临时密码不得进入响应对象的字符串输出。 */
    @Test
    void temporaryPasswordResponse_shouldExcludePasswordFromToString() {
        SystemUserCreateRespVO response = new SystemUserCreateRespVO();
        response.setTemporaryPassword("temporary-secret-96");
        assertExcludes(response, "temporary-secret-96");
    }

    /** 审计清空二次认证密码不得进入请求对象字符串输出。 */
    @Test
    void auditClearRequest_shouldExcludeCurrentPasswordFromToString() {
        SystemAuditClearReqVO request = new SystemAuditClearReqVO();
        request.setCurrentPassword("audit-secret-97");
        assertExcludes(request, "audit-secret-97");
    }

    /** 断言对象字符串不包含指定明文，避免测试自身输出完整凭据。 */
    private void assertExcludes(Object value, String plaintext) {
        assertFalse(value.toString().contains(plaintext));
    }
}
