package com.ai.gateway.module.system.audit.service;

import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditClearReqVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditEventOptionRespVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditPageReqVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditRespVO;

import java.util.List;

/** 系统身份与授权审计的写入、查询和受控清空服务。 */
public interface SystemAuditService {
    /** 写入不可静默失败的审计证据。 */ void record(SystemAuditCommand command);
    /** 以独立事务提交不应受外层事务状态影响的审计证据。 */ void recordIndependent(SystemAuditCommand command);
    /** 分页查询系统审计。 */ PageResult<SystemAuditRespVO> page(SystemAuditPageReqVO req);
    /** 查询审计详情。 */ SystemAuditRespVO get(Long id);
    /** 查询完整事件选项目录。 */ List<SystemAuditEventOptionRespVO> listEventOptions();
    /** 二次认证后清空并留下新证据。 */ void clear(Long operatorId, String sourceIp, SystemAuditClearReqVO req);
}
