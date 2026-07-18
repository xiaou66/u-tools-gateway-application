package com.ai.gateway.module.ai.audit.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditFilterOptionRespVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditFilterOptionsReqVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditPageReqVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditRespVO;
import com.ai.gateway.module.ai.audit.service.AiMcpAuditQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * MCP 审计后台查询接口，为内部管理员提供只读调用追溯能力。
 */
@RestController
@RequestMapping("/ai/audit-logs")
@RequiredArgsConstructor
public class AdminAiMcpAuditController {

    private final AiMcpAuditQueryService auditQueryService;

    /**
     * 按组合条件分页查询审计摘要。
     */
    @GetMapping("/page")
    @SaCheckPermission(AI_AUDIT_READ)
    public CommonResult<PageResult<AdminAiMcpAuditRespVO>> page(@Valid AdminAiMcpAuditPageReqVO req) {
        return CommonResult.success(auditQueryService.page(req));
    }

    /**
     * 按审计历史分页查询筛选候选，不复用资源管理列表权限。
     */
    @GetMapping("/filter-options")
    @SaCheckPermission(AI_AUDIT_READ)
    public CommonResult<PageResult<AdminAiMcpAuditFilterOptionRespVO>> filterOptions(
            @Valid AdminAiMcpAuditFilterOptionsReqVO req) {
        return CommonResult.success(auditQueryService.filterOptions(req));
    }

    /**
     * 查询单条审计详情。
     */
    @GetMapping("/get")
    @SaCheckPermission(AI_AUDIT_READ)
    public CommonResult<AdminAiMcpAuditRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(auditQueryService.get(id));
    }
}
