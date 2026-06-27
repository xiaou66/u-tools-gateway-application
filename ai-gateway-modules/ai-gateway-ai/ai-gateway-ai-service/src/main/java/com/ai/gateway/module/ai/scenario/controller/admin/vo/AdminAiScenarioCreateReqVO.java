package com.ai.gateway.module.ai.scenario.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 后台场景创建请求，保存任务场景元数据和标签字段。
 */
@Data
public class AdminAiScenarioCreateReqVO {
    /** 场景唯一标识。 */
    @NotBlank(message = "场景标识不能为空")
    @Size(max = 64, message = "场景标识不能超过 64 个字符")
    private String key;
    /** 场景名称。 */
    @NotBlank(message = "场景名称不能为空")
    @Size(max = 128, message = "场景名称不能超过 128 个字符")
    private String name;
    /** 场景说明。 */
    private String description;
    /** 默认 Workflow Skill key。 */
    @Size(max = 64, message = "默认工作流标识不能超过 64 个字符")
    private String defaultWorkflowKey;
    /** 场景排序优先级。 */
    private Integer priority;
    /** 普通标签名称集合。 */
    private List<String> tagNames;
    /** 技术栈标签名称集合。 */
    private List<String> techStackNames;
}
