package com.ai.gateway.module.system.role.service;

import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleCreateReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRolePageReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleRespVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleSyncPermissionsReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleUpdateReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleUpdateStatusReqVO;

/** 自定义角色管理与权限集合服务。 */
public interface SystemRoleService {
    /** 分页查询角色。 */ PageResult<SystemRoleRespVO> pageRoles(SystemRolePageReqVO req);
    /** 查询角色详情。 */ SystemRoleRespVO getRole(Long id);
    /** 创建角色。 */ Long createRole(Long operatorId, SystemRoleCreateReqVO req);
    /** 更新角色资料。 */ void updateRole(Long operatorId, SystemRoleUpdateReqVO req);
    /** 更新角色状态。 */ void updateStatus(Long operatorId, SystemRoleUpdateStatusReqVO req);
    /** 删除受限自定义角色。 */ void deleteRole(Long operatorId, Long id);
    /** 乐观锁同步角色权限。 */ void syncPermissions(Long operatorId, SystemRoleSyncPermissionsReqVO req);
}
