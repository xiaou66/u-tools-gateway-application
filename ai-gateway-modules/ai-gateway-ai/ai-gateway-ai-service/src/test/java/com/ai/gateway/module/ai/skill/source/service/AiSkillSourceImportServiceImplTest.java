package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminImportGithubSkillSourceReqVO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillEntryDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSourceDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSourceScanReportDO;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillEntryMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillFileSnapshotMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillSnapshotMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillSourceMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillSourceScanReportMapper;
import com.ai.gateway.module.ai.skill.source.dto.GitSkillSourceCheckout;
import com.ai.gateway.module.ai.skill.source.dto.SkillPathSpec;
import com.ai.gateway.module.ai.skill.source.dto.SkillSnapshotBuildCommand;
import com.ai.gateway.module.ai.skill.source.dto.SkillSnapshotBuildResult;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceManifest;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.GitSkillSourceFetcher;
import com.ai.gateway.module.ai.skill.source.support.SkillSnapshotBuilder;
import com.ai.gateway.module.ai.skill.source.support.adapter.SkillSourceAdapter;
import com.ai.gateway.module.ai.skill.source.support.adapter.SkillSourceAdapterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Skill Source 导入服务测试，验证 Git 拉取、快照构建和持久化之间的编排边界。
 */
@ExtendWith(MockitoExtension.class)
class AiSkillSourceImportServiceImplTest {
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
    private AiSkillSourceScanReportMapper scanReportMapper;
    @Mock
    private AiSkillEntryMapper entryMapper;
    @Mock
    private AiSkillSnapshotMapper snapshotMapper;
    @Mock
    private AiSkillFileSnapshotMapper fileSnapshotMapper;
    @Mock
    private AiInstalledSkillMapper installedSkillMapper;
    @InjectMocks
    private AiSkillSourceImportServiceImpl service;

    /**
     * 导入公开 GitHub 来源时应保存来源、条目、快照和文件快照，但不默认安装运行态 Skill。
     */
    @Test
    void importGithubSource_shouldPersistSourceEntriesAndSnapshotsWithoutInstallingSkill() {
        when(fetcher.checkoutPublicRepo("https://github.com/example/skills", "main")).thenReturn(checkout());
        when(adapterRegistry.select(Path.of("/tmp/source"))).thenReturn(new SkillSourceAdapterRegistry.AdapterSelection(manifest(), adapter));
        when(adapter.discover(Path.of("/tmp/source"), manifest())).thenReturn(List.of(spec()));
        when(builder.build(any(SkillSnapshotBuildCommand.class))).thenReturn(buildResult());
        doAnswer(invocation -> {
            AiSkillSourceDO source = invocation.getArgument(0, AiSkillSourceDO.class);
            source.setId(10L);
            return 1;
        }).when(sourceMapper).insert(any(AiSkillSourceDO.class));
        doAnswer(invocation -> {
            AiSkillEntryDO entry = invocation.getArgument(0, AiSkillEntryDO.class);
            entry.setId(20L);
            return 1;
        }).when(entryMapper).insert(any(AiSkillEntryDO.class));
        doAnswer(invocation -> {
            AiSkillSnapshotDO snapshot = invocation.getArgument(0, AiSkillSnapshotDO.class);
            snapshot.setId(30L);
            return 1;
        }).when(snapshotMapper).insert(any(AiSkillSnapshotDO.class));
        doAnswer(invocation -> {
            AiSkillSourceScanReportDO report = invocation.getArgument(0, AiSkillSourceScanReportDO.class);
            report.setId(40L);
            return 1;
        }).when(scanReportMapper).insert(any(AiSkillSourceScanReportDO.class));

        Long sourceId = service.importGithubSource(req());

        assertEquals(10L, sourceId);
        ArgumentCaptor<SkillSnapshotBuildCommand> captor = ArgumentCaptor.forClass(SkillSnapshotBuildCommand.class);
        verify(builder).build(captor.capture());
        assertEquals(10L, captor.getValue().getSourceId());
        verify(fileSnapshotMapper).insert(any(AiSkillFileSnapshotDO.class));
        verify(installedSkillMapper, never()).insert(any(AiInstalledSkillDO.class));
    }

    private AdminImportGithubSkillSourceReqVO req() {
        AdminImportGithubSkillSourceReqVO req = new AdminImportGithubSkillSourceReqVO();
        req.setSourceKey("example-skills");
        req.setName("Example Skills");
        req.setRepoUrl("https://github.com/example/skills");
        req.setBranchOrTag("main");
        return req;
    }

    private GitSkillSourceCheckout checkout() {
        GitSkillSourceCheckout checkout = new GitSkillSourceCheckout();
        checkout.setCheckoutPath(Path.of("/tmp/source"));
        checkout.setCommitSha("abc123");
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
        spec.setRelativePath("skills/demo");
        spec.setSource("test");
        return spec;
    }

    private SkillSnapshotBuildResult buildResult() {
        SkillSnapshotBuildResult result = new SkillSnapshotBuildResult();
        SkillSnapshotBuildResult.EntryBuildResult entryResult = new SkillSnapshotBuildResult.EntryBuildResult();
        AiSkillEntryDO entry = new AiSkillEntryDO();
        entry.setEntryKey("demo");
        entry.setIssueStatus(AiSkillSourceConstants.ISSUE_VALID);
        AiSkillSnapshotDO snapshot = new AiSkillSnapshotDO();
        AiSkillFileSnapshotDO file = new AiSkillFileSnapshotDO();
        file.setRelativePath("SKILL.md");
        entryResult.setEntry(entry);
        entryResult.setSnapshot(snapshot);
        entryResult.setFiles(List.of(file));
        result.setEntries(List.of(entryResult));
        return result;
    }
}
