package com.ai.gateway.config;

import com.ai.gateway.module.ai.mcp.runtime.GatewayDynamicToolProvider;
import com.ai.gateway.module.ai.mcp.runtime.GatewayMcpSessionRegistry;
import com.ai.gateway.module.ai.mcp.runtime.GatewayToolCallRouter;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.ai.gateway.module.ai.mcp.token.support.McpAccessContextHolder;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpNotificationHandler;
import io.modelcontextprotocol.server.McpRequestHandler;
import io.modelcontextprotocol.server.transport.WebMvcSseServerTransportProvider;
import io.modelcontextprotocol.server.transport.WebMvcStreamableServerTransportProvider;
import io.modelcontextprotocol.spec.McpLoggableSession;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpServerSession;
import io.modelcontextprotocol.spec.McpStreamableServerSession;
import jakarta.annotation.PreDestroy;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gateway MCP 双入站 Transport 配置，使用同一动态运行时同时开放 Streamable HTTP 与 SSE。
 */
@Configuration
@ConditionalOnProperty(prefix = "ai-gateway.mcp.inbound", name = "enabled", havingValue = "true", matchIfMissing = true)
public class McpDualTransportConfiguration {
    /** MCP Transport Context 中保存鉴权结果的键。 */
    public static final String ACCESS_CONTEXT_KEY = "gateway.mcp.access-context";

    /**
     * 创建 Streamable HTTP Provider，固定入口为 {@code /mcp}。
     */
    @Bean
    public WebMvcStreamableServerTransportProvider gatewayStreamableTransport(ObjectMapper objectMapper) {
        return WebMvcStreamableServerTransportProvider.builder()
                .jsonMapper(new JacksonMcpJsonMapper(objectMapper))
                .mcpEndpoint("/mcp")
                .contextExtractor(this::extractContext)
                .build();
    }

    /**
     * 创建传统 SSE Provider，事件流入口为 {@code /sse}，消息提交入口为 {@code /mcp/message}。
     */
    @Bean
    public WebMvcSseServerTransportProvider gatewaySseTransport(ObjectMapper objectMapper) {
        return WebMvcSseServerTransportProvider.builder()
                .jsonMapper(new JacksonMcpJsonMapper(objectMapper))
                .sseEndpoint("/sse")
                .messageEndpoint("/mcp/message")
                .contextExtractor(this::extractContext)
                .build();
    }

    /** 注册 Streamable HTTP RouterFunction。 */
    @Bean
    public RouterFunction<ServerResponse> gatewayStreamableRouter(
            WebMvcStreamableServerTransportProvider gatewayStreamableTransport) {
        return gatewayStreamableTransport.getRouterFunction();
    }

    /** 注册 SSE RouterFunction。 */
    @Bean
    public RouterFunction<ServerResponse> gatewaySseRouter(
            WebMvcSseServerTransportProvider gatewaySseTransport) {
        return gatewaySseTransport.getRouterFunction();
    }

    /**
     * 构建共用动态协议运行时，并把两种 Provider 接到各自 SDK Session Factory。
     */
    @Bean
    public GatewayInboundMcpRuntime gatewayInboundMcpRuntime(
            WebMvcStreamableServerTransportProvider gatewayStreamableTransport,
            WebMvcSseServerTransportProvider gatewaySseTransport,
            ApplicationContext context) {
        return new GatewayInboundMcpRuntime(
                gatewayStreamableTransport, gatewaySseTransport, runtimeOptions(context));
    }

    private McpTransportContext extractContext(ServerRequest request) {
        return McpTransportContext.create(Map.of(
                ACCESS_CONTEXT_KEY, McpAccessContextHolder.getRequired()));
    }

    private RuntimeOptions runtimeOptions(ApplicationContext context) {
        String serverName = context.getEnvironment()
                .getProperty("ai-gateway.mcp.inbound.name", "ai-gateway");
        String serverVersion = context.getEnvironment()
                .getProperty("ai-gateway.mcp.inbound.version", "0.1.0");
        Duration requestTimeout = context.getEnvironment().getProperty(
                "ai-gateway.mcp.inbound.request-timeout", Duration.class, Duration.ofSeconds(60));
        return new RuntimeOptions(
                context.getBean(GatewayDynamicToolProvider.class),
                context.getBean(GatewayToolCallRouter.class),
                context.getBean(GatewayMcpSessionRegistry.class),
                context.getBean(ToolCallbackProvider.class),
                context.getBean(ObjectMapper.class),
                new McpSchema.Implementation(serverName, serverVersion),
                requestTimeout);
    }

