package com.ai.gateway.module.ai.mcp.token.service;

import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppCreateMcpAccessTokenReqVO;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppCreatedMcpAccessTokenRespVO;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppMcpAccessTokenRespVO;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.mcp.token.controller.admin.vo.AdminAiMcpTokenPageReqVO;
import com.ai.gateway.module.ai.mcp.token.controller.admin.vo.AdminAiMcpTokenRespVO;
import com.ai.gateway.module.ai.mcp.token.dal.dataobject.AiMcpAccessTokenDO;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;

import java.util.List;

/**
 * MCP Access Token 服务，维护用户访问 Gateway MCP 的令牌生命周期。
 */
public interface AiMcpAccessTokenService {
    /**
     * 创建用户 Token，明文只在响应中返回一次。
     *
     * @param userId 用户 ID
     * @param req 创建请求
     * @return 创建响应
     */
    AppCreatedMcpAccessTokenRespVO createToken(Long userId, AppCreateMcpAccessTokenReqVO req);

    /**
     * 查询用户自己的 Token 元数据列表，不返回明文或哈希。
     *
     * @param userId 用户 ID
     * @return Token 元数据列表
     */
    List<AppMcpAccessTokenRespVO> listTokens(Long userId);

    /**
     * 禁用用户自己的 Token，禁用后新的 MCP 请求会被拒绝。
     *
     * @param userId 用户 ID
     * @param tokenId Token ID
     */
    void disableToken(Long userId, Long tokenId);

    /**
     * 批量禁用指定用户全部仍启用的 Token，供同步用户禁用事件调用。
     *
     * @param userId 用户 ID
     * @return 实际受影响 Token 数量
     */
    long disableAllByUserId(Long userId);

    /** 查询全部用户 Token 安全元数据分页。 */
    PageResult<AdminAiMcpTokenRespVO> pageAll(AdminAiMcpTokenPageReqVO req);

    /** 禁用任意用户 Token，不返回明文或哈希。 */
    void disableAny(Long tokenId);

    /**
     * 删除用户自己的 Token。
     *
     * @param userId 用户 ID
     * @param tokenId Token ID
     */
    void deleteToken(Long userId, Long tokenId);

    /**
     * 运行时认证明文 Token，并返回已启用的 Token 元数据。
     *
     * @param plainToken 明文 Token
     * @return Token 元数据
     */
    AiMcpAccessTokenDO authenticate(String plainToken);

    /**
     * 认证 Token 并解析当前项目、场景授权上下文。
     *
     * @param plainToken 明文 MCP Token
     * @param remoteIp 请求来源 IP 摘要
     * @return 每次请求使用的最新授权上下文
     */
    McpAccessContext authenticateAndResolve(String plainToken, String remoteIp);
}
