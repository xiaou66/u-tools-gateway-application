package com.ai.gateway.module.system.api.tag.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 批量标签查询请求，用于分页列表按资源 ID 批量组装标签，避免逐条查询。
 */
@Data
public class TagBatchListReqDTO {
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
     * 被打标签资源 ID 集合；空集合直接返回空映射。
     */
    private List<Long> refIds;
}
