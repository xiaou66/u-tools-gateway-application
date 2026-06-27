package com.ai.gateway.module.ai.project.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.api.constants.AiModuleConstants;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectCreateReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectPageReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectRespVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectUpdateReqVO;
import com.ai.gateway.module.ai.project.convert.AiProjectConvert;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.system.api.tag.TagApi;
import com.ai.gateway.module.system.api.tag.constants.SystemTagConstants;
import com.ai.gateway.module.system.api.tag.dto.TagListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagReplaceReqDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * AI 项目服务实现，维护项目配置并通过标签 API 同步项目标签字段。
 */
@Service
@RequiredArgsConstructor
public class AiProjectServiceImpl extends ServiceImpl<AiProjectMapper, AiProjectDO> implements AiProjectService {
    private final AiProjectMapper projectMapper;
    private final TagApi tagApi;

    /**
     * 创建项目并保存两类标签。
     *
     * @param req 创建请求
     * @return 项目 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProject(AdminAiProjectCreateReqVO req) {
        validateKeyUnique(req.getKey(), null);
        AiProjectDO project = AiProjectConvert.INSTANCE.toDO(req);
        project.setStatus(CommonStatusEnum.ENABLE.getStatus());
        projectMapper.insert(project);
        replaceProjectTags(project.getId(), req.getTagNames(), req.getTechStackNames());
        return project.getId();
    }

    /**
     * 更新项目并整体替换两类标签。
     *
     * @param req 更新请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProject(AdminAiProjectUpdateReqVO req) {
        validateProjectExists(req.getId());
        validateKeyUnique(req.getKey(), req.getId());
        projectMapper.updateById(AiProjectConvert.INSTANCE.toDO(req));
        replaceProjectTags(req.getId(), req.getTagNames(), req.getTechStackNames());
    }

    /**
     * 更新项目状态。
     *
     * @param req 状态更新请求
     */
    @Override
    public void updateProjectStatus(AdminAiUpdateStatusReqVO req) {
        validateStatus(req.getStatus());
        validateProjectExists(req.getId());
        AiProjectDO project = new AiProjectDO();
        project.setId(req.getId());
        project.setStatus(req.getStatus());
        projectMapper.updateById(project);
    }

    /**
     * 获取项目详情并回填标签。
     *
     * @param id 项目 ID
     * @return 项目详情
     */
    @Override
    public AdminAiProjectRespVO getProject(Long id) {
        AdminAiProjectRespVO resp = AiProjectConvert.INSTANCE.toRespVO(validateProjectExists(id));
        fillProjectTags(resp);
        return resp;
    }

    /**
     * 分页查询项目并批量回填标签。
     *
     * @param req 分页请求
     * @return 项目分页结果
     */
    @Override
    public PageResult<AdminAiProjectRespVO> pageProjects(AdminAiProjectPageReqVO req) {
        Page<AiProjectDO> page = projectMapper.selectPage(
                new Page<>(req.getPageNo(), req.getPageSize()), req.getKeyword(), req.getStatus());
        List<AdminAiProjectRespVO> list = AiProjectConvert.INSTANCE.toRespVOList(page.getRecords());
        list.forEach(this::fillProjectTags);
        return new PageResult<>(list, page.getTotal());
    }

    private void replaceProjectTags(Long projectId, List<String> tagNames, List<String> techStackNames) {
        replaceTags(projectId, SystemTagConstants.PURPOSE_GENERAL, tagNames);
        replaceTags(projectId, SystemTagConstants.PURPOSE_TECH_STACK, techStackNames);
    }

    private void replaceTags(Long projectId, String purpose, List<String> tagNames) {
        TagReplaceReqDTO req = new TagReplaceReqDTO();
        req.setModule(AiModuleConstants.TAG_MODULE_PROJECT);
        req.setPurpose(purpose);
        req.setRefId(projectId);
        req.setTagNames(tagNames);
        tagApi.replaceTags(req);
    }

    private void fillProjectTags(AdminAiProjectRespVO resp) {
        resp.setTagNames(listTagNames(resp.getId(), SystemTagConstants.PURPOSE_GENERAL));
        resp.setTechStackNames(listTagNames(resp.getId(), SystemTagConstants.PURPOSE_TECH_STACK));
    }

    private List<String> listTagNames(Long projectId, String purpose) {
        TagListReqDTO req = new TagListReqDTO();
        req.setModule(AiModuleConstants.TAG_MODULE_PROJECT);
        req.setPurpose(purpose);
        req.setRefId(projectId);
        return tagApi.listTags(req).stream()
                .map(com.ai.gateway.module.system.api.tag.dto.TagRespDTO::getName)
                .toList();
    }

    private AiProjectDO validateProjectExists(Long id) {
        AiProjectDO project = projectMapper.selectById(id);
        if (project == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目不存在");
        }
        return project;
    }

    private void validateKeyUnique(String key, Long selfId) {
        projectMapper.selectByKey(key)
                .filter(project -> !project.getId().equals(selfId))
                .ifPresent(project -> {
                    throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目标识已存在");
                });
    }

    private void validateStatus(Integer status) {
        if (CommonStatusEnum.isEnable(status) || CommonStatusEnum.isDisable(status)) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目状态不合法");
    }
}
