package com.ai.gateway.module.ai.task.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants;
import com.ai.gateway.module.ai.common.enums.AiRiskLevelConstants;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiScenarioCapabilityRelDO;
import com.ai.gateway.module.ai.relation.dal.mapper.AiProjectScenarioRelMapper;
import com.ai.gateway.module.ai.relation.dal.mapper.AiScenarioCapabilityRelMapper;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import com.ai.gateway.module.ai.skill.dal.dataobject.AiSkillDO;
import com.ai.gateway.module.ai.skill.dal.mapper.AiSkillMapper;
import com.ai.gateway.module.ai.task.dto.PrepareTaskCommand;
import com.ai.gateway.module.ai.task.dto.PreparedTaskContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * 任务上下文准备服务测试，验证运行态只返回启用且低风险的能力上下文。
 */
@ExtendWith(MockitoExtension.class)
class TaskPreparationServiceImplTest {
    /**
     * 项目 Mapper，用于按 projectKey 定位任务所属项目。
     */
    @Mock
    private AiProjectMapper projectMapper;

    /**
     * 场景 Mapper，用于解析显式场景或项目默认场景。
     */
    @Mock
    private AiScenarioMapper scenarioMapper;

    /**
     * 能力 Mapper，用于读取场景绑定能力。
     */
    @Mock
    private AiCapabilityMapper capabilityMapper;

    /**
     * Skill Mapper，用于读取 Skill 和 Workflow 内容。
     */
    @Mock
    private AiSkillMapper skillMapper;

    /**
     * 项目场景关系 Mapper，用于后续项目可用场景校验。
     */
    @Mock
    private AiProjectScenarioRelMapper projectScenarioRelMapper;

    /**
     * 场景能力关系 Mapper，用于按优先级加载能力。
     */
    @Mock
    private AiScenarioCapabilityRelMapper scenarioCapabilityRelMapper;

    /**
     * 被测任务上下文准备服务。
     */
    @InjectMocks
    private TaskPreparationServiceImpl taskPreparationService;

    /**
     * 请求传入显式场景时应覆盖项目默认场景，支持客户端主动选择更精确的任务场景。
     */
    @Test
    void prepare_shouldUseExplicitScenarioKeyBeforeProjectDefaultScenarioKey() {
        mockProject("default-review");
        when(scenarioMapper.selectByKey("explicit-debug")).thenReturn(Optional.of(scenario(20L, "explicit-debug")));
        when(projectScenarioRelMapper.selectByProjectId(1L)).thenReturn(List.of());
        when(scenarioCapabilityRelMapper.selectByScenarioId(20L)).thenReturn(List.of());

        PreparedTaskContext context = taskPreparationService.prepare(command("explicit-debug"));

        assertEquals("explicit-debug", context.getScenario().getKey());
    }

    /**
     * 未传显式场景时使用项目默认场景，保证最小请求也能拿到稳定上下文。
     */
    @Test
    void prepare_shouldUseProjectDefaultScenarioKeyWhenExplicitScenarioKeyMissing() {
        mockProject("default-review");
        when(scenarioMapper.selectByKey("default-review")).thenReturn(Optional.of(scenario(21L, "default-review")));
        when(projectScenarioRelMapper.selectByProjectId(1L)).thenReturn(List.of());
        when(scenarioCapabilityRelMapper.selectByScenarioId(21L)).thenReturn(List.of());

        PreparedTaskContext context = taskPreparationService.prepare(command(null));

        assertEquals("default-review", context.getScenario().getKey());
    }

    /**
     * 高风险和极高风险能力默认阻断，第一批不允许运行态返回可执行高危能力。
     */
    @Test
    void prepare_shouldBlockHighAndCriticalCapabilities() {
        mockScenarioWithCapabilities(rel(101L), rel(102L), rel(103L));
        when(capabilityMapper.selectByIds(List.of(101L, 102L, 103L))).thenReturn(List.of(
                capability(101L, "low-skill", AiCapabilityTypeConstants.HTTP_TOOL, AiRiskLevelConstants.LOW, null),
                capability(102L, "high-tool", AiCapabilityTypeConstants.HTTP_TOOL, AiRiskLevelConstants.HIGH, null),
                capability(103L, "critical-tool", AiCapabilityTypeConstants.HTTP_TOOL, AiRiskLevelConstants.CRITICAL, null)));

        PreparedTaskContext context = taskPreparationService.prepare(command("default-review"));

        assertEquals(1, context.getAvailableCapabilities().size());
        assertEquals(2, context.getBlockedCapabilities().size());
        assertEquals("high risk blocked by default policy", context.getBlockedCapabilities().get(0).getReason());
    }

