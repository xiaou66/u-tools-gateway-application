package com.ai.gateway.module.ai.common.enums;

import java.util.Set;

/**
 * AI Skill 常量，定义第一批允许的 Skill 类型和内容格式。
 */
public interface AiSkillConstants {
    /** Workflow Skill 类型，用于运行时识别默认工作流内容。 */
    String WORKFLOW = "WORKFLOW";

    /** 允许的 Skill 类型。 */
    Set<String> ALLOWED_TYPES = Set.of("PROMPT", "SOP", WORKFLOW, "KNOWLEDGE", "CLIENT_INSTRUCTION");

    /** 允许的内容格式。 */
    Set<String> ALLOWED_CONTENT_FORMATS = Set.of("MARKDOWN", "YAML", "JSON", "TEXT");
}
