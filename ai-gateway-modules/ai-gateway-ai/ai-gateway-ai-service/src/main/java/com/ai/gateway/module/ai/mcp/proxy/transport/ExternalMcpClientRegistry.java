package com.ai.gateway.module.ai.mcp.proxy.transport;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 外部 MCP Client 注册表，按配置的 Transport 精确选择协议实现。
 */
@Component
public class ExternalMcpClientRegistry {
    private final Map<String, ExternalMcpTransportClient> clients;

    /**
     * 构建注册表并拒绝重复 Transport，避免运行时选择结果依赖 Bean 顺序。
     *
     * @param clients Spring 管理的协议 Client
     */
    public ExternalMcpClientRegistry(List<ExternalMcpTransportClient> clients) {
        this.clients = clients.stream().collect(Collectors.toUnmodifiableMap(
                client -> normalize(client.transport()), Function.identity()));
    }

    /**
     * 获取指定 Transport 的 Client；STDIO 和未知协议均不进入运行态。
     *
     * @param transport Transport 标识
     * @return 对应协议 Client
     */
    public ExternalMcpTransportClient require(String transport) {
        ExternalMcpTransportClient client = clients.get(normalize(transport));
        if (client == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "不支持的远程 MCP Transport: " + transport);
        }
        return client;
    }

    private static String normalize(String transport) {
        return transport == null ? "" : transport.trim().toUpperCase(Locale.ROOT);
    }
}
