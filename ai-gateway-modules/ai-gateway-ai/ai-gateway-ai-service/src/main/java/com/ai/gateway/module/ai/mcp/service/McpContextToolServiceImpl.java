package com.ai.gateway.module.ai.mcp.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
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
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.CapabilityContext;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.CapabilityDecision;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.GetCapabilityContextResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ListProjectsResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ListScenariosResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ProjectItem;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.RecommendCapabilitiesResponse;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ScenarioItem;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.SkillContext;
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
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * MCP 只读上下文工具编排服务实现。
 *
 * <p>该实现复用现有配置表和任务上下文准备服务，只做读取和规则过滤，
 * 不执行任何外部工具调用，也不修改 Gateway 配置。</p>
 */
@Service
@RequiredArgsConstructor
public class McpContextToolServiceImpl implements McpContextToolService {

    private static final String BINDING_MODE_PROJECT_BOUND = "PROJECT_BOUND";
    private static final String BINDING_MODE_GLOBAL_FALLBACK = "GLOBAL_FALLBACK";
    private static final String AVAILABLE_REASON = "场景显式绑定且风险等级允许";
    private static final String BLOCKED_REASON = "high or critical risk blocked by default policy";
    private static final String ALLOWED_RISK_EXPLANATION = "风险等级允许读取上下文";

    private final AiProjectMapper projectMapper;
    private final AiScenarioMapper scenarioMapper;
    private final AiProjectScenarioRelMapper projectScenarioRelMapper;
    private final AiScenarioCapabilityRelMapper scenarioCapabilityRelMapper;
    private final AiCapabilityMapper capabilityMapper;
    private final AiCapabilityResourceRelMapper capabilityResourceRelMapper;
    private final AiInstalledSkillMapper installedSkillMapper;
    private final AiSkillFileSnapshotMapper fileSnapshotMapper;
    private final TaskPreparationService taskPreparationService;

    /**
     * 列出启用项目。
     *
     * @param request 列表请求
     * @return 项目列表
     */
    @Override
    public ListProjectsResponse listProjects(ListProjectsRequest request) {
        McpAccessContext context = McpAccessContextHolder.get();
        if (context != null) {
            ListProjectsResponse response = new ListProjectsResponse();
            response.setProjects(List.of(projectItem(findEnabledProject(context.projectKey()))));
            return response;
        }
        List<AiProjectDO> projects = projectMapper.selectList(new LambdaQueryWrapper<AiProjectDO>()
                .eq(AiProjectDO::getStatus, CommonStatusEnum.ENABLE.getStatus())
                .orderByDesc(AiProjectDO::getId));
        ListProjectsResponse response = new ListProjectsResponse();
        response.setProjects(projects.stream().map(this::projectItem).toList());
        return response;
    }

    /**
     * 列出项目可用场景。
     *
     * @param request 场景列表请求
     * @return 场景列表
     */
    @Override
    public ListScenariosResponse listScenarios(ListScenariosRequest request) {
        AiProjectDO project = findAccessProject(request.getProjectKey());
        McpAccessContext context = McpAccessContextHolder.get();
        if (context != null && StringUtils.hasText(context.scenarioKey())) {
            AiScenarioDO scenario = findEnabledScenario(context.scenarioKey());
            ListScenariosResponse response = new ListScenariosResponse();
            response.setProjectKey(project.getKey());
            response.setBindingMode(BINDING_MODE_PROJECT_BOUND);
            response.setScenarios(List.of(scenarioItem(scenario)));
            return response;
        }
        List<AiProjectScenarioRelDO> rels = projectScenarioRelMapper.selectByProjectId(project.getId());
        ListScenariosResponse response = new ListScenariosResponse();
        response.setProjectKey(project.getKey());
        if (rels.isEmpty()) {
            response.setBindingMode(BINDING_MODE_GLOBAL_FALLBACK);
            response.setScenarios(loadAllEnabledScenarios().stream().map(this::scenarioItem).toList());
            return response;
        }
        response.setBindingMode(BINDING_MODE_PROJECT_BOUND);
        response.setScenarios(loadBoundScenarios(rels).stream().map(this::scenarioItem).toList());
        return response;
    }

