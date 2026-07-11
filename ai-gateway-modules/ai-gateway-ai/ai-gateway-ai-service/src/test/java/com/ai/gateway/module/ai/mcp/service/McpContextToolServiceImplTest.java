package com.ai.gateway.module.ai.mcp.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityResourceRelDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityResourceRelMapper;
import com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants;
import com.ai.gateway.module.ai.common.enums.AiRiskLevelConstants;
import com.ai.gateway.module.ai.common.enums.AiSkillConstants;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.GetCapabilityContextRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.ListProjectsRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.ListScenariosRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.PrepareTaskContextRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.RecommendCapabilitiesRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.GetCapabilityContextResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ListProjectsResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ListScenariosResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.RecommendCapabilitiesResponse;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.ai.gateway.module.ai.mcp.token.support.McpAccessContextHolder;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiProjectScenarioRelDO;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiScenarioCapabilityRelDO;
import com.ai.gateway.module.ai.relation.dal.mapper.AiProjectScenarioRelMapper;
import com.ai.gateway.module.ai.relation.dal.mapper.AiScenarioCapabilityRelMapper;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillFileSnapshotMapper;
import com.ai.gateway.module.ai.task.dto.PrepareTaskCommand;
import com.ai.gateway.module.ai.task.dto.PreparedTaskContext;
import com.ai.gateway.module.ai.task.service.TaskPreparationService;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * MCP 只读上下文编排服务测试，验证对现有配置模型的只读展开规则。
 */
@ExtendWith(MockitoExtension.class)
class McpContextToolServiceImplTest {

    @Mock
    private AiProjectMapper projectMapper;
    @Mock
    private AiScenarioMapper scenarioMapper;
    @Mock
    private AiProjectScenarioRelMapper projectScenarioRelMapper;
    @Mock
    private AiScenarioCapabilityRelMapper scenarioCapabilityRelMapper;
    @Mock
    private AiCapabilityMapper capabilityMapper;
    @Mock
    private AiCapabilityResourceRelMapper capabilityResourceRelMapper;
    @Mock
    private AiInstalledSkillMapper installedSkillMapper;

    @Mock
    private AiSkillFileSnapshotMapper fileSnapshotMapper;
    @Mock
    private TaskPreparationService taskPreparationService;

    @InjectMocks
    private McpContextToolServiceImpl service;

    /**
     * MCP Token 上下文使用 ThreadLocal 传递，测试结束必须清理，避免用例之间串联权限状态。
     */
    @AfterEach
    void tearDown() {
        McpAccessContextHolder.clear();
    }

    /**
     * 项目列表只返回启用项目，避免客户端看到已停用配置入口。
     */
    @Test
    void listProjects_shouldReturnEnabledProjectsOnly() {
        when(projectMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                project(1L, "order-service", "订单服务", "java-bug-fix", CommonStatusEnum.ENABLE.getStatus())));

        ListProjectsResponse response = service.listProjects(new ListProjectsRequest());

