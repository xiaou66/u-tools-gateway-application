package com.ai.gateway.module.ai.skill.source.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Skill Source 常量测试，防止运行态状态值在后续任务中拼写漂移。
 */
class AiSkillSourceConstantsTest {
    /**
     * 同步和自建 Skill 的编辑模式必须保持一一对应。
     */
    @Test
    void editModes_shouldCoverSyncedAndCustomOrigins() {
        assertTrue(AiSkillSourceConstants.ORIGIN_SYNCED.equals("SYNCED"));
        assertTrue(AiSkillSourceConstants.ORIGIN_CUSTOM.equals("CUSTOM"));
        assertTrue(AiSkillSourceConstants.EDIT_PATCH_EXISTING_FILES.equals("PATCH_EXISTING_FILES"));
        assertTrue(AiSkillSourceConstants.EDIT_FULL_DIRECTORY.equals("FULL_DIRECTORY"));
    }

    /**
     * 适配器重设计常量必须集中定义，避免导入和更新流程出现状态拼写漂移。
     */
    @Test
    void constants_shouldExposeAdapterRedesignValues() {
        assertTrue(AiSkillSourceConstants.MANIFEST_CLAUDE_PLUGIN.equals("CLAUDE_PLUGIN"));
        assertTrue(AiSkillSourceConstants.MANIFEST_CODEX_PLUGIN.equals("CODEX_PLUGIN"));
        assertTrue(AiSkillSourceConstants.MANIFEST_NONE.equals("NONE"));
        assertTrue(AiSkillSourceConstants.ADAPTER_RECURSIVE_SCAN.equals("RECURSIVE_SCAN"));
        assertTrue(AiSkillSourceConstants.SCAN_WARNING.equals("WARNING"));
        assertTrue(AiSkillSourceConstants.SCAN_INVALID.equals("INVALID"));
        assertTrue(AiSkillSourceConstants.ISSUE_VALID.equals("VALID"));
        assertTrue(AiSkillSourceConstants.ISSUE_DUPLICATE.equals("DUPLICATE"));
    }
}
