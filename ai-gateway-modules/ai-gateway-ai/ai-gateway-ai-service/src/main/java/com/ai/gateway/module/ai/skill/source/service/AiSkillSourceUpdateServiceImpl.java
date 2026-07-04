package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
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
import com.ai.gateway.module.ai.skill.source.dto.SkillEntryDiff;
import com.ai.gateway.module.ai.skill.source.dto.SkillFileDiff;
import com.ai.gateway.module.ai.skill.source.dto.SkillPathSpec;
import com.ai.gateway.module.ai.skill.source.dto.SkillSnapshotBuildCommand;
import com.ai.gateway.module.ai.skill.source.dto.SkillSnapshotBuildResult;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceDiff;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.GitSkillSourceFetcher;
import com.ai.gateway.module.ai.skill.source.support.SkillSnapshotBuilder;
import com.ai.gateway.module.ai.skill.source.support.adapter.SkillSourceAdapterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * Skill Source 更新服务实现，第一版聚焦按 Entry 应用和单级回退。
 */
@Service
@RequiredArgsConstructor
public class AiSkillSourceUpdateServiceImpl implements AiSkillSourceUpdateService {
    private final GitSkillSourceFetcher fetcher;
    private final SkillSourceAdapterRegistry adapterRegistry;
    private final SkillSnapshotBuilder builder;
    private final AiSkillSourceMapper sourceMapper;
    private final AiSkillEntryMapper entryMapper;
    private final AiSkillSnapshotMapper snapshotMapper;
    private final AiSkillFileSnapshotMapper fileSnapshotMapper;
    private final AiInstalledSkillMapper installedSkillMapper;
    private final AiSkillUpdateCheckMapper updateCheckMapper;
    private final AiSkillUpdateApplyMapper updateApplyMapper;

