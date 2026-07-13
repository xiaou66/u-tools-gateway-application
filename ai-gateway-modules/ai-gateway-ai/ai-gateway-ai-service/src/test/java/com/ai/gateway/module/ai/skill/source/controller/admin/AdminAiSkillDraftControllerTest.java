/*
 * 业务定位：固定自建 Skill 发布端点的路径与独立权限，防止发布再次隐式依赖编辑权限。
 */
package com.ai.gateway.module.ai.skill.source.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.AI_SKILL_PUBLISH;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** 管理端 Skill 草稿发布契约测试。 */
class AdminAiSkillDraftControllerTest {
    /** publish-only 身份必须通过 installedSkillId 直接调用独立发布动作。 */
    @Test
    void publishActive_shouldUsePublishPermissionAndInstalledSkillIdPath() throws NoSuchMethodException {
        Method method = AdminAiSkillDraftController.class.getMethod("publishActive", Long.class);
        PostMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, PostMapping.class);
        SaCheckPermission permission = AnnotatedElementUtils.findMergedAnnotation(method, SaCheckPermission.class);

        assertEquals("/publish-active", mapping.value()[0]);
        assertArrayEquals(new String[]{AI_SKILL_PUBLISH}, permission.value());
    }
}
