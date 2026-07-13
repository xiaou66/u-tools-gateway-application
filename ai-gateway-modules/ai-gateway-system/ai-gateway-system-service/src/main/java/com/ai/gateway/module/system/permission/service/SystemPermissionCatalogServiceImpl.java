package com.ai.gateway.module.system.permission.service;

import com.ai.gateway.module.system.permission.controller.admin.vo.SystemPermissionRespVO;
import com.ai.gateway.module.system.permission.dal.dataobject.SystemPermissionDO;
import com.ai.gateway.module.system.permission.dal.mapper.SystemPermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 数据库权限目录只读实现，目录内容仅由版本化迁移维护。 */
@Service
@RequiredArgsConstructor
public class SystemPermissionCatalogServiceImpl implements SystemPermissionCatalogService {
    /** 权限 Mapper。 */
    private final SystemPermissionMapper permissionMapper;

    /** 查询完整权限目录并转换安全展示字段。 */
    @Override
    public List<SystemPermissionRespVO> listPermissions() {
        return permissionMapper.selectAllOrdered().stream().map(this::toResponse).toList();
    }

    /** 转换只读权限目录展示字段。 */
    private SystemPermissionRespVO toResponse(SystemPermissionDO permission) {
        SystemPermissionRespVO response = new SystemPermissionRespVO();
        response.setId(permission.getId());
        response.setCode(permission.getCode());
        response.setName(permission.getName());
        response.setDescription(permission.getDescription());
        response.setDomain(permission.getDomain());
        response.setResource(permission.getResource());
        response.setAction(permission.getAction());
        response.setDisplayOrder(permission.getDisplayOrder());
        return response;
    }
}
