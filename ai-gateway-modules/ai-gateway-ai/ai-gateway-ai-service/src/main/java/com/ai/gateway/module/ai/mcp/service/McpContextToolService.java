package com.ai.gateway.module.ai.mcp.service;

import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.GetCapabilityContextRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.ListProjectsRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.ListScenariosRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.PrepareTaskContextRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.RecommendCapabilitiesRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.GetCapabilityContextResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ListProjectsResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ListScenariosResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.RecommendCapabilitiesResponse;
import com.ai.gateway.module.ai.task.dto.PreparedTaskContext;

/**
 * MCP 只读上下文工具编排服务。
 *
 * <p>该服务只读取 Gateway 配置上下文，不执行外部工具、不修改配置、不访问用户源码。</p>
 */
public interface McpContextToolService {

    /**
     * 列出启用项目。
     *
     * @param request 列表请求
     * @return 项目列表
     */
    ListProjectsResponse listProjects(ListProjectsRequest request);

    /**
     * 列出项目可用场景。
     *
     * @param request 场景列表请求
     * @return 场景列表
     */
    ListScenariosResponse listScenarios(ListScenariosRequest request);

    /**
     * 准备完整任务上下文。
     *
     * @param request 任务上下文请求
     * @return 已准备任务上下文
     */
    PreparedTaskContext prepareTaskContext(PrepareTaskContextRequest request);

    /**
     * 推荐场景绑定能力。
     *
     * @param request 推荐请求
     * @return 能力推荐结果
     */
    RecommendCapabilitiesResponse recommendCapabilities(RecommendCapabilitiesRequest request);

    /**
     * 获取能力绑定的上下文内容。
     *
     * @param request 能力上下文请求
     * @return 能力上下文
     */
    GetCapabilityContextResponse getCapabilityContext(GetCapabilityContextRequest request);
}
