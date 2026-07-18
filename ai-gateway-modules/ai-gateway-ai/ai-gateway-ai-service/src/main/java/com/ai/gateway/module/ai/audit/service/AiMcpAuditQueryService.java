package com.ai.gateway.module.ai.audit.service;

import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditFilterOptionRespVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditFilterOptionsReqVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditPageReqVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditRespVO;

/**
 * MCP 审计只读查询边界，为管理台提供分页追溯而不改变调用写入流程。
 */
public interface AiMcpAuditQueryService {

    /**
     * 按组合条件分页查询审计摘要。
     *
     * @param req 分页与筛选条件
     * @return 审计摘要分页
     */
    PageResult<AdminAiMcpAuditRespVO> page(AdminAiMcpAuditPageReqVO req);

    /**
     * 按审计历史分页查询筛选候选。
     *
     * @param req 候选字段、关键词和联动条件
     * @return 安全筛选候选分页
     */
    PageResult<AdminAiMcpAuditFilterOptionRespVO> filterOptions(AdminAiMcpAuditFilterOptionsReqVO req);

    /**
     * 查询单条审计详情。
     *
     * @param id 审计主键
     * @return 安全审计摘要
     */
    AdminAiMcpAuditRespVO get(Long id);
}
