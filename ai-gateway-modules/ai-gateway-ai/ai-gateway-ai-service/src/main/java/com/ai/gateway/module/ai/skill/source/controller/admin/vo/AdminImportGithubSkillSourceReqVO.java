package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * GitHub Skill Source 导入请求，第一版只支持公开仓库。
 */
@Data
public class AdminImportGithubSkillSourceReqVO {
    /** 来源唯一标识。 */
    @NotBlank(message = "来源标识不能为空")
    private String sourceKey;
    /** 来源名称。 */
    @NotBlank(message = "来源名称不能为空")
    private String name;
    /** 公开 GitHub 仓库地址。 */
    @NotBlank(message = "仓库地址不能为空")
    private String repoUrl;
    /** 分支或标签。 */
    @NotBlank(message = "分支或标签不能为空")
    private String branchOrTag;
}