    /**
     * 准备完整任务上下文。
     *
     * @param request 任务上下文请求
     * @return 已准备任务上下文
     */
    @Override
    public PreparedTaskContext prepareTaskContext(PrepareTaskContextRequest request) {
        if (McpAccessContextHolder.get() == null) {
            PrepareTaskCommand command = new PrepareTaskCommand();
            command.setProjectKey(request.getProjectKey());
            command.setTask(request.getTask());
            command.setClientType(request.getClientType());
            command.setExplicitScenarioKey(request.getExplicitScenarioKey());
            return taskPreparationService.prepare(command);
        }
        AiProjectDO project = findAccessProject(request.getProjectKey());
        AiScenarioDO scenario = resolveAccessScenario(project, request.getExplicitScenarioKey());
        PrepareTaskCommand command = new PrepareTaskCommand();
        command.setProjectKey(project.getKey());
        command.setTask(request.getTask());
        command.setClientType(request.getClientType());
        command.setExplicitScenarioKey(scenario.getKey());
        return taskPreparationService.prepare(command);
    }

    /**
     * 推荐场景绑定能力。
     *
     * @param request 推荐请求
     * @return 能力推荐结果
     */
    @Override
    public RecommendCapabilitiesResponse recommendCapabilities(RecommendCapabilitiesRequest request) {
        AiProjectDO project = findAccessProject(request.getProjectKey());
        AiScenarioDO scenario = resolveAccessScenario(project, request.getExplicitScenarioKey());
        List<AiCapabilityDO> capabilities = loadCapabilities(scenario.getId());
        RecommendCapabilitiesResponse response = new RecommendCapabilitiesResponse();
        response.setProjectKey(project.getKey());
        response.setScenarioKey(scenario.getKey());
        response.setAvailableCapabilities(new ArrayList<>());
        response.setBlockedCapabilities(new ArrayList<>());
        fillCapabilityDecisions(response, capabilities);
        return response;
    }

    /**
     * 获取能力绑定的上下文内容。
     *
     * @param request 能力上下文请求
     * @return 能力上下文
     */
    @Override
    public GetCapabilityContextResponse getCapabilityContext(GetCapabilityContextRequest request) {
        AiCapabilityDO capability = findEnabledCapability(request.getCapabilityKey());
        validateCapabilityAllowedByAccessContext(capability);
        GetCapabilityContextResponse response = new GetCapabilityContextResponse();
        response.setCapability(capabilityContext(capability));
        response.setSkills(new ArrayList<>());
        if (!isAllowed(capability)) {
            return response;
        }
        fillSkillContexts(response, capability.getId());
        return response;
    }

    private AiProjectDO findEnabledProject(String projectKey) {
        return projectMapper.selectByKey(projectKey)
                .filter(project -> CommonStatusEnum.isEnable(project.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目不存在或已禁用"));
    }

    private AiProjectDO findAccessProject(String requestedProjectKey) {
        McpAccessContext context = McpAccessContextHolder.get();
        if (context == null) {
            return findEnabledProject(requestedProjectKey);
        }
        if (StringUtils.hasText(requestedProjectKey) && !context.projectKey().equals(requestedProjectKey)) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN, "MCP Token 无权访问该项目");
        }
        return findEnabledProject(context.projectKey());
    }

