package com.ai.gateway.module.ai.skill.source.support;

import com.ai.gateway.module.ai.skill.source.dto.SkillPathSpec;
import com.ai.gateway.module.ai.skill.source.dto.SkillSnapshotBuildCommand;
import com.ai.gateway.module.ai.skill.source.dto.SkillSnapshotBuildResult;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Skill 快照构建器测试，验证目录扫描、文件分类和 hash 语义。
 */
class SkillSnapshotBuilderTest {
    @TempDir
    private Path tempDir;

    private final SkillSnapshotBuilder builder =
            new SkillSnapshotBuilder(new SkillManifestParser(), new SkillFileClassifier(), new SkillHashSupport(),
                    new SkillEntryKeySupport());

    /**
     * 包含入口和引用文件的目录应形成一个有效条目。
     */
    @Test
    void build_shouldCreateEntryAndRuntimeFiles() throws Exception {
        write("skills/demo/SKILL.md", "---\nname: demo\ndescription: Demo\n---\n# Demo");
        write("skills/demo/references/a.md", "ref");

        SkillSnapshotBuildResult result = builder.build(command());

        assertEquals(1, result.getEntries().size());
        assertEquals("skills.demo", result.getEntries().get(0).getEntryKey());
        assertEquals(2, result.getEntries().get(0).getFiles().stream().filter(file -> Boolean.TRUE.equals(file.getRuntimeIncluded())).count());
    }

    /**
     * ignored 文件应进入报告但不影响运行态目录 hash。
     */
    @Test
    void build_shouldKeepIgnoredFileOutOfDirectoryHash() throws Exception {
        write("skills/demo/SKILL.md", "---\nname: demo\n---\n# Demo");
        write("skills/demo/node_modules/a.js", "one");
        SkillSnapshotBuildResult first = builder.build(command());

        write("skills/demo/node_modules/a.js", "two");
        SkillSnapshotBuildResult second = builder.build(command());

        assertEquals(first.getEntries().get(0).getSnapshot().getDirectoryHash(),
                second.getEntries().get(0).getSnapshot().getDirectoryHash());
        assertNotEquals(first.getEntries().get(0).getSnapshot().getSourceTreeHash(),
                second.getEntries().get(0).getSnapshot().getSourceTreeHash());
    }

    /**
     * Adapter 声明但缺少 SKILL.md 的路径应生成无效 Entry，便于 Source 详情展示诊断。
     */
    @Test
    void build_shouldMarkDeclaredDirectoryWithoutSkillMarkdownInvalid() throws Exception {
        write("skills/no-entry/readme.md", "readme");

        SkillSnapshotBuildResult result = builder.build(command(List.of(spec("skills/no-entry"))));

        assertEquals(1, result.getEntries().size());
        assertEquals(AiSkillSourceConstants.ISSUE_INVALID, result.getEntries().get(0).getEntry().getIssueStatus());
    }

    /**
     * 同一来源内重复 name 不影响 Entry key，因为 key 基于仓库相对路径生成。
     */
    @Test
    void build_shouldUseRelativePathAsEntryKeyWhenNamesDuplicate() throws Exception {
        write("skills/one/SKILL.md", "---\nname: duplicate\n---\n# One");
        write("skills/two/SKILL.md", "---\nname: duplicate\n---\n# Two");

        SkillSnapshotBuildResult result = builder.build(command(List.of(spec("skills/one"), spec("skills/two"))));

        assertEquals(2, result.getEntries().size());
        assertEquals("skills.one", result.getEntries().get(0).getEntryKey());
        assertEquals("skills.two", result.getEntries().get(1).getEntryKey());
    }

    private SkillSnapshotBuildCommand command() {
        return command(List.of(spec("skills/demo")));
    }

    private SkillSnapshotBuildCommand command(List<SkillPathSpec> pathSpecs) {
        SkillSnapshotBuildCommand command = new SkillSnapshotBuildCommand();
        command.setCheckoutPath(tempDir);
        command.setSourceId(10L);
        command.setCommitSha("abc123");
        command.setPathSpecs(pathSpecs);
        return command;
    }

    private SkillPathSpec spec(String relativePath) {
        SkillPathSpec spec = new SkillPathSpec();
        spec.setRelativePath(relativePath);
        spec.setSource("test");
        return spec;
    }

    private void write(String relativePath, String content) throws Exception {
        Path file = tempDir.resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
