package com.ai.gateway.module.ai.project.service;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectCreateReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectRespVO;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.system.api.tag.TagApi;
import com.ai.gateway.module.system.api.tag.constants.SystemTagConstants;
import com.ai.gateway.module.system.api.tag.dto.TagListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagReplaceReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagRespDTO;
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
 * AI 项目服务测试，验证项目配置和标签系统之间的协作边界。
 */
@ExtendWith(MockitoExtension.class)
class AiProjectServiceImplTest {
    /**
     * 项目 Mapper。
     */
    @Mock
    private AiProjectMapper projectMapper;

    /**
     * 标签跨模块 API。
     */
    @Mock
    private TagApi tagApi;

    /**
     * 被测项目服务。
     */
    @InjectMocks
    private AiProjectServiceImpl projectService;

    /**
     * 创建项目后应分别保存普通标签和技术栈标签。
     */
    @Test
    @SuppressWarnings("unchecked")
    void createProject_shouldSaveGeneralAndTechStackTags() {
        AdminAiProjectCreateReqVO req = new AdminAiProjectCreateReqVO();
        req.setKey("order-service");
        req.setName("order-service");
        req.setDisplayName("订单服务");
        req.setTagNames(List.of("backend", "order"));
        req.setTechStackNames(List.of("Java", "Spring Boot"));
        when(projectMapper.selectByKey("order-service")).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            AiProjectDO project = invocation.getArgument(0, AiProjectDO.class);
            project.setId(100L);
            return 1;
        }).when(projectMapper).insert(any(AiProjectDO.class));

        Long id = projectService.createProject(req);

        assertEquals(100L, id);
        ArgumentCaptor<TagReplaceReqDTO> captor = ArgumentCaptor.forClass(TagReplaceReqDTO.class);
        verify(tagApi, times(2)).replaceTags(captor.capture());
        assertEquals(List.of("GENERAL", "TECH_STACK"),
                captor.getAllValues().stream().map(TagReplaceReqDTO::getPurpose).toList());
    }

    /**
     * 查询详情时应回填普通标签和技术栈标签。
     */
    @Test
    void getProject_shouldReturnTagsAndTechStackTags() {
        when(projectMapper.selectById(100L)).thenReturn(project(100L));
        when(tagApi.listTags(any())).thenAnswer(invocation -> {
            TagListReqDTO req = invocation.getArgument(0, TagListReqDTO.class);
            if (SystemTagConstants.PURPOSE_GENERAL.equals(req.getPurpose())) {
                return List.of(tag("backend"));
            }
            return List.of(tag("Java"));
        });

        AdminAiProjectRespVO resp = projectService.getProject(100L);

        assertEquals(List.of("backend"), resp.getTagNames());
        assertEquals(List.of("Java"), resp.getTechStackNames());
    }

    /**
     * 状态更新必须复用 CommonStatusEnum 的合法值，避免接口写入无效生命周期。
     */
    @Test
    void updateProjectStatus_shouldRejectInvalidStatus() {
        com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO req =
                new com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO();
        req.setId(100L);
        req.setStatus(9);

        assertThrows(ServiceException.class, () -> projectService.updateProjectStatus(req));
    }

    private AiProjectDO project(Long id) {
        AiProjectDO project = new AiProjectDO();
        project.setId(id);
        project.setKey("order-service");
        project.setName("order-service");
        project.setDisplayName("订单服务");
        project.setStatus(1);
        return project;
    }

    private TagRespDTO tag(String name) {
        TagRespDTO tag = new TagRespDTO();
        tag.setName(name);
        return tag;
    }
}
