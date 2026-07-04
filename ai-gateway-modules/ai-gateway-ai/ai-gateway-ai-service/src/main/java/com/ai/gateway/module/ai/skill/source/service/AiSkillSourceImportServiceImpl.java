package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminImportGithubSkillSourceReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminSkillEntryRespVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminSkillSourceRespVO;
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
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.GitSkillSourceFetcher;
import com.ai.gateway.module.ai.skill.source.support.SkillSnapshotBuilder;
import com.ai.gateway.module.ai.skill.source.support.adapter.SkillSourceAdapterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * Skill Source 导入服务实现，串联 Git 检出、Adapter 发现、快照构建和扫描报告持久化。
 */
@Service
@RequiredArgsConstructor
public class AiSkillSourceImportServiceImpl implements AiSkillSourceImportService {
    private final GitSkillSourceFetcher fetcher;
    private final SkillSourceAdapterRegistry adapterRegistry;
    private final SkillSnapshotBuilder builder;
    private final AiSkillSourceMapper sourceMapper;
    private final AiSkillSourceScanReportMapper scanReportMapper;
    private final AiSkillEntryMapper entryMapper;
    private final AiSkillSnapshotMapper snapshotMapper;
    private final AiSkillFileSnapshotMapper fileSnapshotMapper;
    @SuppressWarnings("unused")
    private final AiInstalledSkillMapper installedSkillMapper;

    /** 导入公开 GitHub 来源，初次导入只保存来源和快照，不默认安装运行态 Skill。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long importGithubSource(AdminImportGithubSkillSourceReqVO req) {
        GitSkillSourceCheckout checkout = fetcher.checkoutPublicRepo(req.getRepoUrl(), req.getBranchOrTag());
        SkillSourceAdapterRegistry.AdapterSelection selection = adapterRegistry.select(checkout.getCheckoutPath());
        List<SkillPathSpec> pathSpecs = selection.adapter().discover(checkout.getCheckoutPath(), selection.manifest());
        AiSkillSourceDO source = source(req, checkout, selection);
        sourceMapper.insert(source);
        SkillSnapshotBuildResult result = builder.build(buildCommand(source.getId(), checkout, pathSpecs));
        persistBuildResult(result);
        AiSkillSourceScanReportDO report = scanReport(source, checkout, selection, result);
        scanReportMapper.insert(report);
        source.setLastScanReportId(report.getId());
        source.setScanStatus(scanStatus(report));
        sourceMapper.updateById(source);
        return source.getId();
    }

    /** 查询来源列表。 */
    @Override
    public List<AdminSkillSourceRespVO> listSources() {
        return sourceMapper.selectEnabledList().stream().map(this::toResp).toList();
    }

    /** 查询来源详情。 */
    @Override
    public AdminSkillSourceRespVO getSource(Long id) {
        AiSkillSourceDO source = sourceMapper.selectById(id);
        if (source == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill Source 不存在");
        }
        return toResp(source);
    }

    /** 查询来源内 Skill Entry 列表。 */
    @Override
    public List<AdminSkillEntryRespVO> listEntries(Long sourceId) {
        if (sourceMapper.selectById(sourceId) == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill Source 不存在");
        }
        return entryMapper.selectListBySourceId(sourceId).stream().map(this::toEntryResp).toList();
    }

    private AiSkillSourceDO source(
            AdminImportGithubSkillSourceReqVO req, GitSkillSourceCheckout checkout,
            SkillSourceAdapterRegistry.AdapterSelection selection) {
        AiSkillSourceDO source = new AiSkillSourceDO();
        source.setSourceKey(req.getSourceKey());
        source.setName(req.getName());
        source.setSourceType(AiSkillSourceConstants.SOURCE_GITHUB);
        source.setRepoUrl(req.getRepoUrl());
        source.setBranchOrTag(req.getBranchOrTag());
        source.setCurrentCommitSha(checkout.getCommitSha());
        source.setLatestCommitSha(checkout.getCommitSha());
        source.setManifestType(selection.manifest().getManifestType());
        source.setManifestPath(selection.manifest().getManifestPath());
        source.setAdapterType(selection.manifest().getAdapterType());
        source.setScanStatus(AiSkillSourceConstants.SCAN_CURRENT);
        source.setLastCheckedAt(java.time.LocalDateTime.now());
        source.setStatus(1);
        return source;
    }

    private SkillSnapshotBuildCommand buildCommand(
            Long sourceId, GitSkillSourceCheckout checkout, List<SkillPathSpec> pathSpecs) {
        SkillSnapshotBuildCommand command = new SkillSnapshotBuildCommand();
        command.setCheckoutPath(checkout.getCheckoutPath());
        command.setSourceId(sourceId);
        command.setCommitSha(checkout.getCommitSha());
        command.setPathSpecs(pathSpecs);
        return command;
    }

