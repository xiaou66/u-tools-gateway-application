package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminApplySkillSourceUpdateReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminRollbackSkillSourceReqVO;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceDiff;

/**
 * Skill Source 更新服务，负责检查、应用和回退运行态快照。
 */
public interface AiSkillSourceUpdateService {
    /** 检查来源更新并返回 diff。 */
    SkillSourceDiff checkUpdate(Long sourceId);

    /** 应用选中条目的候选快照。 */
    void applyUpdate(AdminApplySkillSourceUpdateReqVO req);

    /** 回退运行态 Skill 到上一个快照。 */
    void rollback(AdminRollbackSkillSourceReqVO req);
}
