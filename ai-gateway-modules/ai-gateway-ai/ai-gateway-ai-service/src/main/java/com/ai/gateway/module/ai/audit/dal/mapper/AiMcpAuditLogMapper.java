package com.ai.gateway.module.ai.audit.dal.mapper;

import com.ai.gateway.module.ai.audit.dal.dataobject.AiMcpAuditLogDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * MCP 审计日志 Mapper。
 *
 * <p>当前只需要写入审计日志，不提供后台查询接口；后续 Audit 页面再扩展查询方法。</p>
 */
@Mapper
public interface AiMcpAuditLogMapper extends BaseMapper<AiMcpAuditLogDO> {
}
