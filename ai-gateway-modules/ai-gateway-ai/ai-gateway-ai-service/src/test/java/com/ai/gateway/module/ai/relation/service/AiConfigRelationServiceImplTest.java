package com.ai.gateway.module.ai.relation.service;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioRelRespVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioSyncReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityRelRespVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilitySyncReqVO;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 配置关系服务测试，验证项目场景和场景能力关系支持列表查询、差异保存和幂等语义。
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
     * 项目场景关系列表应返回所有已绑定场景 ID，不因场景状态变化隐藏关系。
     */
    @Test
    void listProjectScenarioRels_shouldReturnBoundScenarioIds() {
        AiProjectScenarioRelDO first = new AiProjectScenarioRelDO();
        first.setScenarioId(2L);
        AiProjectScenarioRelDO second = new AiProjectScenarioRelDO();
        second.setScenarioId(3L);
        when(projectMapper.selectById(1L)).thenReturn(project());
        when(projectScenarioRelMapper.selectByProjectId(1L)).thenReturn(List.of(first, second));

        List<AdminAiProjectScenarioRelRespVO> result = relationService.listProjectScenarioRels(1L);

        assertEquals(List.of(2L, 3L), result.stream().map(AdminAiProjectScenarioRelRespVO::getScenarioId).toList());
    }

    /**
     * 项目场景差异保存应在同一次调用中新增和移除关系，并保持既有幂等语义。
     */
    @Test
    void syncProjectScenarios_shouldApplyAddAndRemoveDiffs() {
        AdminAiProjectScenarioSyncReqVO req = new AdminAiProjectScenarioSyncReqVO();
        req.setProjectId(1L);
        req.setAddScenarioIds(List.of(2L));
        req.setRemoveScenarioIds(List.of(3L));
        when(projectMapper.selectById(1L)).thenReturn(project());
        when(scenarioMapper.selectById(2L)).thenReturn(scenario());
        when(projectScenarioRelMapper.selectByUnique(1L, 2L)).thenReturn(Optional.empty());
        when(projectScenarioRelMapper.selectByUnique(1L, 3L)).thenReturn(Optional.of(new AiProjectScenarioRelDO()));

        relationService.syncProjectScenarios(req);

        verify(projectScenarioRelMapper).insert(any(AiProjectScenarioRelDO.class));
        verify(projectScenarioRelMapper).deleteByUnique(1L, 3L);
    }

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
     * 场景能力关系列表应返回能力 ID 和 priority，供抽屉恢复已选状态和排序输入。
     */
    @Test
    void listScenarioCapabilityRels_shouldReturnCapabilityIdsAndPriorities() {
        AiScenarioCapabilityRelDO first = new AiScenarioCapabilityRelDO();
        first.setCapabilityId(3L);
        first.setPriority(9);
        AiScenarioCapabilityRelDO second = new AiScenarioCapabilityRelDO();
        second.setCapabilityId(4L);
        second.setPriority(0);
        when(scenarioMapper.selectById(2L)).thenReturn(scenario());
        when(scenarioCapabilityRelMapper.selectByScenarioId(2L)).thenReturn(List.of(first, second));

        List<AdminAiScenarioCapabilityRelRespVO> result = relationService.listScenarioCapabilityRels(2L);

        assertEquals(List.of(3L, 4L), result.stream().map(AdminAiScenarioCapabilityRelRespVO::getCapabilityId).toList());
        assertEquals(List.of(9, 0), result.stream().map(AdminAiScenarioCapabilityRelRespVO::getPriority).toList());
    }

    /**
     * 场景能力差异保存应支持新增、移除和 priority 更新，保证抽屉一次保存完整生效。
     */
    @Test
    void syncScenarioCapabilities_shouldApplyAddRemoveAndPriorityDiffs() {
        AdminAiScenarioCapabilitySyncReqVO req = new AdminAiScenarioCapabilitySyncReqVO();
        req.setScenarioId(2L);
        req.setAddCapabilities(List.of(capabilityPriorityItem(3L, 8)));
        req.setRemoveCapabilityIds(List.of(4L));
        req.setUpdatePriorities(List.of(capabilityPriorityItem(5L, 1)));
        when(scenarioMapper.selectById(2L)).thenReturn(scenario());
        when(capabilityMapper.selectById(3L)).thenReturn(capability());
        when(scenarioCapabilityRelMapper.selectByUnique(2L, 3L)).thenReturn(Optional.empty());
        when(scenarioCapabilityRelMapper.selectByUnique(2L, 4L)).thenReturn(Optional.of(new AiScenarioCapabilityRelDO()));
        when(scenarioCapabilityRelMapper.selectByUnique(2L, 5L)).thenReturn(Optional.of(new AiScenarioCapabilityRelDO()));
        when(scenarioCapabilityRelMapper.updatePriorityByUnique(2L, 5L, 1)).thenReturn(1);

        relationService.syncScenarioCapabilities(req);

        verify(scenarioCapabilityRelMapper).insert(any(AiScenarioCapabilityRelDO.class));
        verify(scenarioCapabilityRelMapper).deleteByUnique(2L, 4L);
        verify(scenarioCapabilityRelMapper).updatePriorityByUnique(2L, 5L, 1);
    }

    /**
     * 更新未绑定能力的 priority 应报错，避免前端基于过期快照覆盖不存在的关系。
     */
    @Test
    void syncScenarioCapabilities_shouldRejectPriorityUpdateWhenRelationMissing() {
        AdminAiScenarioCapabilitySyncReqVO req = new AdminAiScenarioCapabilitySyncReqVO();
        req.setScenarioId(2L);
        req.setUpdatePriorities(List.of(capabilityPriorityItem(5L, 1)));
        when(scenarioMapper.selectById(2L)).thenReturn(scenario());
        when(scenarioCapabilityRelMapper.selectByUnique(2L, 5L)).thenReturn(Optional.empty());

        assertThrows(ServiceException.class, () -> relationService.syncScenarioCapabilities(req));

        verify(scenarioCapabilityRelMapper, never()).updatePriorityByUnique(2L, 5L, 1);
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

    private AdminAiScenarioCapabilitySyncReqVO.CapabilityPriorityItem capabilityPriorityItem(Long capabilityId, Integer priority) {
        AdminAiScenarioCapabilitySyncReqVO.CapabilityPriorityItem item =
                new AdminAiScenarioCapabilitySyncReqVO.CapabilityPriorityItem();
        item.setCapabilityId(capabilityId);
        item.setPriority(priority);
        return item;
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
