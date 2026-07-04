package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.module.ai.skill.source.controller.app.vo.AppSkillRuntimeAuditReqVO;
import com.ai.gateway.module.ai.skill.source.controller.app.vo.AppSkillRuntimeManifestRespVO;

/**
 * Skill Runtime Manifest 服务，面向本地 Agent Runtime 提供按上下文生成的 Skill 文件引用。
 */
public interface AiSkillRuntimeManifestService {
    /** 获取任务上下文可用 Skill Manifest。 */
    AppSkillRuntimeManifestRespVO getManifest(String contextId);

    /** 按 Manifest 中的 contentRef 获取文件内容。 */
    byte[] getFile(String contentRef);

    /** 记录 Runtime 侧审计事件。 */
    void audit(AppSkillRuntimeAuditReqVO req);
}
