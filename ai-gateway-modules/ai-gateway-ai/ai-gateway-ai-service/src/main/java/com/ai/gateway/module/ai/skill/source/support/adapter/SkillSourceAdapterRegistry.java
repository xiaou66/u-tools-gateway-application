package com.ai.gateway.module.ai.skill.source.support.adapter;

import com.ai.gateway.module.ai.skill.source.dto.SkillSourceManifest;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Skill 来源适配器注册表，集中负责 manifest 探测和 Adapter 选择。
 */
@Component
@RequiredArgsConstructor
public class SkillSourceAdapterRegistry {
    private static final String CLAUDE_PLUGIN_MANIFEST = ".claude-plugin/plugin.json";
    private static final String CODEX_PLUGIN_MANIFEST = ".codex-plugin/plugin.json";

    private final List<SkillSourceAdapter> adapters;

    /** 探测仓库协议并选择可处理的 Adapter。 */
    public AdapterSelection select(Path checkoutPath) {
        SkillSourceManifest manifest = detectManifest(checkoutPath);
        SkillSourceAdapter adapter = adapters.stream()
                .filter(candidate -> candidate.supports(manifest))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("缺少 Skill Source Adapter"));
        manifest.setAdapterType(adapter.adapterType());
        return new AdapterSelection(manifest, adapter);
    }

    private SkillSourceManifest detectManifest(Path checkoutPath) {
        SkillSourceManifest manifest = new SkillSourceManifest();
        Path claudePlugin = checkoutPath.resolve(CLAUDE_PLUGIN_MANIFEST);
        if (Files.exists(claudePlugin)) {
            manifest.setManifestType(AiSkillSourceConstants.MANIFEST_CLAUDE_PLUGIN);
            manifest.setManifestPath(CLAUDE_PLUGIN_MANIFEST);
            return manifest;
        }
        Path codexPlugin = checkoutPath.resolve(CODEX_PLUGIN_MANIFEST);
        if (Files.exists(codexPlugin)) {
            manifest.setManifestType(AiSkillSourceConstants.MANIFEST_CODEX_PLUGIN);
            manifest.setManifestPath(CODEX_PLUGIN_MANIFEST);
            return manifest;
        }
        manifest.setManifestType(AiSkillSourceConstants.MANIFEST_NONE);
        return manifest;
    }

    /**
     * Adapter 选择结果，保持 manifest 和 Adapter 一致，避免调用方重复探测。
     */
    public record AdapterSelection(SkillSourceManifest manifest, SkillSourceAdapter adapter) {
    }
}
