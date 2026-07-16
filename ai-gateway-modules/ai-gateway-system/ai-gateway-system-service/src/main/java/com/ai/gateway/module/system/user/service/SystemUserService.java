package com.ai.gateway.module.system.user.service;

import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserAssignRolesReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserOptionPageReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserOptionRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserPageReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserUpdateReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserUpdateStatusReqVO;

/** 用户管理业务服务，不提供删除用户能力。 */
public interface SystemUserService {
    /** 分页查询用户。 */ PageResult<SystemUserRespVO> pageUsers(SystemUserPageReqVO req);
    /** 分页读取精简用户选项。 */ PageResult<SystemUserOptionRespVO> pageUserOptions(SystemUserOptionPageReqVO req);
    /** 查询用户详情。 */ SystemUserRespVO getUser(Long id);
    /** 创建用户。 */ SystemUserCreateRespVO createUser(Long operatorId, SystemUserCreateReqVO req);
    /** 更新用户资料。 */ void updateUser(Long operatorId, SystemUserUpdateReqVO req);
    /** 更新用户状态。 */ void updateStatus(Long operatorId, SystemUserUpdateStatusReqVO req);
    /** 重置用户密码。 */ SystemUserCreateRespVO resetPassword(Long operatorId, Long targetId);
    /** 同步用户角色。 */ void assignRoles(Long operatorId, SystemUserAssignRolesReqVO req);
}
