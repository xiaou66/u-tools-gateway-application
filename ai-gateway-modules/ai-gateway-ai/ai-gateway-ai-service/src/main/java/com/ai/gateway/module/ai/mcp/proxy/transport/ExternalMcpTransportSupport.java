package com.ai.gateway.module.ai.mcp.proxy.transport;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpCredentialParser;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpClientTransport;

import java.net.URI;
import java.net.http.HttpRequest;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 外部 MCP Transport 共用支持逻辑，统一 Endpoint 校验、凭证注入和 SDK 初始化参数。
 */
final class ExternalMcpTransportSupport {
    private ExternalMcpTransportSupport() {
    }

    /**
     * 校验并拆分完整 Endpoint，Transport Builder 需要分别接收服务根地址与路径。
     *
     * @param endpoint 管理端配置的完整 Endpoint
     * @return 已校验的 Endpoint
     */
    static EndpointParts parseEndpoint(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            if (!isHttp(uri) || uri.getHost() == null || uri.getFragment() != null) {
                throw new IllegalArgumentException("invalid endpoint");
            }
            String baseUri = uri.getScheme() + "://" + uri.getRawAuthority();
            String path = uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
            if (uri.getRawQuery() != null) {
                path += "?" + uri.getRawQuery();
            }
            return new EndpointParts(baseUri, path);
        } catch (IllegalArgumentException ex) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP Endpoint 必须是有效的 HTTP 或 HTTPS 地址");
        }
    }

    /**
     * 将不透明凭证配置注入每个 SDK HTTP 请求，避免凭证进入 URL 或日志。
     *
     * @param builder SDK 请求 Builder
     * @param server Server 配置
     * @param credentialParser 凭证解析器
     */
    static void applyHeaders(
            HttpRequest.Builder builder, AiMcpServerDO server, ExternalMcpCredentialParser credentialParser) {
        credentialParser.parseHeaders(server.getEncryptedCredentialJson()).forEach(builder::header);
    }

    /**
     * 构建并初始化同步 Client；初始化失败由调用方视为连接失败且不进入缓存。
     *
     * @param transport SDK Transport
     * @param requestTimeout 单次协议请求超时
     * @return 已初始化 Client
     */
    static McpSyncClient initialize(McpClientTransport transport, java.time.Duration requestTimeout) {
        McpSyncClient client = McpClient.sync(transport)
                .initializationTimeout(requestTimeout)
                .requestTimeout(requestTimeout)
                .build();
        try {
            client.initialize();
            return client;
        } catch (RuntimeException ex) {
            client.close();
            throw ex;
        }
    }

    private static boolean isHttp(URI uri) {
        return "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
    }

    /**
     * Transport Builder 所需的服务根地址与协议入口路径。
     */
    record EndpointParts(String baseUri, String path) {
    }
}
