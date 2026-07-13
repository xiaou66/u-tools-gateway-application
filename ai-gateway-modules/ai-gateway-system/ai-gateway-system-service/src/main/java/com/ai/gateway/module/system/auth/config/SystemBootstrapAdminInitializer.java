package com.ai.gateway.module.system.auth.config;

import com.ai.gateway.module.system.auth.support.SystemPasswordService;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * 首位超级管理员启动初始化器，仅在用户表为空且引导配置完整时创建强制改密账号。
 *
 * <p>该流程不记录配置内容或明文密码；已有任意用户时在读取配置字段前立即返回。</p>
 */
@Component
public class SystemBootstrapAdminInitializer implements ApplicationRunner {
    /** 密码最小长度。 */
    private static final int MIN_PASSWORD_LENGTH = 8;
    /** 密码最大长度。 */
    private static final int MAX_PASSWORD_LENGTH = 32;
    /** 内置超级管理员角色编码。 */
    private static final String SUPER_ADMIN_ROLE_CODE = "super_admin";

    /** 引导配置。 */
    private final SystemBootstrapAdminProperties properties;
    /** 引导持久化边界。 */
    private final SystemBootstrapAdminDataAccess dataAccess;
    /** 密码摘要服务。 */
    private final SystemPasswordService passwordService;

    /**
     * 创建引导初始化器。
     *
     * @param properties 引导配置
     * @param dataAccess 引导持久化边界
     * @param passwordService 密码摘要服务
     */
    public SystemBootstrapAdminInitializer(
            SystemBootstrapAdminProperties properties,
            SystemBootstrapAdminDataAccess dataAccess,
            SystemPasswordService passwordService) {
        this.properties = properties;
        this.dataAccess = dataAccess;
        this.passwordService = passwordService;
    }

    /**
     * 在事务内消费一次性配置并创建首位超级管理员。
     *
     * @param args Spring 启动参数，本流程不读取该参数
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        dataAccess.acquireBootstrapLock();
        if (dataAccess.countUsers() > 0) {
            return;
        }
        if (!hasCompleteConfiguration()) {
            return;
        }
        String username = properties.getUsername().trim();
        String password = properties.getPassword();
        validatePassword(username, password);
        Long roleId = requireSuperAdminRoleId();
        dataAccess.createUserWithRole(buildUser(username, password), roleId);
    }

    /**
     * 只有三个引导字段同时存在时才允许创建账号，部分配置不会产生残缺状态。
     */
    private boolean hasCompleteConfiguration() {
        return StringUtils.hasText(properties.getUsername())
                && StringUtils.hasText(properties.getDisplayName())
                && properties.getPassword() != null
                && !properties.getPassword().isEmpty();
    }

    /**
     * 校验 PRD 固定密码边界，引导失败必须阻止应用以弱初始账号启动。
     */
    private void validatePassword(String username, String password) {
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalStateException("引导管理员密码必须为 8 到 32 个字符");
        }
        if (password.toLowerCase(Locale.ROOT).contains(username.toLowerCase(Locale.ROOT))) {
            throw new IllegalStateException("引导管理员密码不能包含完整用户名");
        }
    }

    /**
     * 要求迁移已创建超级管理员角色，否则终止启动以避免无最高权限的孤立账号。
     */
    private Long requireSuperAdminRoleId() {
        Long roleId = dataAccess.findRoleIdByNormalizedCode(SUPER_ADMIN_ROLE_CODE);
        if (roleId == null) {
            throw new IllegalStateException("缺少内置超级管理员角色");
        }
        return roleId;
    }

    /**
     * 仅将摘要写入实体，明文生命周期止于本次方法调用。
     */
    private SystemUserDO buildUser(String username, String password) {
        SystemUserDO user = new SystemUserDO();
        user.setUsername(username);
        user.setNormalizedUsername(username.toLowerCase(Locale.ROOT));
        user.setDisplayName(properties.getDisplayName().trim());
        user.setPasswordHash(passwordService.encode(password));
        user.setEnabled(true);
        user.setForcePasswordChange(true);
        user.setAuthorizationVersion(0);
        return user;
    }
}
