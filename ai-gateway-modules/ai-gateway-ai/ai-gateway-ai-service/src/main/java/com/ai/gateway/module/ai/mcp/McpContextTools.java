package com.ai.gateway.module.ai.mcp;

import com.ai.gateway.module.ai.audit.service.AiMcpAuditService;
import com.ai.gateway.module.ai.mcp.common.AiMcpConstants;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.GetCapabilityContextRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.ListProjectsRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.ListScenariosRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.PrepareTaskContextRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.RecommendCapabilitiesRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.GetCapabilityContextResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ListProjectsResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ListScenariosResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.RecommendCapabilitiesResponse;
import com.ai.gateway.module.ai.mcp.service.McpContextToolService;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.ai.gateway.module.ai.mcp.token.support.McpAccessContextHolder;
import com.ai.gateway.module.ai.task.dto.PreparedTaskContext;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * MCP 只读上下文工具暴露层。
 *
 * <p>该组件只负责把 Spring AI MCP tool 调用转发到只读编排服务，并记录成功或失败审计。
 * 这里不承载配置查询细节，也不注册任何会执行外部系统动作的工具。</p>
 */
@Component
@RequiredArgsConstructor
public class McpContextTools {

    private static final int TASK_SUMMARY_MAX_LENGTH = 200;

    private final McpContextToolService contextToolService;
    private final AiMcpAuditService auditService;

    /**
     * 列出启用项目。
     *
     * @param request 项目列表请求
     * @return 项目列表响应
     */
    @Tool(name = "list_projects", description = "列出 AI Gateway 中已启用的项目元数据")
    public ListProjectsResponse listProjects(ListProjectsRequest request) {
        return execute("list_projects", auditFor(request), () -> contextToolService.listProjects(request));
    }

    /**
     * 列出项目可用场景。
     *
     * @param request 场景列表请求
     * @return 场景列表响应
     */
    @Tool(name = "list_scenarios", description = "列出项目可用的 AI Gateway 场景")
    public ListScenariosResponse listScenarios(ListScenariosRequest request) {
        return execute("list_scenarios", auditFor(request), () -> contextToolService.listScenarios(request));
    }

    /**
     * 准备任务上下文。
     *
     * @param request 任务上下文请求
     * @return 已准备任务上下文
     */
    @Tool(name = "prepare_task_context", description = "根据项目、任务和场景准备只读团队上下文")
    public PreparedTaskContext prepareTaskContext(PrepareTaskContextRequest request) {
        return execute("prepare_task_context", auditFor(request), () -> contextToolService.prepareTaskContext(request));
    }

    /**
     * 推荐场景绑定能力。
     *
     * @param request 能力推荐请求
     * @return 能力推荐响应
     */
    @Tool(name = "recommend_capabilities", description = "按项目和场景返回可用与阻断能力")
    public RecommendCapabilitiesResponse recommendCapabilities(RecommendCapabilitiesRequest request) {
        return execute("recommend_capabilities", auditFor(request), () -> contextToolService.recommendCapabilities(request));
    }

    /**
     * 获取能力上下文。
     *
     * @param request 能力上下文请求
     * @return 能力上下文响应
     */
    @Tool(name = "get_capability_context", description = "读取能力绑定的 Skill 和 Workflow 上下文")
    public GetCapabilityContextResponse getCapabilityContext(GetCapabilityContextRequest request) {
        return execute("get_capability_context", auditFor(request), () -> contextToolService.getCapabilityContext(request));
    }

    private <T> T execute(String toolName, AiMcpAuditService.RecordCommand command, Supplier<T> supplier) {
        Long userId = currentUserId();
        command.setToolName(toolName);
        command.setUserId(userId);
        command.setToolSource(AiMcpConstants.TOOL_SOURCE_BUILTIN);
        McpAccessContext accessContext = McpAccessContextHolder.get();
        if (accessContext != null) {
            command.setTokenId(accessContext.tokenId());
        }
        try {
            T response = supplier.get();
            command.setResultStatus(AiMcpAuditService.STATUS_SUCCESS);
            auditService.record(command);
            return response;
        } catch (RuntimeException ex) {
            command.setResultStatus(AiMcpAuditService.STATUS_FAILED);
            command.setErrorMessage(ex.getMessage());
            auditService.record(command);
            throw ex;
        }
    }

    /**
     * 获取当前 MCP Token 所属用户。
     *
     * <p>MCP 入口不复用后台登录 token，因此这里必须读取网关 MCP 鉴权阶段写入的上下文。
     * 测试仍可覆写该方法，避免单元测试依赖 ThreadLocal 状态。</p>
     *
     * @return 当前用户 ID
     */
    protected Long currentUserId() {
        return McpAccessContextHolder.getRequired().userId();
    }

    private AiMcpAuditService.RecordCommand auditFor(ListProjectsRequest request) {
        AiMcpAuditService.RecordCommand command = new AiMcpAuditService.RecordCommand();
        command.setClientType(request.getClientType());
        command.setRequestSummary("clientType=" + request.getClientType());
        return command;
    }

    private AiMcpAuditService.RecordCommand auditFor(ListScenariosRequest request) {
        AiMcpAuditService.RecordCommand command = new AiMcpAuditService.RecordCommand();
        command.setClientType(request.getClientType());
        command.setProjectKey(request.getProjectKey());
        command.setRequestSummary("projectKey=" + request.getProjectKey());
        return command;
    }

    private AiMcpAuditService.RecordCommand auditFor(PrepareTaskContextRequest request) {
        AiMcpAuditService.RecordCommand command = new AiMcpAuditService.RecordCommand();
        command.setClientType(request.getClientType());
        command.setProjectKey(request.getProjectKey());
        command.setScenarioKey(request.getExplicitScenarioKey());
        command.setRequestSummary("projectKey=" + request.getProjectKey() + ", task=" + truncate(request.getTask()));
        return command;
    }

    private AiMcpAuditService.RecordCommand auditFor(RecommendCapabilitiesRequest request) {
        AiMcpAuditService.RecordCommand command = new AiMcpAuditService.RecordCommand();
        command.setClientType(request.getClientType());
        command.setProjectKey(request.getProjectKey());
        command.setScenarioKey(request.getExplicitScenarioKey());
        command.setRequestSummary("projectKey=" + request.getProjectKey() + ", task=" + truncate(request.getTask()));
        return command;
    }

    private AiMcpAuditService.RecordCommand auditFor(GetCapabilityContextRequest request) {
        AiMcpAuditService.RecordCommand command = new AiMcpAuditService.RecordCommand();
        command.setClientType(request.getClientType());
        command.setCapabilityKey(request.getCapabilityKey());
        command.setRequestSummary("capabilityKey=" + request.getCapabilityKey());
        return command;
    }

    private String truncate(String value) {
        if (value == null || value.length() <= TASK_SUMMARY_MAX_LENGTH) {
            return value;
        }
        return value.substring(0, TASK_SUMMARY_MAX_LENGTH);
    }
}
