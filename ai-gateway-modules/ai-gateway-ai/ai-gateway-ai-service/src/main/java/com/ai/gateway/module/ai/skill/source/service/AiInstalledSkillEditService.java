package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminUpdateInstalledSkillFileReqVO;

/**
 * 运行态 Skill 编辑服务，第一版只允许同步 Skill 保存已有文本文件覆盖。
 */
public interface AiInstalledSkillEditService {
    /** 保存同步 Skill 的本地文件覆盖，目录结构变更必须通过 fork/custom 草稿完成。 */
    void saveSyncedOverride(AdminUpdateInstalledSkillFileReqVO req);
}
