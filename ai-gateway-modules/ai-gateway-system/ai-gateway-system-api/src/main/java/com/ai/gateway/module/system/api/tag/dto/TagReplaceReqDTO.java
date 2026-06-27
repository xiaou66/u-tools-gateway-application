package com.ai.gateway.module.system.api.tag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 标签整体替换请求，按 module、purpose 和 refId 定位一个资源的某个标签字段。
 *
 * <p>调用方传入空列表表示清空该字段；服务端会去重并过滤空白名称。</p>
 */
@Data
public class TagReplaceReqDTO {
    /**
     * 业务模块标识，例如 PROJECT、SCENARIO、SKILL、CAPABILITY。
     */
    @NotBlank(message = "标签模块不能为空")
    private String module;

    /**
     * 标签用途，例如 GENERAL、TECH_STACK。
     */
    @NotBlank(message = "标签用途不能为空")
    private String purpose;

    /**
     * 被打标签资源 ID。
     */
    @NotNull(message = "资源 ID 不能为空")
    private Long refId;

    /**
     * 标签名称集合；空集合表示清空当前用途标签。
     */
    private List<String> tagNames;
}
