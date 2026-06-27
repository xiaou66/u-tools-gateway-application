package com.ai.gateway.module.ai.skill.service;

import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillCreateReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillPageReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillRespVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillUpdateReqVO;
import com.ai.gateway.module.ai.skill.dal.dataobject.AiSkillDO;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * AI Skill 服务。
 */
public interface AiSkillService extends IService<AiSkillDO> {
    /** 创建 Skill。 */
    Long createSkill(AdminAiSkillCreateReqVO req);
    /** 更新 Skill。 */
    void updateSkill(AdminAiSkillUpdateReqVO req);
    /** 更新 Skill 状态。 */
    void updateSkillStatus(AdminAiUpdateStatusReqVO req);
    /** 获取 Skill 详情。 */
    AdminAiSkillRespVO getSkill(Long id);
    /** 分页查询 Skill。 */
    PageResult<AdminAiSkillRespVO> pageSkills(AdminAiSkillPageReqVO req);
}