    /** 动态运行时依赖选项，避免构造函数暴露过多位置参数。 */
    private record RuntimeOptions(
            GatewayDynamicToolProvider dynamicToolProvider,
            GatewayToolCallRouter toolCallRouter,
            GatewayMcpSessionRegistry sessionRegistry,
            ToolCallbackProvider toolCallbackProvider,
            ObjectMapper objectMapper,
            McpSchema.Implementation serverInfo,
            Duration requestTimeout) {
    }

    /**
     * 双协议共用运行时，动态处理 tools/list 与 tools/call，并维护可定向通知的 SDK Session。
     */
    public static class GatewayInboundMcpRuntime {
        private final GatewayDynamicToolProvider dynamicToolProvider;
        private final GatewayToolCallRouter toolCallRouter;
        private final GatewayMcpSessionRegistry sessionRegistry;
        private final Map<String, ToolCallback> builtinTools;
        private final ObjectMapper objectMapper;
        private final McpSchema.Implementation serverInfo;
        private final Duration requestTimeout;
        private final Map<String, McpLoggableSession> sdkSessions = new ConcurrentHashMap<>();

        /**
         * 初始化共用 Handler，并分别设置 Streamable HTTP 与 SSE Session Factory。
         */
        GatewayInboundMcpRuntime(
                WebMvcStreamableServerTransportProvider streamableTransport,
                WebMvcSseServerTransportProvider sseTransport,
                RuntimeOptions options) {
            this.dynamicToolProvider = options.dynamicToolProvider();
            this.toolCallRouter = options.toolCallRouter();
            this.sessionRegistry = options.sessionRegistry();
            this.builtinTools = indexBuiltinTools(options.toolCallbackProvider());
            this.objectMapper = options.objectMapper();
            this.serverInfo = options.serverInfo();
            this.requestTimeout = options.requestTimeout();
            Map<String, McpRequestHandler<?>> requests = requestHandlers();
            Map<String, McpNotificationHandler> notifications = notificationHandlers();
            streamableTransport.setSessionFactory(initializeRequest ->
                    startStreamableSession(initializeRequest, requests, notifications));
            sseTransport.setSessionFactory(transport -> startSseSession(transport, requests, notifications));
        }

        /**
         * 应用退出时关闭 SDK Session，避免事件流和挂起请求残留。
         */
        @PreDestroy
        public void close() {
            sdkSessions.values().forEach(session -> session.closeGracefully().block(requestTimeout));
            sdkSessions.clear();
        }

        private Map<String, McpRequestHandler<?>> requestHandlers() {
            Map<String, McpRequestHandler<?>> handlers = new LinkedHashMap<>();
            handlers.put(McpSchema.METHOD_PING, (exchange, params) -> Mono.just(Map.of()));
            handlers.put(McpSchema.METHOD_TOOLS_LIST, (exchange, params) -> Mono.fromCallable(() ->
                    new McpSchema.ListToolsResult(listTools(exchange), null)));
            handlers.put(McpSchema.METHOD_TOOLS_CALL, (exchange, params) -> Mono.fromCallable(() ->
                    callTool(exchange, params)));
            return Map.copyOf(handlers);
        }

        private Map<String, McpNotificationHandler> notificationHandlers() {
            return Map.of(McpSchema.METHOD_NOTIFICATION_INITIALIZED, (exchange, params) -> Mono.empty());
        }

        private McpStreamableServerSession.McpStreamableServerSessionInit startStreamableSession(
                McpSchema.InitializeRequest request,
                Map<String, McpRequestHandler<?>> requests,
                Map<String, McpNotificationHandler> notifications) {
            String sessionId = UUID.randomUUID().toString();
            McpStreamableServerSession session = new McpStreamableServerSession(
                    sessionId, request.capabilities(), request.clientInfo(), requestTimeout, requests, notifications);
            sdkSessions.put(sessionId, session);
            return new McpStreamableServerSession.McpStreamableServerSessionInit(
                    session, Mono.just(initializeResult(request)));
        }

