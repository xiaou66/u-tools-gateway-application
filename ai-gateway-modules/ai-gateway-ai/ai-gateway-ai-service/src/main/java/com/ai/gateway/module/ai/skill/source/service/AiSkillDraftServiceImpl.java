package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminCreateSkillDraftReqVO;
import com.ai.gateway.module.ai.skill.source.controller.admin.vo.AdminDeleteSkillDraftFileReqVO;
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
import com.ai.gateway.module.ai.skill.source.dto.SkillSourceFile;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.SkillHashSupport;
import com.ai.gateway.module.ai.skill.source.support.SkillManifestParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 自建 Skill 草稿服务实现，发布时用完整文件清单重建快照，确保运行态始终指向不可变目录版本。
 */
@Service
@RequiredArgsConstructor
public class AiSkillDraftServiceImpl implements AiSkillDraftService {
    private static final String DRAFT_STATUS = "DRAFT";
    private static final String PUBLISHED_STATUS = "PUBLISHED";
    private static final String MANUAL_ORIGIN = "MANUAL";
    private static final String OP_UPSERT = "UPSERT";
    private static final String OP_DELETE = "DELETE";
    private static final String TEXT_MARKDOWN = "text/markdown";
    private static final String TEXT_STORAGE = "TEXT";

    private final AiInstalledSkillMapper installedSkillMapper;
    private final AiSkillDraftMapper draftMapper;
    private final AiSkillDraftFileMapper draftFileMapper;
    private final AiSkillSnapshotMapper snapshotMapper;
    private final AiSkillFileSnapshotMapper fileSnapshotMapper;
    private final SkillHashSupport hashSupport;
    private final SkillManifestParser manifestParser;

    /** 创建自建 Skill 草稿；已有活跃草稿时直接复用，避免并行编辑分支覆盖彼此。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDraft(AdminCreateSkillDraftReqVO req) {
        AiInstalledSkillDO installed = customInstalledSkill(req.getInstalledSkillId(), "使用草稿编辑");
        return draftMapper.selectActiveByInstalledSkillId(installed.getId())
                .map(AiSkillDraftDO::getId)
                .orElseGet(() -> insertDraft(installed, req.getOrigin()));
    }

    /** 保存草稿文件，发布前不会改变 InstalledSkill.snapshotId。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void upsertDraftFile(AdminUpsertSkillDraftFileReqVO req) {
        AiSkillDraftDO draft = draft(req.getDraftId());
        String hash = hashSupport.sha256(req.getTextContent().getBytes(StandardCharsets.UTF_8));
        AiSkillDraftFileDO file = draftFileMapper.selectByDraftIdAndPath(draft.getId(), req.getRelativePath())
                .orElseGet(AiSkillDraftFileDO::new);
        file.setDraftId(draft.getId());
        file.setRelativePath(req.getRelativePath());
        file.setOperation(OP_UPSERT);
        file.setContentType(contentType(req.getRelativePath()));
        file.setTextContent(req.getTextContent());
        file.setContentHash(hash);
        if (file.getId() == null) {
            draftFileMapper.insert(file);
        } else {
            draftFileMapper.updateById(file);
        }
    }

    /** 删除草稿文件；真正删除运行态文件只在发布生成新快照时生效。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDraftFile(AdminDeleteSkillDraftFileReqVO req) {
        AiSkillDraftDO draft = draft(req.getDraftId());
        AiSkillDraftFileDO file = draftFileMapper.selectByDraftIdAndPath(draft.getId(), req.getRelativePath())
                .orElseGet(AiSkillDraftFileDO::new);
        file.setDraftId(draft.getId());
        file.setRelativePath(req.getRelativePath());
        file.setOperation(OP_DELETE);
        if (file.getId() == null) {
            draftFileMapper.insert(file);
        } else {
            draftFileMapper.updateById(file);
        }
    }

    /** 发布草稿，校验入口文件后创建新快照并把运行态指针切到新版本。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publishDraft(Long draftId) {
        AiSkillDraftDO draft = draft(draftId);
        AiInstalledSkillDO installed = customInstalledSkill(draft.getInstalledSkillId(), "发布草稿");
        return publishDraft(installed, draft);
    }

    /** publish-only 入口只选择已存在的 DRAFT 草稿，不获得创建或编辑能力。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publishActiveDraft(Long installedSkillId) {
        AiInstalledSkillDO installed = customInstalledSkill(installedSkillId, "发布活跃草稿");
        AiSkillDraftDO draft = draftMapper.selectActiveByInstalledSkillId(installedSkillId)
                .orElseThrow(() -> exception(
                        GlobalErrorCodeConstants.BAD_REQUEST, "自建 Skill 不存在可发布的活跃草稿"));
        return publishDraft(installed, draft);
    }

    /** 复用同一事务内的快照构建与运行态切换，避免两个发布入口产生行为差异。 */
    private Long publishDraft(AiInstalledSkillDO installed, AiSkillDraftDO draft) {
        Map<String, AiSkillFileSnapshotDO> files = mergedFiles(draft);
        AiSkillFileSnapshotDO mainFile = mainFile(files);
        SkillManifest manifest = manifestParser.parse("SKILL.md", mainFile.getTextContent());
        AiSkillSnapshotDO snapshot = snapshot(installed, draft, files, manifest);
        snapshotMapper.insert(snapshot);
        for (AiSkillFileSnapshotDO file : files.values()) {
            file.setSnapshotId(snapshot.getId());
            fileSnapshotMapper.insert(file);
        }
        installed.setPreviousSnapshotId(installed.getSnapshotId());
        installed.setSnapshotId(snapshot.getId());
        installed.setName(manifest.getName());
        installed.setLastAppliedAt(LocalDateTime.now());
        installedSkillMapper.updateById(installed);
        draft.setDraftStatus(PUBLISHED_STATUS);
        draftMapper.updateById(draft);
        return snapshot.getId();
    }