    private void persistBuildResult(SkillSnapshotBuildResult result) {
        for (SkillSnapshotBuildResult.EntryBuildResult entryResult : result.getEntries()) {
            AiSkillEntryDO entry = entryResult.getEntry();
            entryMapper.insert(entry);
            if (entryResult.getSnapshot() == null) {
                continue;
            }
            AiSkillSnapshotDO snapshot = entryResult.getSnapshot();
            snapshot.setEntryId(entry.getId());
            snapshotMapper.insert(snapshot);
            entry.setLatestSnapshotId(snapshot.getId());
            entryMapper.updateById(entry);
            for (AiSkillFileSnapshotDO file : entryResult.getFiles()) {
                file.setSnapshotId(snapshot.getId());
                fileSnapshotMapper.insert(file);
            }
        }
    }

    private AiSkillSourceScanReportDO scanReport(
            AiSkillSourceDO source, GitSkillSourceCheckout checkout,
            SkillSourceAdapterRegistry.AdapterSelection selection, SkillSnapshotBuildResult result) {
        AiSkillSourceScanReportDO report = new AiSkillSourceScanReportDO();
        report.setSourceId(source.getId());
        report.setCommitSha(checkout.getCommitSha());
        report.setAdapterType(selection.manifest().getAdapterType());
        report.setManifestType(selection.manifest().getManifestType());
        report.setManifestPath(selection.manifest().getManifestPath());
        report.setValidEntryCount((int) result.getEntries().stream().filter(this::validEntry).count());
        report.setInvalidEntryCount((int) result.getEntries().stream().filter(entry -> !validEntry(entry)).count());
        report.setWarningCount(0);
        report.setReportJson(reportJson(result));
        return report;
    }

    private boolean validEntry(SkillSnapshotBuildResult.EntryBuildResult entry) {
        return AiSkillSourceConstants.ISSUE_VALID.equals(entry.getEntry().getIssueStatus());
    }

    private String scanStatus(AiSkillSourceScanReportDO report) {
        if (report.getValidEntryCount() == 0) {
            return AiSkillSourceConstants.SCAN_INVALID;
        }
        if (report.getInvalidEntryCount() > 0 || report.getWarningCount() > 0) {
            return AiSkillSourceConstants.SCAN_WARNING;
        }
        return AiSkillSourceConstants.SCAN_CURRENT;
    }

    private String reportJson(SkillSnapshotBuildResult result) {
        String issues = result.getEntries().stream()
                .filter(entry -> !validEntry(entry))
                .map(entry -> entry.getEntry().getRelativePath() + ":" + entry.getEntry().getIssueSummary())
                .toList()
                .toString();
        return "{\"issues\":\"" + issues.replace("\"", "'") + "\"}";
    }

    private AdminSkillSourceRespVO toResp(AiSkillSourceDO source) {
        AdminSkillSourceRespVO resp = new AdminSkillSourceRespVO();
        resp.setId(source.getId());
        resp.setSourceKey(source.getSourceKey());
        resp.setName(source.getName());
        resp.setSourceType(source.getSourceType());
        resp.setRepoUrl(source.getRepoUrl());
        resp.setBranchOrTag(source.getBranchOrTag());
        resp.setCurrentCommitSha(source.getCurrentCommitSha());
        resp.setLatestCommitSha(source.getLatestCommitSha());
        resp.setManifestType(source.getManifestType());
        resp.setManifestPath(source.getManifestPath());
        resp.setAdapterType(source.getAdapterType());
        resp.setScanStatus(source.getScanStatus());
        resp.setLastScanReportId(source.getLastScanReportId());
        return resp;
    }

    private AdminSkillEntryRespVO toEntryResp(AiSkillEntryDO entry) {
        AdminSkillEntryRespVO resp = new AdminSkillEntryRespVO();
        resp.setId(entry.getId());
        resp.setSourceId(entry.getSourceId());
        resp.setEntryKey(entry.getEntryKey());
        resp.setName(entry.getName());
        resp.setDescription(entry.getDescription());
        resp.setRelativePath(entry.getRelativePath());
        resp.setDeclaredVersion(entry.getDeclaredVersion());
        resp.setMetadataQuality(entry.getMetadataQuality());
        resp.setIssueStatus(entry.getIssueStatus());
        resp.setIssueSummary(entry.getIssueSummary());
        resp.setLatestSnapshotId(entry.getLatestSnapshotId());
        resp.setInstalledSkillId(entry.getInstalledSkillId());
        resp.setUpdateStatus(entry.getUpdateStatus());
        return resp;
    }
}
