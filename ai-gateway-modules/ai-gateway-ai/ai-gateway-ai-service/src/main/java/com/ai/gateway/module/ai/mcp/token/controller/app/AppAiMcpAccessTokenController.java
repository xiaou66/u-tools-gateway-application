package com.ai.gateway.module.ai.mcp.token.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.ai.gateway.starter.web.auth.SystemAuthenticationAccessPolicy;
import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppCreateMcpAccessTokenReqVO;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppCreatedMcpAccessTokenRespVO;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppMcpAccessTokenRespVO;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户 MCP Token 接口，供登录用户维护自己访问 Gateway MCP 的令牌。
 */
@RestController
@RequestMapping("/ai/mcp-tokens")
@RequiredArgsConstructor
public class AppAiMcpAccessTokenController {
    private final AiMcpAccessTokenService tokenService;
    /** 自有 Token 仍要求用户启用且已完成首次改密。 */
    private final SystemAuthenticationAccessPolicy accessPolicy;

    /**
     * 查询当前用户自己的 Token 元数据。
     */
    @GetMapping("/list")
    public CommonResult<List<AppMcpAccessTokenRespVO>> list() {
        return CommonResult.success(tokenService.listTokens(currentUserId()));
    }

    /**
     * 创建当前用户自己的 MCP Token，明文只在本次响应返回。
     */
    @PostMapping("/create")
    public CommonResult<AppCreatedMcpAccessTokenRespVO> create(@Valid @RequestBody AppCreateMcpAccessTokenReqVO req) {
        return CommonResult.success(tokenService.createToken(currentUserId(), req));
    }

    /**
     * 禁用当前用户自己的 MCP Token。
     */
    @PutMapping("/disable")
    public CommonResult<Boolean> disable(@RequestParam("id") Long id) {
        tokenService.disableToken(currentUserId(), id);
        return CommonResult.success(true);
    }

    /**
     * 删除当前用户自己的 MCP Token。
     */
    @DeleteMapping("/delete")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        tokenService.deleteToken(currentUserId(), id);
        return CommonResult.success(true);
    }

    private Long currentUserId() {
        StpUtil.checkLogin();
        Long userId = StpUtil.getLoginIdAsLong();
        accessPolicy.checkAccess(userId, "/app/ai/mcp-tokens");
        return userId;
    }
}
