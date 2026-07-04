package com.ai.gateway.module.ai.task.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityResourceRelDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityResourceRelMapper;
import com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants;
import com.ai.gateway.module.ai.common.enums.AiRiskLevelConstants;
import com.ai.gateway.module.ai.common.enums.AiSkillConstants;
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
 * 任务上下文准备服务实现，按场景读取配置并执行第一批默认风险策略。
 */
@Service
@RequiredArgsConstructor
public class TaskPreparationServiceImpl implements TaskPreparationService {
    private static final String DEFAULT_BLOCK_REASON = "high risk blocked by default policy";
    private static final String DEFAULT_INSTRUCTIONS = "请先阅读返回的 Skill 和 Workflow，再在本地代码仓库中排查。不要请求 Gateway 读取源码。";

    private final AiProjectMapper projectMapper;
    private final AiScenarioMapper scenarioMapper;
    private final AiCapabilityMapper capabilityMapper;
    private final AiCapabilityResourceRelMapper capabilityResourceRelMapper;
    private final AiInstalledSkillMapper installedSkillMapper;
    private final AiSkillFileSnapshotMapper fileSnapshotMapper;
    private final AiProjectScenarioRelMapper projectScenarioRelMapper;
    private final AiScenarioCapabilityRelMapper scenarioCapabilityRelMapper;

    /**
     * 准备任务上下文，第一批只基于显式场景或项目默认场景返回已配置能力。
     *
     * @param command 准备命令
     * @return 已准备上下文
     */
    @Override
    public PreparedTaskContext prepare(PrepareTaskCommand command) {
        AiProjectDO project = findEnabledProject(command.getProjectKey());
        AiScenarioDO scenario = findEnabledScenario(resolveScenarioKey(command, project));
        validateScenarioAvailable(project.getId(), scenario.getId());
        List<AiCapabilityDO> capabilities = loadEnabledCapabilities(scenario.getId());
        PreparedTaskContext context = baseContext(project, scenario);
        fillCapabilities(context, capabilities);
        return context;
    }

