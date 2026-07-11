package com.ai.gateway.module.ai.mcp.proxy.transport;

import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpConnectionConfig;
import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpCredentialParser;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.http.HttpClient;

/**
 * Streamable HTTP 出站 Client，使用 MCP Java SDK 完成协议握手与消息交换。
 */
@Component
@RequiredArgsConstructor
public class StreamableHttpMcpTransportClient implements ExternalMcpTransportClient {
    private static final String TRANSPORT = "STREAMABLE_HTTP";

    private final ExternalMcpCredentialParser credentialParser;
    private final ExternalMcpConnectionConfig connectionConfig;

    /**
     * 返回持久化协议标识，供注册表进行精确分派。
     *
     * @return Streamable HTTP 标识
     */
    @Override
    public String transport() {
        return TRANSPORT;
    }

    /**
     * 使用完整 Endpoint 与 Server 凭证创建并初始化 Streamable HTTP 会话。
     *
     * @param server Server 连接配置
     * @return 已初始化 Client
     */
    @Override
    public McpSyncClient connect(AiMcpServerDO server) {
        ExternalMcpTransportSupport.EndpointParts endpoint =
                ExternalMcpTransportSupport.parseEndpoint(server.getEndpoint());
        HttpClientStreamableHttpTransport transport = HttpClientStreamableHttpTransport
                .builder(endpoint.baseUri())
                .endpoint(endpoint.path())
                .connectTimeout(connectionConfig.getConnectTimeout())
                .customizeClient(builder -> builder.followRedirects(HttpClient.Redirect.NORMAL))
                .customizeRequest(builder -> ExternalMcpTransportSupport.applyHeaders(
                        builder, server, credentialParser))
                .build();
        return ExternalMcpTransportSupport.initialize(transport, connectionConfig.getCallToolTimeout());
    }
}
