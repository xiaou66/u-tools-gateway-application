package com.ai.gateway.module.ai.skill.source.controller.app.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Runtime Manifest 响应，面向本地 Agent Runtime 下发可用 Skill 的文件引用和执行边界。
 */
@Data
public class AppSkillRuntimeManifestRespVO {
    /** Manifest 版本标识，本地 Runtime 可用它判断缓存是否需要刷新。 */
    private String manifestEtag;
    /** 任务上下文指纹，避免不同上下文复用不该复用的 Skill 集合。 */
    private String contextFingerprint;
    /** 策略版本，执行授权变化时用于强制 Runtime 重新拉取。 */
    private String policyVersion;
    /** Manifest 过期时间，过期后 Runtime 必须重新校验。 */
    private LocalDateTime expiresAt;
    /** 建议重新校验时间，允许本地提前刷新缓存。 */
    private LocalDateTime revalidateAfter;
    /** 本次上下文命中的 Skill 集合。 */
    private List<SkillItem> skills = new ArrayList<>();

    /**
     * Runtime 可用的单个 Skill。
     */
    @Data
    public static class SkillItem {
        /** 运行态 Skill ID。 */
        private Long installedSkillId;
        /** 运行态全局唯一 key。 */
        private String skillKey;
        /** 展示名称。 */
        private String name;
        /** 来源类型，区分 SYNCED 和 CUSTOM。 */
        private String originType;
        /** 当前运行态快照 ID。 */
        private Long snapshotId;
        /** 当前目录 hash，包含 override 合成后的运行态文件 hash。 */
        private String directoryHash;
        /** 文件引用集合。 */
        private List<FileItem> files = new ArrayList<>();
        /** 执行策略。 */
        private ExecutionPolicy policy;
    }

    /**
     * Runtime 文件引用，不内联内容，防止 Manifest 过大且便于本地按 hash 缓存。
     */
    @Data
    public static class FileItem {
        /** 相对 Skill 目录的文件路径。 */
        private String relativePath;
        /** 内容 hash。 */
        private String contentHash;
        /** 内容引用，文件 API 用它换取具体字节。 */
        private String contentRef;
        /** 文件大小。 */
        private Long sizeBytes;
        /** 内容类型。 */
        private String contentType;
        /** 是否可执行。 */
        private Boolean executable;
    }

    /**
     * Runtime 执行策略，Gateway 只下发授权边界，不在服务端执行脚本。
     */
    @Data
    public static class ExecutionPolicy {
        /** 是否允许脚本执行。 */
        private Boolean allowScripts;
        /** 允许执行的脚本路径 JSON，第一版保持原始策略表达。 */
        private String allowedPathsJson;
    }
}
