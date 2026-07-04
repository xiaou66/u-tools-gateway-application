package com.ai.gateway.module.ai.skill.source.controller.app.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Runtime 审计请求，用于记录本地校验失败或脚本执行摘要。
 */
@Data
public class AppSkillRuntimeAuditReqVO {
    /** 审计事件类型，例如 HASH_MISMATCH 或 SCRIPT_EXECUTION。 */
    @NotBlank(message = "审计事件类型不能为空")
    private String eventType;
    /** 事件所属上下文 ID。 */
    private String contextId;
    /** Runtime 侧记录的详细摘要，第一版先作为 JSON 字符串透传。 */
    private String detailJson;
}