        private McpServerSession startSseSession(
                io.modelcontextprotocol.spec.McpServerTransport transport,
                Map<String, McpRequestHandler<?>> requests,
                Map<String, McpNotificationHandler> notifications) {
            String sessionId = UUID.randomUUID().toString();
            McpServerSession session = new McpServerSession(
                    sessionId, requestTimeout, transport,
                    request -> Mono.just(initializeResult(request)), requests, notifications);
            sdkSessions.put(sessionId, session);
            return session;
        }

        private McpSchema.InitializeResult initializeResult(McpSchema.InitializeRequest request) {
            McpSchema.ServerCapabilities capabilities = McpSchema.ServerCapabilities.builder()
                    .tools(true)
                    .build();
            return new McpSchema.InitializeResult(
                    request.protocolVersion(), capabilities, serverInfo, "AI Gateway 动态工具入口");
        }

        private List<McpSchema.Tool> listTools(io.modelcontextprotocol.server.McpAsyncServerExchange exchange) {
            McpAccessContext context = accessContext(exchange);
            registerSession(exchange, context);
            List<McpSchema.Tool> tools = new ArrayList<>(builtinTools());
            tools.addAll(dynamicToolProvider.listTools(context));
            return List.copyOf(tools);
        }

        private McpSchema.CallToolResult callTool(
                io.modelcontextprotocol.server.McpAsyncServerExchange exchange, Object params) {
            McpSchema.CallToolRequest request = objectMapper.convertValue(params, McpSchema.CallToolRequest.class);
            McpAccessContext context = accessContext(exchange);
            ToolCallback builtin = builtinTools.get(request.name());
            if (builtin != null) {
                return callBuiltin(context, builtin, request.arguments());
            }
            return toolCallRouter.call(context, request.name(), request.arguments());
        }

        private List<McpSchema.Tool> builtinTools() {
            return builtinTools.values().stream().map(callback -> {
                var definition = callback.getToolDefinition();
                return new McpSchema.Tool(
                        definition.name(), null, definition.description(), parseSchema(definition.inputSchema()),
                        null, null, Map.of("source", "BUILTIN"));
            }).toList();
        }

        private McpSchema.CallToolResult callBuiltin(
                McpAccessContext context, ToolCallback callback, Map<String, Object> arguments) {
            McpAccessContextHolder.set(context);
            try {
                String response = callback.call(objectMapper.writeValueAsString(arguments));
                return McpSchema.CallToolResult.builder().addTextContent(response).isError(false).build();
            } catch (JsonProcessingException ex) {
                throw new IllegalArgumentException("内置 MCP Tool 参数无法序列化", ex);
            } finally {
                McpAccessContextHolder.clear();
            }
        }

        private McpSchema.JsonSchema parseSchema(String schema) {
            try {
                return objectMapper.readValue(schema, McpSchema.JsonSchema.class);
            } catch (JsonProcessingException ex) {
                throw new IllegalStateException("内置 MCP Tool Schema 无法解析", ex);
            }
        }

        private McpAccessContext accessContext(io.modelcontextprotocol.server.McpAsyncServerExchange exchange) {
            Object context = exchange.transportContext().get(ACCESS_CONTEXT_KEY);
            if (context instanceof McpAccessContext accessContext) {
                return accessContext;
            }
            throw new IllegalStateException("MCP Session 缺少已认证访问上下文");
        }

        private void registerSession(
                io.modelcontextprotocol.server.McpAsyncServerExchange exchange, McpAccessContext context) {
            String sessionId = exchange.sessionId();
            sessionRegistry.register(sessionId, context, () -> notifyToolsChanged(sessionId));
        }

        private void notifyToolsChanged(String sessionId) {
            McpLoggableSession session = sdkSessions.get(sessionId);
            if (session == null) {
                sessionRegistry.remove(sessionId);
                return;
            }
            session.sendNotification(McpSchema.METHOD_NOTIFICATION_TOOLS_LIST_CHANGED, Map.of())
                    .block(requestTimeout);
        }

        private static Map<String, ToolCallback> indexBuiltinTools(ToolCallbackProvider provider) {
            Map<String, ToolCallback> tools = new LinkedHashMap<>();
            Arrays.stream(provider.getToolCallbacks())
                    .forEach(callback -> tools.put(callback.getToolDefinition().name(), callback));
            return Map.copyOf(tools);
        }
    }
}
