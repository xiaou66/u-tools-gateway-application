package com.ai.gateway.module.ai.skill.source.support;

import com.ai.gateway.module.ai.skill.source.dto.SkillSourceFile;
import com.ai.gateway.module.ai.skill.source.enums.AiSkillSourceConstants;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

/**
 * Skill hash 支持类，统一文件、运行态目录和源目录报告的 hash 计算规则。
 */
@Component
public class SkillHashSupport {
    /** 计算原始字节 SHA-256 hash。 */
    public String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return AiSkillSourceConstants.HASH_SHA_256_PREFIX + HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("当前 JDK 不支持 SHA-256", ex);
        }
    }

    /** 计算运行态目录 hash，只包含参与下发的文件。 */
    public String directoryHash(List<SkillSourceFile> files) {
        String payload = files.stream()
                .filter(file -> AiSkillSourceConstants.HASH_ROLE_DIRECTORY.equals(file.getHashRole()))
                .sorted(Comparator.comparing(SkillSourceFile::getRelativePath))
                .map(file -> file.getRelativePath() + "\n" + file.getContentHash() + "\n" + file.isExecutable())
                .reduce("", (left, right) -> left + right + "\n");
        return sha256(payload.getBytes(StandardCharsets.UTF_8));
    }

    /** 计算源目录整体 hash，包含被忽略文件的报告元数据。 */
    public String sourceTreeHash(List<SkillSourceFile> files) {
        String payload = files.stream()
                .sorted(Comparator.comparing(SkillSourceFile::getRelativePath))
                .map(file -> file.getRelativePath() + "\n" + file.getContentHash() + "\n" + file.isIgnored() + "\n"
                        + nullToEmpty(file.getIgnoreReason()))
                .reduce("", (left, right) -> left + right + "\n");
        return sha256(payload.getBytes(StandardCharsets.UTF_8));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
