package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.framework.common.exception.ServiceException;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 同步 Skill 编辑服务测试，确保本地编辑只以 override 形式存在，不改变远端快照结构。
 */
@ExtendWith(MockitoExtension.class)
class AiInstalledSkillEditServiceImplTest {
    @Mock
    private AiInstalledSkillMapper installedSkillMapper;
    @Mock
    private AiSkillFileSnapshotMapper fileSnapshotMapper;
    @Mock
    private AiInstalledSkillFileOverrideMapper overrideMapper;
    @Mock
    private SkillHashSupport hashSupport;
    @Mock
    private SkillManifestParser manifestParser;
    @InjectMocks
    private AiInstalledSkillEditServiceImpl service;

    /**
     * 编辑同步 Skill 的已有文本文件应写 override，并标记本地已修改。
     */
    @Test
    void saveSyncedOverride_shouldInsertOverrideAndMarkLocalModified() {
        AiInstalledSkillDO installed = syncedInstalled();
        AiSkillFileSnapshotDO baseFile = file("SKILL.md", "old-hash");
        when(installedSkillMapper.selectById(40L)).thenReturn(installed);
        when(fileSnapshotMapper.selectOne(any())).thenReturn(baseFile);
        when(hashSupport.sha256("new".getBytes(StandardCharsets.UTF_8))).thenReturn("new-hash");
        when(overrideMapper.selectByInstalledSkillIdAndPath(40L, "SKILL.md")).thenReturn(Optional.empty());

        service.saveSyncedOverride(req("SKILL.md", "new"));

        assertEquals("LOCAL_MODIFIED", installed.getLocalStatus());
        verify(overrideMapper).insert(any(AiInstalledSkillFileOverrideDO.class));
        verify(installedSkillMapper).updateById(installed);
    }

    /**
     * 同步 Skill 不能新增文件，否则后续远端更新 diff 会失去稳定目录基线。
     */
    @Test
    void saveSyncedOverride_shouldRejectUnknownFile() {
        when(installedSkillMapper.selectById(40L)).thenReturn(syncedInstalled());
        when(fileSnapshotMapper.selectOne(any())).thenReturn(null);

        assertThrows(ServiceException.class, () -> service.saveSyncedOverride(req("new.md", "new")));
    }

    private AdminUpdateInstalledSkillFileReqVO req(String relativePath, String textContent) {
        AdminUpdateInstalledSkillFileReqVO req = new AdminUpdateInstalledSkillFileReqVO();
        req.setInstalledSkillId(40L);
        req.setRelativePath(relativePath);
        req.setTextContent(textContent);
        return req;
    }

    private AiInstalledSkillDO syncedInstalled() {
        AiInstalledSkillDO installed = new AiInstalledSkillDO();
        installed.setId(40L);
        installed.setSnapshotId(100L);
        installed.setOriginType(AiSkillSourceConstants.ORIGIN_SYNCED);
        return installed;
    }

    private AiSkillFileSnapshotDO file(String relativePath, String contentHash) {
        AiSkillFileSnapshotDO file = new AiSkillFileSnapshotDO();
        file.setRelativePath(relativePath);
        file.setContentHash(contentHash);
        file.setStorageType("TEXT");
        file.setContentType("text/markdown");
        file.setIgnored(false);
        return file;
    }
}
