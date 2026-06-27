package com.ai.gateway.module.ai.project.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 后台项目创建请求，保存项目元数据和两类标签字段。
 */
@Data
public class AdminAiProjectCreateReqVO {
    /**
     * 项目唯一标识。
     */
    @NotBlank(message = "项目标识不能为空")
    @Size(max = 64, message = "项目标识不能超过 64 个字符")
    private String key;

    /**
     * 项目名称。
     */
    @NotBlank(message = "项目名称不能为空")
    @Size(max = 128, message = "项目名称不能超过 128 个字符")
    private String name;

    /**
     * 展示名称。
     */
    @Size(max = 128, message = "展示名称不能超过 128 个字符")
    private String displayName;

    /**
     * 项目说明。
     */
    private String description;

    /**
     * 默认场景 key。
     */
    @Size(max = 64, message = "默认场景标识不能超过 64 个字符")
    private String defaultScenarioKey;

    /**
     * 普通标签名称集合。
     */
    private List<String> tagNames;

    /**
     * 技术栈标签名称集合。
     */
    private List<String> techStackNames;
}