    private AiProjectDO findEnabledProject(String projectKey) {
        return projectMapper.selectByKey(projectKey)
                .filter(project -> CommonStatusEnum.isEnable(project.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目不存在或已禁用"));
    }

    private String resolveScenarioKey(PrepareTaskCommand command, AiProjectDO project) {
        if (StringUtils.hasText(command.getExplicitScenarioKey())) {
            return command.getExplicitScenarioKey();
        }
        if (StringUtils.hasText(project.getDefaultScenarioKey())) {
            return project.getDefaultScenarioKey();
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目未配置默认场景");
    }

    private AiScenarioDO findEnabledScenario(String scenarioKey) {
        return scenarioMapper.selectByKey(scenarioKey)
                .filter(scenario -> CommonStatusEnum.isEnable(scenario.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景不存在或已禁用"));
    }

    private void validateScenarioAvailable(Long projectId, Long scenarioId) {
        List<AiProjectScenarioRelDO> projectRels = projectScenarioRelMapper.selectByProjectId(projectId);
        if (projectRels.isEmpty() || containsScenario(projectRels, scenarioId)) {
            return;
        }
        if (projectScenarioRelMapper.selectByScenarioId(scenarioId).isEmpty()) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景未绑定到当前项目");
    }

    private boolean containsScenario(List<AiProjectScenarioRelDO> projectRels, Long scenarioId) {
        return projectRels.stream().anyMatch(rel -> Objects.equals(rel.getScenarioId(), scenarioId));
    }

    private List<AiCapabilityDO> loadEnabledCapabilities(Long scenarioId) {
        List<AiScenarioCapabilityRelDO> rels = scenarioCapabilityRelMapper.selectByScenarioId(scenarioId);
        if (rels.isEmpty()) {
            return List.of();
        }
        Map<Long, AiCapabilityDO> capabilityMap = capabilityMap(rels);
        return rels.stream()
                .map(rel -> capabilityMap.get(rel.getCapabilityId()))
                .filter(Objects::nonNull)
                .filter(capability -> CommonStatusEnum.isEnable(capability.getStatus()))
                .toList();
    }

    private Map<Long, AiCapabilityDO> capabilityMap(List<AiScenarioCapabilityRelDO> rels) {
        List<Long> capabilityIds = rels.stream().map(AiScenarioCapabilityRelDO::getCapabilityId).toList();
        Collection<AiCapabilityDO> capabilities = capabilityMapper.selectByIds(capabilityIds);
        Map<Long, AiCapabilityDO> map = new LinkedHashMap<>();
        capabilities.forEach(capability -> map.put(capability.getId(), capability));
        return map;
    }

    private PreparedTaskContext baseContext(AiProjectDO project, AiScenarioDO scenario) {
        PreparedTaskContext context = new PreparedTaskContext();
        context.setProject(projectInfo(project));
        context.setScenario(scenarioInfo(scenario));
        context.setSkills(new ArrayList<>());
        context.setAvailableCapabilities(new ArrayList<>());
        context.setBlockedCapabilities(new ArrayList<>());
        context.setInstructions(DEFAULT_INSTRUCTIONS);
        return context;
    }

    private void fillCapabilities(PreparedTaskContext context, List<AiCapabilityDO> capabilities) {
        for (AiCapabilityDO capability : capabilities) {
            if (AiRiskLevelConstants.ALLOWED_LEVELS.contains(capability.getRiskLevel())) {
                context.getAvailableCapabilities().add(capabilityInfo(capability));
                fillSkillContext(context, capability);
                continue;
            }
            context.getBlockedCapabilities().add(blockedCapabilityInfo(capability));
        }
    }

    private void fillSkillContext(PreparedTaskContext context, AiCapabilityDO capability) {
        for (AiInstalledSkillDO skill : loadEnabledSkills(capability.getId())) {
            if (AiSkillConstants.WORKFLOW.equals(skill.getType()) && context.getWorkflow() == null) {
                context.setWorkflow(workflowInfo(skill));
                continue;
            }
            context.getSkills().add(skillInfo(skill));
        }
    }

    private List<AiInstalledSkillDO> loadEnabledSkills(Long capabilityId) {
        List<AiCapabilityResourceRelDO> rels = capabilityResourceRelMapper
                .selectByCapabilityIdAndType(capabilityId, AiCapabilityTypeConstants.SKILL);
        if (rels.isEmpty()) {
            return List.of();
        }
        Map<Long, AiInstalledSkillDO> skillMap = skillMap(rels);
        return rels.stream()
                .map(rel -> skillMap.get(rel.getResourceId()))
                .filter(Objects::nonNull)
                .filter(skill -> CommonStatusEnum.isEnable(skill.getStatus()))
                .toList();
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

    private PreparedTaskContext.ProjectInfo projectInfo(AiProjectDO project) {
        PreparedTaskContext.ProjectInfo info = new PreparedTaskContext.ProjectInfo();
        info.setKey(project.getKey());
        info.setDisplayName(project.getDisplayName());
        return info;
    }

    private PreparedTaskContext.ScenarioInfo scenarioInfo(AiScenarioDO scenario) {
        PreparedTaskContext.ScenarioInfo info = new PreparedTaskContext.ScenarioInfo();
        info.setKey(scenario.getKey());
        info.setName(scenario.getName());
        return info;
    }

    private PreparedTaskContext.CapabilityInfo capabilityInfo(AiCapabilityDO capability) {
        PreparedTaskContext.CapabilityInfo info = new PreparedTaskContext.CapabilityInfo();
        info.setKey(capability.getKey());
        info.setName(capability.getName());
        info.setType("CAPABILITY");
        info.setRiskLevel(capability.getRiskLevel());
        return info;
    }

    private PreparedTaskContext.BlockedCapabilityInfo blockedCapabilityInfo(AiCapabilityDO capability) {
        PreparedTaskContext.BlockedCapabilityInfo info = new PreparedTaskContext.BlockedCapabilityInfo();
        info.setKey(capability.getKey());
        info.setName(capability.getName());
        info.setRiskLevel(capability.getRiskLevel());
        info.setReason(DEFAULT_BLOCK_REASON);
        return info;
    }

    private PreparedTaskContext.SkillInfo skillInfo(AiInstalledSkillDO skill) {
        PreparedTaskContext.SkillInfo info = new PreparedTaskContext.SkillInfo();
        info.setKey(skill.getSkillKey());
        info.setVersion("");
        info.setContent(mainFileContent(skill));
        return info;
    }

    private PreparedTaskContext.WorkflowInfo workflowInfo(AiInstalledSkillDO skill) {
        PreparedTaskContext.WorkflowInfo info = new PreparedTaskContext.WorkflowInfo();
        info.setKey(skill.getSkillKey());
        info.setContent(mainFileContent(skill));
        return info;
    }
}
