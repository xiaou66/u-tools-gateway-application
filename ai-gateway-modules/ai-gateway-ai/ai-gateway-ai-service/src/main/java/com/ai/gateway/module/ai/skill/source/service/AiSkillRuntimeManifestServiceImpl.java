package com.ai.gateway.module.ai.skill.source.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.skill.source.controller.app.vo.AppSkillRuntimeAuditReqVO;
import com.ai.gateway.module.ai.skill.source.controller.app.vo.AppSkillRuntimeManifestRespVO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillFileOverrideDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillFileOverrideMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiSkillFileSnapshotMapper;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import com.ai.gateway.module.ai.skill.source.support.SkillHashSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * Runtime Manifest 服务实现，合成 snapshot 和 override 后只返回文件引用与校验信息。
 */
@Service
@RequiredArgsConstructor
public class AiSkillRuntimeManifestServiceImpl implements AiSkillRuntimeManifestService {
    private static final int MANIFEST_TTL_MINUTES = 10;
    private static final int REVALIDATE_MINUTES = 5;
    private static final String POLICY_VERSION = "skill-runtime-policy-v1";
    private static final String SNAPSHOT_REF = "snapshot:";
    private static final String OVERRIDE_REF = "override:";

    private final AiInstalledSkillMapper installedSkillMapper;
    private final AiSkillFileSnapshotMapper fileSnapshotMapper;
    private final AiInstalledSkillFileOverrideMapper overrideMapper;
    private final SkillHashSupport hashSupport;

    /** 生成 Runtime Manifest；第一版按全局启用 Skill 下发，后续再接上下文匹配关系。 */
    @Override
    public AppSkillRuntimeManifestRespVO getManifest(String contextId) {
        AppSkillRuntimeManifestRespVO manifest = new AppSkillRuntimeManifestRespVO();
        manifest.setContextFingerprint(hashSupport.sha256(nullToEmpty(contextId).getBytes(StandardCharsets.UTF_8)));
        manifest.setPolicyVersion(POLICY_VERSION);
        manifest.setExpiresAt(LocalDateTime.now().plusMinutes(MANIFEST_TTL_MINUTES));
        manifest.setRevalidateAfter(LocalDateTime.now().plusMinutes(REVALIDATE_MINUTES));
        manifest.setSkills(installedSkillMapper.selectEnabledList().stream()
                .filter(this::runtimeIncluded)
                .map(this::skillItem)
                .toList());
        manifest.setManifestEtag(manifestEtag(manifest));
        return manifest;
    }

