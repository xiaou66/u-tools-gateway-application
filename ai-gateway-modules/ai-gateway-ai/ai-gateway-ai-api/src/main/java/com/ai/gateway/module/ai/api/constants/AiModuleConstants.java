package com.ai.gateway.module.ai.api.constants;

/**
 * AI 模块常量，集中定义跨模块调用时需要共享的资源标识。
 *
 * <p>这些值会传给 system 标签服务，使用字符串常量而不是枚举，便于各业务模块独立扩展。</p>
 */
public interface AiModuleConstants {
    /**
     * Project 资源标签模块。
     */
    String TAG_MODULE_PROJECT = "PROJECT";

    /**
     * Scenario 资源标签模块。
     */
    String TAG_MODULE_SCENARIO = "SCENARIO";

    /**
     * Skill 资源标签模块。
     */
    String TAG_MODULE_SKILL = "SKILL";

    /**
     * Capability 资源标签模块。
     */
    String TAG_MODULE_CAPABILITY = "CAPABILITY";
}
