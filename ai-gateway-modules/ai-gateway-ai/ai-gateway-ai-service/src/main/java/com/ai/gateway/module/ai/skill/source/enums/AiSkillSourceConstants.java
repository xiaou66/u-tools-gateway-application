package com.ai.gateway.module.ai.skill.source.enums;

import java.util.Set;

/**
 * Skill Source 常量集中定义，避免导入、编辑、更新和运行态下发流程使用散落字符串。
 */
public final class AiSkillSourceConstants {
    /** GitHub 来源，用于第一版公开仓库导入。 */
    public static final String SOURCE_GITHUB = "GITHUB";
    /** 本地目录来源，第一版只保留模型边界。 */
    public static final String SOURCE_LOCAL = "LOCAL";
    /** 手动创建来源，用于自建 Skill。 */
    public static final String SOURCE_MANUAL = "MANUAL";
    /** 同步 Skill，目录结构来自外部来源。 */
    public static final String ORIGIN_SYNCED = "SYNCED";
    /** 自建 Skill，目录结构由用户或 AI 生成维护。 */
    public static final String ORIGIN_CUSTOM = "CUSTOM";
    /** 同步 Skill 的编辑模式，只允许覆盖已有文本文件。 */
    public static final String EDIT_PATCH_EXISTING_FILES = "PATCH_EXISTING_FILES";
    /** 自建 Skill 的编辑模式，允许完整目录编辑。 */
    public static final String EDIT_FULL_DIRECTORY = "FULL_DIRECTORY";
    /** 远端快照来源。 */
    public static final String SNAPSHOT_REMOTE = "REMOTE";
    /** 自建快照来源。 */
    public static final String SNAPSHOT_CUSTOM = "CUSTOM";
    /** 从远端同步 Skill 派生的自建快照来源。 */
    public static final String SNAPSHOT_FORK = "FORK";
    /** 当前没有可应用更新。 */
    public static final String STATUS_CURRENT = "CURRENT";
    /** 来源存在可检查的新版本。 */
    public static final String STATUS_UPDATE_AVAILABLE = "UPDATE_AVAILABLE";
    /** 本地修改和远端更新冲突。 */
    public static final String STATUS_CONFLICT = "CONFLICT";
    /** 远端已删除但本地仍保留。 */
    public static final String STATUS_UPSTREAM_REMOVED = "UPSTREAM_REMOVED";
    /** SHA-256 hash 展示前缀。 */
    public static final String HASH_SHA_256_PREFIX = "sha256:";
    /** 参与运行态目录 hash。 */
    public static final String HASH_ROLE_DIRECTORY = "DIRECTORY_HASH";
    /** 只用于导入报告和排查。 */
    public static final String HASH_ROLE_REPORT_ONLY = "REPORT_ONLY";
    /** 不参与 hash。 */
    public static final String HASH_ROLE_NONE = "NONE";
    /** 有效来源类型集合。 */
    public static final Set<String> ALLOWED_SOURCE_TYPES = Set.of(SOURCE_GITHUB, SOURCE_LOCAL, SOURCE_MANUAL);
    /** 有效运行态来源集合。 */
    public static final Set<String> ALLOWED_ORIGIN_TYPES = Set.of(ORIGIN_SYNCED, ORIGIN_CUSTOM);

    /** Claude Code 插件 manifest 类型。 */
    public static final String MANIFEST_CLAUDE_PLUGIN = "CLAUDE_PLUGIN";
    /** Codex 插件 manifest 类型。 */
    public static final String MANIFEST_CODEX_PLUGIN = "CODEX_PLUGIN";
    /** 无 manifest，使用递归扫描。 */
    public static final String MANIFEST_NONE = "NONE";
    /** Claude 插件适配器。 */
    public static final String ADAPTER_CLAUDE_PLUGIN = "CLAUDE_PLUGIN";
    /** Codex 插件适配器。 */
    public static final String ADAPTER_CODEX_PLUGIN = "CODEX_PLUGIN";
    /** 递归扫描适配器。 */
    public static final String ADAPTER_RECURSIVE_SCAN = "RECURSIVE_SCAN";
    /** 来源扫描成功且没有警告。 */
    public static final String SCAN_CURRENT = "CURRENT";
    /** 来源扫描成功但存在可诊断警告。 */
    public static final String SCAN_WARNING = "WARNING";
    /** 来源扫描没有任何有效 Entry。 */
    public static final String SCAN_INVALID = "INVALID";
    /** 来源检查失败。 */
    public static final String SCAN_CHECK_FAILED = "CHECK_FAILED";
    /** Entry 有效。 */
    public static final String ISSUE_VALID = "VALID";
    /** Entry 有非阻断警告。 */
    public static final String ISSUE_WARNING = "WARNING";
    /** Entry 无效。 */
    public static final String ISSUE_INVALID = "INVALID";
    /** Entry 路径 key 重复。 */
    public static final String ISSUE_DUPLICATE = "DUPLICATE";
    private AiSkillSourceConstants() {
    }
}
