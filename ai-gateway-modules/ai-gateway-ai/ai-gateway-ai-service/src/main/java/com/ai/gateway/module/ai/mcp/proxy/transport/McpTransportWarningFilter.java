package com.ai.gateway.module.ai.mcp.proxy.transport;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.turbo.TurboFilter;
import ch.qos.logback.core.spi.FilterReply;
import io.modelcontextprotocol.spec.McpTransportException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.springframework.stereotype.Component;

/**
 * MCP SDK 日志兼容过滤器，适用于远程 Server 明确拒绝可选 GET 通知流的场景。
 *
 * <p>MCP SDK 0.18.3 会在切换回请求响应模式前，把 {@code 405 + application/json}
 * 误交给 SSE 解析器并输出 WARN。该异常不会中断初始化、工具发现或工具调用，因此这里只
 * 过滤这一条已确认无害的日志；认证、会话和其他 HTTP 状态异常仍按原路径输出。</p>
 */
@Component
public class McpTransportWarningFilter extends TurboFilter {
    private static final String LIFECYCLE_LOGGER = "io.modelcontextprotocol.client.LifecycleInitializer";
    private static final String HANDLING_EXCEPTION = "Handling exception";
    private static final String UNSUPPORTED_NOTIFICATION_STREAM =
            "Invalid SSE response. Status code: 405";

    /**
     * 在 Spring 创建远程 MCP 同步任务前注册全局过滤器。
     */
    @PostConstruct
    public void register() {
        loggerContext().addTurboFilter(this);
        start();
    }

    /**
     * 应用退出时移除过滤器，避免测试或热重载环境持有旧实例。
     */
    @PreDestroy
    public void unregister() {
        loggerContext().getTurboFilterList().remove(this);
        stop();
    }

    /**
     * 仅拒绝 SDK 0.18.3 对通知流 405 的已知误报，其余事件交回正常日志链。
     */
    @Override
    public FilterReply decide(
            Marker marker, Logger logger, Level level, String format, Object[] params, Throwable throwable) {
        if (!isKnownCompatibilityWarning(logger, level, format, throwable)) {
            return FilterReply.NEUTRAL;
        }
        return FilterReply.DENY;
    }

    private boolean isKnownCompatibilityWarning(
            Logger logger, Level level, String format, Throwable throwable) {
        return logger != null
                && LIFECYCLE_LOGGER.equals(logger.getName())
                && Level.WARN.equals(level)
                && HANDLING_EXCEPTION.equals(format)
                && throwable instanceof McpTransportException
                && throwable.getMessage() != null
                && throwable.getMessage().contains(UNSUPPORTED_NOTIFICATION_STREAM);
    }

    private LoggerContext loggerContext() {
        return (LoggerContext) LoggerFactory.getILoggerFactory();
    }
}
