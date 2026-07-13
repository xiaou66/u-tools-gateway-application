/*
 * 业务定位：固定控制台授权异常的业务响应契约，前端只依据响应体 code 处理身份状态。
 */
package com.ai.gateway.starter.web.handler;

import cn.dev33.satoken.exception.NotRoleException;
import com.ai.gateway.framework.common.pojo.CommonResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/** 授权异常统一映射测试。 */
class GlobalExceptionHandlerAuthorizationTest {
    /** 角色不足与权限不足统一返回业务 code=403，且不修改 HTTP 状态。 */
    @Test
    void roleFailureShouldReturnBusinessForbiddenWithoutChangingHttpStatus() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletResponse response = mock(HttpServletResponse.class);

        CommonResult<Object> result = handler.allExceptionHandler(
                mock(HttpServletRequest.class), response, new NotRoleException("auditor"));

        assertEquals(403, result.code());
        verifyNoInteractions(response);
    }
}
