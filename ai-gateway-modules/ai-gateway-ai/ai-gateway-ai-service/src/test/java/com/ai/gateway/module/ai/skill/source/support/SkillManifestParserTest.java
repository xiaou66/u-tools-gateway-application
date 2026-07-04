package com.ai.gateway.module.ai.skill.source.support;

import com.ai.gateway.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Skill manifest 解析测试，验证入口元数据的严格边界和目录名推断能力。
 */
class SkillManifestParserTest {
    private final SkillManifestParser parser = new SkillManifestParser();

    /**
     * 声明 name 时应优先使用 frontmatter 元数据。
     */
    @Test
    void parse_shouldUseDeclaredName() {
        assertEquals("brainstorming",
                parser.parse("SKILL.md", "---\nname: brainstorming\ndescription: Test\n---\n# Body").getName());
    }

    /**
     * 缺失 name 时允许用目录名推断，兼容不完整外部仓库。
     */
    @Test
    void parse_shouldInferNameFromDirectory() {
        assertEquals("folder-name",
                parser.parse("folder-name/SKILL.md", "---\ndescription: Test\n---\n# Body").getName());
    }

    /**
     * 非法 frontmatter 会破坏导入和编辑校验，必须阻止。
     */
    @Test
    void parse_shouldRejectMalformedFrontmatter() {
        assertThrows(ServiceException.class, () -> parser.parse("SKILL.md", "---\nname: [\n---\n# Body"));
    }
}
