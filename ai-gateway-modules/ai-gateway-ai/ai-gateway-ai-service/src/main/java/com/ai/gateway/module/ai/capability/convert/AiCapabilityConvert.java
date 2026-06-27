package com.ai.gateway.module.ai.capability.convert;

import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityCreateReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityRespVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityUpdateReqVO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * AI 能力转换器。
 */
@Mapper
public interface AiCapabilityConvert {
    /** 转换器实例。 */
    AiCapabilityConvert INSTANCE = Mappers.getMapper(AiCapabilityConvert.class);

    /** 创建请求转实体。 */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    AiCapabilityDO toDO(AdminAiCapabilityCreateReqVO req);

    /** 更新请求转实体。 */
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    AiCapabilityDO toDO(AdminAiCapabilityUpdateReqVO req);

    /** 实体转响应。 */
    @Mapping(target = "tagNames", ignore = true)
    @Mapping(target = "techStackNames", ignore = true)
    AdminAiCapabilityRespVO toRespVO(AiCapabilityDO capabilityDO);

    /** 实体列表转响应列表。 */
    List<AdminAiCapabilityRespVO> toRespVOList(List<AiCapabilityDO> capabilityDOList);
}
