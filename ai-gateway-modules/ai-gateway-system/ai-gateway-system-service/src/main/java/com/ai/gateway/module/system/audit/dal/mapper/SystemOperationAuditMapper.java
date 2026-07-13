package com.ai.gateway.module.system.audit.dal.mapper;

import com.ai.gateway.module.system.audit.dal.dataobject.SystemOperationAuditDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Delete;

/**
 * 系统操作审计 Mapper，负责持久化身份与授权管理事件。
 */
@Mapper
public interface SystemOperationAuditMapper extends BaseMapper<SystemOperationAuditDO> {
    /** 清空系统审计表，不涉及独立的 MCP 审计模型。 */
    @Delete("DELETE FROM system_operation_audit")
    int deleteAll();
}
