package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 同步 Skill 文件覆盖请求，只允许修改基础快照中已经存在的文本文件。
 */
@Data
public class AdminUpdateInstalledSkillFileReqVO {
    /** 运行态 Skill ID，决定覆盖内容立即作用到哪个已安装 Skill。 */
    @NotNull(message = "运行态 Skill ID 不能为空")
    private Long installedSkillId;
    /** 相对 Skill 目录的文件路径，SYNCED 模式不允许传入基础快照不存在的路径。 */
    @NotBlank(message = "文件路径不能为空")
    private String relativePath;
    /** 覆盖后的文本内容，第一版只支持 Monaco 编辑文本文件。 */
    @NotNull(message = "文本内容不能为空")
    private String textContent;
}
