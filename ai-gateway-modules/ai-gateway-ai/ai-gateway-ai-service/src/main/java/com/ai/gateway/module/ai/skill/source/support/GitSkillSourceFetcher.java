package com.ai.gateway.module.ai.skill.source.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.skill.source.dto.GitSkillSourceCheckout;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 公开 Git 仓库拉取器，负责为导入和更新检查提供固定 commit 的临时工作树。
 */
@Component
public class GitSkillSourceFetcher {
    private static final Duration GIT_TIMEOUT = Duration.ofSeconds(30);

    /** 拉取公开仓库并返回固定 commit 的检出目录。 */
    public GitSkillSourceCheckout checkoutPublicRepo(String repoUrl, String branchOrTag) {
        try {
            Path checkoutPath = Files.createTempDirectory("ai-skill-source-");
            run(checkoutPath.getParent(), List.of("git", "clone", "--depth", "1", "--branch", branchOrTag, repoUrl,
                    checkoutPath.toString()));
            GitSkillSourceCheckout checkout = new GitSkillSourceCheckout();
            checkout.setCheckoutPath(checkoutPath);
            checkout.setCommitSha(run(checkoutPath, List.of("git", "rev-parse", "HEAD")).trim());
            return checkout;
        } catch (IOException ex) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Git 仓库拉取失败");
        }
    }

    private String run(Path workDir, List<String> command) {
        try {
            Process process = new ProcessBuilder(command).directory(workDir.toFile()).redirectErrorStream(true).start();
            boolean finished = process.waitFor(GIT_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!finished) {
                process.destroyForcibly();
                throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Git 命令执行超时");
            }
            if (process.exitValue() != 0) {
                throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Git 命令执行失败：" + output);
            }
            return output;
        } catch (IOException ex) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Git 命令启动失败");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Git 命令被中断");
        }
    }
}
