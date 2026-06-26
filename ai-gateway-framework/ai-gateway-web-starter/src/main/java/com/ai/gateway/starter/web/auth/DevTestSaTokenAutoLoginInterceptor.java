package com.ai.gateway.starter.web.auth;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

/**
 * 开发测试环境 Sa-Token 自动登录拦截器。
 *
 * <p>该拦截器只在开发和测试环境把 test1 这类测试 Token 注册为 Sa-Token 原生登录会话，
 * 使业务代码可以继续使用 StpUtil.checkLogin() 和 StpUtil.getLoginIdAsLong()。</p>
 */
public class DevTestSaTokenAutoLoginInterceptor implements HandlerInterceptor {

    private static final String DEV_PROFILE = "dev";

    private static final String TEST_PROFILE = "test";

    private static final String PROD_PROFILE = "prod";

    private static final String TOKEN_HEADER = "token";

    private final DevTestSaTokenProperties properties;

    private final DevTestTokenParser parser;

    private final String activeProfile;

    public DevTestSaTokenAutoLoginInterceptor(DevTestSaTokenProperties properties,
                                              DevTestTokenParser parser,
                                              String activeProfile) {
        this.properties = properties;
        this.parser = parser;
        this.activeProfile = activeProfile;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!isEnabled()) {
            return true;
        }
        String token = request.getHeader(TOKEN_HEADER);
        Optional<Long> userId = parser.parse(token, properties.getPrefix());
        if (userId.isEmpty()) {
            return true;
        }
        createLoginSessionIfNecessary(userId.get(), token);
        return true;
    }

    private boolean isEnabled() {
        if (!properties.isEnabled()) {
            return false;
        }
        // 生产环境绝不启用测试 Token，避免配置误开导致鉴权旁路。
        if (hasProfile(PROD_PROFILE)) {
            return false;
        }
        return hasProfile(DEV_PROFILE) || hasProfile(TEST_PROFILE);
    }

    private boolean hasProfile(String profile) {
        if (!StringUtils.hasText(activeProfile)) {
            return false;
        }
        String[] profiles = activeProfile.split(",");
        for (String current : profiles) {
            if (profile.equals(current.trim())) {
                return true;
            }
        }
        return false;
    }

    private void createLoginSessionIfNecessary(Long userId, String token) {
        Object loginId = getLoginIdByToken(token);
        if (String.valueOf(userId).equals(String.valueOf(loginId))) {
            return;
        }
        SaLoginParameter parameter = SaLoginParameter.create()
                .setToken(token)
                .setIsWriteHeader(false);
        // 这里创建的是 Sa-Token 原生登录会话，后续 checkLogin/getLoginIdAsLong 都走框架本身。
        StpUtil.createLoginSession(userId, parameter);
    }

    private Object getLoginIdByToken(String token) {
        try {
            return StpUtil.getLoginIdByToken(token);
        } catch (RuntimeException ex) {
            // Token 尚未创建登录态时，继续向下创建测试会话。
            return null;
        }
    }
}
