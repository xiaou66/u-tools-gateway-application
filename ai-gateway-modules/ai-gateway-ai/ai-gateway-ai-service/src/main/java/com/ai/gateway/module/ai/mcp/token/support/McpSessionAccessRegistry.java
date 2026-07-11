package com.ai.gateway.module.ai.mcp.token.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * MCP Session 身份注册表，只保存 Session 与 Token 记录的稳定关联。
 *
 * <p>权限内容不在此缓存，每次工具请求仍由 Token 服务重新读取数据库，保证禁用、过期
 * 和 Project/Scenario 关系变化立即生效。</p>
 */
public class McpSessionAccessRegistry {
    /** 活跃 Session 对应的 Token ID。 */
    private final Map<String, Long> tokenIds = new ConcurrentHashMap<>();

    /**
     * 绑定 Session 身份；重复绑定同一 Token 幂等，切换 Token 则拒绝。
     *
     * @param sessionId MCP Session ID
     * @param tokenId 已认证 Token ID
     */
    public void bind(String sessionId, Long tokenId) {
        Long existing = tokenIds.putIfAbsent(sessionId, tokenId);
        if (existing != null && !existing.equals(tokenId)) {
            throw exception(GlobalErrorCodeConstants.UNAUTHORIZED, "MCP Session 不允许切换 Token");
        }
    }

    /**
     * 读取 Session 已绑定的 Token ID。
     *
     * @param sessionId MCP Session ID
     * @return Token 记录 ID
     */
    public Long requireTokenId(String sessionId) {
        Long tokenId = tokenIds.get(sessionId);
        if (tokenId == null) {
            throw exception(GlobalErrorCodeConstants.UNAUTHORIZED, "MCP Session 未认证");
        }
        return tokenId;
    }

    /**
     * 连接关闭时移除 Session，避免无界保留已结束连接。
     *
     * @param sessionId MCP Session ID
     */
    public void remove(String sessionId) {
        tokenIds.remove(sessionId);
    }
}
