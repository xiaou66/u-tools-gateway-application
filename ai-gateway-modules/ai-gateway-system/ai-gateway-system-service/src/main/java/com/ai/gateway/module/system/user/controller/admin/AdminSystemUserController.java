package com.ai.gateway.module.system.user.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserAssignRolesReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserOptionPageReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserOptionRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserPageReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserUpdateReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserUpdateStatusReqVO;
import com.ai.gateway.module.system.user.service.SystemUserService;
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
 * 后台用户管理接口，刻意不暴露用户删除与用户名修改入口。
 */
@RestController
@RequestMapping("/system/users")
@RequiredArgsConstructor
public class AdminSystemUserController {
    /** 用户服务。 */
    private final SystemUserService userService;
    /** 当前会话读取边界。 */
    private final SystemAuthSessionManager sessionManager;

    /** 分页查询用户。 */
    @GetMapping("/page")
    @SaCheckPermission(SYSTEM_USER_READ)
    public CommonResult<PageResult<SystemUserRespVO>> page(@Valid SystemUserPageReqVO req) {
        return CommonResult.success(userService.pageUsers(req));
    }

    /** 分页查询精简用户选项。 */
    @GetMapping("/options")
    @SaCheckPermission(SYSTEM_USER_READ_OPTIONS)
    public CommonResult<PageResult<SystemUserOptionRespVO>> options(@Valid SystemUserOptionPageReqVO req) {
        return CommonResult.success(userService.pageUserOptions(req));
    }

    /** 查询用户详情。 */
    @GetMapping("/get")
    @SaCheckPermission(SYSTEM_USER_READ)
    public CommonResult<SystemUserRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(userService.getUser(id));
    }

    /** 创建用户并一次性返回临时密码。 */
    @PostMapping("/create")
    @SaCheckPermission(SYSTEM_USER_CREATE)
    public CommonResult<SystemUserCreateRespVO> create(@Valid @RequestBody SystemUserCreateReqVO req) {
        return CommonResult.success(userService.createUser(sessionManager.currentUserId(), req));
    }

    /** 更新用户展示资料。 */
    @PutMapping("/update")
    @SaCheckPermission(SYSTEM_USER_UPDATE)
    public CommonResult<Boolean> update(@Valid @RequestBody SystemUserUpdateReqVO req) {
        userService.updateUser(sessionManager.currentUserId(), req);
        return CommonResult.success(true);
    }

    /** 启用或禁用用户。 */
    @PutMapping("/update-status")
    @SaCheckPermission(SYSTEM_USER_UPDATE_STATUS)
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody SystemUserUpdateStatusReqVO req) {
        userService.updateStatus(sessionManager.currentUserId(), req);
        return CommonResult.success(true);
    }

    /** 重置密码并一次性返回新临时密码。 */
    @PutMapping("/reset-password")
    @SaCheckPermission(SYSTEM_USER_RESET_PASSWORD)
    public CommonResult<SystemUserCreateRespVO> resetPassword(@RequestParam("id") Long id) {
        return CommonResult.success(userService.resetPassword(sessionManager.currentUserId(), id));
    }

    /** 按授权版本整体替换用户角色集合。 */
    @PutMapping("/roles")
    @SaCheckPermission(SYSTEM_USER_ASSIGN_ROLE)
    public CommonResult<Boolean> assignRoles(@Valid @RequestBody SystemUserAssignRolesReqVO req) {
        userService.assignRoles(sessionManager.currentUserId(), req);
        return CommonResult.success(true);
    }
}
