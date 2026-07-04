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
 * Codex Plugin 适配器，兼容旧 plugin.json 中字符串或数组形式的 skills 声明。
 */
@Component
@RequiredArgsConstructor
public class CodexPluginAdapter implements SkillSourceAdapter {
    private final PluginSkillPathReader pathReader;
    private final RecursiveSkillScanner recursiveSkillScanner;
    private final SkillEntryKeySupport keySupport;

    /** 判断是否为 Codex Plugin manifest。 */
    @Override
    public boolean supports(SkillSourceManifest manifest) {
        return AiSkillSourceConstants.MANIFEST_CODEX_PLUGIN.equals(manifest.getManifestType());
    }

    /** 返回 Codex Plugin 适配器类型。 */
    @Override
    public String adapterType() {
        return AiSkillSourceConstants.ADAPTER_CODEX_PLUGIN;
    }

    /** 读取 Codex manifest，字符串根目录会在该目录下递归寻找 SKILL.md。 */
    @Override
    public List<SkillPathSpec> discover(Path checkoutPath, SkillSourceManifest manifest) {
        PluginSkillPathReader.SkillPathDeclaration declaration =
                pathReader.readSkillDeclaration(checkoutPath.resolve(manifest.getManifestPath()));
        if (declaration.arrayDeclared()) {
            return declaration.paths().stream().map(path -> spec(path, "codex-plugin")).toList();
        }
        String root = declaration.paths().stream().findFirst().orElse("skills");
        return recursiveSkillScanner.discover(checkoutPath.resolve(keySupport.normalize(root)), manifest).stream()
                .map(spec -> withRoot(root, spec))
                .toList();
    }

    private SkillPathSpec spec(String relativePath, String source) {
        SkillPathSpec spec = new SkillPathSpec();
        spec.setRelativePath(keySupport.normalize(relativePath));
        spec.setSource(source);
        return spec;
    }

    private SkillPathSpec withRoot(String root, SkillPathSpec nestedSpec) {
        SkillPathSpec spec = new SkillPathSpec();
        String prefix = keySupport.normalize(root);
        spec.setRelativePath(keySupport.normalize(prefix + "/" + nestedSpec.getRelativePath()));
        spec.setSource("codex-plugin-root");
        return spec;
    }
}
