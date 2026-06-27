package com.ai.gateway.module.system.api.tag.dto;

import lombok.Data;

/**
 * 标签响应对象，跨模块返回标签 ID、名称和用途。
 */
@Data
public class TagRespDTO {
    /**
     * 标签 ID。
     */
    private Long id;

    /**
     * 标签名称。
     */
    private String name;

    /**
     * 标签用途。
     */
    private String purpose;
}
