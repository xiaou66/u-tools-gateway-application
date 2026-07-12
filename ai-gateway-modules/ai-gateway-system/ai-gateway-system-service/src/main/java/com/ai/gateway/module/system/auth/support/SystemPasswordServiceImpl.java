package com.ai.gateway.module.system.auth.support;

import de.mkammerer.argon2.Argon2;
import de.mkammerer.argon2.Argon2Factory;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

/**
 * Argon2id 密码服务，采用 OWASP 基线参数并生成覆盖三类字符的临时密码。
 */
@Service
public class SystemPasswordServiceImpl implements SystemPasswordService {
    /** Argon2id 迭代次数。 */
    private static final int ITERATIONS = 2;
    /** OWASP 基线内存成本，单位 MiB。 */
    private static final int MEMORY_MIB = 19;
    /** MiB 到 KiB 的换算常量，Argon2 API 使用 KiB。 */
    private static final int KIB_PER_MIB = 1024;
    /** Argon2id 内存成本，单位 KiB。 */
    private static final int MEMORY_KIB = MEMORY_MIB * KIB_PER_MIB;
    /** Argon2id 并行度。 */
    private static final int PARALLELISM = 1;
    /** 临时密码固定长度，位于 8 到 32 的策略范围内。 */
    private static final int TEMPORARY_PASSWORD_LENGTH = 16;
    /** 临时密码使用的可读字母。 */
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    /** 临时密码使用的数字，排除容易混淆的字符。 */
    private static final String DIGITS = "23456789";
    /** 临时密码使用的常见符号。 */
    private static final String SYMBOLS = "!@#$%^&*";
    /** 临时密码完整字符集。 */
    private static final String ALPHABET = LETTERS + DIGITS + SYMBOLS;

    /** 密码学安全随机源。 */
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 使用独立 Argon2 实例编码，密码库负责为每个摘要生成独立盐值。
     */
    @Override
    public String encode(String rawPassword) {
        Argon2 argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);
        return argon2.hash(ITERATIONS, MEMORY_KIB, PARALLELISM, rawPassword.toCharArray());
    }

    /**
     * 使用摘要自带参数完成校验，支持未来按新参数生成摘要后平滑读取旧摘要。
     */
    @Override
    public boolean matches(String rawPassword, String encodedPassword) {
        Argon2 argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);
        return argon2.verify(encodedPassword, rawPassword.toCharArray());
    }

    /**
     * 先确保三类字符各出现一次，再进行安全洗牌，避免固定字符位置泄露结构。
     */
    @Override
    public String generateTemporaryPassword() {
        char[] password = new char[TEMPORARY_PASSWORD_LENGTH];
        password[0] = randomCharacter(LETTERS);
        password[1] = randomCharacter(DIGITS);
        password[2] = randomCharacter(SYMBOLS);
        for (int index = 3; index < password.length; index++) {
            password[index] = randomCharacter(ALPHABET);
        }
        shuffle(password);
        return new String(password);
    }

    /**
     * 从指定字符集中均匀选取单个字符。
     */
    private char randomCharacter(String characters) {
        return characters.charAt(secureRandom.nextInt(characters.length()));
    }

    /**
     * 使用 Fisher-Yates 算法原地打乱临时密码字符。
     */
    private void shuffle(char[] characters) {
        for (int index = characters.length - 1; index > 0; index--) {
            int target = secureRandom.nextInt(index + 1);
            char current = characters[index];
            characters[index] = characters[target];
            characters[target] = current;
        }
    }
}
