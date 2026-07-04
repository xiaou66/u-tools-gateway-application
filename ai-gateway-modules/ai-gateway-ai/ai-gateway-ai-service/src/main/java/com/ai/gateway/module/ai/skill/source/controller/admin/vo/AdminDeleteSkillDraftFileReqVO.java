package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 自建 Skill 草稿文件删除请求，删除只记录到草稿，发布前不会影响运行态快照。
 */
@Data
public class AdminDeleteSkillDraftFileReqVO {
    /** 草稿 ID，必须处于 DRAFT 状态。 */
    @NotNull(message = "草稿 ID 不能为空")
    private Long draftId;
    /** 相对 Skill 目录的文件路径。 */
    @NotBlank(message = "文件路径不能为空")
    private String relativePath;
}
