package com.ai.gateway.module.ai.skill.source.support.adapter;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 插件 manifest 中 skills 字段读取器，第一版只解析字符串和字符串数组两种声明。
 */
@Component
public class PluginSkillPathReader {
    private static final Pattern SKILLS_ARRAY = Pattern.compile("\"skills\"\\s*:\\s*\\[(.*?)]", Pattern.DOTALL);
    private static final Pattern SKILLS_STRING = Pattern.compile("\"skills\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern JSON_STRING = Pattern.compile("\"([^\"]*)\"");

    /** 读取 skills 字段并只返回路径列表。 */
    public List<String> readSkillPaths(Path pluginJson) {
        return readSkillDeclaration(pluginJson).paths();
    }

    /** 读取 skills 字段，保留声明形式以便 Codex 字符串根目录执行递归扫描。 */
    public SkillPathDeclaration readSkillDeclaration(Path pluginJson) {
        try {
            String content = Files.readString(pluginJson, StandardCharsets.UTF_8);
            Matcher arrayMatcher = SKILLS_ARRAY.matcher(content);
            if (arrayMatcher.find()) {
                return new SkillPathDeclaration(readArray(arrayMatcher.group(1)), true);
            }
            Matcher stringMatcher = SKILLS_STRING.matcher(content);
            if (stringMatcher.find()) {
                return new SkillPathDeclaration(List.of(stringMatcher.group(1)), false);
            }
            return new SkillPathDeclaration(List.of(), true);
        } catch (IOException ex) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "插件 manifest 读取失败");
        }
    }

    private List<String> readArray(String content) {
        List<String> paths = new ArrayList<>();
        Matcher matcher = JSON_STRING.matcher(content);
        while (matcher.find()) {
            paths.add(matcher.group(1));
        }
        return paths;
    }

    /**
     * skills 字段声明结果，arrayDeclared 用来区分数组路径和字符串根目录语义。
     */
    public record SkillPathDeclaration(List<String> paths, boolean arrayDeclared) {
    }
}
