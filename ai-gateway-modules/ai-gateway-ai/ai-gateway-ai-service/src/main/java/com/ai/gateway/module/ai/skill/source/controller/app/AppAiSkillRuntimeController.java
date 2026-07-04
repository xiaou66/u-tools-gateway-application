package com.ai.gateway.module.ai.skill.source.controller.app;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.skill.source.controller.app.vo.AppSkillRuntimeAuditReqVO;
import com.ai.gateway.module.ai.skill.source.controller.app.vo.AppSkillRuntimeManifestRespVO;
import com.ai.gateway.module.ai.skill.source.service.AiSkillRuntimeManifestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * App 侧 Skill Runtime 接口，供本地 Agent Runtime 拉取 Manifest 和文件内容。
 */
@RestController
@RequestMapping("/app/ai/skill-runtime")
@RequiredArgsConstructor
public class AppAiSkillRuntimeController {
    private final AiSkillRuntimeManifestService runtimeManifestService;

    /** 获取当前上下文可用 Skill Manifest。 */
    @GetMapping("/manifest")
    public CommonResult<AppSkillRuntimeManifestRespVO> manifest(@RequestParam("contextId") String contextId) {
        return CommonResult.success(runtimeManifestService.getManifest(contextId));
    }

    /** 获取 Manifest 中 contentRef 指向的文件内容。 */
    @GetMapping(value = "/files", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public byte[] file(@RequestParam("contentRef") String contentRef) {
        return runtimeManifestService.getFile(contentRef);
    }

    /** 上报 Runtime 审计事件。 */
    @PostMapping("/audit")
    public CommonResult<Boolean> audit(@Valid @RequestBody AppSkillRuntimeAuditReqVO req) {
        runtimeManifestService.audit(req);
        return CommonResult.success(true);
    }
}
