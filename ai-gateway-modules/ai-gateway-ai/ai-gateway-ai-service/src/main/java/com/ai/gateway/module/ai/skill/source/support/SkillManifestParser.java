package com.ai.gateway.module.ai.skill.source.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.skill.source.dto.SkillManifest;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * SKILL.md 解析器，负责将入口文件拆分为元数据和正文，并在缺失 name 时做受控推断。
 */
@Component
public class SkillManifestParser {
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,127}");

    /** 解析 SKILL.md 内容。 */
    public SkillManifest parse(String relativePath, String content) {
        ParsedFrontmatter parsed = parseFrontmatter(content);
        String name = parsed.values().get("name");
        String quality = "DECLARED";
        if (!hasText(name)) {
            name = inferName(relativePath);
            quality = "INFERRED";
        }
        validateName(name);
        SkillManifest manifest = new SkillManifest();
        manifest.setName(name);
        manifest.setDescription(parsed.values().get("description"));
        manifest.setVersion(parsed.values().get("version"));
        manifest.setMetadataQuality(quality);
        manifest.setBody(parsed.body());
        return manifest;
    }

    private ParsedFrontmatter parseFrontmatter(String content) {
        if (!content.startsWith("---\n")) {
            return new ParsedFrontmatter(Map.of(), content);
        }
        int end = content.indexOf("\n---", 4);
        if (end < 0) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "SKILL.md frontmatter 未闭合");
        }
        String block = content.substring(4, end);
        String body = content.substring(Math.min(content.length(), end + 4));
        return new ParsedFrontmatter(parseBlock(block), body);
    }

    private Map<String, String> parseBlock(String block) {
        Map<String, String> values = new HashMap<>();
        for (String line : block.split("\n")) {
            if (!hasText(line)) {
                continue;
            }
            int split = line.indexOf(':');
            if (split <= 0) {
                throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "SKILL.md frontmatter 行格式不合法");
            }
            values.put(line.substring(0, split).trim(), cleanValue(line.substring(split + 1).trim()));
        }
        return values;
    }

    private String cleanValue(String value) {
        if (value.startsWith("[") || value.startsWith("{")) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "SKILL.md frontmatter 暂不支持复杂 YAML 值");
        }
        if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private String inferName(String relativePath) {
        Path path = Path.of(relativePath);
        Path parent = path.getParent();
        if (parent == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "SKILL.md 缺少 name 且无法从目录推断");
        }
        return parent.getFileName().toString();
    }

    private void validateName(String name) {
        if (VALID_NAME.matcher(name).matches()) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill name 不合法");
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private record ParsedFrontmatter(Map<String, String> values, String body) {
    }
}
