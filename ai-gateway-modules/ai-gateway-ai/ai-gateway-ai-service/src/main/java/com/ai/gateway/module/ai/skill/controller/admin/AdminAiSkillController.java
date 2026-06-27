package com.ai.gateway.module.ai.skill.controller.admin;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillCreateReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillPageReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillRespVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillUpdateReqVO;
import com.ai.gateway.module.ai.skill.service.AiSkillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 后台 AI Skill 接口。
 */
@RestController
@RequestMapping("/ai/skills")
@RequiredArgsConstructor
public class AdminAiSkillController {
    private final AiSkillService skillService;

    /** 分页查询 Skill。 */
    @GetMapping("/page")
    public CommonResult<PageResult<AdminAiSkillRespVO>> page(@Valid AdminAiSkillPageReqVO req) {
        return CommonResult.success(skillService.pageSkills(req));
    }

    /** 获取 Skill 详情。 */
    @GetMapping("/get")
    public CommonResult<AdminAiSkillRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(skillService.getSkill(id));
    }

    /** 创建 Skill。 */
    @PostMapping("/create")
    public CommonResult<Long> create(@Valid @RequestBody AdminAiSkillCreateReqVO req) {
        return CommonResult.success(skillService.createSkill(req));
    }

    /** 更新 Skill。 */
    @PutMapping("/update")
    public CommonResult<Boolean> update(@Valid @RequestBody AdminAiSkillUpdateReqVO req) {
        skillService.updateSkill(req);
        return CommonResult.success(true);
    }

    /** 更新 Skill 状态。 */
    @PutMapping("/update-status")
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody AdminAiUpdateStatusReqVO req) {
        skillService.updateSkillStatus(req);
        return CommonResult.success(true);
    }
}
