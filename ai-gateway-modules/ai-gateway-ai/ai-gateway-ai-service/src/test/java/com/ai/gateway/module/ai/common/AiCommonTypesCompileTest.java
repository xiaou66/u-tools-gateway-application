package com.ai.gateway.module.ai.common;

import com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants;
import com.ai.gateway.module.ai.common.enums.AiRiskLevelConstants;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;

import java.util.Set;

/**
 * AI 公共类型编译测试，确保后台接口可复用能力资源类型、风险等级和状态更新请求。
 */
class AiCommonTypesCompileTest {
    /**
     * 编译期校验第一批公共类型。
     */
    void compileCommonTypes() {
        Set.of(AiCapabilityTypeConstants.SKILL, AiCapabilityTypeConstants.HTTP_TOOL, AiCapabilityTypeConstants.MCP_SERVER);
        AiRiskLevelConstants.ALLOWED_LEVELS.contains(AiRiskLevelConstants.LOW);
        AdminAiUpdateStatusReqVO req = new AdminAiUpdateStatusReqVO();
        req.setId(1L);
        req.setStatus(1);
    }
}
