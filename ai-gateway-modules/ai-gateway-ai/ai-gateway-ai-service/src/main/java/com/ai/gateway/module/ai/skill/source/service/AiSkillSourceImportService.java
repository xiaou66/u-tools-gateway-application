package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminImportGithubSkillSourceReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminSkillEntryRespVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminSkillSourceRespVO;

import java.util.List;

/**
 * Skill Source 导入服务，负责公开 GitHub 来源的导入和来源详情查询。
 */
public interface AiSkillSourceImportService {
    /** 导入公开 GitHub Skill Source。 */
    Long importGithubSource(AdminImportGithubSkillSourceReqVO req);

    /** 查询来源列表。 */
    List<AdminSkillSourceRespVO> listSources();

    /** 查询来源详情。 */
    AdminSkillSourceRespVO getSource(Long id);

    /** 查询来源内 Skill Entry 列表。 */
    List<AdminSkillEntryRespVO> listEntries(Long sourceId);
}
