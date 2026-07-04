package com.ai.gateway.module.ai.skill.source.support.adapter;

import com.ai.gateway.module.ai.skill.source.dto.SkillPathSpec;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceManifest;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.SkillEntryKeySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;

/**
 * 无 manifest 时的兜底扫描器，递归寻找包含 SKILL.md 的目录。
 */
@Component
@RequiredArgsConstructor
public class RecursiveSkillScanner implements SkillSourceAdapter {
    private static final Set<String> IGNORED_DIRS = Set.of(
            ".git", "node_modules", "dist", "build", "target", ".next", "coverage");

    private final SkillEntryKeySupport keySupport;

    /** 判断是否使用递归扫描。 */
    @Override
    public boolean supports(SkillSourceManifest manifest) {
        return AiSkillSourceConstants.MANIFEST_NONE.equals(manifest.getManifestType());
    }

    /** 返回递归扫描适配器类型。 */
    @Override
    public String adapterType() {
        return AiSkillSourceConstants.ADAPTER_RECURSIVE_SCAN;
    }

    /** 递归寻找所有 SKILL.md 所在目录。 */
    @Override
    public List<SkillPathSpec> discover(Path checkoutPath, SkillSourceManifest manifest) {
        try (Stream<Path> stream = Files.walk(checkoutPath)) {
            return stream.filter(Files::isRegularFile)
                    .filter(path -> "SKILL.md".equals(path.getFileName().toString()))
                    .filter(path -> !containsIgnoredDir(checkoutPath, path))
                    .map(path -> spec(checkoutPath, path.getParent(), "recursive"))
                    .sorted(Comparator.comparing(SkillPathSpec::getRelativePath))
                    .toList();
        } catch (IOException ex) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill 仓库递归扫描失败");
        }
    }

    private boolean containsIgnoredDir(Path root, Path path) {
        for (Path part : root.relativize(path)) {
            if (IGNORED_DIRS.contains(part.toString())) {
                return true;
            }
        }
        return false;
    }

    private SkillPathSpec spec(Path checkoutPath, Path skillPath, String source) {
        SkillPathSpec spec = new SkillPathSpec();
        spec.setRelativePath(keySupport.normalize(checkoutPath.relativize(skillPath).toString()));
        spec.setSource(source);
        return spec;
    }
}
