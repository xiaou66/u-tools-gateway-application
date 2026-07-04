package com.ai.gateway.module.ai.skill.source.support;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Skill 文件分类测试，验证运行态下发和导入报告的文件边界。
 */
class SkillFileClassifierTest {
    private final SkillFileClassifier classifier = new SkillFileClassifier();
    private final Path root = Path.of("/tmp/skill");

    /**
     * 入口文件必须进入运行态目录。
     */
    @Test
    void classify_shouldIncludeSkillMarkdown() {
        assertTrue(classifier.classify(root, root.resolve("SKILL.md"), 100, false).isRuntimeIncluded());
    }

    /**
     * 依赖目录不应污染运行态 manifest。
     */
    @Test
    void classify_shouldIgnoreNodeModules() {
        assertTrue(classifier.classify(root, root.resolve("node_modules/a.js"), 100, false).isIgnored());
    }

    /**
     * 媒体文件只保留报告元数据，不下发 Runtime。
     */
    @Test
    void classify_shouldExcludeMediaFromRuntime() {
        assertFalse(classifier.classify(root, root.resolve("image.png"), 100, false).isRuntimeIncluded());
    }

    /**
     * scripts 下可执行文件应参与运行态 hash。
     */
    @Test
    void classify_shouldMarkExecutableScriptAsDirectoryHash() {
        assertEquals("DIRECTORY_HASH",
                classifier.classify(root, root.resolve("scripts/run.sh"), 100, true).getHashRole());
    }
}
