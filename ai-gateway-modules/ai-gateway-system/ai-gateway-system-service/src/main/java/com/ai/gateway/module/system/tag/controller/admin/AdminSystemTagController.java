package com.ai.gateway.module.system.tag.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.system.tag.controller.admin.vo.AdminSystemTagListReqVO;
import com.ai.gateway.module.system.tag.controller.admin.vo.AdminSystemTagRespVO;
import com.ai.gateway.module.system.tag.service.SystemTagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台标签接口，提供标签选择器所需的轻量查询能力。
 */
@RestController
@RequestMapping("/system/tags")
@RequiredArgsConstructor
public class AdminSystemTagController {
    private final SystemTagService tagService;

    /**
     * 查询某个用途下的全部标签。
     *
     * @param req 查询请求
     * @return 标签列表
     */
    @GetMapping("/list")
    @SaCheckPermission(value = {AI_PROJECT_READ, AI_SCENARIO_READ, AI_SKILL_READ,
            AI_CAPABILITY_READ, AI_MCP_SERVER_READ}, mode = SaMode.OR)
    public CommonResult<List<AdminSystemTagRespVO>> list(@Valid AdminSystemTagListReqVO req) {
        return CommonResult.success(tagService.listByPurpose(req.getPurpose()));
    }
}
