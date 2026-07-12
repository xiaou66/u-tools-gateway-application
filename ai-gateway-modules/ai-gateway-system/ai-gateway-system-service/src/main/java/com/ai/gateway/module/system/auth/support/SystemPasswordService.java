package com.ai.gateway.module.system.auth.support;

/**
 * 系统密码服务，集中隔离摘要算法与临时凭据生成规则。
 */
public interface SystemPasswordService {
    /**
     * 将明文密码编码为不可逆摘要。
     *
     * @param rawPassword 明文密码
     * @return Argon2id 摘要
     */
    String encode(String rawPassword);

    /**
     * 比对明文密码与已存摘要。
     *
     * @param rawPassword 明文密码
     * @param encodedPassword 已存摘要
     * @return 是否匹配
     */
    boolean matches(String rawPassword, String encodedPassword);

    /**
     * 生成只展示一次的密码学安全临时密码。
     *
     * @return 临时密码
     */
    String generateTemporaryPassword();
}
