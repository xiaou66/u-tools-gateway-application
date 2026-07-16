package com.ai.gateway.module.system.audit.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditClearReqVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditEventOptionRespVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditPageReqVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditRespVO;
import com.ai.gateway.module.system.audit.service.SystemAuditService;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 后台系统审计接口，提供分页、详情和高风险清空操作。 */
@RestController
@RequestMapping("/system/audit-logs")
@RequiredArgsConstructor
public class AdminSystemAuditController {
    /** 系统审计服务。 */
    private final SystemAuditService auditService;
    /** 当前会话边界。 */
    private final SystemAuthSessionManager sessionManager;

    /** 分页查询系统审计。 */
    @GetMapping("/page")
    @SaCheckPermission(SYSTEM_AUDIT_READ)
    public CommonResult<PageResult<SystemAuditRespVO>> page(@Valid SystemAuditPageReqVO req) {
        return CommonResult.success(auditService.page(req));
    }

    /** 查询系统审计详情。 */
    @GetMapping("/get")
    @SaCheckPermission(SYSTEM_AUDIT_READ)
    public CommonResult<SystemAuditRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(auditService.get(id));
    }

    /** 查询全部稳定事件选项。 */
    @GetMapping("/event-options")
    @SaCheckPermission(SYSTEM_AUDIT_READ)
    public CommonResult<List<SystemAuditEventOptionRespVO>> eventOptions() {
        return CommonResult.success(auditService.listEventOptions());
    }

    /** 二次认证后清空系统审计并留下新的清空证据。 */
    @DeleteMapping("/clear")
    @SaCheckPermission(SYSTEM_AUDIT_CLEAR)
    @SaCheckRole("super_admin")
    public CommonResult<Boolean> clear(
            @Valid @RequestBody SystemAuditClearReqVO req, HttpServletRequest request) {
        auditService.clear(sessionManager.currentUserId(), request.getRemoteAddr(), req);
        return CommonResult.success(true);
    }
}