    private Long insertDraft(AiInstalledSkillDO installed, String origin) {
        AiSkillDraftDO draft = new AiSkillDraftDO();
        draft.setInstalledSkillId(installed.getId());
        draft.setBaseSnapshotId(installed.getSnapshotId());
        draft.setDraftStatus(DRAFT_STATUS);
        draft.setOrigin(origin == null || origin.isBlank() ? MANUAL_ORIGIN : origin);
        draftMapper.insert(draft);
        return draft.getId();
    }

    /**
     * 校验运行态 Skill 是否存在且允许执行自建 Skill 专属操作。
     *
     * @param installedSkillId 运行态 Skill 标识
     * @param action 固定的操作语义，仅用于形成明确的业务错误信息，禁止传入外部输入
     * @return 可执行该操作的自建 Skill
     */
    private AiInstalledSkillDO customInstalledSkill(Long installedSkillId, String action) {
        AiInstalledSkillDO installed = installedSkillMapper.selectById(installedSkillId);
        if (installed == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "运行态 Skill 不存在");
        }
        if (!AiSkillSourceConstants.ORIGIN_CUSTOM.equals(installed.getOriginType())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "只有自建 Skill 可以" + action);
        }
        return installed;
    }

    private AiSkillDraftDO draft(Long draftId) {
        AiSkillDraftDO draft = draftMapper.selectById(draftId);
        if (draft == null || !DRAFT_STATUS.equals(draft.getDraftStatus())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill 草稿不存在或不可编辑");
        }
        return draft;
    }

    private Map<String, AiSkillFileSnapshotDO> mergedFiles(AiSkillDraftDO draft) {
        Map<String, AiSkillFileSnapshotDO> files = new LinkedHashMap<>();
        for (AiSkillFileSnapshotDO file : fileSnapshotMapper.selectListBySnapshotId(draft.getBaseSnapshotId())) {
            files.put(file.getRelativePath(), copyFile(file));
        }
        for (AiSkillDraftFileDO draftFile : draftFileMapper.selectListByDraftId(draft.getId())) {
            if (OP_DELETE.equals(draftFile.getOperation())) {
                files.remove(draftFile.getRelativePath());
            } else {
                files.put(draftFile.getRelativePath(), fileFromDraft(draftFile));
            }
        }
        return files;
    }

    private AiSkillFileSnapshotDO copyFile(AiSkillFileSnapshotDO source) {
        AiSkillFileSnapshotDO file = new AiSkillFileSnapshotDO();
        file.setRelativePath(source.getRelativePath());
        file.setContentHash(source.getContentHash());
        file.setSizeBytes(source.getSizeBytes());
        file.setContentType(source.getContentType());
        file.setStorageType(source.getStorageType());
        file.setTextContent(source.getTextContent());
        file.setBlobRef(source.getBlobRef());
        file.setExecutable(source.getExecutable());
        file.setIgnored(source.getIgnored());
        file.setIgnoreReason(source.getIgnoreReason());
        file.setRuntimeIncluded(source.getRuntimeIncluded());
        file.setHashRole(source.getHashRole());
        return file;
    }

    private AiSkillFileSnapshotDO fileFromDraft(AiSkillDraftFileDO draftFile) {
        AiSkillFileSnapshotDO file = new AiSkillFileSnapshotDO();
        file.setRelativePath(draftFile.getRelativePath());
        file.setContentHash(draftFile.getContentHash());
        file.setSizeBytes((long) draftFile.getTextContent().getBytes(StandardCharsets.UTF_8).length);
        file.setContentType(draftFile.getContentType());
        file.setStorageType(TEXT_STORAGE);
        file.setTextContent(draftFile.getTextContent());
        file.setExecutable(false);
        file.setIgnored(false);
        file.setRuntimeIncluded(true);
        file.setHashRole(AiSkillSourceConstants.HASH_ROLE_DIRECTORY);
        return file;
    }

    private AiSkillFileSnapshotDO mainFile(Map<String, AiSkillFileSnapshotDO> files) {
        AiSkillFileSnapshotDO file = files.get("SKILL.md");
        if (file == null || file.getTextContent() == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "发布草稿必须包含有效 SKILL.md");
        }
        return file;
    }

    private AiSkillSnapshotDO snapshot(
            AiInstalledSkillDO installed, AiSkillDraftDO draft, Map<String, AiSkillFileSnapshotDO> files, SkillManifest manifest) {
        AiSkillSnapshotDO snapshot = new AiSkillSnapshotDO();
        snapshot.setSourceId(installed.getSourceId());
        snapshot.setEntryId(installed.getEntryId());
        snapshot.setSnapshotOrigin(installed.getCustomBaseSnapshotId() == null
                ? AiSkillSourceConstants.SNAPSHOT_CUSTOM : AiSkillSourceConstants.SNAPSHOT_FORK);
        snapshot.setBaseSnapshotId(draft.getBaseSnapshotId());
        snapshot.setSkillName(manifest.getName());
        snapshot.setSkillDescription(manifest.getDescription());
        snapshot.setDeclaredVersion(manifest.getVersion());
        snapshot.setFileCount(files.size());
        snapshot.setSnapshotStatus("VALID");
        snapshot.setMainFileHash(files.get("SKILL.md").getContentHash());
        List<SkillSourceFile> sourceFiles = files.values().stream().map(this::sourceFile).toList();
        snapshot.setDirectoryHash(hashSupport.directoryHash(sourceFiles));
        snapshot.setSourceTreeHash(hashSupport.sourceTreeHash(sourceFiles));
        return snapshot;
    }

    private SkillSourceFile sourceFile(AiSkillFileSnapshotDO file) {
        SkillSourceFile sourceFile = new SkillSourceFile();
        sourceFile.setRelativePath(file.getRelativePath());
        sourceFile.setContentHash(file.getContentHash());
        sourceFile.setExecutable(Boolean.TRUE.equals(file.getExecutable()));
        sourceFile.setIgnored(Boolean.TRUE.equals(file.getIgnored()));
        sourceFile.setIgnoreReason(file.getIgnoreReason());
        sourceFile.setHashRole(file.getHashRole());
        return sourceFile;
    }

    private String contentType(String relativePath) {
        if (relativePath.endsWith(".md")) {
            return TEXT_MARKDOWN;
        }
        return "text/plain";
    }
}
