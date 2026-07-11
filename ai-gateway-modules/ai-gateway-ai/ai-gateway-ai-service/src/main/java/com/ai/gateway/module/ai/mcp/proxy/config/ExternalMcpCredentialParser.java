package com.ai.gateway.module.ai.mcp.proxy.config;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 外部 MCP 凭证解析器，将受控 JSON 转换为远程 HTTP 请求 Header。
 */
@Component
@RequiredArgsConstructor
public class ExternalMcpCredentialParser {
    /** 单个 Server 最多配置的凭证 Header 数量。 */
    private static final int MAX_HEADER_COUNT = 32;

    /** 单个 Header 值最大长度，避免配置错误造成异常内存占用。 */
    private static final int MAX_HEADER_VALUE_LENGTH = 8192;

    /** 必须由 HTTP Client 管理的连接控制 Header。 */
    private static final Set<String> FORBIDDEN_HEADERS = Set.of(
            "host", "content-length", "connection", "transfer-encoding", "upgrade");

    private final ObjectMapper objectMapper;

    /**
     * 解析固定的 {@code {"headers": {...}}} 凭证结构。
     *
     * @param credentialJson 原样持久化的凭证 JSON
     * @return 可注入远程请求的 Header
     */
    public Map<String, String> parseHeaders(String credentialJson) {
        if (!StringUtils.hasText(credentialJson)) {
            return Map.of();
        }
        try {
            return readHeaders(objectMapper.readTree(credentialJson));
        } catch (JsonProcessingException ex) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP 凭证 JSON 格式不正确");
        }
    }

    private Map<String, String> readHeaders(JsonNode root) {
        JsonNode headers = root.isObject() ? root.get("headers") : null;
        if (headers == null || !headers.isObject() || root.size() != 1 || headers.size() > MAX_HEADER_COUNT) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP 凭证必须是仅包含 headers 的对象");
        }
        Map<String, String> result = new LinkedHashMap<>();
        headers.properties().forEach(entry -> appendHeader(result, entry.getKey(), entry.getValue()));
        return Map.copyOf(result);
    }

    private void appendHeader(Map<String, String> result, String name, JsonNode valueNode) {
        if (!StringUtils.hasText(name) || !valueNode.isTextual()) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP 凭证 Header 名称和值必须是字符串");
        }
        if (FORBIDDEN_HEADERS.contains(name.toLowerCase(Locale.ROOT))) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP 凭证不允许设置连接控制 Header");
        }
        String value = valueNode.textValue();
        if (value.length() > MAX_HEADER_VALUE_LENGTH) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP 凭证 Header 值过长");
        }
        result.put(name, value);
    }
}
