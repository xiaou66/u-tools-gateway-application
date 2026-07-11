package com.ai.gateway.module.ai.mcp.proxy.transport;

import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpConnectionConfig;
import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpCredentialParser;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.http.HttpClient;

/**
 * SSE 出站 Client，兼容通过事件流下发消息提交 Endpoint 的传统 MCP 协议。
 */
@Component
@RequiredArgsConstructor
public class SseMcpTransportClient implements ExternalMcpTransportClient {
    private static final String TRANSPORT = "SSE";

    private final ExternalMcpCredentialParser credentialParser;
    private final ExternalMcpConnectionConfig connectionConfig;

    /**
     * 返回持久化协议标识，供注册表进行精确分派。
     *
     * @return SSE 标识
     */
    @Override
    public String transport() {
        return TRANSPORT;
    }

    /**
     * 使用完整 SSE Endpoint 与 Server 凭证创建并初始化会话。
     *
     * @param server Server 连接配置
     * @return 已初始化 Client
     */
    @Override
    public McpSyncClient connect(AiMcpServerDO server) {
        ExternalMcpTransportSupport.EndpointParts endpoint =
                ExternalMcpTransportSupport.parseEndpoint(server.getEndpoint());
        HttpClientSseClientTransport transport = HttpClientSseClientTransport
                .builder(endpoint.baseUri())
                .sseEndpoint(endpoint.path())
                .connectTimeout(connectionConfig.getConnectTimeout())
                .customizeClient(builder -> builder.followRedirects(HttpClient.Redirect.NORMAL))
                .customizeRequest(builder -> ExternalMcpTransportSupport.applyHeaders(
                        builder, server, credentialParser))
                .build();
        return ExternalMcpTransportSupport.initialize(transport, connectionConfig.getCallToolTimeout());
    }
}