    /** 读取 contentRef 指向的文件内容；忽略文件和 reportOnly 文件不会暴露给 Runtime。 */
    @Override
    public byte[] getFile(String contentRef) {
        if (contentRef == null || contentRef.isBlank()) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "文件内容引用不能为空");
        }
        if (contentRef.startsWith(SNAPSHOT_REF)) {
            return snapshotFile(contentRef).getBytes(StandardCharsets.UTF_8);
        }
        if (contentRef.startsWith(OVERRIDE_REF)) {
            return overrideFile(contentRef).getBytes(StandardCharsets.UTF_8);
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "文件内容引用无效");
    }

    /** 第一版只接收审计事件，后续接入持久化审计表。 */
    @Override
    public void audit(AppSkillRuntimeAuditReqVO req) {
        if (req.getEventType() == null || req.getEventType().isBlank()) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "审计事件类型不能为空");
        }
    }

    private boolean runtimeIncluded(AiInstalledSkillDO installed) {
        if (AiSkillSourceConstants.STATUS_CONFLICT.equals(installed.getUpdateStatus())) {
            return false;
        }
        return installed.getSnapshotId() != null;
    }

    private AppSkillRuntimeManifestRespVO.SkillItem skillItem(AiInstalledSkillDO installed) {
        AppSkillRuntimeManifestRespVO.SkillItem item = new AppSkillRuntimeManifestRespVO.SkillItem();
        item.setInstalledSkillId(installed.getId());
        item.setSkillKey(installed.getSkillKey());
        item.setName(installed.getName());
        item.setOriginType(installed.getOriginType());
        item.setSnapshotId(installed.getSnapshotId());
        item.setFiles(fileItems(installed));
        item.setDirectoryHash(directoryHash(item.getFiles()));
        item.setPolicy(defaultPolicy());
        return item;
    }

    private List<AppSkillRuntimeManifestRespVO.FileItem> fileItems(AiInstalledSkillDO installed) {
        Map<String, AppSkillRuntimeManifestRespVO.FileItem> files = new LinkedHashMap<>();
        for (AiSkillFileSnapshotDO file : fileSnapshotMapper.selectListBySnapshotId(installed.getSnapshotId())) {
            if (Boolean.TRUE.equals(file.getRuntimeIncluded())) {
                files.put(file.getRelativePath(), fileItem(file));
            }
        }
        for (AiInstalledSkillFileOverrideDO override : overrideMapper.selectListByInstalledSkillId(installed.getId())) {
            AppSkillRuntimeManifestRespVO.FileItem file = files.get(override.getRelativePath());
            if (file != null) {
                applyOverride(file, override);
            }
        }
        return files.values().stream()
                .sorted(Comparator.comparing(AppSkillRuntimeManifestRespVO.FileItem::getRelativePath))
                .toList();
    }

    private AppSkillRuntimeManifestRespVO.FileItem fileItem(AiSkillFileSnapshotDO file) {
        AppSkillRuntimeManifestRespVO.FileItem item = new AppSkillRuntimeManifestRespVO.FileItem();
        item.setRelativePath(file.getRelativePath());
        item.setContentHash(file.getContentHash());
        item.setContentRef(SNAPSHOT_REF + file.getSnapshotId() + ":" + file.getRelativePath());
        item.setSizeBytes(file.getSizeBytes());
        item.setContentType(file.getContentType());
        item.setExecutable(file.getExecutable());
        return item;
    }

    private void applyOverride(AppSkillRuntimeManifestRespVO.FileItem file, AiInstalledSkillFileOverrideDO override) {
        file.setContentHash(override.getOverrideContentHash());
        file.setContentRef(OVERRIDE_REF + override.getId());
        file.setSizeBytes((long) override.getTextContent().getBytes(StandardCharsets.UTF_8).length);
        file.setContentType(override.getContentType());
    }

    private String directoryHash(List<AppSkillRuntimeManifestRespVO.FileItem> files) {
        String seed = files.stream()
                .map(file -> file.getRelativePath() + ":" + file.getContentHash())
                .reduce("", String::concat);
        return hashSupport.sha256(seed.getBytes(StandardCharsets.UTF_8));
    }

    private AppSkillRuntimeManifestRespVO.ExecutionPolicy defaultPolicy() {
        AppSkillRuntimeManifestRespVO.ExecutionPolicy policy = new AppSkillRuntimeManifestRespVO.ExecutionPolicy();
        policy.setAllowScripts(false);
        policy.setAllowedPathsJson("[]");
        return policy;
    }

    private String manifestEtag(AppSkillRuntimeManifestRespVO manifest) {
        String seed = manifest.getContextFingerprint() + ":" + manifest.getPolicyVersion() + ":" + manifest.getSkills().stream()
                .map(skill -> skill.getSkillKey() + ":" + skill.getDirectoryHash())
                .reduce("", String::concat);
        return hashSupport.sha256(seed.getBytes(StandardCharsets.UTF_8));
    }

    private String snapshotFile(String contentRef) {
        String[] parts = contentRef.substring(SNAPSHOT_REF.length()).split(":", 2);
        if (parts.length != 2) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "快照文件引用无效");
        }
        AiSkillFileSnapshotDO file = fileSnapshotMapper.selectListBySnapshotId(Long.valueOf(parts[0])).stream()
                .filter(candidate -> parts[1].equals(candidate.getRelativePath()))
                .findFirst()
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "快照文件不存在"));
        if (!Boolean.TRUE.equals(file.getRuntimeIncluded())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "文件不允许运行态读取");
        }
        return file.getTextContent();
    }

    private String overrideFile(String contentRef) {
        Long overrideId = Long.valueOf(contentRef.substring(OVERRIDE_REF.length()));
        AiInstalledSkillFileOverrideDO override = overrideMapper.selectById(overrideId);
        if (override == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "覆盖文件不存在");
        }
        return override.getTextContent();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
