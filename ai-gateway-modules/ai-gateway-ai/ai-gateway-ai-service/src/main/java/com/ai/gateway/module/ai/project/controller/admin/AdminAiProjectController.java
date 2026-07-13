package com.ai.gateway.module.ai.project.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectCreateReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectPageReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectRespVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectUpdateReqVO;
import com.ai.gateway.module.ai.project.service.AiProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台 AI 项目接口，提供项目配置的创建、查询、更新和状态管理能力。
 */
@RestController
@RequestMapping("/ai/projects")
@RequiredArgsConstructor
public class AdminAiProjectController {
    private final AiProjectService projectService;

    /**
     * 分页查询项目。
     *
     * @param req 分页请求
     * @return 项目分页结果
     */
    @GetMapping("/page")
    @SaCheckPermission(AI_PROJECT_READ)
    public CommonResult<PageResult<AdminAiProjectRespVO>> page(@Valid AdminAiProjectPageReqVO req) {
        return CommonResult.success(projectService.pageProjects(req));
    }

    /**
     * 获取项目详情。
     *
     * @param id 项目 ID
     * @return 项目详情
     */
    @GetMapping("/get")
    @SaCheckPermission(AI_PROJECT_READ)
    public CommonResult<AdminAiProjectRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(projectService.getProject(id));
    }

    /**
     * 创建项目。
     *
     * @param req 创建请求
     * @return 项目 ID
     */
    @PostMapping("/create")
    @SaCheckPermission(AI_PROJECT_CREATE)
    public CommonResult<Long> create(@Valid @RequestBody AdminAiProjectCreateReqVO req) {
        return CommonResult.success(projectService.createProject(req));
    }

    /**
     * 更新项目。
     *
     * @param req 更新请求
     * @return 是否成功
     */
    @PutMapping("/update")
    @SaCheckPermission(AI_PROJECT_UPDATE)
    public CommonResult<Boolean> update(@Valid @RequestBody AdminAiProjectUpdateReqVO req) {
        projectService.updateProject(req);
        return CommonResult.success(true);
    }

    /**
     * 更新项目状态。
     *
     * @param req 状态更新请求
     * @return 是否成功
     */
    @PutMapping("/update-status")
    @SaCheckPermission(AI_PROJECT_UPDATE_STATUS)
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody AdminAiUpdateStatusReqVO req) {
        projectService.updateProjectStatus(req);
        return CommonResult.success(true);
    }
}
