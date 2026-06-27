package com.ai.gateway.module.ai.scenario.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioCreateReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioUpdateReqVO;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import com.ai.gateway.module.system.api.tag.TagApi;
import com.ai.gateway.module.system.api.tag.dto.TagReplaceReqDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 场景服务测试，验证场景配置在创建、更新和状态切换时遵守核心配置规则。
 */
@ExtendWith(MockitoExtension.class)
class AiScenarioServiceImplTest {
    /**
     * 场景 Mapper。
     */
    @Mock
    private AiScenarioMapper scenarioMapper;

    /**
     * 标签跨模块 API。
     */
    @Mock
    private TagApi tagApi;

    /**
     * 被测场景服务。
     */
    @InjectMocks
    private AiScenarioServiceImpl scenarioService;

    /**
     * 创建场景后应保存普通标签和技术栈标签。
     */
    @Test
    @SuppressWarnings("unchecked")
    void createScenario_shouldSaveTags() {
        AdminAiScenarioCreateReqVO req = new AdminAiScenarioCreateReqVO();
        req.setKey("java-bug-fix");
        req.setName("Java Bug 修复");
        req.setTagNames(List.of("bug-fix"));
        req.setTechStackNames(List.of("Java"));
        when(scenarioMapper.selectByKey("java-bug-fix")).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            AiScenarioDO scenario = invocation.getArgument(0, AiScenarioDO.class);
            scenario.setId(10L);
            return 1;
        }).when(scenarioMapper).insert(any(AiScenarioDO.class));

        Long id = scenarioService.createScenario(req);

        assertEquals(10L, id);
        ArgumentCaptor<TagReplaceReqDTO> captor = ArgumentCaptor.forClass(TagReplaceReqDTO.class);
        verify(tagApi, times(2)).replaceTags(captor.capture());
        assertEquals(List.of("SCENARIO", "SCENARIO"),
                captor.getAllValues().stream().map(TagReplaceReqDTO::getModule).toList());
    }

    /**
     * 更新场景时标签按用途整体替换，避免旧标签在配置调整后继续参与推荐筛选。
     */
    @Test
    void updateScenario_shouldReplaceTags() {
        AdminAiScenarioUpdateReqVO req = new AdminAiScenarioUpdateReqVO();
        req.setId(11L);
        req.setKey("java-bug-fix");
        req.setName("Java Bug 修复");
        req.setTagNames(List.of("bug-fix", "backend"));
        req.setTechStackNames(List.of("Java", "Spring Boot"));
        when(scenarioMapper.selectById(11L)).thenReturn(scenario(11L, "java-bug-fix"));
        when(scenarioMapper.selectByKey("java-bug-fix")).thenReturn(Optional.of(scenario(11L, "java-bug-fix")));

        scenarioService.updateScenario(req);

        verify(scenarioMapper).updateById(any(AiScenarioDO.class));
        verify(tagApi, times(2)).replaceTags(any(TagReplaceReqDTO.class));
    }

    /**
     * 场景 key 必须唯一，否则默认场景和显式场景选择会出现不可预测的匹配结果。
     */
    @Test
    void createScenario_shouldRejectDuplicateKey() {
        AdminAiScenarioCreateReqVO req = new AdminAiScenarioCreateReqVO();
        req.setKey("java-bug-fix");
        req.setName("Java Bug 修复");
        when(scenarioMapper.selectByKey("java-bug-fix")).thenReturn(Optional.of(scenario(12L, "java-bug-fix")));

        assertThrows(ServiceException.class, () -> scenarioService.createScenario(req));
    }

    /**
     * 场景只允许在启用和禁用之间切换，保证运行态只读取明确生命周期的数据。
     */
    @Test
    void updateScenarioStatus_shouldAcceptEnableAndDisable() {
        when(scenarioMapper.selectById(13L)).thenReturn(scenario(13L, "java-review"));
        scenarioService.updateScenarioStatus(statusReq(13L, CommonStatusEnum.ENABLE.getStatus()));
        scenarioService.updateScenarioStatus(statusReq(13L, CommonStatusEnum.DISABLE.getStatus()));

        verify(scenarioMapper, times(2)).updateById(any(AiScenarioDO.class));
    }

    private AdminAiUpdateStatusReqVO statusReq(Long id, Integer status) {
        AdminAiUpdateStatusReqVO req = new AdminAiUpdateStatusReqVO();
        req.setId(id);
        req.setStatus(status);
        return req;
    }

    private AiScenarioDO scenario(Long id, String key) {
        AiScenarioDO scenario = new AiScenarioDO();
        scenario.setId(id);
        scenario.setKey(key);
        return scenario;
    }
}
