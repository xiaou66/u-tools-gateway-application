package com.ai.gateway.module.ai.skill.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 后台 Skill 创建请求。
 */
@Data
public class AdminAiSkillCreateReqVO {
    /** Skill 唯一标识。 */
    @NotBlank(message = "Skill 标识不能为空")
    @Size(max = 64, message = "Skill 标识不能超过 64 个字符")
    private String key;
    /** Skill 名称。 */
    @NotBlank(message = "Skill 名称不能为空")
    @Size(max = 128, message = "Skill 名称不能超过 128 个字符")
    private String name;
    /** Skill 类型。 */
    @NotBlank(message = "Skill 类型不能为空")
    private String type;
    /** Skill 版本号。 */
    @NotBlank(message = "Skill 版本不能为空")
    private String version;
    /** Skill 内容。 */
    @NotBlank(message = "Skill 内容不能为空")
    private String content;
    /** 内容格式。 */
    @NotBlank(message = "内容格式不能为空")
    private String contentFormat;
    /** 普通标签名称集合。 */
    private List<String> tagNames;
    /** 技术栈标签名称集合。 */
    private List<String> techStackNames;
}
