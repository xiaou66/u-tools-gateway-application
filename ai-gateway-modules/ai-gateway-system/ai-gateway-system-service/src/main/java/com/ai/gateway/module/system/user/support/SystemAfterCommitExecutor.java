package com.ai.gateway.module.system.user.support;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 数据库提交后同步副作用执行器，确保会话注销不会先于身份事务生效。
 */
@Component
public class SystemAfterCommitExecutor {
    /**
     * 注册提交后动作；缺少真实事务时明确失败，避免误以为副作用受事务保护。
     */
    public void execute(Runnable action) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("提交后动作必须在活动事务中注册");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            /** 数据库成功提交后同步执行，异常沿提交调用栈抛出。 */
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
