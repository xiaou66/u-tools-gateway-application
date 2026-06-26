package com.ai.gateway.framework.common.util.http;

import java.net.HttpURLConnection;
import java.net.URL;

/**
 * @date 2024/7/27
 */
public final class HttpUtils {
    /**
     * 用于检查链接是否失效
     * @param link 链接
     * @param timeout 超时时间(秒)
     * @return true:链接有效 false:链接失效
     */
    public static boolean checkLink(String link,int timeout) {
        try {
            URL url = new URL(link);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(timeout * 1000); // 设置连接超时时间
            int responseCode = connection.getResponseCode();
            return responseCode == HttpURLConnection.HTTP_OK;
        } catch (Exception e) {
            // 出现异常，链接失效
            return false;
        }
    }
}
