package com.ai.gateway.module.ai.skill.source.support;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Skill hash 测试，验证 hash 基于原始字节而非展示文本。
 */
class SkillHashSupportTest {
    private final SkillHashSupport hash = new SkillHashSupport();

    /**
     * 相同字节必须得到相同 hash。
     */
    @Test
    void sha256_shouldBeStableForSameBytes() {
        assertEquals(hash.sha256("abc".getBytes(StandardCharsets.UTF_8)),
                hash.sha256("abc".getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * 换行差异属于原始内容差异，不能被规范化。
     */
    @Test
    void sha256_shouldKeepLineEndingDifferences() {
        assertNotEquals(hash.sha256("a\n".getBytes(StandardCharsets.UTF_8)),
                hash.sha256("a\r\n".getBytes(StandardCharsets.UTF_8)));
    }
}
