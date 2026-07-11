package com.ai.gateway.module.ai.mcp.server.service;

import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerCreateReqVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerDeleteImpactRespVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerRespVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerUpdateReqVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpToolRespVO;

import java.util.List;

/**
 * 外部 MCP Server 服务，负责管理员配置和 tools/list 快照同步。
 */
public interface AiMcpServerService {
    /**
     * 创建外部 MCP Server。
     */
    Long createServer(AdminAiMcpServerCreateReqVO req);

    /**
     * 更新外部 MCP Server，key 不允许修改。
     */
    void updateServer(AdminAiMcpServerUpdateReqVO req);

    /**
     * 更新 Server 启用状态。
     */
    void updateServerStatus(AdminAiUpdateStatusReqVO req);

    /**
     * 分页查询 Server。
     */
    PageResult<AdminAiMcpServerRespVO> pageServers(Long pageNo, Long pageSize);

    /**
     * 查询 Server 详情。
     */
    AdminAiMcpServerRespVO getServer(Long id);

    /**
     * 同步外部 MCP tools/list 为本地快照。
     */
    void syncTools(Long serverId);

    /**
     * 查询 Server 下工具快照。
     */
    List<AdminAiMcpToolRespVO> listTools(Long serverId);

    /**
     * 查询物理删除影响范围，供管理端二次确认。
     */
    AdminAiMcpServerDeleteImpactRespVO getDeleteImpact(Long serverId);

    /**
     * 物理删除 Server、Tool 快照及 Capability 关系，审计历史保持不变。
     */
    void deleteServer(Long serverId);
}
