/*
 * 业务定位：锁定系统审计筛选参数与仓库 MCP 审计使用同一结果状态词汇。
 * 适用于管理端组合筛选进入查询服务前的边界校验。
 */
package com.ai.gateway.module.system.audit.controller.admin.vo;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 系统审计结果状态筛选契约测试。 */
class SystemAuditPageReqVOTest {
    /** Bean Validation 校验器，模拟控制器的参数校验边界。 */
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    /** SUCCESS 与统一后的 FAILED 必须是合法筛选状态。 */
    @Test
    void resultStatus_shouldAcceptSupportedValues() {
        assertTrue(validator.validate(request("SUCCESS")).isEmpty());
        assertTrue(validator.validate(request("FAILED")).isEmpty());
    }

    /** 旧 FAILURE 状态必须被拒绝，避免查询契约继续产生两套词汇。 */
    @Test
    void resultStatus_shouldRejectFailure() {
        SystemAuditPageReqVO request = request("FAILURE");
        assertFalse(validator.validate(request).isEmpty());
    }

    /** 创建满足分页基础约束的筛选请求。 */
    private SystemAuditPageReqVO request(String resultStatus) {
        SystemAuditPageReqVO request = new SystemAuditPageReqVO();
        request.setPageNo(1);
        request.setPageSize(10);
        request.setResultStatus(resultStatus);
        return request;
    }
}
