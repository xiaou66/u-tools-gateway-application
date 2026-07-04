package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.skill.source.controller.app.vo.AppSkillRuntimeManifestRespVO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillFileOverrideDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillFileOverrideMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillFileSnapshotMapper;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.SkillHashSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * Runtime Manifest 服务测试，验证下发内容只包含运行态可读文件引用。
 */
@ExtendWith(MockitoExtension.class)
class AiSkillRuntimeManifestServiceImplTest {
    @Mock
    private AiInstalledSkillMapper installedSkillMapper;
    @Mock
    private AiSkillFileSnapshotMapper fileSnapshotMapper;
    @Mock
    private AiInstalledSkillFileOverrideMapper overrideMapper;
    @Mock
    private SkillHashSupport hashSupport;
    @InjectMocks
    private AiSkillRuntimeManifestServiceImpl service;

    /**
     * Manifest 应排除冲突 Skill，并把 SYNCED override 的 hash/contentRef 合成到文件项。
     */
    @Test
    void getManifest_shouldApplyOverrideAndExcludeConflictSkill() {
        AiInstalledSkillDO synced = installed(40L, "skill.synced", AiSkillSourceConstants.ORIGIN_SYNCED, null);
        AiInstalledSkillDO conflict = installed(41L, "skill.conflict", AiSkillSourceConstants.ORIGIN_SYNCED,
                AiSkillSourceConstants.STATUS_CONFLICT);
        when(installedSkillMapper.selectEnabledList()).thenReturn(List.of(synced, conflict));
        when(fileSnapshotMapper.selectListBySnapshotId(100L)).thenReturn(List.of(file(100L, "SKILL.md", "old-hash", "old", true)));
        when(overrideMapper.selectListByInstalledSkillId(40L)).thenReturn(List.of(override()));
        when(hashSupport.sha256("ctx".getBytes(StandardCharsets.UTF_8))).thenReturn("ctx-hash");
        when(hashSupport.sha256("SKILL.md:new-hash".getBytes(StandardCharsets.UTF_8))).thenReturn("dir-hash");
        when(hashSupport.sha256("ctx-hash:skill-runtime-policy-v1:skill.synced:dir-hash".getBytes(StandardCharsets.UTF_8)))
                .thenReturn("etag");

        AppSkillRuntimeManifestRespVO manifest = service.getManifest("ctx");

        assertEquals("etag", manifest.getManifestEtag());
        assertNotNull(manifest.getExpiresAt());
        assertNotNull(manifest.getRevalidateAfter());
        assertEquals("skill-runtime-policy-v1", manifest.getPolicyVersion());
        assertEquals(1, manifest.getSkills().size());
        assertEquals("new-hash", manifest.getSkills().getFirst().getFiles().getFirst().getContentHash());
        assertEquals("override:90", manifest.getSkills().getFirst().getFiles().getFirst().getContentRef());
    }

    /**
     * contentRef 应解析为文件字节，Runtime 本地可按 hash 做缓存和校验。
     */
    @Test
    void getFile_shouldResolveSnapshotContentRef() {
        when(fileSnapshotMapper.selectListBySnapshotId(100L)).thenReturn(List.of(file(100L, "SKILL.md", "hash", "body", true)));

        assertArrayEquals("body".getBytes(StandardCharsets.UTF_8), service.getFile("snapshot:100:SKILL.md"));
    }

    /**
     * 忽略或报告型文件不能通过 Runtime 文件 API 读取。
     */
    @Test
    void getFile_shouldRejectNonRuntimeFile() {
        when(fileSnapshotMapper.selectListBySnapshotId(100L)).thenReturn(List.of(file(100L, "notes.txt", "hash", "body", false)));

        assertThrows(ServiceException.class, () -> service.getFile("snapshot:100:notes.txt"));
    }

    private AiInstalledSkillDO installed(Long id, String key, String originType, String updateStatus) {
        AiInstalledSkillDO installed = new AiInstalledSkillDO();
        installed.setId(id);
        installed.setSkillKey(key);
        installed.setName(key);
        installed.setOriginType(originType);
        installed.setSnapshotId(100L);
        installed.setUpdateStatus(updateStatus);
        installed.setStatus(1);
        return installed;
    }

    private AiSkillFileSnapshotDO file(Long snapshotId, String path, String hash, String textContent, boolean runtimeIncluded) {
        AiSkillFileSnapshotDO file = new AiSkillFileSnapshotDO();
        file.setSnapshotId(snapshotId);
        file.setRelativePath(path);
        file.setContentHash(hash);
        file.setTextContent(textContent);
        file.setSizeBytes((long) textContent.length());
        file.setContentType("text/markdown");
        file.setExecutable(false);
        file.setRuntimeIncluded(runtimeIncluded);
        return file;
    }

    private AiInstalledSkillFileOverrideDO override() {
        AiInstalledSkillFileOverrideDO override = new AiInstalledSkillFileOverrideDO();
        override.setId(90L);
        override.setInstalledSkillId(40L);
        override.setRelativePath("SKILL.md");
        override.setOverrideContentHash("new-hash");
        override.setContentType("text/markdown");
        override.setTextContent("new");
        return override;
    }
}
