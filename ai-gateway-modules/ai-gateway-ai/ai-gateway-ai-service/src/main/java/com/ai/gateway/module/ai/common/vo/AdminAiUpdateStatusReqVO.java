package com.ai.gateway.module.ai.common.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * AI 后台通用状态更新请求，所有核心配置对象复用同一状态语义。
 */
@Data
public class AdminAiUpdateStatusReqVO {
    /**
     * 资源 ID。
     */
    @NotNull(message = "ID 不能为空")
    private Long id;

    /**
     * 状态值，1 表示启用，0 表示禁用。
     */
    @NotNull(message = "状态不能为空")
    private Integer status;
}