    /**
     * SKILL 类型能力应返回启用 Skill 的正文，客户端据此加载任务说明而不是让 Gateway 读取源码。
     */
    @Test
    void prepare_shouldReturnSkillContentForSkillCapability() {
        mockScenarioWithCapabilities(rel(101L));
        when(capabilityMapper.selectByIds(List.of(101L))).thenReturn(List.of(
                capability(101L, "review-skill-cap", AiCapabilityTypeConstants.SKILL, AiRiskLevelConstants.LOW, 201L)));
        when(skillMapper.selectById(201L)).thenReturn(skill(201L, "review-skill", "请按规范 Review"));

        PreparedTaskContext context = taskPreparationService.prepare(command("default-review"));

        assertEquals("review-skill", context.getSkills().get(0).getKey());
        assertEquals("请按规范 Review", context.getSkills().get(0).getContent());
    }

    /**
     * WORKFLOW_SKILL 类型能力应返回 Workflow 内容，且第一批只保留一个默认 Workflow。
     */
    @Test
    void prepare_shouldReturnWorkflowContentForWorkflowSkillCapability() {
        mockScenarioWithCapabilities(rel(101L));
        when(capabilityMapper.selectByIds(List.of(101L))).thenReturn(List.of(
                capability(101L, "review-flow-cap", AiCapabilityTypeConstants.WORKFLOW_SKILL, AiRiskLevelConstants.LOW, 202L)));
        when(skillMapper.selectById(202L)).thenReturn(skill(202L, "review-flow", "1. 读取 diff\n2. 输出问题"));

        PreparedTaskContext context = taskPreparationService.prepare(command("default-review"));

        assertEquals("review-flow", context.getWorkflow().getKey());
        assertEquals("1. 读取 diff\n2. 输出问题", context.getWorkflow().getContent());
    }

    /**
     * 缺失项目时直接报错，避免返回脱离项目上下文的默认能力。
     */
    @Test
    void prepare_shouldRejectMissingProject() {
        when(projectMapper.selectByKey("order-service")).thenReturn(Optional.empty());

        assertThrows(ServiceException.class, () -> taskPreparationService.prepare(command("default-review")));
    }

    /**
     * 缺失场景时直接报错，避免客户端拿到不完整或错误的能力配置。
     */
    @Test
    void prepare_shouldRejectMissingScenario() {
        mockProject("default-review");
        when(scenarioMapper.selectByKey("default-review")).thenReturn(Optional.empty());

        assertThrows(ServiceException.class, () -> taskPreparationService.prepare(command(null)));
    }

    private void mockScenarioWithCapabilities(AiScenarioCapabilityRelDO... rels) {
        mockProject("default-review");
        when(scenarioMapper.selectByKey("default-review")).thenReturn(Optional.of(scenario(21L, "default-review")));
        when(projectScenarioRelMapper.selectByProjectId(1L)).thenReturn(List.of());
        when(scenarioCapabilityRelMapper.selectByScenarioId(21L)).thenReturn(List.of(rels));
    }

    private void mockProject(String defaultScenarioKey) {
        when(projectMapper.selectByKey("order-service")).thenReturn(Optional.of(project(defaultScenarioKey)));
    }

    private PrepareTaskCommand command(String explicitScenarioKey) {
        PrepareTaskCommand command = new PrepareTaskCommand();
        command.setProjectKey("order-service");
        command.setTask("排查订单接口慢");
        command.setClientType("codex");
        command.setExplicitScenarioKey(explicitScenarioKey);
        return command;
    }

    private AiProjectDO project(String defaultScenarioKey) {
        AiProjectDO project = new AiProjectDO();
        project.setId(1L);
        project.setKey("order-service");
        project.setDisplayName("订单服务");
        project.setDefaultScenarioKey(defaultScenarioKey);
        project.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return project;
    }

    private AiScenarioDO scenario(Long id, String key) {
        AiScenarioDO scenario = new AiScenarioDO();
        scenario.setId(id);
        scenario.setKey(key);
        scenario.setName(key);
        scenario.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return scenario;
    }

    private AiScenarioCapabilityRelDO rel(Long capabilityId) {
        AiScenarioCapabilityRelDO rel = new AiScenarioCapabilityRelDO();
        rel.setScenarioId(21L);
        rel.setCapabilityId(capabilityId);
        return rel;
    }

    private AiCapabilityDO capability(Long id, String key, String type, String riskLevel, Long refId) {
        AiCapabilityDO capability = new AiCapabilityDO();
        capability.setId(id);
        capability.setKey(key);
        capability.setName(key);
        capability.setType(type);
        capability.setRiskLevel(riskLevel);
        capability.setRefId(refId);
        capability.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return capability;
    }

    private AiSkillDO skill(Long id, String key, String content) {
        AiSkillDO skill = new AiSkillDO();
        skill.setId(id);
        skill.setKey(key);
        skill.setVersion("1.0.0");
        skill.setContent(content);
        skill.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return skill;
    }
}
