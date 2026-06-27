package com.ai.gateway.module.ai.api.constants;

import java.util.Set;

/**
 * AI 模块常量编译测试，确保标签模块标识对跨模块调用方稳定可见。
 */
class AiModuleConstantsCompileTest {
    /**
     * 编译期校验第一批核心配置对象的标签模块常量。
     */
    void compileConstants() {
        Set.of(
                AiModuleConstants.TAG_MODULE_PROJECT,
                AiModuleConstants.TAG_MODULE_SCENARIO,
                AiModuleConstants.TAG_MODULE_SKILL,
                AiModuleConstants.TAG_MODULE_CAPABILITY
        );
    }
}
