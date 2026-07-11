package com.ai.gateway.module.ai.mcp.integration;

import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpConnectionConfig;
import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpCredentialParser;
import com.ai.gateway.module.ai.mcp.proxy.transport.StreamableHttpMcpTransportClient;
import com.ai.gateway.module.ai.mcp.proxy.transport.McpTransportWarningFilter;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 公网外部 MCP 冒烟测试，仅在显式开启时验证 Context7 与 DeepWiki 的真实协议和工具调用。
 */
class ExternalMcpSmokeTest {
    /** 生产 Streamable HTTP Client。 */
    private StreamableHttpMcpTransportClient transportClient;
    /** SDK 0.18.3 对可选 GET 通知流 405 的精确日志过滤器。 */
    private McpTransportWarningFilter warningFilter;

    /**
     * 默认 CI 不访问公网，只有 {@code -DexternalMcpSmoke=true} 才执行。
     */
    @BeforeEach
    void requireExplicitOptIn() {
        Assumptions.assumeTrue(Boolean.getBoolean("externalMcpSmoke"),
                "公网 MCP 冒烟默认关闭；使用 -DexternalMcpSmoke=true 显式开启");
        ExternalMcpConnectionConfig config = new ExternalMcpConnectionConfig();
        transportClient = new StreamableHttpMcpTransportClient(
                new ExternalMcpCredentialParser(new ObjectMapper()), config);
        warningFilter = new McpTransportWarningFilter();
        warningFilter.register();
    }

    /**
     * Context7 必须能列出并调用库标识解析工具，证明不止完成 initialize。
     */
    @Test
    void shouldCallContext7ResolveLibraryId() {
        assertToolCall(
                "context7",
                "https://mcp.context7.com/mcp",
                "resolve-library-id",
                Map.of("libraryName", "react", "query", "React hooks reference"));
    }

    /**
     * DeepWiki 必须能列出并调用仓库结构读取工具，使用公开仓库避免认证依赖。
     */
    @Test
    void shouldCallDeepWikiReadWikiStructure() {
        assertToolCall(
                "deepwiki",
                "https://mcp.deepwiki.com/mcp",
                "read_wiki_structure",
                Map.of("repoName", "facebook/react"));
    }

    /**
     * 完成外部服务的工具发现与真实调用，并给失败断言保留服务名和工具名上下文。
     */
    private void assertToolCall(String key, String endpoint, String toolName, Map<String, Object> arguments) {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setKey(key);
        server.setEndpoint(endpoint);
        try (McpSyncClient client = transportClient.connect(server)) {
            assertTrue(client.listTools().tools().stream().anyMatch(tool -> toolName.equals(tool.name())),
                    () -> key + " 未暴露预期工具 " + toolName);
            McpSchema.CallToolResult result = client.callTool(new McpSchema.CallToolRequest(toolName, arguments));
            assertFalse(Boolean.TRUE.equals(result.isError()),
                    () -> key + "." + toolName + " 返回 isError=true");
            assertFalse(result.content().isEmpty(), () -> key + "." + toolName + " 返回空内容");
        } catch (RuntimeException ex) {
            throw new AssertionError(key + "." + toolName + " 公网 MCP 协议或调用失败", ex);
        } finally {
            warningFilter.unregister();
        }
    }
}
