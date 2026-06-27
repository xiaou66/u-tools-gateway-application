package com.ai.gateway.module.ai.project.convert;

import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectCreateReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectRespVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectUpdateReqVO;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * AI 项目转换器，集中处理 VO 与 DO 的字段映射。
 */
@Mapper
public interface AiProjectConvert {
    /**
     * 转换器实例。
     */
    AiProjectConvert INSTANCE = Mappers.getMapper(AiProjectConvert.class);

    /**
     * 创建请求转项目实体。
     *
     * @param req 创建请求
     * @return 项目实体
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    AiProjectDO toDO(AdminAiProjectCreateReqVO req);

    /**
     * 更新请求转项目实体。
     *
     * @param req 更新请求
     * @return 项目实体
     */
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    AiProjectDO toDO(AdminAiProjectUpdateReqVO req);

    /**
     * 项目实体转后台响应。
     *
     * @param projectDO 项目实体
     * @return 后台响应
     */
    @Mapping(target = "tagNames", ignore = true)
    @Mapping(target = "techStackNames", ignore = true)
    AdminAiProjectRespVO toRespVO(AiProjectDO projectDO);

    /**
     * 项目实体列表转后台响应列表。
     *
     * @param projectDOList 项目实体列表
     * @return 后台响应列表
     */
    List<AdminAiProjectRespVO> toRespVOList(List<AiProjectDO> projectDOList);
}
