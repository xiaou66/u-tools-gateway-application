package com.ai.gateway.module.ai.skill.source.support;

import com.ai.gateway.module.ai.skill.source.dto.SkillFileClassification;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/**
 * Skill 文件分类器，统一决定文件是否保存内容、下发 Runtime、参与运行态 hash。
 */
@Component
public class SkillFileClassifier {
    private static final long TEXT_LIMIT_BYTES = 256L * 1024L;
    private static final long BLOB_LIMIT_BYTES = 2L * 1024L * 1024L;
    private static final Set<String> IGNORED_DIRS = Set.of(".git", "node_modules", "dist", "build", ".next", "coverage");
    private static final Set<String> MEDIA_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".gif", ".webp", ".mp4", ".mov", ".zip", ".tar", ".gz");

    /** 分类单个文件。 */
    public SkillFileClassification classify(Path root, Path file, long sizeBytes, boolean executable) {
        Path relative = root.relativize(file);
        SkillFileClassification result = new SkillFileClassification();
        result.setExecutable(executable);
        result.setContentType(contentType(relative));
        result.setStorageType(storageType(sizeBytes, result.getContentType()));
        applyInclusion(result, relative, sizeBytes);
        return result;
    }

    private void applyInclusion(SkillFileClassification result, Path relative, long sizeBytes) {
        String path = relative.toString();
        if (isIgnoredPath(relative)) {
            ignore(result, "IGNORED_PATH");
            return;
        }
        if (isMedia(path)) {
            ignore(result, "UNSUPPORTED_MEDIA");
            return;
        }
        if ("TEXT".equals(result.getStorageType()) && sizeBytes > TEXT_LIMIT_BYTES) {
            ignore(result, "TEXT_TOO_LARGE");
            return;
        }
        if ("BLOB".equals(result.getStorageType()) && sizeBytes > BLOB_LIMIT_BYTES) {
            ignore(result, "BLOB_TOO_LARGE");
            return;
        }
        result.setRuntimeIncluded(true);
        result.setHashRole(AiSkillSourceConstants.HASH_ROLE_DIRECTORY);
    }

    private boolean isIgnoredPath(Path relative) {
        for (Path part : relative) {
            if (IGNORED_DIRS.contains(part.toString()) || ".DS_Store".equals(part.toString()) || part.toString().endsWith(".lock")) {
                return true;
            }
        }
        return false;
    }

    private boolean isMedia(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        return MEDIA_EXTENSIONS.stream().anyMatch(lower::endsWith);
    }

    private void ignore(SkillFileClassification result, String reason) {
        result.setIgnored(true);
        result.setIgnoreReason(reason);
        result.setRuntimeIncluded(false);
        result.setHashRole(AiSkillSourceConstants.HASH_ROLE_REPORT_ONLY);
    }

    private String storageType(long sizeBytes, String contentType) {
        if ("BINARY".equals(contentType) || sizeBytes > TEXT_LIMIT_BYTES) {
            return "BLOB";
        }
        return "TEXT";
    }

    private String contentType(Path relative) {
        String lower = relative.toString().toLowerCase(Locale.ROOT);
        if (lower.endsWith(".md")) {
            return "MARKDOWN";
        }
        if (lower.endsWith(".yaml") || lower.endsWith(".yml")) {
            return "YAML";
        }
        if (lower.endsWith(".json")) {
            return "JSON";
        }
        if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".gif")) {
            return "BINARY";
        }
        return "TEXT";
    }
}