    private AiScenarioDO resolveScenario(AiProjectDO project, String explicitScenarioKey) {
        String scenarioKey = explicitScenarioKey;
        if (!StringUtils.hasText(scenarioKey)) {
            scenarioKey = project.getDefaultScenarioKey();
        }
        if (!StringUtils.hasText(scenarioKey)) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目未配置默认场景");
        }
        return findEnabledScenario(scenarioKey);
    }

    private AiScenarioDO resolveAccessScenario(AiProjectDO project, String explicitScenarioKey) {
        McpAccessContext context = McpAccessContextHolder.get();
        if (context == null) {
            return resolveScenario(project, explicitScenarioKey);
        }
        if (StringUtils.hasText(context.scenarioKey())) {
            if (StringUtils.hasText(explicitScenarioKey) && !context.scenarioKey().equals(explicitScenarioKey)) {
                throw exception(GlobalErrorCodeConstants.FORBIDDEN, "MCP Token 无权访问该场景");
            }
            return findEnabledScenario(context.scenarioKey());
        }
        if (StringUtils.hasText(explicitScenarioKey)) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN, "MCP Token 未绑定场景时只能使用项目默认场景");
        }
        return resolveScenario(project, null);
    }

    private AiScenarioDO findEnabledScenario(String scenarioKey) {
        return scenarioMapper.selectByKey(scenarioKey)
                .filter(scenario -> CommonStatusEnum.isEnable(scenario.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景不存在或已禁用"));
    }

    private AiCapabilityDO findEnabledCapability(String capabilityKey) {
        return capabilityMapper.selectByKey(capabilityKey)
                .filter(capability -> CommonStatusEnum.isEnable(capability.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "能力不存在或已禁用"));
    }

    private void validateCapabilityAllowedByAccessContext(AiCapabilityDO capability) {
        McpAccessContext context = McpAccessContextHolder.get();
        if (context == null) {
            return;
        }
        AiProjectDO project = findAccessProject(context.projectKey());
        AiScenarioDO scenario = resolveAccessScenario(project, null);
        boolean bound = loadCapabilities(scenario.getId()).stream()
                .anyMatch(boundCapability -> boundCapability.getKey().equals(capability.getKey()));
        if (!bound) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN, "能力未绑定到当前 MCP Token 场景");
        }
    }

    private List<AiScenarioDO> loadAllEnabledScenarios() {
        return scenarioMapper.selectList(new LambdaQueryWrapper<AiScenarioDO>()
                .eq(AiScenarioDO::getStatus, CommonStatusEnum.ENABLE.getStatus())
                .orderByAsc(AiScenarioDO::getPriority)
                .orderByDesc(AiScenarioDO::getId));
    }

    private List<AiScenarioDO> loadBoundScenarios(List<AiProjectScenarioRelDO> rels) {
        List<Long> scenarioIds = rels.stream().map(AiProjectScenarioRelDO::getScenarioId).toList();
        Collection<AiScenarioDO> scenarios = scenarioMapper.selectByIds(scenarioIds);
        Map<Long, AiScenarioDO> scenarioMap = new LinkedHashMap<>();
        scenarios.forEach(scenario -> scenarioMap.put(scenario.getId(), scenario));
        return rels.stream()
                .map(rel -> scenarioMap.get(rel.getScenarioId()))
                .filter(Objects::nonNull)
                .filter(scenario -> CommonStatusEnum.isEnable(scenario.getStatus()))
                .toList();
    }

    private List<AiCapabilityDO> loadCapabilities(Long scenarioId) {
        List<AiScenarioCapabilityRelDO> rels = scenarioCapabilityRelMapper.selectByScenarioId(scenarioId);
        if (rels.isEmpty()) {
            return List.of();
        }
        List<Long> capabilityIds = rels.stream().map(AiScenarioCapabilityRelDO::getCapabilityId).toList();
        Collection<AiCapabilityDO> capabilities = capabilityMapper.selectByIds(capabilityIds);
        Map<Long, AiCapabilityDO> capabilityMap = new LinkedHashMap<>();
        capabilities.forEach(capability -> capabilityMap.put(capability.getId(), capability));
        return rels.stream()
                .map(rel -> capabilityMap.get(rel.getCapabilityId()))
                .filter(Objects::nonNull)
                .filter(capability -> CommonStatusEnum.isEnable(capability.getStatus()))
                .toList();
    }

    private void fillCapabilityDecisions(RecommendCapabilitiesResponse response, List<AiCapabilityDO> capabilities) {
        for (AiCapabilityDO capability : capabilities) {
            if (isAllowed(capability)) {
                response.getAvailableCapabilities().add(capabilityDecision(capability, AVAILABLE_REASON));
                continue;
            }
            response.getBlockedCapabilities().add(capabilityDecision(capability, BLOCKED_REASON));
        }
    }

    private void fillSkillContexts(GetCapabilityContextResponse response, Long capabilityId) {
        List<AiCapabilityResourceRelDO> rels = capabilityResourceRelMapper
                .selectByCapabilityIdAndType(capabilityId, AiCapabilityTypeConstants.SKILL);
        if (rels.isEmpty()) {
            return;
        }
        Map<Long, AiInstalledSkillDO> skillMap = skillMap(rels);
        for (AiCapabilityResourceRelDO rel : rels) {
            AiInstalledSkillDO skill = skillMap.get(rel.getResourceId());
            if (skill == null || !CommonStatusEnum.isEnable(skill.getStatus())) {
                continue;
            }
            SkillContext context = skillContext(skill);
            if (AiSkillConstants.WORKFLOW.equals(skill.getType()) && response.getWorkflow() == null) {
                response.setWorkflow(context);
                continue;
            }
            response.getSkills().add(context);
        }
    }

    private Map<Long, AiInstalledSkillDO> skillMap(List<AiCapabilityResourceRelDO> rels) {
        List<Long> skillIds = rels.stream().map(AiCapabilityResourceRelDO::getResourceId).toList();
        Collection<AiInstalledSkillDO> skills = installedSkillMapper.selectByIds(skillIds);
        Map<Long, AiInstalledSkillDO> map = new LinkedHashMap<>();
        skills.forEach(skill -> map.put(skill.getId(), skill));
        return map;
    }

    private String mainFileContent(AiInstalledSkillDO skill) {
        return fileSnapshotMapper.selectListBySnapshotId(skill.getSnapshotId()).stream()
                .filter(file -> skill.getMainFilePath().equals(file.getRelativePath()))
                .map(AiSkillFileSnapshotDO::getTextContent)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("");
    }

    private boolean isAllowed(AiCapabilityDO capability) {
        return AiRiskLevelConstants.ALLOWED_LEVELS.contains(capability.getRiskLevel());
    }

    private ProjectItem projectItem(AiProjectDO project) {
        ProjectItem item = new ProjectItem();
        item.setKey(project.getKey());
        item.setDisplayName(project.getDisplayName());
        item.setDefaultScenarioKey(project.getDefaultScenarioKey());
        return item;
    }

    private ScenarioItem scenarioItem(AiScenarioDO scenario) {
        ScenarioItem item = new ScenarioItem();
        item.setKey(scenario.getKey());
        item.setName(scenario.getName());
        item.setDescription(scenario.getDescription());
        return item;
    }

    private CapabilityDecision capabilityDecision(AiCapabilityDO capability, String reason) {
        CapabilityDecision decision = new CapabilityDecision();
        decision.setKey(capability.getKey());
        decision.setName(capability.getName());
        decision.setRiskLevel(capability.getRiskLevel());
        decision.setReason(reason);
        return decision;
    }

    private CapabilityContext capabilityContext(AiCapabilityDO capability) {
        CapabilityContext context = new CapabilityContext();
        context.setKey(capability.getKey());
        context.setName(capability.getName());
        context.setRiskLevel(capability.getRiskLevel());
        context.setRiskExplanation(isAllowed(capability) ? ALLOWED_RISK_EXPLANATION : BLOCKED_REASON);
        return context;
    }

    private SkillContext skillContext(AiInstalledSkillDO skill) {
        SkillContext context = new SkillContext();
        context.setKey(skill.getSkillKey());
        context.setVersion("");
        context.setContent(mainFileContent(skill));
        return context;
    }
}
