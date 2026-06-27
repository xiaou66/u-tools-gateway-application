package com.ai.gateway.module.ai.scenario.controller.admin.vo;

import lombok.Data;

import java.util.List;

/**
 * 后台场景响应对象。
 */
@Data
public class AdminAiScenarioRespVO {
    /** 场景 ID。 */
    private Long id;
    /** 场景唯一标识。 */
    private String key;
    /** 场景名称。 */
    private String name;
    /** 场景说明。 */
    private String description;
    /** 默认 Workflow Skill key。 */
    private String defaultWorkflowKey;
    /** 场景排序优先级。 */
    private Integer priority;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
    /** 普通标签名称集合。 */
    private List<String> tagNames;
    /** 技术栈标签名称集合。 */
    private List<String> techStackNames;
}