    /** 检查来源更新，只生成候选快照和 diff 元数据，不修改运行态 InstalledSkill。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SkillSourceDiff checkUpdate(Long sourceId) {
        AiSkillSourceDO source = source(sourceId);
        GitSkillSourceCheckout checkout = fetcher.checkoutPublicRepo(source.getRepoUrl(), source.getBranchOrTag());
        SkillSourceAdapterRegistry.AdapterSelection selection = adapterRegistry.select(checkout.getCheckoutPath());
        List<SkillPathSpec> pathSpecs = selection.adapter().discover(checkout.getCheckoutPath(), selection.manifest());
        SkillSnapshotBuildResult result = builder.build(buildCommand(sourceId, checkout, pathSpecs));
        SkillSourceDiff diff = sourceDiff(source, checkout);
        Map<String, AiSkillEntryDO> currentEntries = entriesByKey(sourceId);
        for (SkillSnapshotBuildResult.EntryBuildResult candidate : result.getEntries().stream().filter(this::validEntry).toList()) {
            SkillEntryDiff entryDiff = persistCandidate(source, candidate, currentEntries.remove(candidate.getEntryKey()));
            if (!AiSkillSourceConstants.STATUS_CURRENT.equals(entryDiff.getStatus())) {
                diff.getEntries().add(entryDiff);
            }
        }
        currentEntries.values().stream()
                .sorted(Comparator.comparing(AiSkillEntryDO::getEntryKey))
                .map(this::removedEntryDiff)
                .forEach(diff.getEntries()::add);
        diff.setUpdateAvailable(!diff.getEntries().isEmpty());
        persistCheckRecord(source, checkout, diff);
        source.setLatestCommitSha(checkout.getCommitSha());
        source.setLatestCommitSha(checkout.getCommitSha());
        source.setManifestType(selection.manifest().getManifestType());
        source.setManifestPath(selection.manifest().getManifestPath());
        source.setAdapterType(selection.manifest().getAdapterType());
        source.setScanStatus(diff.isUpdateAvailable()
                ? AiSkillSourceConstants.STATUS_UPDATE_AVAILABLE : AiSkillSourceConstants.STATUS_CURRENT);
        source.setLastCheckedAt(LocalDateTime.now());
        sourceMapper.updateById(source);
        return diff;
    }

    /** 按 Entry 应用候选快照，成功后更新运行态当前和上一版指针。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyUpdate(AdminApplySkillSourceUpdateReqVO req) {
        for (Long entryId : req.getEntryIds()) {
            applyEntry(req, entryId);
        }
    }

    /** 单级回退运行态 Skill。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollback(AdminRollbackSkillSourceReqVO req) {
        AiInstalledSkillDO installed = installedSkill(req.getInstalledSkillId());
        if (installed.getPreviousSnapshotId() == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "没有可回退的 Skill 版本");
        }
        Long current = installed.getSnapshotId();
        installed.setSnapshotId(installed.getPreviousSnapshotId());
        installed.setPreviousSnapshotId(current);
        installed.setLastRollbackAt(LocalDateTime.now());
        installedSkillMapper.updateById(installed);
        updateApplyMapper.insert(rollbackRecord(installed, current));
    }

    private void applyEntry(AdminApplySkillSourceUpdateReqVO req, Long entryId) {
        AiSkillEntryDO entry = entry(entryId);
        AiInstalledSkillDO installed = installedSkill(entry.getInstalledSkillId());
        AiSkillSnapshotDO snapshot = snapshot(entry.getLatestSnapshotId());
        Long previous = installed.getSnapshotId();
        installed.setPreviousSnapshotId(previous);
        installed.setSnapshotId(snapshot.getId());
        installed.setLastAppliedAt(LocalDateTime.now());
        installedSkillMapper.updateById(installed);
        updateApplyMapper.insert(applyRecord(req, entry, previous, snapshot.getId()));
    }

    private AiSkillSourceDO source(Long sourceId) {
        AiSkillSourceDO source = sourceMapper.selectById(sourceId);
        if (source == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill Source 不存在");
        }
        if (!AiSkillSourceConstants.SOURCE_GITHUB.equals(source.getSourceType())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "当前只支持 GitHub 来源检查更新");
        }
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

    private boolean validEntry(SkillSnapshotBuildResult.EntryBuildResult candidate) {
        return AiSkillSourceConstants.ISSUE_VALID.equals(candidate.getEntry().getIssueStatus())
                && candidate.getSnapshot() != null;
    }

    private SkillSourceDiff sourceDiff(AiSkillSourceDO source, GitSkillSourceCheckout checkout) {
        SkillSourceDiff diff = new SkillSourceDiff();
        diff.setSourceId(source.getId());
        diff.setCurrentCommitSha(source.getCurrentCommitSha());
        diff.setTargetCommitSha(checkout.getCommitSha());
        return diff;
    }

    private Map<String, AiSkillEntryDO> entriesByKey(Long sourceId) {
        return entryMapper.selectListBySourceId(sourceId).stream()
                .collect(Collectors.toMap(AiSkillEntryDO::getEntryKey, Function.identity()));
    }

    private SkillEntryDiff persistCandidate(
            AiSkillSourceDO source, SkillSnapshotBuildResult.EntryBuildResult candidate, AiSkillEntryDO current) {
        if (current == null) {
            return persistNewEntry(source, candidate);
        }
        AiSkillSnapshotDO currentSnapshot = snapshot(current.getLatestSnapshotId());
        AiSkillSnapshotDO candidateSnapshot = candidate.getSnapshot();
        if (currentSnapshot.getDirectoryHash().equals(candidateSnapshot.getDirectoryHash())
                && currentSnapshot.getSourceTreeHash().equals(candidateSnapshot.getSourceTreeHash())) {
            return unchangedEntryDiff(current);
        }
        persistSnapshot(current, candidate);
        current.setLatestSnapshotId(candidateSnapshot.getId());
        current.setUpdateStatus(AiSkillSourceConstants.STATUS_UPDATE_AVAILABLE);
        current.setDeclaredVersion(candidate.getEntry().getDeclaredVersion());
        current.setDescription(candidate.getEntry().getDescription());
        entryMapper.updateById(current);
        return changedEntryDiff(current, currentSnapshot.getId(), candidateSnapshot.getId());
    }

    private SkillEntryDiff persistNewEntry(AiSkillSourceDO source, SkillSnapshotBuildResult.EntryBuildResult candidate) {
        AiSkillEntryDO entry = candidate.getEntry();
        entry.setSourceId(source.getId());
        entry.setUpdateStatus(AiSkillSourceConstants.STATUS_UPDATE_AVAILABLE);
        entryMapper.insert(entry);
        persistSnapshot(entry, candidate);
        entry.setLatestSnapshotId(candidate.getSnapshot().getId());
        entryMapper.updateById(entry);
        SkillEntryDiff diff = entryDiff(entry, "ADDED");
        diff.setFiles(fileDiffs(List.of(), candidate.getFiles()));
        return diff;
    }

    private void persistSnapshot(AiSkillEntryDO entry, SkillSnapshotBuildResult.EntryBuildResult candidate) {
        AiSkillSnapshotDO snapshot = candidate.getSnapshot();
        snapshot.setEntryId(entry.getId());
        snapshotMapper.insert(snapshot);
        for (AiSkillFileSnapshotDO file : candidate.getFiles()) {
            file.setSnapshotId(snapshot.getId());
            fileSnapshotMapper.insert(file);
        }
    }

    private SkillEntryDiff changedEntryDiff(AiSkillEntryDO entry, Long currentSnapshotId, Long candidateSnapshotId) {
        SkillEntryDiff diff = entryDiff(entry, AiSkillSourceConstants.STATUS_UPDATE_AVAILABLE);
        diff.setFiles(fileDiffs(fileSnapshotMapper.selectListBySnapshotId(currentSnapshotId),
                fileSnapshotMapper.selectListBySnapshotId(candidateSnapshotId)));
        return diff;
    }

    private SkillEntryDiff unchangedEntryDiff(AiSkillEntryDO entry) {
        if (!AiSkillSourceConstants.STATUS_CURRENT.equals(entry.getUpdateStatus())) {
            entry.setUpdateStatus(AiSkillSourceConstants.STATUS_CURRENT);
            entryMapper.updateById(entry);
        }
        return entryDiff(entry, AiSkillSourceConstants.STATUS_CURRENT);
    }

    private SkillEntryDiff removedEntryDiff(AiSkillEntryDO entry) {
        entry.setUpdateStatus(AiSkillSourceConstants.STATUS_UPSTREAM_REMOVED);
        entryMapper.updateById(entry);
        return entryDiff(entry, AiSkillSourceConstants.STATUS_UPSTREAM_REMOVED);
    }

    private SkillEntryDiff entryDiff(AiSkillEntryDO entry, String status) {
        SkillEntryDiff diff = new SkillEntryDiff();
        diff.setEntryId(entry.getId());
        diff.setEntryKey(entry.getEntryKey());
        diff.setStatus(status);
        return diff;
    }

    private List<SkillFileDiff> fileDiffs(List<AiSkillFileSnapshotDO> oldFiles, List<AiSkillFileSnapshotDO> newFiles) {
        Map<String, AiSkillFileSnapshotDO> oldByPath = filesByPath(oldFiles);
        Map<String, AiSkillFileSnapshotDO> newByPath = filesByPath(newFiles);
        List<String> paths = new ArrayList<>(oldByPath.keySet());
        paths.addAll(newByPath.keySet().stream().filter(path -> !oldByPath.containsKey(path)).toList());
        return paths.stream().sorted()
                .map(path -> fileDiff(path, oldByPath.get(path), newByPath.get(path)))
                .filter(diff -> diff != null)
                .toList();
    }

    private Map<String, AiSkillFileSnapshotDO> filesByPath(List<AiSkillFileSnapshotDO> files) {
        return files.stream().collect(Collectors.toMap(AiSkillFileSnapshotDO::getRelativePath, Function.identity()));
    }

    private SkillFileDiff fileDiff(String path, AiSkillFileSnapshotDO oldFile, AiSkillFileSnapshotDO newFile) {
        if (oldFile != null && newFile != null && oldFile.getContentHash().equals(newFile.getContentHash())) {
            return null;
        }
        SkillFileDiff diff = new SkillFileDiff();
        diff.setRelativePath(path);
        diff.setOldHash(oldFile == null ? null : oldFile.getContentHash());
        diff.setNewHash(newFile == null ? null : newFile.getContentHash());
        diff.setChangeType(changeType(oldFile, newFile));
        return diff;
    }

    private String changeType(AiSkillFileSnapshotDO oldFile, AiSkillFileSnapshotDO newFile) {
        if (oldFile == null) {
            return "ADDED";
        }
        if (newFile == null) {
            return "DELETED";
        }
        return "MODIFIED";
    }

    private void persistCheckRecord(AiSkillSourceDO source, GitSkillSourceCheckout checkout, SkillSourceDiff diff) {
        AiSkillUpdateCheckDO record = new AiSkillUpdateCheckDO();
        record.setSourceId(source.getId());
        record.setFromCommitSha(source.getCurrentCommitSha());
        record.setToCommitSha(checkout.getCommitSha());
        record.setStatus(diff.isUpdateAvailable() ? AiSkillSourceConstants.STATUS_UPDATE_AVAILABLE
                : AiSkillSourceConstants.STATUS_CURRENT);
        record.setSummaryJson(summaryJson(diff));
        record.setCreateTime(LocalDateTime.now());
        updateCheckMapper.insert(record);
    }

    private String summaryJson(SkillSourceDiff diff) {
        return "{\"updateAvailable\":" + diff.isUpdateAvailable() + ",\"entryCount\":" + diff.getEntries().size() + "}";
    }

    private AiSkillEntryDO entry(Long entryId) {
        AiSkillEntryDO entry = entryMapper.selectById(entryId);
        if (entry == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill Entry 不存在");
        }
        if (entry.getInstalledSkillId() == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill Entry 尚未安装");
        }
        return entry;
    }

    private AiInstalledSkillDO installedSkill(Long installedSkillId) {
        AiInstalledSkillDO installed = installedSkillMapper.selectById(installedSkillId);
        if (installed == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "运行态 Skill 不存在");
        }
        return installed;
    }

    private AiSkillSnapshotDO snapshot(Long snapshotId) {
        AiSkillSnapshotDO snapshot = snapshotMapper.selectById(snapshotId);
        if (snapshot == null || !"VALID".equals(snapshot.getSnapshotStatus())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "目标 Skill 快照无效");
        }
        return snapshot;
    }

    private AiSkillUpdateApplyDO applyRecord(
            AdminApplySkillSourceUpdateReqVO req, AiSkillEntryDO entry, Long fromSnapshotId, Long toSnapshotId) {
        AiSkillUpdateApplyDO record = new AiSkillUpdateApplyDO();
        record.setSourceId(req.getSourceId());
        record.setTargetCommitSha(req.getTargetCommitSha());
        record.setOperationType("APPLY_UPDATE");
        record.setApplyStatus("SUCCESS");
        record.setSelectedEntriesJson("[" + entry.getId() + "]");
        record.setResultJson("{\"status\":\"APPLIED\"}");
        record.setFromSnapshotId(fromSnapshotId);
        record.setToSnapshotId(toSnapshotId);
        record.setCreateTime(LocalDateTime.now());
        return record;
    }

    private AiSkillUpdateApplyDO rollbackRecord(AiInstalledSkillDO installed, Long fromSnapshotId) {
        AiSkillUpdateApplyDO record = new AiSkillUpdateApplyDO();
        record.setOperationType("ROLLBACK");
        record.setApplyStatus("SUCCESS");
        record.setFromSnapshotId(fromSnapshotId);
        record.setToSnapshotId(installed.getSnapshotId());
        record.setResultJson("{\"status\":\"APPLIED\"}");
        record.setCreateTime(LocalDateTime.now());
        return record;
    }
}
