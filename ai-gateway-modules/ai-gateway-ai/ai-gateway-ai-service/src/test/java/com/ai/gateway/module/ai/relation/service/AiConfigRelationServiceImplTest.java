package com.ai.gateway.module.ai.relation.service;

import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityBindReqVO;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiProjectScenarioRelDO;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiScenarioCapabilityRelDO;
import com.ai.gateway.module.ai.relation.dal.mapper.AiProjectScenarioRelMapper;
import com.ai.gateway.module.ai.relation.dal.mapper.AiScenarioCapabilityRelMapper;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 配置关系服务测试，验证项目场景和场景能力绑定具备幂等语义。
 */
@ExtendWith(MockitoExtension.class)
class AiConfigRelationServiceImplTest {
    /**
     * 项目 Mapper，用于校验绑定来源存在。
     */
    @Mock
    private AiProjectMapper projectMapper;

    /**
     * 场景 Mapper，用于校验绑定目标存在。
     */
    @Mock
    private AiScenarioMapper scenarioMapper;

    /**
     * 能力 Mapper，用于校验场景能力绑定目标存在。
     */
    @Mock
    private AiCapabilityMapper capabilityMapper;

    /**
     * 项目场景关系 Mapper。
     */
    @Mock
    private AiProjectScenarioRelMapper projectScenarioRelMapper;

    /**
     * 场景能力关系 Mapper。
     */
    @Mock
    private AiScenarioCapabilityRelMapper scenarioCapabilityRelMapper;

    /**
     * 被测配置关系服务。
     */
    @InjectMocks
    private AiConfigRelationServiceImpl relationService;

    /**
     * 重复绑定同一项目和场景时只插入一次，避免唯一约束冲突影响后台操作体验。
     */
    @Test
    @SuppressWarnings("unchecked")
    void bindProjectScenario_shouldInsertOnlyWhenMissing() {
        AdminAiProjectScenarioBindReqVO req = projectScenarioBindReq();
        when(projectMapper.selectById(1L)).thenReturn(project());
        when(scenarioMapper.selectById(2L)).thenReturn(scenario());
        when(projectScenarioRelMapper.selectByUnique(1L, 2L))
                .thenReturn(Optional.empty(), Optional.of(new AiProjectScenarioRelDO()));

        relationService.bindProjectScenario(req);
        relationService.bindProjectScenario(req);

        verify(projectScenarioRelMapper, times(1)).insert(any(AiProjectScenarioRelDO.class));
    }

    /**
     * 解绑不存在的项目场景关系应直接成功，支持后台重复提交和页面状态重放。
     */
    @Test
    void unbindProjectScenario_shouldReturnSuccessWhenMissing() {
        when(projectScenarioRelMapper.selectByUnique(1L, 2L)).thenReturn(Optional.empty());

        relationService.unbindProjectScenario(1L, 2L);

        verify(projectScenarioRelMapper, never()).deleteByUnique(1L, 2L);
    }

    /**
     * 重复绑定同一场景和能力时只插入一次，保障场景能力列表不会重复推荐。
     */
    @Test
    @SuppressWarnings("unchecked")
    void bindScenarioCapability_shouldInsertOnlyWhenMissing() {
        AdminAiScenarioCapabilityBindReqVO req = scenarioCapabilityBindReq();
        when(scenarioMapper.selectById(2L)).thenReturn(scenario());
        when(capabilityMapper.selectById(3L)).thenReturn(capability());
        when(scenarioCapabilityRelMapper.selectByUnique(2L, 3L))
                .thenReturn(Optional.empty(), Optional.of(new AiScenarioCapabilityRelDO()));

        relationService.bindScenarioCapability(req);
        relationService.bindScenarioCapability(req);

        verify(scenarioCapabilityRelMapper, times(1)).insert(any(AiScenarioCapabilityRelDO.class));
    }

    /**
     * 场景能力首次绑定时保留优先级，运行态按该字段稳定排序能力。
     */
    @Test
    void bindScenarioCapability_shouldPreservePriorityOnFirstInsert() {
        AdminAiScenarioCapabilityBindReqVO req = scenarioCapabilityBindReq();
        when(scenarioMapper.selectById(2L)).thenReturn(scenario());
        when(capabilityMapper.selectById(3L)).thenReturn(capability());
        when(scenarioCapabilityRelMapper.selectByUnique(2L, 3L)).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            AiScenarioCapabilityRelDO rel = invocation.getArgument(0, AiScenarioCapabilityRelDO.class);
            assertEquals(9, rel.getPriority());
            return 1;
        }).when(scenarioCapabilityRelMapper).insert(any(AiScenarioCapabilityRelDO.class));

        relationService.bindScenarioCapability(req);

        verify(scenarioCapabilityRelMapper).insert(any(AiScenarioCapabilityRelDO.class));
    }

    private AdminAiProjectScenarioBindReqVO projectScenarioBindReq() {
        AdminAiProjectScenarioBindReqVO req = new AdminAiProjectScenarioBindReqVO();
        req.setProjectId(1L);
        req.setScenarioId(2L);
        return req;
    }

    private AdminAiScenarioCapabilityBindReqVO scenarioCapabilityBindReq() {
        AdminAiScenarioCapabilityBindReqVO req = new AdminAiScenarioCapabilityBindReqVO();
        req.setScenarioId(2L);
        req.setCapabilityId(3L);
        req.setPriority(9);
        return req;
    }

    private AiProjectDO project() {
        AiProjectDO project = new AiProjectDO();
        project.setId(1L);
        return project;
    }

    private AiScenarioDO scenario() {
        AiScenarioDO scenario = new AiScenarioDO();
        scenario.setId(2L);
        return scenario;
    }

    private AiCapabilityDO capability() {
        AiCapabilityDO capability = new AiCapabilityDO();
        capability.setId(3L);
        return capability;
    }
}
