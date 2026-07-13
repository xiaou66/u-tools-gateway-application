package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminCreateSkillDraftReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminUpsertSkillDraftFileReqVO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillDraftDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillDraftFileDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillDraftFileMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillDraftMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillFileSnapshotMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillSnapshotMapper;
import com.ai.gateway.module.ai.skill.source.dto.SkillManifest;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.SkillHashSupport;
import com.ai.gateway.module.ai.skill.source.support.SkillManifestParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 自建 Skill 草稿服务测试，验证草稿编辑和发布运行态切换相互隔离。
 */
@ExtendWith(MockitoExtension.class)
class AiSkillDraftServiceImplTest {
    @Mock
    private AiInstalledSkillMapper installedSkillMapper;
    @Mock
    private AiSkillDraftMapper draftMapper;
    @Mock
    private AiSkillDraftFileMapper draftFileMapper;
    @Mock
    private AiSkillSnapshotMapper snapshotMapper;
    @Mock
    private AiSkillFileSnapshotMapper fileSnapshotMapper;
    @Mock
    private SkillHashSupport hashSupport;
    @Mock
    private SkillManifestParser manifestParser;
    @InjectMocks
    private AiSkillDraftServiceImpl service;

    /**
     * 创建草稿只写 draft，不应改变当前运行态快照。
     */
    @Test
    void createDraft_shouldNotChangeInstalledSnapshot() {
        AiInstalledSkillDO installed = customInstalled();
        when(installedSkillMapper.selectById(40L)).thenReturn(installed);
        when(draftMapper.selectActiveByInstalledSkillId(40L)).thenReturn(Optional.empty());

        service.createDraft(createReq());

        assertEquals(100L, installed.getSnapshotId());
        verify(draftMapper).insert(any(AiSkillDraftDO.class));
        verify(installedSkillMapper, never()).updateById(any(AiInstalledSkillDO.class));
    }

    /**
     * 发布有效草稿应生成新快照，并把运行态指针切到新快照。
     */
    @Test
    void publishDraft_shouldCreateSnapshotAndSwitchInstalledSnapshot() {
        AiInstalledSkillDO installed = customInstalled();
        AiSkillDraftDO draft = draft();
        when(draftMapper.selectById(70L)).thenReturn(draft);
        when(installedSkillMapper.selectById(40L)).thenReturn(installed);
        when(fileSnapshotMapper.selectListBySnapshotId(100L)).thenReturn(List.of(file("SKILL.md", "old-hash", "old")));
        when(draftFileMapper.selectListByDraftId(70L)).thenReturn(List.of(draftFile("SKILL.md", "new-hash", "new")));
        when(manifestParser.parse("SKILL.md", "new")).thenReturn(manifest());
        when(hashSupport.directoryHash(any())).thenReturn("dir-hash");
        when(hashSupport.sourceTreeHash(any())).thenReturn("tree-hash");

        service.publishDraft(70L);

        assertEquals(100L, installed.getPreviousSnapshotId());
        verify(snapshotMapper).insert(any(AiSkillSnapshotDO.class));
        verify(fileSnapshotMapper).insert(any(AiSkillFileSnapshotDO.class));
        verify(installedSkillMapper).updateById(installed);
        verify(draftMapper).updateById(draft);
    }

    /**
     * 按运行态 Skill 发布必须复用已有活跃草稿，不得为 publish-only 身份创建编辑态。
     */
    @Test
    void publishActiveDraft_shouldPublishExistingDraftWithoutCreatingOne() {
        AiInstalledSkillDO installed = customInstalled();
        AiSkillDraftDO draft = draft();
        when(installedSkillMapper.selectById(40L)).thenReturn(installed);
        when(draftMapper.selectActiveByInstalledSkillId(40L)).thenReturn(Optional.of(draft));
        stubPublish(draft);

        service.publishActiveDraft(40L);

        verify(draftMapper, never()).insert(any(AiSkillDraftDO.class));
        verify(snapshotMapper).insert(any(AiSkillSnapshotDO.class));
        verify(installedSkillMapper).updateById(installed);
        verify(draftMapper).updateById(draft);
    }

