package com.ai.gateway.starter.web.auth;

import org.springframework.util.StringUtils;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 开发测试 Token 解析器。
 *
 * <p>仅解析形如 test1 的测试 Token，不负责创建登录态。</p>
 *
 */
public class DevTestTokenParser {

    private static final String POSITIVE_LONG_PATTERN = "[1-9][0-9]*";

    /**
     * 解析测试 Token 中的用户 ID。
     *
     * @param token  请求头中的 Token
     * @param prefix 测试 Token 前缀
     * @return 解析成功的用户 ID
     */
    public Optional<Long> parse(String token, String prefix) {
        if (!StringUtils.hasText(token) || !StringUtils.hasText(prefix)) {
            return Optional.empty();
        }
        String regex = Pattern.quote(prefix) + POSITIVE_LONG_PATTERN;
        if (!Pattern.matches(regex, token)) {
            return Optional.empty();
        }
        return parseUserId(token.substring(prefix.length()));
    }

    private Optional<Long> parseUserId(String userIdText) {
        try {
            return Optional.of(Long.parseLong(userIdText));
        } catch (NumberFormatException ex) {
            // 用户 ID 超过 Long 上限时忽略测试 Token，交给正常鉴权链路处理。
            return Optional.empty();
        }
    }
}
