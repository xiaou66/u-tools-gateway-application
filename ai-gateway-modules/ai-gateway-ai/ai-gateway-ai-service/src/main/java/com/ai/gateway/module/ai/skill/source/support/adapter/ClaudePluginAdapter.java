package com.ai.gateway.module.ai.skill.source.support.adapter;

import com.ai.gateway.module.ai.skill.source.dto.SkillPathSpec;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceManifest;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.SkillEntryKeySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

/**
 * Claude Code Plugin 适配器，读取 .claude-plugin/plugin.json 中声明的 Skill 路径。
 */
@Component
@RequiredArgsConstructor
public class ClaudePluginAdapter implements SkillSourceAdapter {
    private final PluginSkillPathReader pathReader;
    private final SkillEntryKeySupport keySupport;

    /** 判断是否为 Claude Plugin manifest。 */
    @Override
    public boolean supports(SkillSourceManifest manifest) {
        return AiSkillSourceConstants.MANIFEST_CLAUDE_PLUGIN.equals(manifest.getManifestType());
    }

    /** 返回 Claude Plugin 适配器类型。 */
    @Override
    public String adapterType() {
        return AiSkillSourceConstants.ADAPTER_CLAUDE_PLUGIN;
    }

    /** 读取 manifest 声明的 Skill 路径。 */
    @Override
    public List<SkillPathSpec> discover(Path checkoutPath, SkillSourceManifest manifest) {
        return pathReader.readSkillPaths(checkoutPath.resolve(manifest.getManifestPath())).stream()
                .map(path -> spec(path, "claude-plugin"))
                .toList();
    }

    private SkillPathSpec spec(String relativePath, String source) {
        SkillPathSpec spec = new SkillPathSpec();
        spec.setRelativePath(keySupport.normalize(relativePath));
        spec.setSource(source);
        return spec;
    }
}
