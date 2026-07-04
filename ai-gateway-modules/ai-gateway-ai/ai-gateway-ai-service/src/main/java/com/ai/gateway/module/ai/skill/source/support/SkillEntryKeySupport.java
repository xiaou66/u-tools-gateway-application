package com.ai.gateway.module.ai.skill.source.support;

import org.springframework.stereotype.Component;

/**
 * Skill Entry key 生成器，确保更新追踪基于路径而不是可变展示名。
 */
@Component
public class SkillEntryKeySupport {
    /** 根据仓库相对路径生成稳定 key。 */
    public String fromRelativePath(String relativePath) {
        return normalize(relativePath).replace('/', '.');
    }

    /** 规范化仓库相对路径，避免同一目录因为斜杠写法不同产生多个 Entry。 */
    public String normalize(String relativePath) {
        String normalized = relativePath.replace('\\', '/').trim();
        if (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
