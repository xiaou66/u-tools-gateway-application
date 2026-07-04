package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 自建 Skill 草稿文件保存请求，允许新增或修改文本文件但不立即发布。
 */
@Data
public class AdminUpsertSkillDraftFileReqVO {
    /** 草稿 ID，必须处于 DRAFT 状态。 */
    @NotNull(message = "草稿 ID 不能为空")
    private Long draftId;
    /** 相对 Skill 目录的文件路径。 */
    @NotBlank(message = "文件路径不能为空")
    private String relativePath;
    /** 文件文本内容，二进制文件上传后续再扩展。 */
    @NotNull(message = "文本内容不能为空")
    private String textContent;
}
