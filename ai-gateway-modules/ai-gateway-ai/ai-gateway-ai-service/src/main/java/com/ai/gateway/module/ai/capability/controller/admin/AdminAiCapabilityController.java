package com.ai.gateway.module.ai.capability.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityCreateReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityPageReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourceBindReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourcePriorityReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourceRelRespVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourceUnbindReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityRespVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityUpdateReqVO;
import com.ai.gateway.module.ai.capability.service.AiCapabilityService;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 后台 AI 能力接口。
 */
@RestController
@RequestMapping("/ai/capabilities")
@RequiredArgsConstructor
public class AdminAiCapabilityController {
    private final AiCapabilityService capabilityService;

    /** 分页查询能力。 */
    @GetMapping("/page")
    @SaCheckPermission(AI_CAPABILITY_READ)
    public CommonResult<PageResult<AdminAiCapabilityRespVO>> page(@Valid AdminAiCapabilityPageReqVO req) {
        return CommonResult.success(capabilityService.pageCapabilities(req));
    }

    /** 获取能力详情。 */
    @GetMapping("/get")
    @SaCheckPermission(AI_CAPABILITY_READ)
    public CommonResult<AdminAiCapabilityRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(capabilityService.getCapability(id));
    }

    /** 创建能力。 */
    @PostMapping("/create")
    @SaCheckPermission(AI_CAPABILITY_CREATE)
    public CommonResult<Long> create(@Valid @RequestBody AdminAiCapabilityCreateReqVO req) {
        return CommonResult.success(capabilityService.createCapability(req));
    }

    /** 更新能力。 */
    @PutMapping("/update")
    @SaCheckPermission(AI_CAPABILITY_UPDATE)
    public CommonResult<Boolean> update(@Valid @RequestBody AdminAiCapabilityUpdateReqVO req) {
        capabilityService.updateCapability(req);
        return CommonResult.success(true);
    }

    /** 更新能力状态。 */
    @PutMapping("/update-status")
    @SaCheckPermission(AI_CAPABILITY_UPDATE_STATUS)
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody AdminAiUpdateStatusReqVO req) {
        capabilityService.updateCapabilityStatus(req);
        return CommonResult.success(true);
    }

    /** 查询能力已绑定资源。 */
    @GetMapping("/resources/list")
    @SaCheckPermission(AI_CAPABILITY_READ)
    public CommonResult<List<AdminAiCapabilityResourceRelRespVO>> listResources(@RequestParam("capabilityId") Long capabilityId) {
        return CommonResult.success(capabilityService.listCapabilityResources(capabilityId));
    }

    /** 实时绑定能力资源。 */
    @PostMapping("/resources/bind")
    @SaCheckPermission(AI_CAPABILITY_ASSIGN_RESOURCE)
    public CommonResult<Boolean> bindResource(@Valid @RequestBody AdminAiCapabilityResourceBindReqVO req) {
        capabilityService.bindCapabilityResource(req);
        return CommonResult.success(true);
    }

    /** 实时解绑能力资源。 */
    @DeleteMapping("/resources/unbind")
    @SaCheckPermission(AI_CAPABILITY_ASSIGN_RESOURCE)
    public CommonResult<Boolean> unbindResource(@Valid @RequestBody AdminAiCapabilityResourceUnbindReqVO req) {
        capabilityService.unbindCapabilityResource(req);
        return CommonResult.success(true);
    }

    /** 更新能力资源排序。 */
    @PutMapping("/resources/priority")
    @SaCheckPermission(AI_CAPABILITY_ASSIGN_RESOURCE)
    public CommonResult<Boolean> updateResourcePriority(@Valid @RequestBody AdminAiCapabilityResourcePriorityReqVO req) {
        capabilityService.updateCapabilityResourcePriorities(req);
        return CommonResult.success(true);
    }
}
