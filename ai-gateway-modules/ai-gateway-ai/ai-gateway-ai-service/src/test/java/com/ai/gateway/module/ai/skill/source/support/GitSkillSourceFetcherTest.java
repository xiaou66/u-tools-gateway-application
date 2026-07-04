package com.ai.gateway.module.ai.skill.source.support;

import com.ai.gateway.module.ai.skill.source.dto.GitSkillSourceCheckout;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Git Skill Source 拉取器测试，使用本地仓库验证 clone 和 commit 固定。
 */
class GitSkillSourceFetcherTest {
    @TempDir
    private Path tempDir;

    /**
     * 公开仓库拉取应固定 commit，manifest 解析由 Source Adapter 单独负责。
     */
    @Test
    void checkoutPublicRepo_shouldCloneAndPinCommit() throws Exception {
        Path repo = tempDir.resolve("repo");
        Files.createDirectories(repo.resolve(".codex-plugin"));
        Files.createDirectories(repo.resolve("skills/demo"));
        Files.writeString(repo.resolve(".codex-plugin/plugin.json"),
                "{\"name\":\"demo\",\"version\":\"1.2.3\",\"skills\":\"./skills/\"}", StandardCharsets.UTF_8);
        Files.writeString(repo.resolve("skills/demo/SKILL.md"),
                "---\nname: demo\ndescription: Demo\n---\n# Demo", StandardCharsets.UTF_8);
        run(repo, "git", "init", "-b", "main");
        run(repo, "git", "config", "user.email", "test@example.com");
        run(repo, "git", "config", "user.name", "Test");
        run(repo, "git", "add", ".");
        run(repo, "git", "commit", "-m", "init");

        GitSkillSourceCheckout checkout = new GitSkillSourceFetcher().checkoutPublicRepo(repo.toUri().toString(), "main");

        assertFalse(checkout.getCommitSha().isBlank());
        assertTrue(Files.exists(checkout.getCheckoutPath()));
    }

    private void run(Path workDir, String... command) throws Exception {
        Process process = new ProcessBuilder(command).directory(workDir.toFile()).start();
        assertEquals(0, process.waitFor());
    }
}
