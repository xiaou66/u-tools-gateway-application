package com.ai.gateway.starter.web.util;

import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

/**
 * web 工具类
 */
public final class WebFrameworkUtils {
    /**
     * app_id
     */
    private static final String APP_ID = "x-app-id";

    /**
     * 设备
     */
    private static final String DEVICE = "x-device";

    /**
     * 获取当前请求的 HttpServletRequest
     */
    public static HttpServletRequest request() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }

        return null;
    }

    public static Optional<HttpServletRequest> requestOpt() {
        return Optional.ofNullable(request());
    }


    /**
     * 获取当前请求的 app_id
     */
    public static String appId() {
        return requestOpt()
                .map(request -> request.getHeader(APP_ID))
                .orElse(null);
    }

    /**
     * 获取当前登录人 id
     */
    public static Long userId() {
        return StpUtil.getLoginIdAsLong();
    }

    public static String device() {
        return requestOpt()
                .map(request -> request.getHeader(DEVICE))
                .orElse(null);
    }
}
