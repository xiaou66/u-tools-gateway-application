package com.ai.gateway.module.ai.skill.source.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminCreateSkillDraftReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminDeleteSkillDraftFileReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminUpsertSkillDraftFileReqVO;
import com.ai.gateway.module.ai.skill.source.service.AiSkillDraftService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台 Skill 草稿接口，承载自建 Skill 的目录编辑和发布流程。
 */
@Validated
@RestController
@RequestMapping("/ai/skill-drafts")
@RequiredArgsConstructor
public class AdminAiSkillDraftController {
    private final AiSkillDraftService draftService;

    /** 创建或复用自建 Skill 草稿。 */
    @PostMapping("/create")
    @SaCheckPermission(AI_SKILL_EDIT)
    public CommonResult<Long> create(@Valid @RequestBody AdminCreateSkillDraftReqVO req) {
        return CommonResult.success(draftService.createDraft(req));
    }

    /** 新增或修改草稿文件。 */
    @PutMapping("/files/upsert")
    @SaCheckPermission(AI_SKILL_EDIT)
    public CommonResult<Boolean> upsertFile(@Valid @RequestBody AdminUpsertSkillDraftFileReqVO req) {
        draftService.upsertDraftFile(req);
        return CommonResult.success(true);
    }

    /** 标记删除草稿文件。 */
    @DeleteMapping("/files/delete")
    @SaCheckPermission(AI_SKILL_EDIT)
    public CommonResult<Boolean> deleteFile(@Valid @RequestBody AdminDeleteSkillDraftFileReqVO req) {
        draftService.deleteDraftFile(req);
        return CommonResult.success(true);
    }

    /** 发布草稿并切换运行态快照。 */
    @PostMapping("/publish")
    @SaCheckPermission(AI_SKILL_PUBLISH)
    public CommonResult<Long> publish(@NotNull(message = "草稿 ID 不能为空") @RequestParam("draftId") Long draftId) {
        return CommonResult.success(draftService.publishDraft(draftId));
    }

    /** 按运行态 Skill 发布已有活跃草稿，不授予草稿创建或文件编辑能力。 */
    @PostMapping("/publish-active")
    @SaCheckPermission(AI_SKILL_PUBLISH)
    public CommonResult<Long> publishActive(
            @NotNull(message = "运行态 Skill ID 不能为空")
            @RequestParam("installedSkillId") Long installedSkillId) {
        return CommonResult.success(draftService.publishActiveDraft(installedSkillId));
    }
}
