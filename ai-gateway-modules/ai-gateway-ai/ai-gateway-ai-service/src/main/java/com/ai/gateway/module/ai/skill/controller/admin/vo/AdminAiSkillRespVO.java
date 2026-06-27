package com.ai.gateway.module.ai.skill.controller.admin.vo;

import lombok.Data;

import java.util.List;

/**
 * 后台 Skill 响应对象。
 */
@Data
public class AdminAiSkillRespVO {
    /** Skill ID。 */
    private Long id;
    /** Skill 唯一标识。 */
    private String key;
    /** Skill 名称。 */
    private String name;
    /** Skill 类型。 */
    private String type;
    /** Skill 版本号。 */
    private String version;
    /** Skill 内容。 */
    private String content;
    /** 内容格式。 */
    private String contentFormat;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
    /** 普通标签名称集合。 */
    private List<String> tagNames;
    /** 技术栈标签名称集合。 */
    private List<String> techStackNames;
}
