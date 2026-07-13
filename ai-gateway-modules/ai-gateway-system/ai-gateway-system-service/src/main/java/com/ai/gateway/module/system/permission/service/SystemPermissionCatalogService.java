package com.ai.gateway.module.system.permission.service;

import com.ai.gateway.module.system.permission.controller.admin.vo.SystemPermissionRespVO;

import java.util.List;

/** 固定权限目录只读服务，不提供任何运行时写入能力。 */
public interface SystemPermissionCatalogService {
    /** 按迁移定义的展示顺序查询权限。 */
    List<SystemPermissionRespVO> listPermissions();
}
