package com.ai.gateway.module.ai.project.controller.admin.vo;

import lombok.Data;

import java.util.List;

/**
 * 后台项目响应对象，返回项目元数据和按用途拆分后的标签。
 */
@Data
public class AdminAiProjectRespVO {
    /**
     * 项目 ID。
     */
    private Long id;

    /**
     * 项目唯一标识。
     */
    private String key;

    /**
     * 项目名称。
     */
    private String name;

    /**
     * 展示名称。
     */
    private String displayName;

    /**
     * 项目说明。
     */
    private String description;

    /**
     * 默认场景 key。
     */
    private String defaultScenarioKey;

    /**
     * 状态，1 启用，0 禁用。
     */
    private Integer status;

    /**
     * 普通标签名称集合。
     */
    private List<String> tagNames;

    /**
     * 技术栈标签名称集合。
     */
    private List<String> techStackNames;
}
