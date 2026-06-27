package com.ai.gateway.module.system.tag.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 后台标签列表请求，用于管理页面按用途检索可选标签。
 */
@Data
public class AdminSystemTagListReqVO {
    /**
     * 标签用途。
     */
    @NotBlank(message = "标签用途不能为空")
    private String purpose;
}
