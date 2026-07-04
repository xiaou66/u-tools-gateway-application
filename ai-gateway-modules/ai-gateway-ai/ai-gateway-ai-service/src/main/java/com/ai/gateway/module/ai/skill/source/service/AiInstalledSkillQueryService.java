package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminInstalledSkillRespVO;

import java.util.List;

/**
 * 运行态 Skill 查询服务，供后台页面展示已安装 Skill 的编辑和更新入口。
 */
public interface AiInstalledSkillQueryService {
    /** 查询启用的运行态 Skill 列表。 */
    List<AdminInstalledSkillRespVO> listInstalledSkills();
}
