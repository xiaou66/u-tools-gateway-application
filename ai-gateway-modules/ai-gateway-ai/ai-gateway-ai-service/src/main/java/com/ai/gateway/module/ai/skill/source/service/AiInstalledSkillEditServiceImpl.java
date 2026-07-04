package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminUpdateInstalledSkillFileReqVO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillFileOverrideDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillFileOverrideMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillFileSnapshotMapper;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.SkillHashSupport;
import com.ai.gateway.module.ai.skill.source.support.SkillManifestParser;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 运行态 Skill 编辑服务实现，保证同步来源的目录结构仍能与远端更新做稳定 diff。
 */
@Service
@RequiredArgsConstructor
public class AiInstalledSkillEditServiceImpl implements AiInstalledSkillEditService {
    private static final String LOCAL_MODIFIED = "LOCAL_MODIFIED";
    private static final String TEXT_STORAGE = "TEXT";

    private final AiInstalledSkillMapper installedSkillMapper;
    private final AiSkillFileSnapshotMapper fileSnapshotMapper;
    private final AiInstalledSkillFileOverrideMapper overrideMapper;
    private final SkillHashSupport hashSupport;
    private final SkillManifestParser manifestParser;

    /** 保存同步 Skill 覆盖；新增、删除和非文本文件会被拒绝，避免污染远端同步边界。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSyncedOverride(AdminUpdateInstalledSkillFileReqVO req) {
        AiInstalledSkillDO installed = syncedInstalledSkill(req.getInstalledSkillId());
        AiSkillFileSnapshotDO baseFile = baseTextFile(installed.getSnapshotId(), req.getRelativePath());
        validateMainFile(req, baseFile);
        String contentHash = hashSupport.sha256(req.getTextContent().getBytes(StandardCharsets.UTF_8));
        if (baseFile.getContentHash().equals(contentHash)) {
            overrideMapper.deleteByInstalledSkillIdAndPath(installed.getId(), req.getRelativePath());
            installed.setLocalStatus(AiSkillSourceConstants.STATUS_CURRENT);
            installedSkillMapper.updateById(installed);
            return;
        }
        upsertOverride(installed, baseFile, req, contentHash);
        installed.setLocalStatus(LOCAL_MODIFIED);
        installedSkillMapper.updateById(installed);
    }

    private AiInstalledSkillDO syncedInstalledSkill(Long installedSkillId) {
        AiInstalledSkillDO installed = installedSkillMapper.selectById(installedSkillId);
        if (installed == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "运行态 Skill 不存在");
        }
        if (!AiSkillSourceConstants.ORIGIN_SYNCED.equals(installed.getOriginType())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "只有同步 Skill 可以保存文件覆盖");
        }
        return installed;
    }

    private AiSkillFileSnapshotDO baseTextFile(Long snapshotId, String relativePath) {
        AiSkillFileSnapshotDO file = fileSnapshotMapper.selectOne(new LambdaQueryWrapper<AiSkillFileSnapshotDO>()
                .eq(AiSkillFileSnapshotDO::getSnapshotId, snapshotId)
                .eq(AiSkillFileSnapshotDO::getRelativePath, relativePath));
        if (file == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "同步 Skill 不允许新增文件");
        }
        if (!TEXT_STORAGE.equals(file.getStorageType()) || Boolean.TRUE.equals(file.getIgnored())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "只能编辑运行态文本文件");
        }
        return file;
    }

    private void validateMainFile(AdminUpdateInstalledSkillFileReqVO req, AiSkillFileSnapshotDO baseFile) {
        if (!"SKILL.md".equals(baseFile.getRelativePath())) {
            return;
        }
        manifestParser.parse(req.getRelativePath(), req.getTextContent());
    }

    private void upsertOverride(
            AiInstalledSkillDO installed, AiSkillFileSnapshotDO baseFile, AdminUpdateInstalledSkillFileReqVO req, String contentHash) {
        AiInstalledSkillFileOverrideDO override = overrideMapper
                .selectByInstalledSkillIdAndPath(installed.getId(), req.getRelativePath())
                .orElseGet(AiInstalledSkillFileOverrideDO::new);
        override.setInstalledSkillId(installed.getId());
        override.setRelativePath(req.getRelativePath());
        override.setBaseSnapshotId(installed.getSnapshotId());
        override.setBaseContentHash(baseFile.getContentHash());
        override.setOverrideContentHash(contentHash);
        override.setContentType(baseFile.getContentType());
        override.setTextContent(req.getTextContent());
        if (override.getId() == null) {
            overrideMapper.insert(override);
        } else {
            overrideMapper.updateById(override);
        }
    }
}
