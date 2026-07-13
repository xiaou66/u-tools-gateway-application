package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminCreateSkillDraftReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminDeleteSkillDraftFileReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminUpsertSkillDraftFileReqVO;

/**
 * 自建 Skill 草稿服务，隔离编辑态和运行态，发布时才生成新的目录快照。
 */
public interface AiSkillDraftService {
    /** 创建或复用自建 Skill 的活跃草稿。 */
    Long createDraft(AdminCreateSkillDraftReqVO req);

    /** 新增或修改草稿文件。 */
    void upsertDraftFile(AdminUpsertSkillDraftFileReqVO req);

    /** 在草稿中标记文件删除。 */
    void deleteDraftFile(AdminDeleteSkillDraftFileReqVO req);

    /** 发布草稿并返回新快照 ID。 */
    Long publishDraft(Long draftId);

    /** 按运行态 Skill 发布当前活跃草稿，不创建或修改编辑态。 */
    Long publishActiveDraft(Long installedSkillId);
}
