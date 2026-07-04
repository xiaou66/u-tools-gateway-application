package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminInstalledSkillRespVO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 运行态 Skill 查询服务实现，保持列表查询和编辑写入流程分离。
 */
@Service
@RequiredArgsConstructor
public class AiInstalledSkillQueryServiceImpl implements AiInstalledSkillQueryService {
    private final AiInstalledSkillMapper installedSkillMapper;

    /** 查询启用的运行态 Skill 列表。 */
    @Override
    public List<AdminInstalledSkillRespVO> listInstalledSkills() {
        return installedSkillMapper.selectEnabledList().stream().map(this::toResp).toList();
    }

    private AdminInstalledSkillRespVO toResp(AiInstalledSkillDO installed) {
        AdminInstalledSkillRespVO resp = new AdminInstalledSkillRespVO();
        resp.setId(installed.getId());
        resp.setSkillKey(installed.getSkillKey());
        resp.setName(installed.getName());
        resp.setOriginType(installed.getOriginType());
        resp.setEditMode(installed.getEditMode());
        resp.setSourceId(installed.getSourceId());
        resp.setEntryId(installed.getEntryId());
        resp.setSnapshotId(installed.getSnapshotId());
        resp.setPreviousSnapshotId(installed.getPreviousSnapshotId());
        resp.setLocalStatus(installed.getLocalStatus());
        resp.setUpdateStatus(installed.getUpdateStatus());
        resp.setStatus(installed.getStatus());
        return resp;
    }
}
