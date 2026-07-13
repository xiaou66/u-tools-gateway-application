package com.ai.gateway.module.ai.skill.source.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminApplySkillSourceUpdateReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminImportGithubSkillSourceReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminRollbackSkillSourceReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminSkillEntryRespVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminSkillSourceRespVO;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceDiff;
import com.ai.gateway.module.ai.skill.source.service.AiSkillSourceImportService;
import com.ai.gateway.module.ai.skill.source.service.AiSkillSourceUpdateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 后台 Skill Source 接口，负责外部 Skill 仓库导入和来源信息查询。
 */
@RestController
@RequestMapping("/ai/skill-sources")
@RequiredArgsConstructor
public class AdminAiSkillSourceController {
    private final AiSkillSourceImportService importService;
    private final AiSkillSourceUpdateService updateService;

    /** 导入公开 GitHub Skill Source。 */
    @PostMapping("/import-github")
    @SaCheckPermission(AI_SKILL_IMPORT)
    public CommonResult<Long> importGithub(@Valid @RequestBody AdminImportGithubSkillSourceReqVO req) {
        return CommonResult.success(importService.importGithubSource(req));
    }

    /** 获取 Skill Source 详情。 */
    @GetMapping("/get")
    @SaCheckPermission(AI_SKILL_READ)
    public CommonResult<AdminSkillSourceRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(importService.getSource(id));
    }

    /** 查询 Skill Source 列表。 */
    @GetMapping("/list")
    @SaCheckPermission(AI_SKILL_READ)
    public CommonResult<List<AdminSkillSourceRespVO>> list() {
        return CommonResult.success(importService.listSources());
    }

    /** 查询 Skill Source 下的 Skill Entry 列表。 */
    @GetMapping("/entries")
    @SaCheckPermission(AI_SKILL_READ)
    public CommonResult<List<AdminSkillEntryRespVO>> entries(@RequestParam("sourceId") Long sourceId) {
        return CommonResult.success(importService.listEntries(sourceId));
    }

    /** 检查 Skill Source 更新。 */
    @PostMapping("/check-update")
    @SaCheckPermission(AI_SKILL_CHECK_UPDATE)
    public CommonResult<SkillSourceDiff> checkUpdate(@RequestParam("sourceId") Long sourceId) {
        return CommonResult.success(updateService.checkUpdate(sourceId));
    }

    /** 应用选中的 Skill Entry 更新。 */
    @PostMapping("/apply-update")
    @SaCheckPermission(AI_SKILL_APPLY_UPDATE)
    public CommonResult<Boolean> applyUpdate(@Valid @RequestBody AdminApplySkillSourceUpdateReqVO req) {
        updateService.applyUpdate(req);
        return CommonResult.success(true);
    }

    /** 回退运行态 Skill 到上一版。 */
    @PostMapping("/rollback")
    @SaCheckPermission(AI_SKILL_ROLLBACK)
    public CommonResult<Boolean> rollback(@Valid @RequestBody AdminRollbackSkillSourceReqVO req) {
        updateService.rollback(req);
        return CommonResult.success(true);
    }
}
