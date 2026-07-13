package com.ai.gateway.module.system.auth.support;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 系统密码服务测试，验证密码摘要与临时凭据的外部安全契约。
 */
class SystemPasswordServiceImplTest {
    /**
     * 被测密码服务。
     */
    private final SystemPasswordService passwordService = new SystemPasswordServiceImpl();

    /**
     * 临时密码必须位于策略长度内，并包含可读字母、数字与符号。
     */
    @Test
    void generatedPassword_shouldRespectPolicyAndRemainRandom() {
        String first = passwordService.generateTemporaryPassword();
        String second = passwordService.generateTemporaryPassword();

        assertTrue(first.length() >= 8 && first.length() <= 32);
        assertTrue(first.matches(".*[A-Za-z].*"));
        assertTrue(first.matches(".*[0-9].*"));
        assertTrue(first.matches(".*[!@#$%^&*].*"));
        assertNotEquals(first, second);
    }

    /**
     * 摘要必须能校验正确密码，拒绝错误密码，且不能包含明文。
     */
    @Test
    void encodedPassword_shouldMatchWithoutContainingPlainText() {
        String encoded = passwordService.encode("Correct-8");

        assertTrue(passwordService.matches("Correct-8", encoded));
        assertFalse(passwordService.matches("Wrong-8", encoded));
        assertFalse(encoded.contains("Correct-8"));
        assertTrue(encoded.startsWith("$argon2id$"));
        assertTrue(encoded.contains("$m=19456,t=2,p=1$"));
    }
}
