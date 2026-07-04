package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminApplySkillSourceUpdateReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminRollbackSkillSourceReqVO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillEntryDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSourceDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillUpdateApplyDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillUpdateCheckDO;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillEntryMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillFileSnapshotMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillSnapshotMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillSourceMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillUpdateApplyMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillUpdateCheckMapper;
import com.ai.gateway.module.ai.skill.source.dto.GitSkillSourceCheckout;
import com.ai.gateway.module.ai.skill.source.dto.SkillPathSpec;
import com.ai.gateway.module.ai.skill.source.dto.SkillSnapshotBuildResult;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceDiff;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceManifest;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.GitSkillSourceFetcher;
import com.ai.gateway.module.ai.skill.source.support.SkillSnapshotBuilder;
import com.ai.gateway.module.ai.skill.source.support.adapter.SkillSourceAdapter;
import com.ai.gateway.module.ai.skill.source.support.adapter.SkillSourceAdapterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Skill Source 更新服务测试，验证按 Entry 应用和单级回退的运行态切换。
 */
@ExtendWith(MockitoExtension.class)
class AiSkillSourceUpdateServiceImplTest {
    @Mock
    private GitSkillSourceFetcher fetcher;
    @Mock
    private SkillSourceAdapterRegistry adapterRegistry;
    @Mock
    private SkillSourceAdapter adapter;
    @Mock
    private SkillSnapshotBuilder builder;
    @Mock
    private AiSkillSourceMapper sourceMapper;
    @Mock
    private AiSkillEntryMapper entryMapper;
    @Mock
    private AiSkillSnapshotMapper snapshotMapper;
    @Mock
    private AiSkillFileSnapshotMapper fileSnapshotMapper;
    @Mock
    private AiInstalledSkillMapper installedSkillMapper;
    @Mock
    private AiSkillUpdateCheckMapper updateCheckMapper;
    @Mock
    private AiSkillUpdateApplyMapper updateApplyMapper;
    @InjectMocks
    private AiSkillSourceUpdateServiceImpl service;

    /**
     * 更新检查只写候选快照和 diff 元数据，不应直接切换已安装 Skill 的运行态快照。
     */
    @Test
    void checkUpdate_shouldPersistCandidateSnapshotAndReturnDiff() {
        AiSkillSourceDO source = source();
        GitSkillSourceCheckout checkout = checkout();
        AiSkillEntryDO currentEntry = entry(20L, 100L, 40L);
        currentEntry.setEntryKey("brainstorming");
        SkillSnapshotBuildResult buildResult = buildResult();
        when(sourceMapper.selectById(10L)).thenReturn(source);
        when(fetcher.checkoutPublicRepo(source.getRepoUrl(), source.getBranchOrTag())).thenReturn(checkout);
        when(adapterRegistry.select(checkout.getCheckoutPath())).thenReturn(new SkillSourceAdapterRegistry.AdapterSelection(manifest(), adapter));
        when(adapter.discover(checkout.getCheckoutPath(), manifest())).thenReturn(List.of(spec()));
        when(builder.build(any())).thenReturn(buildResult);
        when(entryMapper.selectListBySourceId(10L)).thenReturn(List.of(currentEntry));
        when(snapshotMapper.selectById(100L)).thenReturn(snapshot(100L, "old-dir", "old-tree"));
        when(fileSnapshotMapper.selectListBySnapshotId(100L)).thenReturn(List.of(file("SKILL.md", "old-main")));
        when(fileSnapshotMapper.selectListBySnapshotId(null)).thenReturn(List.of(file("SKILL.md", "new-main")));

        SkillSourceDiff diff = service.checkUpdate(10L);

        assertTrue(diff.isUpdateAvailable());
        assertEquals("new-commit", diff.getTargetCommitSha());
        assertEquals(AiSkillSourceConstants.STATUS_UPDATE_AVAILABLE, source.getScanStatus());
        assertEquals(AiSkillSourceConstants.STATUS_UPDATE_AVAILABLE, currentEntry.getUpdateStatus());
        assertEquals(1, diff.getEntries().size());
        assertEquals("MODIFIED", diff.getEntries().getFirst().getFiles().getFirst().getChangeType());
        verify(snapshotMapper).insert(any(AiSkillSnapshotDO.class));
        verify(fileSnapshotMapper).insert(any(AiSkillFileSnapshotDO.class));
        verify(updateCheckMapper).insert(any(AiSkillUpdateCheckDO.class));
        verify(sourceMapper).updateById(source);
        verify(entryMapper).updateById(currentEntry);
    }

    /**
     * 应用更新应把当前 snapshot 保存为 previousSnapshotId，再切到候选快照。
     */
    @Test
    void applyUpdate_shouldMoveCurrentSnapshotToPreviousSnapshot() {
        AiSkillEntryDO entry = entry(20L, 30L, 40L);
        AiInstalledSkillDO installed = installed(40L, 100L, null);
        when(entryMapper.selectById(20L)).thenReturn(entry);
        when(installedSkillMapper.selectById(40L)).thenReturn(installed);
        when(snapshotMapper.selectById(30L)).thenReturn(snapshot(30L, "new-hash"));

        service.applyUpdate(applyReq(20L));

        assertEquals(100L, installed.getPreviousSnapshotId());
        assertEquals(30L, installed.getSnapshotId());
        verify(installedSkillMapper).updateById(installed);
        verify(updateApplyMapper).insert(any(AiSkillUpdateApplyDO.class));
    }

