package com.ai.gateway.module.system.tag.convert;

import com.ai.gateway.module.system.api.tag.dto.TagRespDTO;
import com.ai.gateway.module.system.tag.controller.admin.vo.AdminSystemTagRespVO;
import com.ai.gateway.module.system.tag.dal.dataobject.SystemTagDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 系统标签转换器，集中处理 DO 与跨模块 DTO、后台 VO 的字段映射。
 */
@Mapper
public interface SystemTagConvert {
    /**
     * 转换器实例。
     */
    SystemTagConvert INSTANCE = Mappers.getMapper(SystemTagConvert.class);

    /**
     * 标签实体转响应 DTO。
     *
     * @param tagDO 标签实体
     * @return 标签响应 DTO
     */
    TagRespDTO toRespDTO(SystemTagDO tagDO);

    /**
     * 标签实体列表转响应 DTO 列表。
     *
     * @param tagDOList 标签实体列表
     * @return 标签响应 DTO 列表
     */
    List<TagRespDTO> toRespDTOList(List<SystemTagDO> tagDOList);

    /**
     * 标签实体列表转后台响应列表。
     *
     * @param tagDOList 标签实体列表
     * @return 后台响应列表
     */
    List<AdminSystemTagRespVO> toAdminRespVOList(List<SystemTagDO> tagDOList);
}
