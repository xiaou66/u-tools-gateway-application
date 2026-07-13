package com.ai.gateway.module.system.audit.service;

import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditPageReqVO;
import com.ai.gateway.module.system.audit.dal.dataobject.SystemOperationAuditDO;
import com.ai.gateway.module.system.audit.dal.mapper.SystemOperationAuditMapper;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** 系统审计事务仓库，只访问系统审计表和操作者身份。 */
@Repository
@RequiredArgsConstructor
public class SystemAuditRepository {
    /** 系统审计 Mapper。 */
    private final SystemOperationAuditMapper auditMapper;
    /** 用户 Mapper。 */
    private final SystemUserMapper userMapper;

    /** 插入单条审计证据。 */
    public void insert(SystemOperationAuditDO audit) {
        auditMapper.insert(audit);
    }

    /** 按主键查询详情。 */
    public SystemOperationAuditDO findById(Long id) {
        return auditMapper.selectById(id);
    }

    /** 查询清空操作人。 */
    public SystemUserDO findUser(Long userId) {
        return userMapper.selectById(userId);
    }

    /** 删除全部系统审计并返回数量。 */
    public int deleteAll() {
        return auditMapper.deleteAll();
    }

    /** 组合筛选并按发生时间倒序分页。 */
    public Page<SystemOperationAuditDO> page(SystemAuditPageReqVO req) {
        LambdaQueryWrapper<SystemOperationAuditDO> query = new LambdaQueryWrapper<SystemOperationAuditDO>()
                .ge(req.getStartTime() != null, SystemOperationAuditDO::getOccurredAt, req.getStartTime())
                .le(req.getEndTime() != null, SystemOperationAuditDO::getOccurredAt, req.getEndTime())
                .eq(req.getOperatorUserId() != null, SystemOperationAuditDO::getOperatorUserId, req.getOperatorUserId())
                .eq(req.getEventType() != null, SystemOperationAuditDO::getEventType, req.getEventType())
                .eq(req.getTargetType() != null, SystemOperationAuditDO::getTargetType, req.getTargetType())
                .eq(req.getTargetId() != null, SystemOperationAuditDO::getTargetId, req.getTargetId())
                .eq(req.getResultStatus() != null, SystemOperationAuditDO::getResultStatus, req.getResultStatus())
                .orderByDesc(SystemOperationAuditDO::getOccurredAt)
                .orderByDesc(SystemOperationAuditDO::getId);
        return auditMapper.selectPage(new Page<>(req.getPageNo(), req.getPageSize()), query);
    }
}
