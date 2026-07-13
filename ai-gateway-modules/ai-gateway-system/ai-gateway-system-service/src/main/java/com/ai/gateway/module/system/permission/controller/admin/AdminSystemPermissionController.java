package com.ai.gateway.module.system.permission.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.system.permission.controller.admin.vo.SystemPermissionRespVO;
import com.ai.gateway.module.system.permission.service.SystemPermissionCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 后台固定权限目录接口，仅提供查询，不提供创建、修改或删除。 */
@RestController
@RequestMapping("/system/permissions")
@RequiredArgsConstructor
public class AdminSystemPermissionController {
    /** 权限目录服务。 */
    private final SystemPermissionCatalogService catalogService;

    /** 查询按领域、资源和展示顺序组织的权限目录。 */
    @GetMapping("/list")
    @SaCheckPermission(SYSTEM_PERMISSION_READ)
    public CommonResult<List<SystemPermissionRespVO>> list() {
        return CommonResult.success(catalogService.listPermissions());
    }
}
