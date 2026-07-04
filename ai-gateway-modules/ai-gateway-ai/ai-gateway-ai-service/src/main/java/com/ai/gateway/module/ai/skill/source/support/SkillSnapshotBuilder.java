package com.ai.gateway.module.ai.skill.source.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillEntryDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dto.SkillFileClassification;
import com.ai.gateway.module.ai.skill.source.dto.SkillManifest;
import com.ai.gateway.module.ai.skill.source.dto.SkillPathSpec;
import com.ai.gateway.module.ai.skill.source.dto.SkillSnapshotBuildCommand;
import com.ai.gateway.module.ai.skill.source.dto.SkillSnapshotBuildResult;
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceFile;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * Skill 快照构建器，负责把 Adapter 发现的 Skill 目录转换为可持久化的条目、快照和文件清单。
 */
@Component
@RequiredArgsConstructor
public class SkillSnapshotBuilder {
    private static final int MAX_FILES_PER_SKILL = 200;
    private static final long MAX_SKILL_BYTES = 5L * 1024L * 1024L;

    private final SkillManifestParser manifestParser;
    private final SkillFileClassifier fileClassifier;
    private final SkillHashSupport hashSupport;
    private final SkillEntryKeySupport keySupport;

    /** 构建 Adapter 输出路径对应的 Skill 快照集合。 */
    public SkillSnapshotBuildResult build(SkillSnapshotBuildCommand command) {
        SkillSnapshotBuildResult result = new SkillSnapshotBuildResult();
        Set<String> seenKeys = new HashSet<>();
        command.getPathSpecs().stream()
                .sorted(Comparator.comparing(SkillPathSpec::getRelativePath))
                .forEach(spec -> result.getEntries().add(buildEntry(command, spec, seenKeys)));
        return result;
    }

