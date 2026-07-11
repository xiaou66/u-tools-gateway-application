package com.ai.gateway.module.ai.mcp.proxy.config;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 外部 MCP 凭证解析测试，固定 v0.1 原样存储前的结构校验边界。
 */
class ExternalMcpCredentialParserTest {
    /** 被测解析器。 */
    private final ExternalMcpCredentialParser parser = new ExternalMcpCredentialParser(new ObjectMapper());

    /**
     * 固定 headers 对象是当前版本唯一支持的凭证结构。
     */
    @Test
    void parseHeaders_shouldReturnStringHeaders() {
        String json = "{\"headers\":{\"Authorization\":\"Bearer abc\",\"X-API-Key\":\"key\"}}";

        Map<String, String> headers = parser.parseHeaders(json);

        assertEquals("Bearer abc", headers.get("Authorization"));
        assertEquals("key", headers.get("X-API-Key"));
    }

    /**
     * 空凭证表示外部 MCP 不需要认证。
     */
    @Test
    void parseHeaders_shouldAllowEmptyCredential() {
        assertTrue(parser.parseHeaders(null).isEmpty());
        assertTrue(parser.parseHeaders(" ").isEmpty());
    }

    /**
     * Header 值必须是字符串，避免对象被隐式序列化后产生不可预测请求。
     */
    @Test
    void parseHeaders_shouldRejectNonStringValue() {
        assertThrows(ServiceException.class,
                () -> parser.parseHeaders("{\"headers\":{\"X-API-Key\":123}}"));
    }

    /**
     * 连接控制 Header 由 HTTP Client 管理，管理员凭证不得覆盖。
     */
    @Test
    void parseHeaders_shouldRejectConnectionControlHeader() {
        assertThrows(ServiceException.class,
                () -> parser.parseHeaders("{\"headers\":{\"Host\":\"example.com\"}}"));
    }
}
