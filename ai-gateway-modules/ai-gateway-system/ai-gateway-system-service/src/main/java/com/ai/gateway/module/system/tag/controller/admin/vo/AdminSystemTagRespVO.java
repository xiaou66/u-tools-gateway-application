package com.ai.gateway.module.system.tag.controller.admin.vo;

import lombok.Data;

/**
 * 后台标签响应对象，用于标签选择器展示。
 */
@Data
public class AdminSystemTagRespVO {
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
