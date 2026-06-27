package com.ai.gateway.module.ai.project.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台项目更新请求，必须携带 ID 以避免 path variable。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiProjectUpdateReqVO extends AdminAiProjectCreateReqVO {
    /**
     * 项目 ID。
     */
    @NotNull(message = "项目 ID 不能为空")
    private Long id;
}