    /**
     * 回退应以整个 InstalledSkill 为单位切回 previousSnapshotId。
     */
    @Test
    void rollback_shouldSwitchToPreviousSnapshot() {
        AiInstalledSkillDO installed = installed(40L, 200L, 100L);
        when(installedSkillMapper.selectById(40L)).thenReturn(installed);

        service.rollback(rollbackReq(40L));

        assertEquals(100L, installed.getSnapshotId());
        assertEquals(200L, installed.getPreviousSnapshotId());
        verify(installedSkillMapper).updateById(installed);
    }

    private AdminApplySkillSourceUpdateReqVO applyReq(Long entryId) {
        AdminApplySkillSourceUpdateReqVO req = new AdminApplySkillSourceUpdateReqVO();
        req.setSourceId(10L);
        req.setTargetCommitSha("abc123");
        req.setEntryIds(List.of(entryId));
        return req;
    }

    private AdminRollbackSkillSourceReqVO rollbackReq(Long installedSkillId) {
        AdminRollbackSkillSourceReqVO req = new AdminRollbackSkillSourceReqVO();
        req.setInstalledSkillId(installedSkillId);
        return req;
    }

    private AiSkillEntryDO entry(Long id, Long latestSnapshotId, Long installedSkillId) {
        AiSkillEntryDO entry = new AiSkillEntryDO();
        entry.setId(id);
        entry.setSourceId(10L);
        entry.setLatestSnapshotId(latestSnapshotId);
        entry.setInstalledSkillId(installedSkillId);
        entry.setUpdateStatus(AiSkillSourceConstants.STATUS_UPDATE_AVAILABLE);
        return entry;
    }

    private AiInstalledSkillDO installed(Long id, Long snapshotId, Long previousSnapshotId) {
        AiInstalledSkillDO installed = new AiInstalledSkillDO();
        installed.setId(id);
        installed.setSnapshotId(snapshotId);
        installed.setPreviousSnapshotId(previousSnapshotId);
        return installed;
    }

    private AiSkillSnapshotDO snapshot(Long id, String directoryHash) {
        AiSkillSnapshotDO snapshot = new AiSkillSnapshotDO();
        snapshot.setId(id);
        snapshot.setDirectoryHash(directoryHash);
        snapshot.setSourceTreeHash(directoryHash);
        snapshot.setSnapshotStatus("VALID");
        return snapshot;
    }

    private AiSkillSnapshotDO snapshot(Long id, String directoryHash, String sourceTreeHash) {
        AiSkillSnapshotDO snapshot = new AiSkillSnapshotDO();
        snapshot.setId(id);
        snapshot.setDirectoryHash(directoryHash);
        snapshot.setSourceTreeHash(sourceTreeHash);
        snapshot.setSnapshotStatus("VALID");
        return snapshot;
    }

    private AiSkillSourceDO source() {
        AiSkillSourceDO source = new AiSkillSourceDO();
        source.setId(10L);
        source.setSourceType(AiSkillSourceConstants.SOURCE_GITHUB);
        source.setRepoUrl("https://github.com/example/repo.git");
        source.setBranchOrTag("main");
        source.setCurrentCommitSha("old-commit");
        return source;
    }

    private GitSkillSourceCheckout checkout() {
        GitSkillSourceCheckout checkout = new GitSkillSourceCheckout();
        checkout.setCheckoutPath(Path.of("/tmp/repo"));
        checkout.setCommitSha("new-commit");
        return checkout;
    }

    private SkillSourceManifest manifest() {
        SkillSourceManifest manifest = new SkillSourceManifest();
        manifest.setManifestType(AiSkillSourceConstants.MANIFEST_NONE);
        manifest.setAdapterType(AiSkillSourceConstants.ADAPTER_RECURSIVE_SCAN);
        return manifest;
    }

    private SkillPathSpec spec() {
        SkillPathSpec spec = new SkillPathSpec();
        spec.setRelativePath("skills/brainstorming");
        spec.setSource("test");
        return spec;
    }

    private SkillSnapshotBuildResult buildResult() {
        SkillSnapshotBuildResult result = new SkillSnapshotBuildResult();
        SkillSnapshotBuildResult.EntryBuildResult entryResult = new SkillSnapshotBuildResult.EntryBuildResult();
        AiSkillEntryDO entry = entry(null, null, null);
        entry.setEntryKey("brainstorming");
        entry.setIssueStatus(AiSkillSourceConstants.ISSUE_VALID);
        entry.setDeclaredVersion("1.1.0");
        entryResult.setEntry(entry);
        entryResult.setSnapshot(snapshot(null, "new-dir", "new-tree"));
        entryResult.setFiles(List.of(file("SKILL.md", "new-main")));
        result.setEntries(List.of(entryResult));
        return result;
    }

    private AiSkillFileSnapshotDO file(String relativePath, String contentHash) {
        AiSkillFileSnapshotDO file = new AiSkillFileSnapshotDO();
        file.setRelativePath(relativePath);
        file.setContentHash(contentHash);
        return file;
    }
}