    /**
     * 没有 DRAFT 状态活跃草稿时必须明确失败，不能静默创建或发布空目录。
     */
    @Test
    void publishActiveDraft_shouldRejectMissingActiveDraft() {
        when(installedSkillMapper.selectById(40L)).thenReturn(customInstalled());
        when(draftMapper.selectActiveByInstalledSkillId(40L)).thenReturn(Optional.empty());

        ServiceException error = assertThrows(ServiceException.class, () -> service.publishActiveDraft(40L));

        assertEquals("自建 Skill 不存在可发布的活跃草稿", error.getMessage());
        verify(draftMapper, never()).insert(any(AiSkillDraftDO.class));
        verify(snapshotMapper, never()).insert(any(AiSkillSnapshotDO.class));
    }

    /**
     * 同步来源 Skill 不能借发布权限进入自建草稿发布流程。
     */
    @Test
    void publishActiveDraft_shouldRejectSyncedSkill() {
        AiInstalledSkillDO installed = customInstalled();
        installed.setOriginType(AiSkillSourceConstants.ORIGIN_SYNCED);
        when(installedSkillMapper.selectById(40L)).thenReturn(installed);

        ServiceException error = assertThrows(ServiceException.class, () -> service.publishActiveDraft(40L));

        assertEquals("只有自建 Skill 可以发布活跃草稿", error.getMessage());
        verify(draftMapper, never()).selectActiveByInstalledSkillId(40L);
    }

    /** 为发布测试准备基础快照、草稿文件和清单解析结果。 */
    private void stubPublish(AiSkillDraftDO draft) {
        when(fileSnapshotMapper.selectListBySnapshotId(draft.getBaseSnapshotId()))
                .thenReturn(List.of(file("SKILL.md", "old-hash", "old")));
        when(draftFileMapper.selectListByDraftId(draft.getId()))
                .thenReturn(List.of(draftFile("SKILL.md", "new-hash", "new")));
        when(manifestParser.parse("SKILL.md", "new")).thenReturn(manifest());
        when(hashSupport.directoryHash(any())).thenReturn("dir-hash");
        when(hashSupport.sourceTreeHash(any())).thenReturn("tree-hash");
    }

    private AdminCreateSkillDraftReqVO createReq() {
        AdminCreateSkillDraftReqVO req = new AdminCreateSkillDraftReqVO();
        req.setInstalledSkillId(40L);
        req.setOrigin("AI_GENERATED");
        return req;
    }

    @SuppressWarnings("unused")
    private AdminUpsertSkillDraftFileReqVO upsertReq() {
        AdminUpsertSkillDraftFileReqVO req = new AdminUpsertSkillDraftFileReqVO();
        req.setDraftId(70L);
        req.setRelativePath("SKILL.md");
        req.setTextContent("new");
        return req;
    }

    private AiInstalledSkillDO customInstalled() {
        AiInstalledSkillDO installed = new AiInstalledSkillDO();
        installed.setId(40L);
        installed.setSnapshotId(100L);
        installed.setOriginType(AiSkillSourceConstants.ORIGIN_CUSTOM);
        return installed;
    }

    private AiSkillDraftDO draft() {
        AiSkillDraftDO draft = new AiSkillDraftDO();
        draft.setId(70L);
        draft.setInstalledSkillId(40L);
        draft.setBaseSnapshotId(100L);
        draft.setDraftStatus("DRAFT");
        return draft;
    }

    private AiSkillFileSnapshotDO file(String path, String hash, String textContent) {
        AiSkillFileSnapshotDO file = new AiSkillFileSnapshotDO();
        file.setRelativePath(path);
        file.setContentHash(hash);
        file.setTextContent(textContent);
        file.setStorageType("TEXT");
        file.setRuntimeIncluded(true);
        file.setHashRole(AiSkillSourceConstants.HASH_ROLE_DIRECTORY);
        return file;
    }

    private AiSkillDraftFileDO draftFile(String path, String hash, String textContent) {
        AiSkillDraftFileDO file = new AiSkillDraftFileDO();
        file.setDraftId(70L);
        file.setRelativePath(path);
        file.setOperation("UPSERT");
        file.setContentType("text/markdown");
        file.setTextContent(textContent);
        file.setContentHash(hash);
        return file;
    }

    private SkillManifest manifest() {
        SkillManifest manifest = new SkillManifest();
        manifest.setName("custom-skill");
        manifest.setDescription("desc");
        manifest.setVersion("1.0.0");
        return manifest;
    }
}
