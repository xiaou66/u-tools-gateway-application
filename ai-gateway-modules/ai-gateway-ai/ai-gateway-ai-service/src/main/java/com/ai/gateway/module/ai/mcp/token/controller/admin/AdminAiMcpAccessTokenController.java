/*
 * 业务定位：提供跨用户 MCP Token 风险处置入口，严格限制为元数据查询与禁用操作。
 */
package com.ai.gateway.module.ai.mcp.token.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.mcp.token.controller.admin.vo.AdminAiMcpTokenPageReqVO;
import com.ai.gateway.module.ai.mcp.token.controller.admin.vo.AdminAiMcpTokenRespVO;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 全局 MCP Token 管理 Controller，不提供敏感凭据读取能力。 */
@RestController
@RequestMapping("/ai/mcp-tokens")
@RequiredArgsConstructor
public class AdminAiMcpAccessTokenController {
    /** MCP Token 生命周期服务。 */
    private final AiMcpAccessTokenService tokenService;

    /** 查询全部用户 Token 的安全元数据。 */
    @GetMapping("/page-all")
    @SaCheckPermission(AI_MCP_TOKEN_MANAGE_ALL)
    public CommonResult<PageResult<AdminAiMcpTokenRespVO>> pageAll(@Valid AdminAiMcpTokenPageReqVO req) {
        return CommonResult.success(tokenService.pageAll(req));
    }

    /** 禁用任意用户 Token，操作结果不回显凭据内容。 */
    @PutMapping("/disable-any")
    @SaCheckPermission(AI_MCP_TOKEN_MANAGE_ALL)
    public CommonResult<Boolean> disableAny(@RequestParam("id") Long id) {
        tokenService.disableAny(id);
        return CommonResult.success(true);
    }
}
