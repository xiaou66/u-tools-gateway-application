package com.ai.gateway.module.ai.scenario.convert;

import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioCreateReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioRespVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioUpdateReqVO;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * AI 场景转换器。
 */
@Mapper
public interface AiScenarioConvert {
    /** 转换器实例。 */
    AiScenarioConvert INSTANCE = Mappers.getMapper(AiScenarioConvert.class);

    /** 创建请求转实体。 */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    AiScenarioDO toDO(AdminAiScenarioCreateReqVO req);

    /** 更新请求转实体。 */
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    AiScenarioDO toDO(AdminAiScenarioUpdateReqVO req);

    /** 实体转响应。 */
    @Mapping(target = "tagNames", ignore = true)
    @Mapping(target = "techStackNames", ignore = true)
    AdminAiScenarioRespVO toRespVO(AiScenarioDO scenarioDO);

    /** 实体列表转响应列表。 */
    List<AdminAiScenarioRespVO> toRespVOList(List<AiScenarioDO> scenarioDOList);
}
