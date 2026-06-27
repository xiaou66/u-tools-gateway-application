package com.ai.gateway.module.ai.skill.convert;

import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillCreateReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillRespVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillUpdateReqVO;
import com.ai.gateway.module.ai.skill.dal.dataobject.AiSkillDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * AI Skill 转换器。
 */
@Mapper
public interface AiSkillConvert {
    /** 转换器实例。 */
    AiSkillConvert INSTANCE = Mappers.getMapper(AiSkillConvert.class);

    /** 创建请求转实体。 */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    AiSkillDO toDO(AdminAiSkillCreateReqVO req);

    /** 更新请求转实体。 */
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    AiSkillDO toDO(AdminAiSkillUpdateReqVO req);

    /** 实体转响应。 */
    @Mapping(target = "tagNames", ignore = true)
    @Mapping(target = "techStackNames", ignore = true)
    AdminAiSkillRespVO toRespVO(AiSkillDO skillDO);

    /** 实体列表转响应列表。 */
    List<AdminAiSkillRespVO> toRespVOList(List<AiSkillDO> skillDOList);
}