        assertEquals(1, response.getProjects().size());
        assertEquals("order-service", response.getProjects().get(0).getKey());
        assertEquals("订单服务", response.getProjects().get(0).getDisplayName());
        assertEquals("java-bug-fix", response.getProjects().get(0).getDefaultScenarioKey());
    }

    /**
     * MCP Token 绑定项目后，项目列表只能返回该项目，避免客户端枚举其他项目元数据。
     */
    @Test
    void listProjects_shouldReturnTokenBoundProjectOnly() {
        McpAccessContextHolder.set(new McpAccessContext(10L, 1L, "order-service", null));
        when(projectMapper.selectByKey("order-service")).thenReturn(Optional.of(
                project(1L, "order-service", "订单服务", "java-bug-fix", CommonStatusEnum.ENABLE.getStatus())));

        ListProjectsResponse response = service.listProjects(new ListProjectsRequest());

        assertEquals(1, response.getProjects().size());
        assertEquals("order-service", response.getProjects().get(0).getKey());
    }

    /**
     * 项目有绑定场景时只返回绑定场景，保证项目上下文不会混入其他团队场景。
     */
    @Test
    void listScenarios_shouldReturnProjectBoundScenarios() {
        when(projectMapper.selectByKey("order-service")).thenReturn(Optional.of(
                project(1L, "order-service", "订单服务", "java-bug-fix", CommonStatusEnum.ENABLE.getStatus())));
        when(projectScenarioRelMapper.selectByProjectId(1L)).thenReturn(List.of(projectScenarioRel(1L, 10L)));
        when(scenarioMapper.selectByIds(List.of(10L))).thenReturn(List.of(
                scenario(10L, "java-bug-fix", "Java Bug 修复", CommonStatusEnum.ENABLE.getStatus())));

        ListScenariosResponse response = service.listScenarios(listScenariosRequest());

        assertEquals("PROJECT_BOUND", response.getBindingMode());
        assertEquals("java-bug-fix", response.getScenarios().get(0).getKey());
    }

    /**
     * 请求项目与 MCP Token 绑定项目不一致时必须拒绝，避免通过工具参数越权切换项目。
     */
    @Test
    void listScenarios_shouldRejectProjectOutsideTokenContext() {
        McpAccessContextHolder.set(new McpAccessContext(10L, 1L, "billing-service", null));

        assertThrows(ServiceException.class, () -> service.listScenarios(listScenariosRequest()));
    }

    /**
     * 项目未绑定场景时返回全部启用场景作为全局兜底，降低早期配置成本。
     */
    @Test
    void listScenarios_shouldFallbackToAllEnabledScenariosWhenProjectHasNoRelations() {
        when(projectMapper.selectByKey("order-service")).thenReturn(Optional.of(
                project(1L, "order-service", "订单服务", "java-bug-fix", CommonStatusEnum.ENABLE.getStatus())));
        when(projectScenarioRelMapper.selectByProjectId(1L)).thenReturn(List.of());
        when(scenarioMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                scenario(10L, "java-bug-fix", "Java Bug 修复", CommonStatusEnum.ENABLE.getStatus())));

        ListScenariosResponse response = service.listScenarios(listScenariosRequest());

        assertEquals("GLOBAL_FALLBACK", response.getBindingMode());
        assertEquals("java-bug-fix", response.getScenarios().get(0).getKey());
    }

    /**
     * 准备任务上下文应复用现有服务，避免 REST 和 MCP 形成两套上下文规则。
     */
    @Test
    void prepareTaskContext_shouldDelegateToTaskPreparationService() {
        PreparedTaskContext expected = new PreparedTaskContext();
        when(taskPreparationService.prepare(any(PrepareTaskCommand.class))).thenReturn(expected);

        PrepareTaskContextRequest request = new PrepareTaskContextRequest();
        request.setProjectKey("order-service");
        request.setTask("修复金额错误");
        request.setClientType("codex");
        request.setExplicitScenarioKey("java-bug-fix");

        PreparedTaskContext response = service.prepareTaskContext(request);

        ArgumentCaptor<PrepareTaskCommand> captor = ArgumentCaptor.forClass(PrepareTaskCommand.class);
        verify(taskPreparationService).prepare(captor.capture());
        assertEquals(expected, response);
        assertEquals("order-service", captor.getValue().getProjectKey());
        assertEquals("修复金额错误", captor.getValue().getTask());
        assertEquals("codex", captor.getValue().getClientType());
        assertEquals("java-bug-fix", captor.getValue().getExplicitScenarioKey());
    }

    /**
     * MCP Token 绑定场景后，任务上下文必须固定到该场景，调用方不能显式切换到其他场景。
     */
    @Test
    void prepareTaskContext_shouldRejectScenarioOutsideTokenContext() {
        McpAccessContextHolder.set(new McpAccessContext(10L, 1L, "order-service", "java-bug-fix"));
        PrepareTaskContextRequest request = new PrepareTaskContextRequest();
        request.setProjectKey("order-service");
        request.setExplicitScenarioKey("java-code-review");

        assertThrows(ServiceException.class, () -> service.prepareTaskContext(request));
    }

    /**
     * MCP Token 未绑定场景时，任务上下文使用项目默认场景，避免空场景落入调用方可控分支。
     */
    @Test
    void prepareTaskContext_shouldUseProjectDefaultScenarioWhenTokenHasNoScenario() {
        McpAccessContextHolder.set(new McpAccessContext(10L, 1L, "order-service", null));
        when(projectMapper.selectByKey("order-service")).thenReturn(Optional.of(
                project(1L, "order-service", "订单服务", "java-bug-fix", CommonStatusEnum.ENABLE.getStatus())));
        when(scenarioMapper.selectByKey("java-bug-fix")).thenReturn(Optional.of(
                scenario(10L, "java-bug-fix", "Java Bug 修复", CommonStatusEnum.ENABLE.getStatus())));
        when(taskPreparationService.prepare(any(PrepareTaskCommand.class))).thenReturn(new PreparedTaskContext());

        PrepareTaskContextRequest request = new PrepareTaskContextRequest();
        request.setProjectKey("order-service");
        service.prepareTaskContext(request);

        ArgumentCaptor<PrepareTaskCommand> captor = ArgumentCaptor.forClass(PrepareTaskCommand.class);
        verify(taskPreparationService).prepare(captor.capture());
        assertEquals("java-bug-fix", captor.getValue().getExplicitScenarioKey());
    }

    /**
     * 能力推荐按默认风险策略拆分可用和阻断能力，第一版不引入语义推荐。
     */
    @Test
    void recommendCapabilities_shouldSplitAvailableAndBlockedCapabilities() {
        mockScenarioCapabilities();

        RecommendCapabilitiesRequest request = new RecommendCapabilitiesRequest();
        request.setProjectKey("order-service");
        request.setExplicitScenarioKey("java-bug-fix");
        RecommendCapabilitiesResponse response = service.recommendCapabilities(request);

        assertEquals("order-service", response.getProjectKey());
        assertEquals("java-bug-fix", response.getScenarioKey());
        assertEquals(1, response.getAvailableCapabilities().size());
        assertEquals("safe-capability", response.getAvailableCapabilities().get(0).getKey());
        assertEquals(1, response.getBlockedCapabilities().size());
        assertEquals("danger-capability", response.getBlockedCapabilities().get(0).getKey());
    }

    /**
     * 低风险能力应返回绑定 Skill 和 Workflow 内容，供客户端读取团队规范。
     */
    @Test
    void getCapabilityContext_shouldReturnSkillsForAllowedCapability() {
        when(capabilityMapper.selectByKey("safe-capability")).thenReturn(Optional.of(
                capability(100L, "safe-capability", AiRiskLevelConstants.LOW)));
        when(capabilityResourceRelMapper.selectByCapabilityIdAndType(100L, AiCapabilityTypeConstants.SKILL)).thenReturn(List.of(
                resourceRel(100L, 201L, 0),
                resourceRel(100L, 202L, 1)));
        when(installedSkillMapper.selectByIds(List.of(201L, 202L))).thenReturn(List.of(
                skill(201L, "debug-skill", "PROMPT"),
                skill(202L, "debug-flow", AiSkillConstants.WORKFLOW)));
        when(fileSnapshotMapper.selectListBySnapshotId(2010L)).thenReturn(List.of(skillFile(2010L, "debug-skill content")));
        when(fileSnapshotMapper.selectListBySnapshotId(2020L)).thenReturn(List.of(skillFile(2020L, "debug-flow content")));

        GetCapabilityContextResponse response = service.getCapabilityContext(capabilityContextRequest("safe-capability"));

        assertEquals("safe-capability", response.getCapability().getKey());
        assertEquals(1, response.getSkills().size());
        assertEquals("debug-skill", response.getSkills().get(0).getKey());
        assertEquals("debug-flow", response.getWorkflow().getKey());
    }

    /**
     * 高风险能力只返回阻断说明，不返回 Skill 正文，避免只读入口泄露高危执行上下文。
     */
    @Test
    void getCapabilityContext_shouldHideSkillContentForHighRiskCapability() {
        when(capabilityMapper.selectByKey("danger-capability")).thenReturn(Optional.of(
                capability(101L, "danger-capability", AiRiskLevelConstants.HIGH)));

        GetCapabilityContextResponse response = service.getCapabilityContext(capabilityContextRequest("danger-capability"));

        assertEquals("danger-capability", response.getCapability().getKey());
        assertEquals(0, response.getSkills().size());
        assertNull(response.getWorkflow());
    }

    /**
     * 能力上下文必须属于 MCP Token 解析出的场景，否则同名参数可绕过推荐列表直接读取未授权能力。
     */
    @Test
    void getCapabilityContext_shouldRejectCapabilityOutsideTokenScenario() {
        McpAccessContextHolder.set(new McpAccessContext(10L, 1L, "order-service", "java-bug-fix"));
        when(projectMapper.selectByKey("order-service")).thenReturn(Optional.of(
                project(1L, "order-service", "订单服务", "java-bug-fix", CommonStatusEnum.ENABLE.getStatus())));
        when(scenarioMapper.selectByKey("java-bug-fix")).thenReturn(Optional.of(
                scenario(10L, "java-bug-fix", "Java Bug 修复", CommonStatusEnum.ENABLE.getStatus())));
        when(scenarioCapabilityRelMapper.selectByScenarioId(10L)).thenReturn(List.of(scenarioCapabilityRel(10L, 100L)));
        when(capabilityMapper.selectByIds(List.of(100L))).thenReturn(List.of(
                capability(100L, "safe-capability", AiRiskLevelConstants.LOW)));
        when(capabilityMapper.selectByKey("other-capability")).thenReturn(Optional.of(
                capability(101L, "other-capability", AiRiskLevelConstants.LOW)));

        assertThrows(ServiceException.class, () -> service.getCapabilityContext(capabilityContextRequest("other-capability")));
    }

    private ListScenariosRequest listScenariosRequest() {
        ListScenariosRequest request = new ListScenariosRequest();
        request.setProjectKey("order-service");
        request.setClientType("codex");
        return request;
    }

    private GetCapabilityContextRequest capabilityContextRequest(String capabilityKey) {
        GetCapabilityContextRequest request = new GetCapabilityContextRequest();
        request.setCapabilityKey(capabilityKey);
        request.setClientType("codex");
        return request;
    }

    private void mockScenarioCapabilities() {
        when(projectMapper.selectByKey("order-service")).thenReturn(Optional.of(
                project(1L, "order-service", "订单服务", "java-bug-fix", CommonStatusEnum.ENABLE.getStatus())));
        when(scenarioMapper.selectByKey("java-bug-fix")).thenReturn(Optional.of(
                scenario(10L, "java-bug-fix", "Java Bug 修复", CommonStatusEnum.ENABLE.getStatus())));
        when(scenarioCapabilityRelMapper.selectByScenarioId(10L)).thenReturn(List.of(
                scenarioCapabilityRel(10L, 100L),
                scenarioCapabilityRel(10L, 101L)));
        when(capabilityMapper.selectByIds(List.of(100L, 101L))).thenReturn(List.of(
                capability(100L, "safe-capability", AiRiskLevelConstants.LOW),
                capability(101L, "danger-capability", AiRiskLevelConstants.HIGH)));
    }

    private AiProjectDO project(Long id, String key, String displayName, String defaultScenarioKey, Integer status) {
        AiProjectDO project = new AiProjectDO();
        project.setId(id);
        project.setKey(key);
        project.setDisplayName(displayName);
        project.setDefaultScenarioKey(defaultScenarioKey);
        project.setStatus(status);
        return project;
    }

    private AiScenarioDO scenario(Long id, String key, String name, Integer status) {
        AiScenarioDO scenario = new AiScenarioDO();
        scenario.setId(id);
        scenario.setKey(key);
        scenario.setName(name);
        scenario.setDescription(name + "说明");
        scenario.setStatus(status);
        return scenario;
    }

    private AiProjectScenarioRelDO projectScenarioRel(Long projectId, Long scenarioId) {
        AiProjectScenarioRelDO rel = new AiProjectScenarioRelDO();
        rel.setProjectId(projectId);
        rel.setScenarioId(scenarioId);
        return rel;
    }

    private AiScenarioCapabilityRelDO scenarioCapabilityRel(Long scenarioId, Long capabilityId) {
        AiScenarioCapabilityRelDO rel = new AiScenarioCapabilityRelDO();
        rel.setScenarioId(scenarioId);
        rel.setCapabilityId(capabilityId);
        return rel;
    }

    private AiCapabilityDO capability(Long id, String key, String riskLevel) {
        AiCapabilityDO capability = new AiCapabilityDO();
        capability.setId(id);
        capability.setKey(key);
        capability.setName(key);
        capability.setRiskLevel(riskLevel);
        capability.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return capability;
    }

    private AiCapabilityResourceRelDO resourceRel(Long capabilityId, Long skillId, Integer priority) {
        AiCapabilityResourceRelDO rel = new AiCapabilityResourceRelDO();
        rel.setCapabilityId(capabilityId);
        rel.setResourceType(AiCapabilityTypeConstants.SKILL);
        rel.setResourceId(skillId);
        rel.setPriority(priority);
        return rel;
    }

    private AiInstalledSkillDO skill(Long id, String key, String type) {
        AiInstalledSkillDO skill = new AiInstalledSkillDO();
        skill.setId(id);
        skill.setSkillKey(key);
        skill.setType(type);
        skill.setSnapshotId(id * 10);
        skill.setMainFilePath("SKILL.md");
        skill.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return skill;
    }

    private AiSkillFileSnapshotDO skillFile(Long snapshotId, String content) {
        AiSkillFileSnapshotDO file = new AiSkillFileSnapshotDO();
        file.setSnapshotId(snapshotId);
        file.setRelativePath("SKILL.md");
        file.setTextContent(content);
        return file;
    }
}
