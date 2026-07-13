package com.ai.gateway.module.ai.skill.source.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminInstalledSkillRespVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminUpdateInstalledSkillFileReqVO;
import com.ai.gateway.module.ai.skill.source.service.AiInstalledSkillEditService;
import com.ai.gateway.module.ai.skill.source.service.AiInstalledSkillQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台运行态 Skill 接口，负责同步 Skill 的本地覆盖编辑入口。
 */
@RestController
@RequestMapping("/ai/installed-skills")
@RequiredArgsConstructor
public class AdminAiInstalledSkillController {
    private final AiInstalledSkillEditService editService;
    private final AiInstalledSkillQueryService queryService;

    /** 查询运行态 Skill 列表。 */
    @GetMapping("/list")
    @SaCheckPermission(AI_SKILL_READ)
    public CommonResult<List<AdminInstalledSkillRespVO>> list() {
        return CommonResult.success(queryService.listInstalledSkills());
    }

    /** 更新同步 Skill 的已有文本文件覆盖。 */
    @PutMapping("/files/update")
    @SaCheckPermission(AI_SKILL_EDIT)
    public CommonResult<Boolean> updateFile(@Valid @RequestBody AdminUpdateInstalledSkillFileReqVO req) {
        editService.saveSyncedOverride(req);
        return CommonResult.success(true);
    }
}