    private SkillSnapshotBuildResult.EntryBuildResult buildEntry(
            SkillSnapshotBuildCommand command, SkillPathSpec spec, Set<String> seenKeys) {
        Path entryPath = command.getCheckoutPath().resolve(spec.getRelativePath());
        if (!Files.isDirectory(entryPath)) {
            return invalidEntry(command, spec, "Skill 目录不存在");
        }
        if (!Files.exists(entryPath.resolve("SKILL.md"))) {
            return invalidEntry(command, spec, "Skill 目录缺少 SKILL.md");
        }
        try {
            SkillManifest manifest = manifestParser.parse(spec.getRelativePath() + "/SKILL.md",
                    Files.readString(entryPath.resolve("SKILL.md"), StandardCharsets.UTF_8));
            SkillSnapshotBuildResult.EntryBuildResult result = new SkillSnapshotBuildResult.EntryBuildResult();
            result.setEntry(entry(command, spec, entryPath, manifest, seenKeys));
            result.setFiles(files(entryPath));
            result.setSnapshot(snapshot(command, manifest, result.getFiles()));
            return result;
        } catch (IOException ex) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill 目录读取失败");
        }
    }

    private SkillSnapshotBuildResult.EntryBuildResult invalidEntry(
            SkillSnapshotBuildCommand command, SkillPathSpec spec, String summary) {
        SkillSnapshotBuildResult.EntryBuildResult result = new SkillSnapshotBuildResult.EntryBuildResult();
        AiSkillEntryDO entry = new AiSkillEntryDO();
        entry.setSourceId(command.getSourceId());
        entry.setEntryKey(keySupport.fromRelativePath(spec.getRelativePath()));
        entry.setRelativePath(spec.getRelativePath());
        entry.setName(spec.getRelativePath());
        entry.setMetadataQuality(AiSkillSourceConstants.ISSUE_INVALID);
        entry.setIssueStatus(AiSkillSourceConstants.ISSUE_INVALID);
        entry.setIssueSummary(summary);
        entry.setUpdateStatus(AiSkillSourceConstants.SCAN_INVALID);
        entry.setStatus(1);
        result.setEntry(entry);
        return result;
    }

    private AiSkillEntryDO entry(
            SkillSnapshotBuildCommand command, SkillPathSpec spec, Path entryPath, SkillManifest manifest, Set<String> seenKeys) {
        String entryKey = keySupport.fromRelativePath(spec.getRelativePath());
        AiSkillEntryDO entry = new AiSkillEntryDO();
        entry.setSourceId(command.getSourceId());
        entry.setEntryKey(entryKey);
        entry.setName(displayName(entryPath, manifest));
        entry.setDescription(manifest.getDescription());
        entry.setRelativePath(spec.getRelativePath());
        entry.setDeclaredVersion(manifest.getVersion());
        entry.setMetadataQuality(manifest.getMetadataQuality());
        entry.setIssueStatus(AiSkillSourceConstants.ISSUE_VALID);
        entry.setStatus(1);
        if (!seenKeys.add(entryKey)) {
            entry.setIssueStatus(AiSkillSourceConstants.ISSUE_DUPLICATE);
            entry.setIssueSummary("Skill 路径 key 重复");
            entry.setUpdateStatus(AiSkillSourceConstants.ISSUE_DUPLICATE);
        } else {
            entry.setUpdateStatus(AiSkillSourceConstants.STATUS_CURRENT);
        }
        return entry;
    }

    private String displayName(Path entryPath, SkillManifest manifest) {
        if (manifest.getName() != null && !manifest.getName().isBlank()) {
            return manifest.getName();
        }
        return entryPath.getFileName().toString();
    }

    private List<AiSkillFileSnapshotDO> files(Path entryPath) throws IOException {
        List<Path> paths = listFiles(entryPath);
        validateLimits(paths);
        List<AiSkillFileSnapshotDO> files = new ArrayList<>();
        for (Path file : paths) {
            files.add(file(entryPath, file));
        }
        return files;
    }

    private AiSkillFileSnapshotDO file(Path entryPath, Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        SkillFileClassification classification = fileClassifier.classify(entryPath, file, bytes.length, Files.isExecutable(file));
        AiSkillFileSnapshotDO snapshot = new AiSkillFileSnapshotDO();
        snapshot.setRelativePath(entryPath.relativize(file).toString());
        snapshot.setContentHash(hashSupport.sha256(bytes));
        snapshot.setSizeBytes((long) bytes.length);
        snapshot.setContentType(classification.getContentType());
        snapshot.setStorageType(classification.getStorageType());
        snapshot.setExecutable(classification.isExecutable());
        snapshot.setIgnored(classification.isIgnored());
        snapshot.setIgnoreReason(classification.getIgnoreReason());
        snapshot.setRuntimeIncluded(classification.isRuntimeIncluded());
        snapshot.setHashRole(classification.getHashRole());
        if ("TEXT".equals(classification.getStorageType()) && !classification.isIgnored()) {
            snapshot.setTextContent(new String(bytes, StandardCharsets.UTF_8));
        }
        return snapshot;
    }

    private AiSkillSnapshotDO snapshot(
            SkillSnapshotBuildCommand command, SkillManifest manifest, List<AiSkillFileSnapshotDO> files) {
        AiSkillSnapshotDO snapshot = new AiSkillSnapshotDO();
        snapshot.setSourceId(command.getSourceId());
        snapshot.setCommitSha(command.getCommitSha());
        snapshot.setSnapshotOrigin(AiSkillSourceConstants.SNAPSHOT_REMOTE);
        snapshot.setSkillName(manifest.getName());
        snapshot.setSkillDescription(manifest.getDescription());
        snapshot.setDeclaredVersion(manifest.getVersion());
        snapshot.setFileCount(files.size());
        snapshot.setSnapshotStatus("VALID");
        snapshot.setMainFileHash(mainFileHash(files));
        List<SkillSourceFile> sourceFiles = sourceFiles(files);
        snapshot.setDirectoryHash(hashSupport.directoryHash(sourceFiles));
        snapshot.setSourceTreeHash(hashSupport.sourceTreeHash(sourceFiles));
        return snapshot;
    }

    private String mainFileHash(List<AiSkillFileSnapshotDO> files) {
        return files.stream()
                .filter(file -> "SKILL.md".equals(file.getRelativePath()))
                .map(AiSkillFileSnapshotDO::getContentHash)
                .findFirst()
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill 缺少 SKILL.md"));
    }

    private List<SkillSourceFile> sourceFiles(List<AiSkillFileSnapshotDO> files) {
        return files.stream().map(file -> {
            SkillSourceFile sourceFile = new SkillSourceFile();
            sourceFile.setRelativePath(file.getRelativePath());
            sourceFile.setContentHash(file.getContentHash());
            sourceFile.setExecutable(Boolean.TRUE.equals(file.getExecutable()));
            sourceFile.setIgnored(Boolean.TRUE.equals(file.getIgnored()));
            sourceFile.setIgnoreReason(file.getIgnoreReason());
            sourceFile.setHashRole(file.getHashRole());
            return sourceFile;
        }).toList();
    }

    private void validateLimits(List<Path> paths) throws IOException {
        if (paths.size() > MAX_FILES_PER_SKILL) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill 文件数量超限");
        }
        long total = 0;
        for (Path path : paths) {
            total += Files.size(path);
        }
        if (total > MAX_SKILL_BYTES) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill 目录大小超限");
        }
    }

    private List<Path> listFiles(Path root) throws IOException {
        try (Stream<Path> stream = Files.walk(root)) {
            return stream.filter(Files::isRegularFile).sorted().toList();
        }
    }
}
