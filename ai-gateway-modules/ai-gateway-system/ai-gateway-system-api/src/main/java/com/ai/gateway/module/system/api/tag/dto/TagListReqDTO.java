package com.ai.gateway.module.system.api.tag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 单资源标签查询请求，用于详情接口组装某个用途下的标签名称。
 */
@Data
public class TagListReqDTO {
    /**
     * 业务模块标识。
     */
    @NotBlank(message = "标签模块不能为空")
    private String module;

    /**
     * 标签用途。
     */
    @NotBlank(message = "标签用途不能为空")
    private String purpose;

    /**
     * 被打标签资源 ID。
     */
    @NotNull(message = "资源 ID 不能为空")
    private Long refId;
}
