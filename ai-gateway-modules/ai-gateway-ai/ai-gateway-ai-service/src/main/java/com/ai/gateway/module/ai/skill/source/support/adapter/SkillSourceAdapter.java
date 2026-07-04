package com.ai.gateway.module.ai.skill.source.support.adapter;

import com.ai.gateway.module.ai.skill.source.dto.SkillPathSpec;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceManifest;

import java.nio.file.Path;
import java.util.List;

/**
 * Skill 来源适配器，把不同插件协议或仓库布局转换为标准 SkillPathSpec 列表。
 */
public interface SkillSourceAdapter {
    /** 判断当前 Adapter 是否能处理已探测出的 manifest。 */
    boolean supports(SkillSourceManifest manifest);

    /** 返回适配器类型，用于来源记录和扫描报告。 */
    String adapterType();

    /** 从仓库工作树中发现候选 Skill 目录。 */
    List<SkillPathSpec> discover(Path checkoutPath, SkillSourceManifest manifest);
}
