package com.ai.gateway.module.system.role.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleCreateReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRolePageReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleRespVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleSyncPermissionsReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleUpdateReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleUpdateStatusReqVO;
import com.ai.gateway.module.system.role.service.SystemRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 后台角色管理接口，提供自定义角色生命周期与权限集合替换。 */
@RestController
@RequestMapping("/system/roles")
@RequiredArgsConstructor
public class AdminSystemRoleController {
    /** 角色服务。 */
    private final SystemRoleService roleService;
    /** 当前会话边界。 */
    private final SystemAuthSessionManager sessionManager;

    /** 分页查询角色。 */
    @GetMapping("/page")
    @SaCheckPermission(SYSTEM_ROLE_READ)
    public CommonResult<PageResult<SystemRoleRespVO>> page(@Valid SystemRolePageReqVO req) {
        return CommonResult.success(roleService.pageRoles(req));
    }

    /** 查询角色详情。 */
    @GetMapping("/get")
    @SaCheckPermission(SYSTEM_ROLE_READ)
    public CommonResult<SystemRoleRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(roleService.getRole(id));
    }

    /** 创建自定义角色。 */
    @PostMapping("/create")
    @SaCheckPermission(SYSTEM_ROLE_CREATE)
    public CommonResult<Long> create(@Valid @RequestBody SystemRoleCreateReqVO req) {
        return CommonResult.success(roleService.createRole(sessionManager.currentUserId(), req));
    }

    /** 更新角色展示资料。 */
    @PutMapping("/update")
    @SaCheckPermission(SYSTEM_ROLE_UPDATE)
    public CommonResult<Boolean> update(@Valid @RequestBody SystemRoleUpdateReqVO req) {
        roleService.updateRole(sessionManager.currentUserId(), req);
        return CommonResult.success(true);
    }

    /** 更新角色启用状态。 */
    @PutMapping("/update-status")
    @SaCheckPermission(SYSTEM_ROLE_UPDATE_STATUS)
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody SystemRoleUpdateStatusReqVO req) {
        roleService.updateStatus(sessionManager.currentUserId(), req);
        return CommonResult.success(true);
    }

    /** 删除符合约束的自定义角色。 */
    @DeleteMapping("/delete")
    @SaCheckPermission(SYSTEM_ROLE_DELETE)
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        roleService.deleteRole(sessionManager.currentUserId(), id);
        return CommonResult.success(true);
    }

    /** 乐观锁同步角色权限集合。 */
    @PutMapping("/permissions")
    @SaCheckPermission(SYSTEM_ROLE_ASSIGN_PERMISSION)
    public CommonResult<Boolean> permissions(@Valid @RequestBody SystemRoleSyncPermissionsReqVO req) {
        roleService.syncPermissions(sessionManager.currentUserId(), req);
        return CommonResult.success(true);
    }
}
