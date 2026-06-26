package com.ai.gateway.framework.common.util.servlet;

import com.ai.gateway.framework.common.util.json.JsonUtils;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * @date 2024/2/3
 */
public final class ServletUtils {

    public static final String APPLICATION_JSON_UTF8_VALUE = "application/json;charset=UTF-8";

    public static final MediaType APPLICATION_JSON_UTF8 = new MediaType("application", "json",StandardCharsets.UTF_8);

    /**
     * 往 response 写入 JSON
     * @param response 响应体
     * @param object 对象
     * @throws IOException
     */
    public static void writeJSON(HttpServletResponse response, Object object) throws IOException {
        String content = JsonUtils.toJsonString(object);
        response.setContentType(APPLICATION_JSON_UTF8_VALUE);
        try (Writer writer = response.getWriter()) {
            writer.write(content);
            writer.flush();
        }
    }


    /**
     * 获得请求
     *
     * @return HttpServletRequest
     */
    public static HttpServletRequest getRequest() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (!(requestAttributes instanceof ServletRequestAttributes)) {
            return null;
        }
        return ((ServletRequestAttributes) requestAttributes).getRequest();
    }

    /**
     * 是否是 JSON 请求
     * @return
     */
    public static boolean isJsonRequest() {
        HttpServletRequest request = getRequest();
        Assert.notNull(request, "未获取到 HttpServletRequest 对象");
        return isJsonRequest(request);
    }

    /**
     * 是否是 JSON 请求
     * @param request 请求
     * @return
     */
    public static boolean isJsonRequest(ServletRequest request) {
        return StringUtils.startsWithIgnoreCase(request.getContentType(), MediaType.APPLICATION_JSON_VALUE);
    }

    /**
     * 获取 Query 参数
     * @param request 请求
     * @return 参数
     */
    public static Map<String, String> getParamMap(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        for (Map.Entry<String, String[]> entry : request.getParameterMap().entrySet()) {
            params.put(entry.getKey(), StringUtils.arrayToCommaDelimitedString(entry.getValue()));
        }
        return params;

    }

}
