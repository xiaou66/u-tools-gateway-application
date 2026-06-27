package com.ai.gateway.module.ai.common.enums;

/**
 * AI 能力类型常量，定义 Capability 可指向的资源类型。
 *
 * <p>第一批只对 Skill 类型做真实内容解析，Tool 类型先作为元信息预留，不执行外部调用。</p>
 */
public interface AiCapabilityTypeConstants {
    /**
     * 普通 Skill 能力。
     */
    String SKILL = "SKILL";

    /**
     * Workflow Skill 能力。
     */
    String WORKFLOW_SKILL = "WORKFLOW_SKILL";

    /**
     * HTTP Tool 能力预留类型，第一批只返回元信息不执行。
     */
    String HTTP_TOOL = "HTTP_TOOL";
}
