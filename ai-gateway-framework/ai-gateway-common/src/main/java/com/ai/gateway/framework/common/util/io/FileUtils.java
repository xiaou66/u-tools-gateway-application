package com.ai.gateway.framework.common.util.io;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.nio.file.Paths;
import java.util.Base64;

/**
 * 文件工具类
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class FileUtils {
    /**
     * 获取文件后缀名
     *
     * @param fileName 文件名
     * @return 后缀名
     */
    public static String getSuffix(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return "";
        }
        int index = fileName.lastIndexOf(".");
        if (index == -1) {
            return "";
        }
        return fileName.substring(index + 1);
    }

    /**
     * 获取文件名
     * @param path 文件路径
     * @return  文件名
     */
    public static String getFileName(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }

       return Paths.get(path).getFileName().toString();
    }

    /**
     * 获取文件大小
     * @param base64 base64 字符串
     * @return 文件大小 单位 B
     */
    public static Long getFileSizeByBase64(String base64) {
        /**检测是否含有base64,文件头)*/
        int index = base64.lastIndexOf(",");
        if (index > 0) {
            base64 = base64.substring(index + 1);
        }
        // 获取base64字符串长度(不含data:audio/wav;base64,文件头)
        int size0 = base64.length();

        // 获取字符串的尾巴的最后10个字符，用于判断尾巴是否有等号，
        // 正常生成的base64文件'等号'不会超过4个
        String tail = base64.substring(size0 - 10);
        int equalIndex = tail.indexOf("=");
        if (equalIndex > 0) {
            size0 = size0 - (10 - equalIndex);
        }
        byte[] imageBytes = Base64.getDecoder().decode(base64);
        return (long) imageBytes.length;
    }
}
